package com.papa.respondeia

import android.content.Context

// Configuración guardada en el teléfono
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("config", Context.MODE_PRIVATE)

    var apiKey: String
        get() = sp.getString("apiKey", "") ?: ""
        set(v) = sp.edit().putString("apiKey", v.trim()).apply()

    var model: String
        get() = sp.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini"
        set(v) = sp.edit().putString("model", v.trim().ifEmpty { "gpt-4o-mini" }).apply()

    // Cómo debe hablar ChatGPT (quién es papá, su estilo, etc.)
    var instrucciones: String
        get() = sp.getString("instrucciones", DEFAULT_INSTRUCCIONES) ?: DEFAULT_INSTRUCCIONES
        set(v) = sp.edit().putString("instrucciones", v).apply()

    var activo: Boolean
        get() = sp.getBoolean("activo", false)
        set(v) = sp.edit().putBoolean("activo", v).apply()

    // false = sugiere y papá confirma; true = responde solo
    var automatico: Boolean
        get() = sp.getBoolean("automatico", false)
        set(v) = sp.edit().putBoolean("automatico", v).apply()

    var responderGrupos: Boolean
        get() = sp.getBoolean("grupos", false)
        set(v) = sp.edit().putBoolean("grupos", v).apply()

    // Nombres separados por coma. Vacío = todos los contactos
    var soloContactos: String
        get() = sp.getString("soloContactos", "") ?: ""
        set(v) = sp.edit().putString("soloContactos", v).apply()

    fun contactoPermitido(nombre: String): Boolean {
        val lista = soloContactos.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        return lista.isEmpty() || lista.any { nombre.lowercase().contains(it) }
    }

    companion object {
        const val DEFAULT_INSTRUCCIONES =
            "Eres el asistente de mi papá y respondes sus mensajes de WhatsApp en su nombre. " +
            "Responde en español, breve, cálido y natural, como lo haría él. " +
            "No inventes compromisos, citas ni datos que no sepas; si no sabes algo, " +
            "di que él lo revisa y responde luego. No uses emojis en exceso."
    }
}
