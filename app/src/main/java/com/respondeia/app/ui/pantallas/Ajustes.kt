package com.respondeia.app.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.respondeia.app.BuildConfig
import com.respondeia.app.Config
import com.respondeia.app.data.Repositorio
import com.respondeia.app.ia.Proveedor
import com.respondeia.app.monetizacion.Anuncios
import com.respondeia.app.monetizacion.Compras
import com.respondeia.app.ui.*

@Composable
fun PantallaAjustes(irAMotor: () -> Unit) {
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    val enlaces = LocalUriHandler.current
    val ctx = LocalContext.current
    var sobreMi by remember { mutableStateOf(ajustes.sobreMi) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Encabezado("Ajustes")

        TarjetaSinAnuncios()

        val p = ajustes.proveedor
        Surface(onClick = irAMotor, shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                LogoProveedor(p, tam = 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Motor de IA", style = MaterialTheme.typography.labelMedium.suave)
                    Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(if (p == Proveedor.INTEGRADA) "En tu teléfono, sin internet" else ajustes.modelo(p).ifBlank { p.empresa },
                        style = MaterialTheme.typography.bodySmall.suave)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Seccion(titulo = "Sobre ti", descripcion = "Datos que la IA puede usar al responder", icono = Icons.Rounded.Person) {
            OutlinedTextField(
                sobreMi, { sobreMi = it; Repositorio.actualizarAjustes { a -> a.copy(sobreMi = it) } },
                minLines = 3, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ej: Me llamo Ana, trabajo de 9 a 18 h y tengo una tienda de ropa.") },
            )
        }

        SeccionEscritura()

        Seccion(titulo = "Comportamiento", icono = Icons.Rounded.Tune) {
            Text("Esperar antes de enviar (modo automático): ${ajustes.demoraSegundos} s",
                style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = ajustes.demoraSegundos.toFloat(),
                onValueChange = { v -> Repositorio.actualizarAjustes { it.copy(demoraSegundos = v.toInt()) } },
                valueRange = 0f..60f, steps = 11,
            )
            FilaInterruptor("Responder en grupos", "Por defecto solo responde chats individuales",
                ajustes.responderGrupos) { v -> Repositorio.actualizarAjustes { it.copy(responderGrupos = v) } }
            FilaInterruptor("Solo contactos con regla", "Ignora a quien no tenga una regla en Estilos",
                ajustes.soloConReglas) { v -> Repositorio.actualizarAjustes { it.copy(soloConReglas = v) } }
        }

        Seccion(titulo = "Horario", icono = Icons.Rounded.Schedule) {
            FilaInterruptor("Responder solo en un horario", "Fuera de este horario la IA no responde",
                ajustes.usarHorario) { v -> Repositorio.actualizarAjustes { it.copy(usarHorario = v) } }
            if (ajustes.usarHorario) {
                SelectorHora("Desde", ajustes.horaInicio) { h -> Repositorio.actualizarAjustes { it.copy(horaInicio = h) } }
                SelectorHora("Hasta", ajustes.horaFin) { h -> Repositorio.actualizarAjustes { it.copy(horaFin = h) } }
            }
        }

        Seccion(titulo = "Privacidad y datos", icono = Icons.Rounded.Shield) {
            Text("Tu configuración, claves e historial se guardan solo en este teléfono. Con un motor en la nube, " +
                "el texto de los mensajes se envía a ese servicio para generar la respuesta. Con la IA integrada, " +
                "nada sale del teléfono.", style = MaterialTheme.typography.bodyMedium.suave)
            OutlinedButton(onClick = { confirmarBorrado = true }) {
                Icon(Icons.Rounded.DeleteSweep, null); Spacer(Modifier.width(8.dp)); Text("Borrar historial")
            }
            if (Anuncios.requiereOpcionesPrivacidad()) {
                TextButton(onClick = { ctx.activity()?.let { Anuncios.mostrarOpcionesPrivacidad(it) } },
                    contentPadding = PaddingValues(0.dp)) { Text("Preferencias de anuncios y privacidad") }
            }
            if (Config.URL_PRIVACIDAD.isNotBlank()) {
                TextButton(onClick = { enlaces.openUri(Config.URL_PRIVACIDAD) }, contentPadding = PaddingValues(0.dp)) {
                    Text("Política de privacidad")
                }
            }
        }

        Seccion(titulo = "Acerca de", icono = Icons.Rounded.Info) {
            Text("Responde IA ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
            Text("Responde IA es una app independiente. No está afiliada, asociada ni respaldada por WhatsApp, " +
                "Meta, OpenAI, Anthropic, Google, xAI ni DeepSeek. Los nombres de esos servicios pertenecen a sus dueños.",
                style = MaterialTheme.typography.bodySmall.suave)
        }
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar historial?") },
            text = { Text("Se eliminará la lista de mensajes y respuestas. Tus estilos y ajustes no cambian.") },
            confirmButton = {
                TextButton(onClick = { Repositorio.borrarHistorial(); confirmarBorrado = false }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun SelectorHora(etiqueta: String, hora: Int, cambio: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FilledTonalIconButton(onClick = { cambio((hora + 23) % 24) }) { Icon(Icons.Rounded.Remove, "Menos") }
        Text("%02d:00".format(hora), Modifier.width(72.dp), style = MaterialTheme.typography.titleMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { cambio((hora + 1) % 24) }) { Icon(Icons.Rounded.Add, "Más") }
    }
}

/** Tarjeta para comprar la versión sin anuncios (pago único). */
@Composable
private fun TarjetaSinAnuncios() {
    val ctx = LocalContext.current
    val sinAnuncios by Compras.sinAnuncios.collectAsStateWithLifecycle()
    val estado by Compras.estado.collectAsStateWithLifecycle()

    Box(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(DegradadoMarca).padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (sinAnuncios) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium, null,
                    tint = Color.White, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(if (sinAnuncios) "Versión sin anuncios" else "Quitar anuncios",
                        style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(if (sinAnuncios) "¡Gracias por apoyar la app! 💜" else "Pago único. Sin suscripciones, para siempre.",
                        style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                }
            }
            if (!sinAnuncios) {
                when (val e = estado) {
                    is Compras.Estado.Disponible -> Button(
                        onClick = { ctx.activity()?.let { Compras.comprar(it) } },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Violeta),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) { Text(if (e.precio.isBlank()) "Comprar" else "Comprar por ${e.precio}", style = MaterialTheme.typography.titleMedium) }
                    Compras.Estado.Pendiente -> Text("Tu pago está pendiente. Se activará apenas se confirme.",
                        color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Compras.Estado.Cargando -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color.White)
                    Compras.Estado.NoDisponible -> Text("La compra estará disponible al instalar la app desde Google Play.",
                        color = Color.White, style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { Compras.restaurar() }, contentPadding = PaddingValues(0.dp)) {
                    Text("Ya la compré: restaurar", color = Color.White)
                }
            }
        }
    }
}

/** Mensajes reales del usuario para que la IA copie su forma de escribir. */
@Composable
private fun SeccionEscritura() {
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    var nuevo by remember { mutableStateOf("") }

    Seccion(
        titulo = "Tu forma de escribir",
        descripcion = "La IA imita estos mensajes: el largo, las abreviaturas, los signos y tus expresiones.",
        icono = Icons.Rounded.Draw,
    ) {
        FilaInterruptor(
            "Aprender de mis correcciones",
            "Cuando editas una sugerencia antes de enviarla, se guarda tu versión",
            ajustes.aprenderDeEdiciones,
        ) { v -> Repositorio.actualizarAjustes { it.copy(aprenderDeEdiciones = v) } }

        if (ajustes.ejemplos.isEmpty()) {
            Text("Todavía no hay ejemplos. Escribe abajo algunos mensajes tal como los mandarías tú.",
                style = MaterialTheme.typography.bodyMedium.suave)
        }
        ajustes.ejemplos.forEach { e ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (e.recibido.isNotBlank()) {
                            Text("A: ${e.recibido}", maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium.suave)
                        }
                        Text(e.respuesta, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { Repositorio.quitarEjemplo(e) }) {
                        Icon(Icons.Rounded.Close, "Quitar ejemplo")
                    }
                }
            }
        }

        if (ajustes.ejemplos.size < Repositorio.MAX_EJEMPLOS) {
            OutlinedTextField(
                value = nuevo, onValueChange = { nuevo = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Un mensaje tuyo") },
                placeholder = { Text("Ej: dale, nos vemos a las 5 😉") },
                trailingIcon = {
                    IconButton(enabled = nuevo.isNotBlank(), onClick = {
                        Repositorio.agregarEjemplo("", nuevo)
                        nuevo = ""
                    }) { Icon(Icons.Rounded.Add, "Agregar ejemplo") }
                },
            )
        } else {
            Text("Se guardan los ${Repositorio.MAX_EJEMPLOS} más recientes.",
                style = MaterialTheme.typography.bodySmall.suave)
        }
    }
}
