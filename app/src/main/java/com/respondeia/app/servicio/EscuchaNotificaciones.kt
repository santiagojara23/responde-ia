package com.respondeia.app.servicio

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
import com.respondeia.app.R
import com.respondeia.app.data.Estado
import com.respondeia.app.data.Repositorio
import com.respondeia.app.ia.Mensaje
import com.respondeia.app.ia.MotorIA
import com.respondeia.app.ui.MainActivity
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Lee las notificaciones de mensajes entrantes, pide una respuesta a la IA y la envía
 * con el botón "Responder" de la propia notificación (la función estándar de Android
 * que usan relojes inteligentes y Android Auto).
 */
class EscuchaNotificaciones : NotificationListenerService() {

    private val hilo = Executors.newSingleThreadExecutor()
    private val principal = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        Repositorio.init(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in APPS_COMPATIBLES) return
        val ajustes = Repositorio.ajustes.value
        if (!ajustes.activo) return
        if (!ajustes.dentroDeHorario(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras
        val chat = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val esGrupo = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        if (esGrupo && !ajustes.responderGrupos) return

        // Reglas por contacto
        val regla = Repositorio.reglaPara(chat)
        if (regla?.ignorar == true) return
        if (regla == null && ajustes.soloConReglas) return
        val estilo = Repositorio.estilo(regla?.estiloId) ?: Repositorio.estiloPredeterminado()

        val (remitente, texto) = ultimoMensaje(extras) ?: return
        if (texto.isBlank()) return

        val accion = n.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true } ?: return

        // La app de mensajería vuelve a publicar la misma notificación: evitar duplicados
        synchronized(ultimos) {
            if (ultimos[chat] == texto) return
            ultimos[chat] = texto
        }

        val historial = Conversaciones.agregar(chat,
            Mensaje("user", if (esGrupo && remitente.isNotBlank()) "$remitente: $texto" else texto))

        hilo.execute {
            try {
                val respuesta = MotorIA.responder(this, ajustes, estilo, chat, esGrupo, historial)
                if (respuesta.isBlank()) return@execute
                if (ajustes.automatico) {
                    principal.postDelayed({
                        val ok = enviar(this, accion, chat, respuesta)
                        Repositorio.registrar(chat, texto, respuesta,
                            if (ok) Estado.ENVIADA else Estado.ERROR,
                            if (ok) "" else "La notificación ya no estaba disponible")
                    }, ajustes.demoraSegundos * 1000L)
                } else {
                    val id = Repositorio.registrar(chat, texto, respuesta, Estado.SUGERIDA)
                    pendientes[id] = Pendiente(accion, chat, respuesta, texto)
                    mostrarSugerencia(this, id, chat, texto, respuesta)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al generar respuesta", e)
                Repositorio.registrar(chat, texto, "", Estado.ERROR, e.message ?: "Error desconocido")
            }
        }
    }

    /** Devuelve (remitente, texto) del último mensaje de la notificación. */
    private fun ultimoMensaje(extras: Bundle): Pair<String, String>? {
        @Suppress("DEPRECATION")
        val ultimo = extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.lastOrNull() as? Bundle
        if (ultimo != null) {
            val texto = ultimo.getCharSequence("text")?.toString() ?: return null
            return (ultimo.getCharSequence("sender")?.toString() ?: "") to texto
        }
        val texto = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return null
        return "" to texto
    }

    /** Sugerencia esperando decisión. [recibido] es el mensaje que llegó; [texto], la respuesta propuesta. */
    data class Pendiente(val accion: Notification.Action, val chat: String, val texto: String, val recibido: String)

    companion object {
        private const val TAG = "RespondeIA"
        private const val CANAL = "sugerencias"
        const val CLAVE_EDICION = "texto_editado"

        private val APPS_COMPATIBLES = setOf("com.whatsapp", "com.whatsapp.w4b")
        private val ultimos = HashMap<String, String>()
        val pendientes = ConcurrentHashMap<Int, Pendiente>()

        private fun canal(ctx: Context): String {
            val c = NotificationChannel(CANAL, "Respuestas sugeridas", NotificationManager.IMPORTANCE_HIGH)
            c.description = "Te muestra la respuesta propuesta para que la envíes, edites o descartes"
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(c)
            return CANAL
        }

        /** Notificación con la respuesta propuesta y botones Enviar / Editar / Descartar. */
        fun mostrarSugerencia(ctx: Context, id: Int, chat: String, recibido: String, respuesta: String) {
            fun intent(accion: String, codigo: Int, mutable: Boolean = false) = PendingIntent.getBroadcast(
                ctx, id * 10 + codigo,
                Intent(ctx, AccionesReceiver::class.java).setAction(accion).putExtra("id", id),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE)
            )
            val editar = Notification.Action.Builder(null, "Editar", intent(AccionesReceiver.EDITAR, 2, true))
                .addRemoteInput(RemoteInput.Builder(CLAVE_EDICION).setLabel("Escribe tu respuesta").build())
                .build()
            val abrir = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE)

            val noti = Notification.Builder(ctx, canal(ctx))
                .setSmallIcon(R.drawable.ic_notificacion)
                .setColor(0xFF5B4CF0.toInt())
                .setContentTitle("Respuesta para $chat")
                .setContentText(respuesta)
                .setStyle(Notification.BigTextStyle().bigText("«$recibido»\n\n✨ $respuesta"))
                .setContentIntent(abrir)
                .addAction(Notification.Action.Builder(null, "Enviar", intent(AccionesReceiver.ENVIAR, 1)).build())
                .addAction(editar)
                .addAction(Notification.Action.Builder(null, "Descartar", intent(AccionesReceiver.DESCARTAR, 3)).build())
                .setAutoCancel(true)
                .build()
            ctx.getSystemService(NotificationManager::class.java).notify(id, noti)
        }

        /** Envía el texto usando el botón "Responder" de la notificación original. */
        fun enviar(ctx: Context, accion: Notification.Action, chat: String, texto: String): Boolean = try {
            val intent = Intent()
            val datos = Bundle()
            accion.remoteInputs.forEach { datos.putCharSequence(it.resultKey, texto) }
            RemoteInput.addResultsToIntent(accion.remoteInputs, intent, datos)
            accion.actionIntent.send(ctx, 0, intent)
            Conversaciones.agregar(chat, Mensaje("assistant", texto))
            true
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo enviar", e)
            false
        }
    }
}

/** Últimos mensajes de cada chat (en memoria) para dar contexto a la IA. */
object Conversaciones {
    private val chats = HashMap<String, ArrayDeque<Mensaje>>()

    @Synchronized
    fun agregar(chat: String, m: Mensaje): List<Mensaje> {
        val lista = chats.getOrPut(chat) { ArrayDeque() }
        lista.addLast(m)
        while (lista.size > 12) lista.removeFirst()
        return lista.toList()
    }
}
