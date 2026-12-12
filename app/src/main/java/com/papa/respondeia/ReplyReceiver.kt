package com.papa.respondeia

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

// Atiende los botones "Enviar" y "Descartar" de la sugerencia
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra("id", -1)
        ctx.getSystemService(NotificationManager::class.java).cancel(id)
        val p = WhatsAppListener.pendientes.remove(id) ?: return

        if (intent.action == ENVIAR) {
            val ok = WhatsAppListener.enviar(ctx, p.accion, p.chat, p.texto)
            Toast.makeText(ctx,
                if (ok) "Enviado a ${p.chat}" else "No se pudo enviar. Abre WhatsApp y respóndelo a mano.",
                Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val ENVIAR = "com.papa.respondeia.ENVIAR"
        const val DESCARTAR = "com.papa.respondeia.DESCARTAR"
    }
}
