package com.papa.respondeia

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.*

// Pantalla de configuración, con letra grande y todo en una sola página
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var estado: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        fun titulo(t: String) = col.addView(TextView(this).apply {
            text = t; textSize = 18f; setPadding(0, 36, 0, 8)
        })
        fun campo(valor: String, lineas: Int = 1, oculto: Boolean = false) = EditText(this).apply {
            setText(valor); textSize = 17f
            if (lineas > 1) { minLines = lineas; gravity = android.view.Gravity.TOP }
            else isSingleLine = true
            if (oculto) inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }.also { col.addView(it) }
        fun interruptor(t: String, v: Boolean) = Switch(this).apply {
            text = t; textSize = 18f; isChecked = v; setPadding(0, 24, 0, 24)
        }.also { col.addView(it) }
        fun boton(t: String, accion: () -> Unit) = col.addView(Button(this).apply {
            text = t; textSize = 18f; setOnClickListener { accion() }
        })

        col.addView(TextView(this).apply { text = "Responde IA"; textSize = 28f })
        estado = TextView(this).apply { textSize = 17f; setPadding(0, 16, 0, 16) }
        col.addView(estado)

        boton("1. Dar permiso para leer notificaciones") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        titulo("2. Clave de OpenAI (empieza con sk-)")
        val clave = campo(prefs.apiKey, oculto = true)

        titulo("Cómo debe responder ChatGPT")
        val instr = campo(prefs.instrucciones, lineas = 5)

        titulo("Responder solo a estos contactos (separados por coma, vacío = todos)")
        val contactos = campo(prefs.soloContactos)

        val activo = interruptor("Encendido", prefs.activo)
        val auto = interruptor("Enviar solo, sin preguntarme", prefs.automatico)
        val grupos = interruptor("Responder también en grupos", prefs.responderGrupos)

        titulo("Modelo (avanzado)")
        val modelo = campo(prefs.model)

        boton("Guardar") {
            prefs.apiKey = clave.text.toString()
            prefs.instrucciones = instr.text.toString()
            prefs.soloContactos = contactos.text.toString()
            prefs.model = modelo.text.toString()
            prefs.activo = activo.isChecked
            prefs.automatico = auto.isChecked
            prefs.responderGrupos = grupos.isChecked
            Toast.makeText(this, "Guardado", Toast.LENGTH_SHORT).show()
            actualizarEstado()
        }

        boton("Probar ChatGPT") {
            prefs.apiKey = clave.text.toString(); prefs.model = modelo.text.toString()
            Toast.makeText(this, "Probando…", Toast.LENGTH_SHORT).show()
            Thread {
                val r = try {
                    "Funciona. Ejemplo de respuesta:\n" + ChatGpt.responder(prefs, "Prueba",
                        listOf(ChatGpt.Mensaje("user", "Hola, ¿cómo estás? ¿Nos vemos el sábado?")))
                } catch (e: Exception) { "Error: ${e.message}" }
                runOnUiThread { AlertDialog.Builder(this).setMessage(r).setPositiveButton("OK", null).show() }
            }.start()
        }

        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() { super.onResume(); actualizarEstado() }

    private fun actualizarEstado() {
        val permiso = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
            ?.contains(ComponentName(this, WhatsAppListener::class.java).flattenToString()) == true
        estado.text = when {
            !permiso -> "⚠️ Falta dar el permiso de notificaciones (botón 1)"
            prefs.apiKey.isBlank() -> "⚠️ Falta la clave de OpenAI"
            !prefs.activo -> "Apagado"
            prefs.automatico -> "✅ Encendido: responde solo"
            else -> "✅ Encendido: te sugiere la respuesta y tú tocas Enviar"
        }
        estado.visibility = View.VISIBLE
    }
}
