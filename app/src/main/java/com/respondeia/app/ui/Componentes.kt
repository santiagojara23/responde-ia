package com.respondeia.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.respondeia.app.data.Estado

/** Título grande de cada pantalla. */
@Composable
fun Encabezado(titulo: String, subtitulo: String? = null, accion: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.headlineMedium)
            if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodyMedium.suave)
        }
        accion?.invoke()
    }
}

/** Tarjeta blanca con título opcional, usada para agrupar opciones. */
@Composable
fun Seccion(
    titulo: String? = null,
    descripcion: String? = null,
    icono: ImageVector? = null,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (titulo != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icono != null) {
                        IconoRedondo(icono, tam = 36.dp)
                        Spacer(Modifier.width(12.dp))
                    }
                    Column {
                        Text(titulo, style = MaterialTheme.typography.titleMedium)
                        if (descripcion != null) Text(descripcion, style = MaterialTheme.typography.bodySmall.suave)
                    }
                }
            }
            contenido()
        }
    }
}

@Composable
fun IconoRedondo(icono: ImageVector, tam: Dp = 40.dp,
                 fondo: Color = MaterialTheme.colorScheme.primaryContainer,
                 color: Color = MaterialTheme.colorScheme.primary) {
    Box(Modifier.size(tam).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        Icon(icono, null, tint = color, modifier = Modifier.size(tam * 0.55f))
    }
}

/** Círculo con un emoji o una inicial. */
@Composable
fun Avatar(texto: String, tam: Dp = 44.dp, fondo: Color = MaterialTheme.colorScheme.primaryContainer) {
    Box(Modifier.size(tam).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        Text(texto, fontSize = (tam.value * 0.45f).sp, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** Fila con texto y un interruptor. */
@Composable
fun FilaInterruptor(titulo: String, descripcion: String?, valor: Boolean, cambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            if (descripcion != null) Text(descripcion, style = MaterialTheme.typography.bodySmall.suave)
        }
        Switch(checked = valor, onCheckedChange = cambio)
    }
}

/** Pastilla de color según el estado de una respuesta. */
@Composable
fun PastillaEstado(estado: Estado) {
    val oscuro = esOscuro
    val (fondo, texto) = when (estado) {
        Estado.ENVIADA -> if (oscuro) Color(0xFF064E3B) to Color(0xFFA7F3D0) else Color(0xFFD1FAE5) to Color(0xFF065F46)
        Estado.SUGERIDA -> if (oscuro) Color(0xFF78350F) to Color(0xFFFDE68A) else Color(0xFFFEF3C7) to Color(0xFF92400E)
        Estado.DESCARTADA -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        Estado.ERROR -> if (oscuro) Color(0xFF7F1D1D) to Color(0xFFFECACA) else Color(0xFFFEE2E2) to Color(0xFF991B1B)
    }
    Text(
        estado.etiqueta,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(fondo).padding(horizontal = 10.dp, vertical = 3.dp),
        color = texto, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
    )
}

/** Burbuja de chat: entrante (izquierda) o respuesta de la IA (derecha). */
@Composable
fun Burbuja(texto: String, propia: Boolean, modifier: Modifier = Modifier) {
    val forma = if (propia) RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
    Row(modifier.fillMaxWidth(), horizontalArrangement = if (propia) Arrangement.End else Arrangement.Start) {
        Text(
            texto,
            modifier = Modifier.widthIn(max = 290.dp).clip(forma)
                .background(if (propia) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            color = if (propia) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Mensaje centrado para listas vacías. */
@Composable
fun Vacio(icono: ImageVector, titulo: String, texto: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconoRedondo(icono, tam = 64.dp)
        Spacer(Modifier.height(12.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        Text(texto, style = MaterialTheme.typography.bodyMedium.suave,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
