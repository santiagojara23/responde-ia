package com.respondeia.app.monetizacion

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.respondeia.app.BuildConfig
import com.respondeia.app.Config
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Reporte de respuestas de la IA ofensivas o inapropiadas.
 * Google Play exige que las apps con IA generativa permitan reportarlas desde la propia app.
 */
object Reportes {
    val motivos = listOf("Ofensiva o de odio", "Sexual o inapropiada", "Peligrosa o ilegal", "Falsa o engañosa", "Otro")

    /** Envía el reporte. Devuelve true si se envió sin salir de la app. */
    fun enviar(ctx: Context, respuesta: String, motivo: String, comentario: String, motor: String): Boolean {
        guardarLocal(ctx)
        if (Config.URL_REPORTES.isNotBlank()) {
            Thread {
                runCatching {
                    fun c(v: String) = URLEncoder.encode(v, "UTF-8")
                    val cuerpo = "respuesta=${c(respuesta)}&motivo=${c(motivo)}&comentario=${c(comentario)}" +
                        "&motor=${c(motor)}&version=${c(BuildConfig.VERSION_NAME)}"
                    val con = URL(Config.URL_REPORTES).openConnection() as HttpURLConnection
                    con.requestMethod = "POST"; con.doOutput = true
                    con.connectTimeout = 15_000; con.readTimeout = 15_000
                    con.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    con.outputStream.use { it.write(cuerpo.toByteArray()) }
                    con.responseCode; con.disconnect()
                }
            }.start()
            return true
        }
        if (Config.EMAIL_SOPORTE.isNotBlank()) {
            val texto = "Motivo: $motivo\nComentario: $comentario\nMotor: $motor\nVersión: ${BuildConfig.VERSION_NAME}\n\nRespuesta reportada:\n$respuesta"
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                .putExtra(Intent.EXTRA_EMAIL, arrayOf(Config.EMAIL_SOPORTE))
                .putExtra(Intent.EXTRA_SUBJECT, "Reporte de respuesta de IA")
                .putExtra(Intent.EXTRA_TEXT, texto)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { ctx.startActivity(intent) }
            return false
        }
        return true
    }

    private fun guardarLocal(ctx: Context) {
        val sp = ctx.getSharedPreferences("reportes", Context.MODE_PRIVATE)
        sp.edit().putInt("total", sp.getInt("total", 0) + 1).apply()
    }
}
