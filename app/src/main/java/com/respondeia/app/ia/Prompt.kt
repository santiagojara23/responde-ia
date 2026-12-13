package com.respondeia.app.ia

import com.respondeia.app.data.Ajustes
import com.respondeia.app.data.Ejemplo
import com.respondeia.app.data.Estilo
import com.respondeia.app.data.Idioma

/** Arma las instrucciones de sistema a partir del estilo elegido. */
object Prompt {

    /** Instrucciones completas, para las IA en la nube. */
    fun construir(estilo: Estilo, ajustes: Ajustes, contacto: String, esGrupo: Boolean): String = buildString {
        appendLine("Eres un asistente que responde mensajes de chat en nombre del usuario, como si fuera él mismo.")
        appendLine("Nunca digas que eres una IA salvo que te lo pregunten directamente.")
        appendLine("Tono: ${estilo.tono.guia}.")
        appendLine(estilo.longitud.guia)
        appendLine(estilo.emojis.guia)
        appendLine(estilo.idioma.guia)
        if (ajustes.sobreMi.isNotBlank()) {
            appendLine("Información sobre el usuario que puedes usar si viene al caso: ${ajustes.sobreMi.trim()}")
        }
        if (estilo.instrucciones.isNotBlank()) {
            appendLine("Indicaciones adicionales del usuario: ${estilo.instrucciones.trim()}")
        }
        ejemplos(ajustes.ejemplos.take(6))?.let {
            appendLine("Imita la forma de escribir del usuario: largo de los mensajes, mayúsculas, puntuación, " +
                "abreviaturas y modismos. Estos son mensajes reales suyos:")
            append(it)
        }
        appendLine(if (esGrupo) "Es un grupo llamado \"$contacto\"; los mensajes indican quién escribe."
                   else "Estás hablando con: $contacto.")
        appendLine("No inventes datos, citas, precios ni compromisos que no conozcas; si no sabes algo, " +
            "di que lo revisas y respondes luego.")
        append("Devuelve solo el texto del mensaje a enviar, sin comillas ni explicaciones.")
    }

    /**
     * Instrucciones cortas para la IA integrada: los modelos chicos siguen mejor pocas reglas claras
     * y aprenden más de ejemplos que de descripciones.
     */
    fun compacto(estilo: Estilo, ajustes: Ajustes, esGrupo: Boolean): String = buildString {
        appendLine("Eres el usuario y respondes sus mensajes de chat. Escribe como una persona real, natural y breve.")
        appendLine(
            when (estilo.idioma) {
                Idioma.AUTO -> "Responde en el mismo idioma del último mensaje."
                else -> estilo.idioma.guia
            } + " Usa solo el alfabeto latino: nunca escribas en chino ni en otros alfabetos."
        )
        appendLine("Tono: ${estilo.tono.guia}.")
        appendLine(estilo.longitud.guia)
        appendLine(estilo.emojis.guia)
        if (ajustes.sobreMi.isNotBlank()) appendLine("Sobre ti: ${ajustes.sobreMi.trim().take(300)}")
        if (estilo.instrucciones.isNotBlank()) appendLine("Además: ${estilo.instrucciones.trim().take(300)}")
        if (esGrupo) appendLine("Es un chat grupal; cada mensaje indica quién lo escribe.")
        ejemplos(ajustes.ejemplos.take(4))?.let {
            appendLine("Así escribes tú (copia este estilo):")
            append(it)
        }
        append("Escribe solo el mensaje de respuesta. Sin comillas, sin asteriscos, sin explicaciones y sin inventar datos.")
    }

    private fun ejemplos(lista: List<Ejemplo>): String? {
        if (lista.isEmpty()) return null
        return buildString {
            lista.forEach { e ->
                if (e.recibido.isNotBlank()) {
                    appendLine("- Te escriben: \"${e.recibido.take(120)}\" → respondes: \"${e.respuesta.take(200)}\"")
                } else {
                    appendLine("- \"${e.respuesta.take(200)}\"")
                }
            }
        }
    }
}
