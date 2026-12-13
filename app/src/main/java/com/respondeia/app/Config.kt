package com.respondeia.app

/** Valores que se completan al publicar la app (ver docs/PUBLICAR.md). */
object Config {
    /** Dirección pública de la política de privacidad (obligatoria para Play Store). */
    const val URL_PRIVACIDAD = "https://santiagojara23.github.io/responde-ia/privacidad.html"

    /** Correo de soporte: recibe los reportes de respuestas inapropiadas si no hay URL_REPORTES. */
    const val EMAIL_SOPORTE = ""

    /**
     * Opcional: dirección que recibe los reportes por POST (por ejemplo, un formulario o un script propio).
     * Se envían los campos: respuesta, motivo, comentario, motor, version.
     */
    const val URL_REPORTES = ""
}
