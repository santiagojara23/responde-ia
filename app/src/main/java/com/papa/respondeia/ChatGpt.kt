package com.papa.respondeia

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// Llamada sencilla a la API de OpenAI (chat completions)
object ChatGpt {

    data class Mensaje(val rol: String, val texto: String) // rol: "user" o "assistant"

    fun responder(prefs: Prefs, contacto: String, historial: List<Mensaje>): String {
        require(prefs.apiKey.isNotBlank()) { "Falta la clave de OpenAI" }

        val mensajes = JSONArray()
        mensajes.put(JSONObject().put("role", "system").put("content",
            prefs.instrucciones + "\nEstás hablando con: $contacto. Devuelve solo el texto del mensaje a enviar."))
        historial.forEach { mensajes.put(JSONObject().put("role", it.rol).put("content", it.texto)) }

        val cuerpo = JSONObject().put("model", prefs.model).put("messages", mensajes)

        val con = URL("https://api.openai.com/v1/chat/completions").openConnection() as HttpURLConnection
        try {
            con.requestMethod = "POST"
            con.connectTimeout = 15000
            con.readTimeout = 60000
            con.doOutput = true
            con.setRequestProperty("Content-Type", "application/json")
            con.setRequestProperty("Authorization", "Bearer ${prefs.apiKey}")
            con.outputStream.use { it.write(cuerpo.toString().toByteArray()) }

            val ok = con.responseCode in 200..299
            val texto = (if (ok) con.inputStream else con.errorStream).bufferedReader().use { it.readText() }
            if (!ok) throw RuntimeException("OpenAI respondió ${con.responseCode}: ${texto.take(300)}")

            return JSONObject(texto).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
        } finally {
            con.disconnect()
        }
    }
}
