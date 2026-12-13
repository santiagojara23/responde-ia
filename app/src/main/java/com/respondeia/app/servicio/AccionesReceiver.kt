package com.respondeia.app.servicio

import android.app.NotificationManager
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.respondeia.app.data.Estado
import com.respondeia.app.data.Repositorio

/** Atiende los botones de la notificación de sugerencia. */
class AccionesReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Repositorio.init(ctx)
        val id = intent.getIntExtra("id", -1)
        ctx.getSystemService(NotificationManager::class.java).cancel(id)
        val p = EscuchaNotificaciones.pendientes.remove(id)

        when (intent.action) {
            DESCARTAR -> Repositorio.cambiarEstado(id, Estado.DESCARTADA)
            ENVIAR, EDITAR -> {
                val texto = if (intent.action == EDITAR) {
                    RemoteInput.getResultsFromIntent(intent)
                        ?.getCharSequence(EscuchaNotificaciones.CLAVE_EDICION)?.toString()
                } else p?.texto
                if (p == null || texto.isNullOrBlank()) {
                    aviso(ctx, "Esta sugerencia ya no está disponible")
                    return
                }
                if (EscuchaNotificaciones.enviar(ctx, p.accion, p.chat, texto)) {
                    Repositorio.cambiarEstado(id, Estado.ENVIADA, texto)
                    // Si el usuario corrigió la sugerencia, su versión muestra cómo escribe de verdad
                    if (intent.action == EDITAR && texto.trim() != p.texto.trim() &&
                        Repositorio.ajustes.value.aprenderDeEdiciones
                    ) {
                        Repositorio.agregarEjemplo(p.recibido, texto)
                    }
                    aviso(ctx, "Enviado a ${p.chat}")
                } else {
                    Repositorio.cambiarEstado(id, Estado.ERROR)
                    aviso(ctx, "No se pudo enviar: abre el chat y responde a mano")
                }
            }
        }
    }

    private fun aviso(ctx: Context, t: String) = Toast.makeText(ctx, t, Toast.LENGTH_LONG).show()

    companion object {
        const val ENVIAR = "com.respondeia.app.ENVIAR"
        const val EDITAR = "com.respondeia.app.EDITAR"
        const val DESCARTAR = "com.respondeia.app.DESCARTAR"
    }
}
