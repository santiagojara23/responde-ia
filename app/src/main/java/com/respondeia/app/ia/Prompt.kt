package com.respondeia.app.ia

import com.respondeia.app.data.Ajustes
import com.respondeia.app.data.Estilo

/** Arma las instrucciones de sistema a partir del estilo elegido. */
object Prompt {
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
        appendLine(if (esGrupo) "Es un grupo llamado \"$contacto\"; los mensajes indican quién escribe."
                   else "Estás hablando con: $contacto.")
        appendLine("No inventes datos, citas, precios ni compromisos que no conozcas; si no sabes algo, " +
            "di que lo revisas y respondes luego.")
        append("Devuelve solo el texto del mensaje a enviar, sin comillas ni explicaciones.")
    }
}
