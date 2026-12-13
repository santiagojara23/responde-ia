@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.respondeia.app.ui.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.respondeia.app.data.*
import com.respondeia.app.ui.*

private val EMOJIS = listOf("😊", "💼", "🎉", "⏳", "❤️", "🙏", "😎", "🤝", "📚", "🏠", "🛍️", "⚽", "✨", "🌙", "☕", "🚗")

@Composable
fun PantallaEstilos(editar: (String) -> Unit) {
    val estilos by Repositorio.estilos.collectAsStateWithLifecycle()
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    val reglas by Repositorio.reglas.collectAsStateWithLifecycle()
    var dialogo by remember { mutableStateOf<Regla?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Encabezado("Estilos", "Personaliza cómo responde la IA") }
            items(estilos, key = { it.id }) { e ->
                val predeterminado = e.id == ajustes.estiloPredeterminado
                Surface(
                    onClick = { editar(e.id) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = if (predeterminado) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    shadowElevation = 1.dp,
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(e.icono, tam = 52.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(e.resumen(), style = MaterialTheme.typography.bodySmall.suave)
                            if (predeterminado) {
                                Spacer(Modifier.height(6.dp))
                                Text("Predeterminado", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 10.dp, vertical = 3.dp))
                            }
                        }
                        Icon(Icons.Rounded.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Column(Modifier.padding(top = 16.dp)) {
                    Text("Reglas por contacto", style = MaterialTheme.typography.titleLarge)
                    Text("Usa un estilo distinto con ciertas personas, o haz que la IA no les responda nunca.",
                        style = MaterialTheme.typography.bodyMedium.suave)
                }
            }
            items(reglas, key = { it.id }) { r ->
                val estilo = estilos.firstOrNull { it.id == r.estiloId }
                Surface(onClick = { dialogo = r }, shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 1.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Avatar(r.contacto.take(1).uppercase(), tam = 36.dp, fondo = MaterialTheme.colorScheme.secondaryContainer)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.contacto, style = MaterialTheme.typography.titleSmall)
                            Text(
                                when {
                                    r.ignorar -> "🚫 No responder"
                                    estilo != null -> "${estilo.icono} ${estilo.nombre}"
                                    else -> "Estilo predeterminado"
                                },
                                style = MaterialTheme.typography.bodySmall.suave,
                            )
                        }
                        IconButton(onClick = { Repositorio.eliminarRegla(r.id) }) {
                            Icon(Icons.Rounded.Close, "Eliminar regla", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = { dialogo = Regla(contacto = "") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.PersonAdd, null); Spacer(Modifier.width(8.dp)); Text("Agregar regla")
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { editar("nuevo") },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Nuevo estilo") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }

    dialogo?.let { DialogoRegla(it, cerrar = { dialogo = null }) }
}

@Composable
private fun DialogoRegla(inicial: Regla, cerrar: () -> Unit) {
    val estilos by Repositorio.estilos.collectAsStateWithLifecycle()
    var contacto by remember { mutableStateOf(inicial.contacto) }
    var ignorar by remember { mutableStateOf(inicial.ignorar) }
    var estiloId by remember { mutableStateOf(inicial.estiloId) }

    AlertDialog(
        onDismissRequest = cerrar,
        title = { Text(if (inicial.contacto.isBlank()) "Nueva regla" else "Editar regla") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(contacto, { contacto = it }, label = { Text("Nombre del contacto o grupo") },
                    supportingText = { Text("Tal como aparece en tu app de mensajería") }, singleLine = true)
                Text("Cuando escriba:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = ignorar, onClick = { ignorar = true }, label = { Text("🚫 No responder") })
                    estilos.forEach { e ->
                        FilterChip(selected = !ignorar && estiloId == e.id,
                            onClick = { ignorar = false; estiloId = e.id }, label = { Text("${e.icono} ${e.nombre}") })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = contacto.isNotBlank() && (ignorar || estiloId != null),
                onClick = {
                    Repositorio.guardarRegla(inicial.copy(contacto = contacto.trim(), ignorar = ignorar,
                        estiloId = if (ignorar) null else estiloId))
                    cerrar()
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )
}

/** Respuesta de ejemplo para la vista previa (no usa la IA, solo orienta). */
private fun ejemplo(e: Estilo): String {
    val base = when (e.tono) {
        Tono.AMABLE -> "¡Claro que sí! Mañana nos vemos, ¿te parece a las 5?"
        Tono.CERCANO -> "¡Dale! Mañana nos vemos, ¿a las 5 te va?"
        Tono.PROFESIONAL -> "Perfecto, confirmo para mañana. ¿Le parece bien a las 17:00?"
        Tono.FORMAL -> "Con gusto. Quedamos mañana; ¿le resultaría conveniente a las 17:00?"
        Tono.DIVERTIDO -> "¡Obvio! Mañana nos vemos, prometo llegar puntual (esta vez sí)."
    }
    // Los tonos profesional y formal tratan de "usted"
    val usted = e.tono == Tono.PROFESIONAL || e.tono == Tono.FORMAL
    val aviso = if (usted) "Cualquier cambio me avisa" else "Cualquier cambio me avisas"
    val largo = when (e.longitud) {
        Longitud.CORTA -> base
        Longitud.MEDIA -> "$base $aviso."
        Longitud.LARGA -> "$base $aviso y lo reorganizamos sin problema. " + if (usted) "Saludos." else "¡Nos vemos!"
    }
    val emoji = when (e.emojis) { UsoEmojis.NUNCA -> ""; UsoEmojis.POCOS -> " 😊"; UsoEmojis.MUCHOS -> " 😄🙌✨" }
    return largo + emoji + if (e.firma.isNotBlank()) "\n\n${e.firma}" else ""
}

@Composable
fun EditorEstilo(id: String, volver: () -> Unit) {
    val nuevo = id == "nuevo"
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    val estilos by Repositorio.estilos.collectAsStateWithLifecycle()
    var e by remember(id) {
        mutableStateOf(Repositorio.estilo(id) ?: Estilo(nombre = "Nuevo estilo", icono = "✨"))
    }
    var predeterminado by remember(id) { mutableStateOf(!nuevo && ajustes.estiloPredeterminado == id) }
    var borrar by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (nuevo) "Nuevo estilo" else "Editar estilo") },
                navigationIcon = { IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") } },
                actions = {
                    if (!nuevo && estilos.size > 1) {
                        IconButton(onClick = { borrar = true }) { Icon(Icons.Rounded.DeleteOutline, "Eliminar") }
                    }
                },
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 8.dp) {
                Button(
                    onClick = {
                        val final = e.copy(nombre = e.nombre.trim().ifBlank { "Mi estilo" })
                        Repositorio.guardarEstilo(final)
                        if (predeterminado) Repositorio.actualizarAjustes { it.copy(estiloPredeterminado = final.id) }
                        volver()
                    },
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(52.dp),
                ) { Text("Guardar estilo", style = MaterialTheme.typography.titleMedium) }
            }
        },
    ) { relleno ->
        Column(
            Modifier.padding(relleno).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Vista previa
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(e.icono, tam = 52.dp, fondo = MaterialTheme.colorScheme.surfaceContainerLowest)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(e.nombre.ifBlank { "Mi estilo" }, style = MaterialTheme.typography.titleLarge)
                            Text(e.resumen(), style = MaterialTheme.typography.bodySmall.suave)
                        }
                    }
                    Burbuja("¿Nos vemos mañana?", propia = false)
                    Burbuja(ejemplo(e), propia = true)
                    Text("Ejemplo orientativo", style = MaterialTheme.typography.labelSmall.suave)
                }
            }

            Seccion(titulo = "Nombre e ícono", icono = Icons.Rounded.Badge) {
                OutlinedTextField(e.nombre, { e = e.copy(nombre = it) }, singleLine = true,
                    label = { Text("Nombre del estilo") }, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EMOJIS.forEach { em ->
                        val sel = e.icono == em
                        Box(
                            Modifier.size(44.dp).clip(CircleShape)
                                .background(if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                                .clickable { e = e.copy(icono = em) },
                            contentAlignment = Alignment.Center,
                        ) { Text(em, fontSize = 20.sp) }
                    }
                }
            }

            Seccion(titulo = "Tono", icono = Icons.Rounded.RecordVoiceOver) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tono.entries.forEach { t ->
                        FilterChip(selected = e.tono == t, onClick = { e = e.copy(tono = t) }, label = { Text(t.etiqueta) })
                    }
                }
            }

            Seccion(titulo = "Largo de las respuestas", icono = Icons.Rounded.ShortText) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Longitud.entries.forEachIndexed { i, l ->
                        SegmentedButton(selected = e.longitud == l, onClick = { e = e.copy(longitud = l) },
                            shape = SegmentedButtonDefaults.itemShape(i, Longitud.entries.size)) { Text(l.etiqueta) }
                    }
                }
            }

            Seccion(titulo = "Emojis", icono = Icons.Rounded.EmojiEmotions) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    UsoEmojis.entries.forEachIndexed { i, u ->
                        SegmentedButton(selected = e.emojis == u, onClick = { e = e.copy(emojis = u) },
                            shape = SegmentedButtonDefaults.itemShape(i, UsoEmojis.entries.size)) { Text(u.etiqueta) }
                    }
                }
            }

            Seccion(titulo = "Idioma", icono = Icons.Rounded.Translate) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Idioma.entries.forEach { idi ->
                        FilterChip(selected = e.idioma == idi, onClick = { e = e.copy(idioma = idi) }, label = { Text(idi.etiqueta) })
                    }
                }
            }

            Seccion(titulo = "Instrucciones personalizadas", descripcion = "Explícale a la IA cómo comportarse, con tus palabras",
                icono = Icons.Rounded.EditNote) {
                OutlinedTextField(
                    e.instrucciones, { e = e.copy(instrucciones = it) }, minLines = 4,
                    placeholder = { Text("Ej: Si preguntan precios, di que los envío por la tarde. Nunca confirmes citas.") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Ideas rápidas:", style = MaterialTheme.typography.labelMedium.suave)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Nunca confirmes citas ni pagos.",
                        "Si es urgente, pide que me llamen.",
                        "Trata a todos de usted.",
                        "Haz una pregunta para seguir la conversación.",
                        "No des información personal.",
                    ).forEach { idea ->
                        SuggestionChip(onClick = {
                            e = e.copy(instrucciones = (e.instrucciones.trim() + " " + idea).trim())
                        }, label = { Text(idea) })
                    }
                }
            }

            Seccion(titulo = "Firma", descripcion = "Texto opcional que se agrega al final", icono = Icons.Rounded.Draw) {
                OutlinedTextField(e.firma, { e = e.copy(firma = it) }, singleLine = true,
                    placeholder = { Text("Ej: — Respuesta automática") }, modifier = Modifier.fillMaxWidth())
            }

            Seccion {
                FilaInterruptor("Usar como estilo predeterminado",
                    "Se usa con todos los contactos que no tengan una regla", predeterminado) { predeterminado = it }
            }
        }
    }

    if (borrar) {
        AlertDialog(
            onDismissRequest = { borrar = false },
            title = { Text("¿Eliminar \"${e.nombre}\"?") },
            text = { Text("Las reglas que lo usaban pasarán al estilo predeterminado.") },
            confirmButton = {
                TextButton(onClick = { Repositorio.eliminarEstilo(e.id); borrar = false; volver() }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
        )
    }
}
