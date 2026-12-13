package com.respondeia.app.ia

import android.content.Context
import com.respondeia.app.data.Ajustes
import com.respondeia.app.data.Estilo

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

        var respuesta = when (p) {
            Proveedor.INTEGRADA -> ModeloLocal.generar(ctx, sistema, historial)
            Proveedor.CLAUDE -> ClientesNube.claude(clave, modelo, sistema, historial)
            Proveedor.PERSONALIZADO -> {
                if (ajustes.urlPersonalizada.isBlank()) throw ErrorIA("Falta la dirección del servicio en Ajustes › Motor de IA")
                if (modelo.isBlank()) throw ErrorIA("Falta el nombre del modelo en Ajustes › Motor de IA")
                ClientesNube.compatibleOpenAI(ajustes.urlPersonalizada, clave, modelo, sistema, historial)
            }
            else -> ClientesNube.compatibleOpenAI(p.urlBase, clave, modelo, sistema, historial)
        }
        respuesta = respuesta.removeSurrounding("\"").trim()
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
