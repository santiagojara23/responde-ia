package com.respondeia.app.ia

import android.content.Context
import com.respondeia.app.data.Ajustes
import com.respondeia.app.data.Estilo
import com.respondeia.app.data.Longitud
import com.respondeia.app.data.UsoEmojis

/** Punto único para pedir una respuesta, sea cual sea la IA elegida. */
object MotorIA {
    fun responder(ctx: Context, ajustes: Ajustes, estilo: Estilo, contacto: String, esGrupo: Boolean,
                  historial: List<Mensaje>): String {
        val p = ajustes.proveedor
        val sistema = Prompt.construir(estilo, ajustes, contacto, esGrupo)
        val clave = ajustes.clave(p)
        val modelo = ajustes.modelo(p)
        if (p.necesitaClave && p != Proveedor.PERSONALIZADO && clave.isBlank()) {
            throw ErrorIA("Falta la clave de ${p.nombre} en Ajustes › Motor de IA")
        }

        val sinEmojis = estilo.emojis == UsoEmojis.NUNCA
        val maximo = when (estilo.longitud) { Longitud.CORTA -> 220; Longitud.MEDIA -> 450; Longitud.LARGA -> 900 }

        var respuesta = when (p) {
            Proveedor.INTEGRADA -> ModeloLocal.generar(
                ctx, Prompt.compacto(estilo, ajustes, esGrupo), historial, sinEmojis, maximo,
            )
            Proveedor.CLAUDE -> ClientesNube.claude(clave, modelo, sistema, historial)
            Proveedor.PERSONALIZADO -> {
                if (ajustes.urlPersonalizada.isBlank()) throw ErrorIA("Falta la dirección del servicio en Ajustes › Motor de IA")
                if (modelo.isBlank()) throw ErrorIA("Falta el nombre del modelo en Ajustes › Motor de IA")
                ClientesNube.compatibleOpenAI(ajustes.urlPersonalizada, clave, modelo, sistema, historial)
            }
            else -> ClientesNube.compatibleOpenAI(p.urlBase, clave, modelo, sistema, historial)
        }
        // Las IA en la nube casi nunca fallan así, pero se limpia igual (con un límite de largo más amplio)
        if (p != Proveedor.INTEGRADA) respuesta = Limpieza.limpiar(respuesta, sinEmojis, maximo * 3)
        if (respuesta.isNotBlank() && estilo.firma.isNotBlank()) respuesta += "\n\n" + estilo.firma.trim()
        return respuesta
    }

    /** ¿Está todo lo necesario para responder? Devuelve el motivo si falta algo. */
    fun queFalta(ctx: Context, ajustes: Ajustes): String? {
        val p = ajustes.proveedor
        return when {
            p == Proveedor.INTEGRADA && !ModeloLocal.estaListo(ctx) -> "Descargar la IA integrada"
            p == Proveedor.PERSONALIZADO && ajustes.urlPersonalizada.isBlank() -> "Configurar tu IA personalizada"
            p.necesitaClave && p != Proveedor.PERSONALIZADO && ajustes.clave(p).isBlank() -> "Agregar tu clave de ${p.nombre}"
            else -> null
        }
    }
}
