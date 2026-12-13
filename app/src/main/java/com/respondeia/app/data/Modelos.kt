package com.respondeia.app.data

import com.respondeia.app.ia.Proveedor
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

// Opciones con las que el usuario personaliza cómo responde la IA

enum class Tono(val etiqueta: String, val guia: String) {
    AMABLE("Amable", "cálido, cordial y atento"),
    CERCANO("Cercano", "informal y cercano, como entre amigos"),
    PROFESIONAL("Profesional", "profesional, claro y respetuoso"),
    FORMAL("Formal", "formal y educado, tratando de usted"),
    DIVERTIDO("Divertido", "alegre, con humor ligero y buena energía"),
}

enum class Longitud(val etiqueta: String, val guia: String) {
    CORTA("Corta", "Responde muy corto: una o dos frases."),
    MEDIA("Media", "Responde con dos a cuatro frases."),
    LARGA("Detallada", "Responde de forma completa cuando el mensaje lo requiera."),
}

enum class UsoEmojis(val etiqueta: String, val guia: String) {
    NUNCA("Sin emojis", "No uses emojis."),
    POCOS("Pocos", "Usa como máximo un emoji y solo si encaja."),
    MUCHOS("Muchos", "Usa emojis con naturalidad."),
}

enum class Idioma(val etiqueta: String, val guia: String) {
    AUTO("Automático", "Responde en el mismo idioma en que te escriben."),
    ES("Español", "Responde siempre en español."),
    EN("Inglés", "Responde siempre en inglés."),
    PT("Portugués", "Responde siempre en portugués."),
}

enum class Estado(val etiqueta: String) {
    SUGERIDA("Pendiente"),
    ENVIADA("Enviada"),
    DESCARTADA("Descartada"),
    ERROR("Error"),
}

/** Convierte un texto guardado en un valor del enum, con valor por defecto si no existe. */
inline fun <reified T : Enum<T>> enumDe(texto: String?, defecto: T): T =
    enumValues<T>().firstOrNull { it.name == texto } ?: defecto

/** Un "estilo" es una personalidad de respuesta configurable. */
data class Estilo(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val icono: String,
    val tono: Tono = Tono.AMABLE,
    val longitud: Longitud = Longitud.CORTA,
    val emojis: UsoEmojis = UsoEmojis.POCOS,
    val idioma: Idioma = Idioma.AUTO,
    val firma: String = "",
    val instrucciones: String = "",
) {
    fun resumen() = "${tono.etiqueta} · ${longitud.etiqueta} · ${emojis.etiqueta}"

    fun aJson(): JSONObject = JSONObject()
        .put("id", id).put("nombre", nombre).put("icono", icono)
        .put("tono", tono.name).put("longitud", longitud.name)
        .put("emojis", emojis.name).put("idioma", idioma.name)
        .put("firma", firma).put("instrucciones", instrucciones)

    companion object {
        fun deJson(o: JSONObject) = Estilo(
            id = o.optString("id", UUID.randomUUID().toString()),
            nombre = o.optString("nombre", "Estilo"),
            icono = o.optString("icono", "💬"),
            tono = enumDe(o.optString("tono"), Tono.AMABLE),
            longitud = enumDe(o.optString("longitud"), Longitud.CORTA),
            emojis = enumDe(o.optString("emojis"), UsoEmojis.POCOS),
            idioma = enumDe(o.optString("idioma"), Idioma.AUTO),
            firma = o.optString("firma"),
            instrucciones = o.optString("instrucciones"),
        )

        fun iniciales() = listOf(
            Estilo(id = "amable", nombre = "Amable", icono = "😊", tono = Tono.AMABLE),
            Estilo(id = "trabajo", nombre = "Trabajo", icono = "💼", tono = Tono.PROFESIONAL,
                longitud = Longitud.MEDIA, emojis = UsoEmojis.NUNCA),
            Estilo(id = "amigos", nombre = "Amigos", icono = "🎉", tono = Tono.DIVERTIDO,
                emojis = UsoEmojis.MUCHOS),
            Estilo(id = "ocupado", nombre = "Estoy ocupado", icono = "⏳", tono = Tono.AMABLE,
                instrucciones = "Avisa con amabilidad que ahora no puedo atender y que respondo apenas pueda. " +
                    "No intentes resolver lo que preguntan."),
        )
    }
}

/** Regla para un contacto: usar un estilo concreto o no responderle nunca. */
data class Regla(
    val id: String = UUID.randomUUID().toString(),
    val contacto: String,
    val ignorar: Boolean = false,
    val estiloId: String? = null,
) {
    fun aJson(): JSONObject = JSONObject().put("id", id).put("contacto", contacto)
        .put("ignorar", ignorar).put("estiloId", estiloId ?: "")

    companion object {
        fun deJson(o: JSONObject) = Regla(
            id = o.optString("id"), contacto = o.optString("contacto"),
            ignorar = o.optBoolean("ignorar"), estiloId = o.optString("estiloId").ifBlank { null },
        )
    }
}

