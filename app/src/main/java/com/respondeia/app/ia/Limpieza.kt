package com.respondeia.app.ia

/**
 * Limpia lo que devuelve la IA antes de mostrarlo o enviarlo.
 * Los modelos chicos a veces mezclan otros alfabetos, dejan restos de la plantilla de chat,
 * usan formato de texto (asteriscos, numerales) o se repiten.
 */
object Limpieza {
    // Chino, japonés, coreano y signos de ancho completo
    private val otrosAlfabetos = Regex("[\\u3000-\\u303F\\u3040-\\u30FF\\u3400-\\u4DBF\\u4E00-\\u9FFF\\uAC00-\\uD7AF\\uFF00-\\uFFEF]")
    // Marcas de las plantillas de chat de distintos modelos
    private val marcasPlantilla = Regex("<\\|[^|>]{1,30}\\|>|<(start|end)_of_turn>|</?s>|\\[/?INST]")
    // Formato de texto: asteriscos, comillas invertidas y títulos con numeral (se respetan guiones bajos y hashtags)
    private val formato = Regex("[*`]+")
    private val titulos = Regex("(?m)^\\s*#{1,6}\\s+")
    private val prefijo = Regex("^(respuesta|mensaje|assistant|asistente|model|yo|tú|tu)\\s*:\\s*", RegexOption.IGNORE_CASE)
    private val emojis = Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}\\x{200D}]")
    private val espacios = Regex("[ \\t]{2,}")
    // Signos de puntuación habituales en un chat
    private const val PUNTUACION_COMUN = ".,;:¡!¿?'\"()-–—%$@/+&…«»“”‘’"

    /** Deja solo el mensaje: corta otros turnos, quita restos y formato, y limita el largo. */
    fun limpiar(bruto: String, sinEmojis: Boolean, maxCaracteres: Int): String {
        var t = bruto
        // Si el modelo siguió escribiendo el turno siguiente, quedarse con el primero
        for (corte in listOf("<|im_end|>", "<|im_start|>", "<end_of_turn>", "\nuser\n", "\nUser:", "\nUsuario:")) {
            t = t.substringBefore(corte)
        }
        t = marcasPlantilla.replace(t, "")
        t = otrosAlfabetos.replace(t, "")
        t = formato.replace(t, "")
        t = titulos.replace(t, "")
        if (sinEmojis) t = emojis.replace(t, "")
        t = t.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")
        t = prefijo.replace(t, "")
        t = quitarComillas(t.trim())
        t = espacios.replace(t, " ").trim()
        if (t.length > maxCaracteres) t = recortar(t, maxCaracteres)
        return t
    }

    /** ¿La salida cruda vino rota? (otros alfabetos, demasiados símbolos raros o vacía) */
    fun pareceRota(bruto: String, limpio: String): Boolean {
        if (limpio.isBlank()) return true
        if (otrosAlfabetos.containsMatchIn(bruto)) return true
        val sinEmojis = emojis.replace(limpio, "")
        val raros = sinEmojis.count { c ->
            !c.isLetterOrDigit() && !c.isWhitespace() && c !in PUNTUACION_COMUN && !c.isSurrogate()
        }
        return sinEmojis.isNotEmpty() && raros.toFloat() / sinEmojis.length > 0.12f
    }

    private fun quitarComillas(t: String): String {
        val pares = listOf("\"" to "\"", "«" to "»", "“" to "”", "'" to "'")
        for ((a, b) in pares) {
            if (t.length > 2 && t.startsWith(a) && t.endsWith(b)) return t.substring(a.length, t.length - b.length).trim()
        }
        return t
    }

    /** Corta en el último final de oración antes del límite (o en el último espacio). */
    private fun recortar(t: String, max: Int): String {
        val parte = t.take(max)
        val fin = parte.indexOfLast { it == '.' || it == '!' || it == '?' }
        if (fin >= max / 2) return parte.substring(0, fin + 1)
        val espacio = parte.lastIndexOf(' ')
        return if (espacio > 0) parte.substring(0, espacio) else parte
    }
}
