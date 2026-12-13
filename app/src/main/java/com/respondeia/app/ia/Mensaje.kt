package com.respondeia.app.ia

/** Un turno de conversación. rol: "user" (lo que te escriben) o "assistant" (lo que respondiste). */
data class Mensaje(val rol: String, val texto: String)

class ErrorIA(mensaje: String) : Exception(mensaje)