/** Un registro del historial: mensaje recibido y la respuesta generada. */
data class Actividad(
    val id: Int,
    val fecha: Long,
    val contacto: String,
    val recibido: String,
    val respuesta: String,
    val estado: Estado,
    val detalle: String = "",
) {
    fun aJson(): JSONObject = JSONObject().put("id", id).put("fecha", fecha)
        .put("contacto", contacto).put("recibido", recibido).put("respuesta", respuesta)
        .put("estado", estado.name).put("detalle", detalle)

    companion object {
        fun deJson(o: JSONObject) = Actividad(
            id = o.optInt("id"), fecha = o.optLong("fecha"), contacto = o.optString("contacto"),
            recibido = o.optString("recibido"), respuesta = o.optString("respuesta"),
            estado = enumDe(o.optString("estado"), Estado.ENVIADA), detalle = o.optString("detalle"),
        )
    }
}

/** Mensaje real del usuario para imitar su forma de escribir: lo que le escribieron (si se sabe) y lo que respondió. */
data class Ejemplo(val recibido: String, val respuesta: String) {
    fun aJson(): JSONObject = JSONObject().put("recibido", recibido).put("respuesta", respuesta)

    companion object {
        fun deJson(o: JSONObject) = Ejemplo(o.optString("recibido"), o.optString("respuesta"))
    }
}

data class Ajustes(
    val bienvenidaVista: Boolean = false,
    val activo: Boolean = false,
    val automatico: Boolean = false,
    val proveedor: Proveedor = Proveedor.INTEGRADA,
    val claves: Map<String, String> = emptyMap(),
    val modelos: Map<String, String> = emptyMap(),
    val urlPersonalizada: String = "",
    val sobreMi: String = "",
    val estiloPredeterminado: String = "amable",
    val demoraSegundos: Int = 5,
    val responderGrupos: Boolean = false,
    val soloConReglas: Boolean = false,
    val usarHorario: Boolean = false,
    val horaInicio: Int = 8,
    val horaFin: Int = 22,
    val ejemplos: List<Ejemplo> = emptyList(),
    val aprenderDeEdiciones: Boolean = true,
) {
    fun clave(p: Proveedor): String = claves[p.name] ?: ""
    fun modelo(p: Proveedor): String = modelos[p.name]?.takeIf { it.isNotBlank() } ?: p.modeloDefecto

    fun conClave(p: Proveedor, v: String) = copy(claves = claves + (p.name to v.trim()))
    fun conModelo(p: Proveedor, v: String) = copy(modelos = modelos + (p.name to v.trim()))

    fun aJson(): JSONObject = JSONObject()
        .put("bienvenidaVista", bienvenidaVista).put("activo", activo).put("automatico", automatico)
        .put("proveedor", proveedor.name)
        .put("claves", JSONObject(claves as Map<*, *>)).put("modelos", JSONObject(modelos as Map<*, *>))
        .put("urlPersonalizada", urlPersonalizada).put("sobreMi", sobreMi)
        .put("estiloPredeterminado", estiloPredeterminado).put("demoraSegundos", demoraSegundos)
        .put("responderGrupos", responderGrupos).put("soloConReglas", soloConReglas)
        .put("usarHorario", usarHorario).put("horaInicio", horaInicio).put("horaFin", horaFin)
        .put("ejemplos", JSONArray(ejemplos.map { it.aJson() })).put("aprenderDeEdiciones", aprenderDeEdiciones)

    /** ¿Está dentro del horario activo? Soporta horarios que cruzan la medianoche (ej. 22 a 7). */
    fun dentroDeHorario(hora: Int): Boolean = when {
        !usarHorario -> true
        horaInicio == horaFin -> true
        horaInicio < horaFin -> hora in horaInicio until horaFin
        else -> hora >= horaInicio || hora < horaFin
    }

    companion object {
        private fun mapa(o: JSONObject?): Map<String, String> =
            o?.keys()?.asSequence()?.associateWith { o.optString(it) } ?: emptyMap()

        fun deJson(o: JSONObject): Ajustes {
            val d = Ajustes()
            return Ajustes(
                bienvenidaVista = o.optBoolean("bienvenidaVista", d.bienvenidaVista),
                activo = o.optBoolean("activo", d.activo),
                automatico = o.optBoolean("automatico", d.automatico),
                proveedor = enumDe(o.optString("proveedor"), d.proveedor),
                claves = mapa(o.optJSONObject("claves")),
                modelos = mapa(o.optJSONObject("modelos")),
                urlPersonalizada = o.optString("urlPersonalizada", d.urlPersonalizada),
                sobreMi = o.optString("sobreMi", d.sobreMi),
                estiloPredeterminado = o.optString("estiloPredeterminado", d.estiloPredeterminado),
                demoraSegundos = o.optInt("demoraSegundos", d.demoraSegundos),
                responderGrupos = o.optBoolean("responderGrupos", d.responderGrupos),
                soloConReglas = o.optBoolean("soloConReglas", d.soloConReglas),
                usarHorario = o.optBoolean("usarHorario", d.usarHorario),
                horaInicio = o.optInt("horaInicio", d.horaInicio),
                horaFin = o.optInt("horaFin", d.horaFin),
                ejemplos = o.optJSONArray("ejemplos")?.let { a ->
                    (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(Ejemplo::deJson) }
                } ?: emptyList(),
                aprenderDeEdiciones = o.optBoolean("aprenderDeEdiciones", d.aprenderDeEdiciones),
            )
        }
    }
}
