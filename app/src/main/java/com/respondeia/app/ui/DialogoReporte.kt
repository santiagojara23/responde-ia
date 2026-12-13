@file:OptIn(ExperimentalLayoutApi::class)

package com.respondeia.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.respondeia.app.data.Repositorio
import com.respondeia.app.monetizacion.Reportes

/** Botón pequeño "Reportar" para respuestas de la IA. */
@Composable
fun BotonReportar(respuesta: String) {
    var abierto by remember { mutableStateOf(false) }
    TextButton(onClick = { abierto = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
        Icon(Icons.Outlined.Flag, null, Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Reportar", style = MaterialTheme.typography.labelMedium)
    }
    if (abierto) DialogoReporte(respuesta) { abierto = false }
}

@Composable
private fun DialogoReporte(respuesta: String, cerrar: () -> Unit) {
    val ctx = LocalContext.current
    var motivo by remember { mutableStateOf(Reportes.motivos.first()) }
    var comentario by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = cerrar,
        icon = { Icon(Icons.Outlined.Flag, null) },
        title = { Text("Reportar respuesta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("¿Qué problema tiene esta respuesta de la IA?", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Reportes.motivos.forEach { m ->
                        FilterChip(selected = motivo == m, onClick = { motivo = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(comentario, { comentario = it }, label = { Text("Comentario (opcional)") },
                    modifier = Modifier.fillMaxWidth(), maxLines = 3)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val enApp = Reportes.enviar(ctx, respuesta, motivo, comentario, Repositorio.ajustes.value.proveedor.nombre)
                if (enApp) Toast.makeText(ctx, "Gracias, recibimos tu reporte", Toast.LENGTH_SHORT).show()
                cerrar()
            }) { Text("Enviar reporte") }
        },
        dismissButton = { TextButton(onClick = cerrar) { Text("Cancelar") } },
    )
}
