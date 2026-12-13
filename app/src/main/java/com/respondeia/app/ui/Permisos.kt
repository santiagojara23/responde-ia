package com.respondeia.app.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.respondeia.app.data.Repositorio

object Permisos {
    /** ¿El usuario activó el acceso a notificaciones para esta app? */
    fun lecturaActiva(ctx: Context): Boolean =
        Repositorio.modoDemo || NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

    fun abrirAjustesLectura(ctx: Context) =
        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
