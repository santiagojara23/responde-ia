@file:OptIn(ExperimentalLayoutApi::class)

package com.respondeia.app.ui.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.respondeia.app.data.Repositorio
import com.respondeia.app.ia.Mensaje
import com.respondeia.app.ia.MotorIA
import com.respondeia.app.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Simulador: escribe como si fueras un contacto y mira qué respondería la IA. */
@Composable
fun PantallaProbar() {
    val ctx = LocalContext.current
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    val estilos by Repositorio.estilos.collectAsStateWithLifecycle()
    var estiloId by remember { mutableStateOf(ajustes.estiloPredeterminado) }
    var texto by remember { mutableStateOf("") }
    var chat by remember { mutableStateOf(listOf<Mensaje>()) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val lista = rememberLazyListState()

    fun enviar(m: String) {
        if (m.isBlank() || cargando) return
        val historial = chat + Mensaje("user", m.trim())
        chat = historial; texto = ""; error = null; cargando = true
        val estilo = estilos.firstOrNull { it.id == estiloId } ?: Repositorio.estiloPredeterminado()
        scope.launch {
            try {
                val r = withContext(Dispatchers.IO) {
                    MotorIA.responder(ctx, Repositorio.ajustes.value, estilo, "Contacto de prueba", false, historial)
                }
                chat = chat + Mensaje("assistant", r)
            } catch (e: Exception) {
                error = e.message
            }
            cargando = false
            lista.animateScrollToItem(maxOf(0, chat.size))
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
            Encabezado("Probar", "Escribe como si fueras un contacto") {
                if (chat.isNotEmpty()) IconButton(onClick = { chat = emptyList(); error = null }) {
                    Icon(Icons.Rounded.RestartAlt, "Reiniciar")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoProveedor(ajustes.proveedor, tam = 22.dp)
                Spacer(Modifier.width(8.dp))
                Text("Responde con ${ajustes.proveedor.nombre}", style = MaterialTheme.typography.labelLarge.suave)
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(estilos, key = { it.id }) { e ->
                FilterChip(selected = estiloId == e.id, onClick = { estiloId = e.id }, label = { Text("${e.icono} ${e.nombre}") })
            }
        }

        LazyColumn(
            Modifier.weight(1f), state = lista,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (chat.isEmpty()) {
                item {
                    Vacio(Icons.Rounded.ChatBubbleOutline, "Haz una prueba",
                        "Elige un estilo y escribe un mensaje, o toca un ejemplo:")
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        listOf("¿Nos vemos el sábado?", "¿Me prestas el auto mañana?",
                            "¿Tienen envío a domicilio?", "Feliz cumpleaños 🎂").forEach { ej ->
                            SuggestionChip(onClick = { enviar(ej) }, label = { Text(ej) })
                        }
                    }
                }
            }
            items(chat) { m ->
                Burbuja(m.texto, propia = m.rol == "assistant")
                if (m.rol == "assistant") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { BotonReportar(m.texto) }
                }
            }
            if (cargando) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Escribiendo…", style = MaterialTheme.typography.bodySmall.suave)
                }
            }
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
        }

        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 6.dp) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    texto, { texto = it }, Modifier.weight(1f),
                    placeholder = { Text("Escribe un mensaje…") }, maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = { enviar(texto) }, enabled = texto.isNotBlank() && !cargando,
                    modifier = Modifier.size(52.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Send, "Enviar")
                }
            }
        }
    }
}
