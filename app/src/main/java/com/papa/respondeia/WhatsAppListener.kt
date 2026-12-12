package com.papa.respondeia

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Escucha las notificaciones de WhatsApp. Cuando llega un mensaje, le pide a ChatGPT
 * una respuesta y la envía usando el botón "Responder" de la propia notificación
 * (la misma función que usan los relojes inteligentes y Android Auto).
 */
class WhatsAppListener : NotificationListenerService() {

    private val hilo = Executors.newSingleThreadExecutor()
    private val principal = Handler(Looper.getMainLooper())

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in PAQUETES_WHATSAPP) return
        val prefs = Prefs(this)
        if (!prefs.activo) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return // resumen "5 mensajes de 3 chats"

        val extras = n.extras
        val chat = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val esGrupo = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        if (esGrupo && !prefs.responderGrupos) return
        if (!prefs.contactoPermitido(chat)) return

        val (remitente, texto) = ultimoMensaje(extras) ?: return
        if (texto.isBlank()) return

        // Botón "Responder" de WhatsApp
        val accion = n.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true } ?: return

        // WhatsApp vuelve a publicar la misma notificación varias veces: evitar respuestas dobles
        val clave = "$chat|$texto"
        synchronized(vistos) {
            if (vistos[chat] == clave) return
            vistos[chat] = clave
        }

        val historial = Historial.agregar(chat, ChatGpt.Mensaje("user",
            if (esGrupo) "$remitente: $texto" else texto))

        hilo.execute {
            try {
                val respuesta = ChatGpt.responder(prefs, chat, historial)
                if (respuesta.isBlank()) return@execute
                if (prefs.automatico) {
                    // Pequeña pausa para que no parezca instantáneo
                    principal.postDelayed({ enviar(this, accion, chat, respuesta) }, 4000)
                } else {
                    sugerir(chat, texto, respuesta, accion)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error con ChatGPT", e)
                avisar("No se pudo responder a $chat", e.message ?: "Error desconocido")
            }
        }
    }

    /** Saca el último mensaje (remitente, texto) de la notificación. */
    private fun ultimoMensaje(extras: Bundle): Pair<String, String>? {
        @Suppress("DEPRECATION")
        val msgs = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        val ultimo = msgs?.lastOrNull() as? Bundle
        if (ultimo != null) {
            val texto = ultimo.getCharSequence("text")?.toString() ?: return null
            val remitente = ultimo.getCharSequence("sender")?.toString() ?: ""
            return remitente to texto
        }
        val texto = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return null
        return "" to texto
    }

    /** Muestra una notificación propia con la respuesta sugerida y botones Enviar / Descartar. */
    private fun sugerir(chat: String, recibido: String, respuesta: String, accion: Notification.Action) {
        val id = contador.incrementAndGet()
        pendientes[id] = Pendiente(accion, chat, respuesta)

        fun boton(tipo: String, req: Int) = PendingIntent.getBroadcast(
            this, req,
            Intent(this, ReplyReceiver::class.java).setAction(tipo).putExtra("id", id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val noti = Notification.Builder(this, crearCanal(this))
            .setSmallIcon(android.R.drawable.sym_action_chat)
            .setContentTitle("Respuesta para $chat")
            .setContentText(respuesta)
            .setStyle(Notification.BigTextStyle().bigText("Te escribió: $recibido\n\nChatGPT sugiere:\n$respuesta"))
            .addAction(Notification.Action.Builder(null, "Enviar", boton(ReplyReceiver.ENVIAR, id * 2)).build())
            .addAction(Notification.Action.Builder(null, "Descartar", boton(ReplyReceiver.DESCARTAR, id * 2 + 1)).build())
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(id, noti)
    }

    private fun avisar(titulo: String, texto: String) {
        val noti = Notification.Builder(this, crearCanal(this))
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(titulo).setContentText(texto).build()
        getSystemService(NotificationManager::class.java).notify(contador.incrementAndGet(), noti)
    }

    data class Pendiente(val accion: Notification.Action, val chat: String, val texto: String)

    companion object {
        private const val TAG = "RespondeIA"
        private val PAQUETES_WHATSAPP = setOf("com.whatsapp", "com.whatsapp.w4b")
        private val vistos = HashMap<String, String>()
        private val contador = AtomicInteger(1000)
        val pendientes = java.util.concurrent.ConcurrentHashMap<Int, Pendiente>()

        fun crearCanal(ctx: Context): String {
            val canal = NotificationChannel("sugerencias", "Respuestas sugeridas", NotificationManager.IMPORTANCE_HIGH)
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
            return canal.id
        }

        /** Envía el texto por WhatsApp usando el botón "Responder" de su notificación. */
        fun enviar(ctx: Context, accion: Notification.Action, chat: String, texto: String): Boolean {
            return try {
                val intent = Intent()
                val datos = Bundle()
                accion.remoteInputs.forEach { datos.putCharSequence(it.resultKey, texto) }
                RemoteInput.addResultsToIntent(accion.remoteInputs, intent, datos)
                accion.actionIntent.send(ctx, 0, intent)
                Historial.agregar(chat, ChatGpt.Mensaje("assistant", texto))
                true
            } catch (e: Exception) {
                // Pasa si la notificación de WhatsApp ya se cerró (por ejemplo, papá abrió el chat)
                Log.e(TAG, "No se pudo enviar", e)
                false
            }
        }
    }
}

/** Guarda los últimos mensajes de cada chat para que ChatGPT tenga contexto. */
object Historial {
    private val chats = HashMap<String, ArrayDeque<ChatGpt.Mensaje>>()

    @Synchronized
    fun agregar(chat: String, m: ChatGpt.Mensaje): List<ChatGpt.Mensaje> {
        val lista = chats.getOrPut(chat) { ArrayDeque() }
        lista.addLast(m)
        while (lista.size > 12) lista.removeFirst()
        return lista.toList()
    }
}
