package com.respondeia.app.ia

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Llamadas HTTP a las IA en la nube. Son bloqueantes: usar fuera del hilo principal. */
object ClientesNube {

    /** Formato de chat de OpenAI, que también usan Gemini, Grok, DeepSeek y muchos otros. */
    fun compatibleOpenAI(urlBase: String, clave: String, modelo: String,
                         sistema: String, historial: List<Mensaje>): String {
        val mensajes = JSONArray().put(JSONObject().put("role", "system").put("content", sistema))
        historial.forEach { mensajes.put(JSONObject().put("role", it.rol).put("content", it.texto)) }
        val cuerpo = JSONObject().put("model", modelo).put("messages", mensajes)

        val cabeceras = mutableMapOf("Content-Type" to "application/json")
        if (clave.isNotBlank()) cabeceras["Authorization"] = "Bearer $clave"

        val r = post(urlBase.trimEnd('/') + "/chat/completions", cabeceras, cuerpo)
        return r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
    }

    /** API de mensajes de Anthropic (Claude). */
    fun claude(clave: String, modelo: String, sistema: String, historial: List<Mensaje>): String {
        val mensajes = JSONArray()
        historial.forEach { mensajes.put(JSONObject().put("role", it.rol).put("content", it.texto)) }
        val cuerpo = JSONObject()
            .put("model", modelo)
            .put("max_tokens", 16000)
            .put("system", sistema)
            .put("messages", mensajes)
            // Si un filtro de seguridad rechaza la solicitud, el servidor reintenta con otro modelo
            .put("fallbacks", "default")

        val r = post(
            "https://api.anthropic.com/v1/messages",
            mapOf(
                "Content-Type" to "application/json",
                "x-api-key" to clave,
                "anthropic-version" to "2026-10-21",
                "anthropic-beta" to "server-side-fallback-2026-07-01",
            ),
            cuerpo,
        )
        if (r.optString("stop_reason") == "refusal") throw ErrorIA("Claude prefirió no responder este mensaje")

        // La respuesta puede traer bloques de razonamiento: solo se toman los de texto
        val bloques = r.getJSONArray("content")
        val texto = (0 until bloques.length()).map { bloques.getJSONObject(it) }
            .filter { it.optString("type") == "text" }
            .joinToString("") { it.optString("text") }
        return texto.trim()
    }

    private fun post(url: String, cabeceras: Map<String, String>, cuerpo: JSONObject): JSONObject {
        val con = URL(url).openConnection() as HttpURLConnection
        try {
            con.requestMethod = "POST"
            con.connectTimeout = 15_000
            con.readTimeout = 90_000
            con.doOutput = true
            cabeceras.forEach { (k, v) -> con.setRequestProperty(k, v) }
            con.outputStream.use { it.write(cuerpo.toString().toByteArray()) }

            val codigo = con.responseCode
            val texto = (if (codigo in 200..299) con.inputStream else con.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (codigo !in 200..299) throw ErrorIA(explicar(codigo, texto))
            return JSONObject(texto)
        } catch (e: ErrorIA) {
            throw e
        } catch (e: IOException) {
            throw ErrorIA("Sin conexión a internet o el servidor no respondió")
        } finally {
            con.disconnect()
        }
    }

    /** Traduce los errores HTTP a mensajes entendibles. */
    private fun explicar(codigo: Int, cuerpo: String): String {
        val detalle = runCatching {
            val e = JSONObject(cuerpo).opt("error")
            if (e is JSONObject) e.optString("message") else e?.toString()
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return when (codigo) {
            401, 403 -> "La clave de API no es válida o no tiene permisos"
            404 -> "El modelo elegido no existe o no está disponible para tu cuenta"
            429 -> "Sin saldo o demasiadas solicitudes seguidas"
            else -> "Error del servicio de IA ($codigo)" + (detalle?.let { ": ${it.take(200)}" } ?: "")
        }
    }
}
