@file:OptIn(ExperimentalMaterial3Api::class)

package com.respondeia.app.ui.pantallas

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.respondeia.app.data.Actividad
import com.respondeia.app.data.Estado
import com.respondeia.app.data.Repositorio
import com.respondeia.app.ia.ModeloLocal
import com.respondeia.app.ia.MotorIA
import com.respondeia.app.ia.Proveedor
import com.respondeia.app.ui.*
import java.util.Calendar

@Composable
fun PantallaInicio(irAEstilos: () -> Unit, irAMotor: () -> Unit) {
    val ctx = LocalContext.current
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    val estilos by Repositorio.estilos.collectAsStateWithLifecycle()
    val actividad by Repositorio.actividad.collectAsStateWithLifecycle()
    var permiso by remember { mutableStateOf(Permisos.lecturaActiva(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permiso = Permisos.lecturaActiva(ctx) }
    val estadoLocal by ModeloLocal.estado.collectAsStateWithLifecycle()
    val falta = remember(ajustes, estadoLocal) { MotorIA.queFalta(ctx, ajustes) }

    val estilo = estilos.firstOrNull { it.id == ajustes.estiloPredeterminado } ?: estilos.first()
    val inicioDia = remember {
        Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0) }.timeInMillis
    }
    val hoy = actividad.count { it.fecha >= inicioDia && it.estado != Estado.ERROR }
    val enviadas = actividad.count { it.estado == Estado.ENVIADA }
    val pendientes = actividad.count { it.estado == Estado.SUGERIDA }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Encabezado("Hola 👋", "Tu asistente de respuestas") }

        item {
            TarjetaEstado(
                activo = ajustes.activo,
                listo = permiso && falta == null,
                automatico = ajustes.automatico,
                cambiar = { v -> Repositorio.actualizarAjustes { it.copy(activo = v) } },
            )
        }

        if (!permiso || falta != null) {
            item {
                Seccion(titulo = "Termina de configurar", icono = Icons.Rounded.Checklist) {
                    Pendiente(!permiso, "Permitir acceso a notificaciones") { Permisos.abrirAjustesLectura(ctx) }
                    Pendiente(falta != null, falta ?: "Motor de IA listo", irAMotor)
                }
            }
        }

        item {
            Seccion(titulo = "Modo de respuesta", icono = Icons.Rounded.Tune) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !ajustes.automatico,
                        onClick = { Repositorio.actualizarAjustes { it.copy(automatico = false) } },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = { SegmentedButtonDefaults.Icon(!ajustes.automatico) { Icon(Icons.Rounded.TouchApp, null, Modifier.size(18.dp)) } },
                    ) { Text("Sugerir") }
                    SegmentedButton(
                        selected = ajustes.automatico,
                        onClick = { Repositorio.actualizarAjustes { it.copy(automatico = true) } },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = { SegmentedButtonDefaults.Icon(ajustes.automatico) { Icon(Icons.Rounded.Bolt, null, Modifier.size(18.dp)) } },
                    ) { Text("Automático") }
                }
                Text(
                    if (ajustes.automatico) "Responde solo, ${ajustes.demoraSegundos} s después de recibir el mensaje."
                    else "Te muestra la respuesta en una notificación para enviarla, editarla o descartarla.",
                    style = MaterialTheme.typography.bodySmall.suave,
                )
            }
        }

        item {
            Surface(
                onClick = irAEstilos,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
            ) {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(estilo.icono, tam = 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Estilo predeterminado", style = MaterialTheme.typography.labelMedium.suave)
                        Text(estilo.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(estilo.resumen(), style = MaterialTheme.typography.bodySmall.suave)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            val p = ajustes.proveedor
            Surface(
                onClick = irAMotor,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 1.dp,
            ) {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    LogoProveedor(p, tam = 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Motor de IA", style = MaterialTheme.typography.labelMedium.suave)
                        Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(if (p == Proveedor.INTEGRADA) "En tu teléfono, sin internet" else ajustes.modelo(p),
                            style = MaterialTheme.typography.bodySmall.suave)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Dato("Hoy", hoy.toString(), Icons.Rounded.Today, Modifier.weight(1f))
                Dato("Enviadas", enviadas.toString(), Icons.AutoMirrored.Rounded.Send, Modifier.weight(1f))
                Dato("Pendientes", pendientes.toString(), Icons.Rounded.HourglassTop, Modifier.weight(1f))
            }
        }

        item {
            Text("Actividad reciente", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
        }
        if (actividad.isEmpty()) {
            item {
                Vacio(Icons.Rounded.Forum, "Aún no hay mensajes",
                    "Cuando llegue un mensaje, aquí verás lo que respondió la IA.")
            }
        }
        items(actividad.take(40), key = { it.id }) { FilaActividad(it) }
    }
}

@Composable
private fun TarjetaEstado(activo: Boolean, listo: Boolean, automatico: Boolean, cambiar: (Boolean) -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .background(if (activo) DegradadoMarca else androidx.compose.ui.graphics.SolidColor(Color(0xFF3F3D56)))
            .padding(24.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center) {
                    Icon(if (activo) Icons.Rounded.AutoAwesome else Icons.Rounded.PauseCircle, null,
                        tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = activo, onCheckedChange = cambiar,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Violeta, checkedTrackColor = Color.White,
                        uncheckedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(alpha = 0.25f),
                        uncheckedBorderColor = Color.White.copy(alpha = 0.6f),
                    ),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(if (activo) "Asistente activo" else "Asistente en pausa",
                style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(
                when {
                    !activo -> "Actívalo para empezar a responder mensajes."
                    !listo -> "Falta completar la configuración."
                    automatico -> "Respondiendo automáticamente tus mensajes."
                    else -> "Te sugerirá respuestas cuando lleguen mensajes."
                },
                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun Pendiente(falta: Boolean, texto: String, accion: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = falta, onClick = accion)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (falta) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle, null,
            tint = if (falta) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(12.dp))
        Text(texto, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (falta) Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String, icono: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp) {
        Column(Modifier.padding(14.dp)) {
            Icon(icono, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(8.dp))
            Text(valor, style = MaterialTheme.typography.headlineSmall)
            Text(etiqueta, style = MaterialTheme.typography.labelMedium.suave)
        }
    }
}

@Composable
fun FilaActividad(a: Actividad) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(a.contacto.take(1).uppercase(), tam = 38.dp, fondo = MaterialTheme.colorScheme.secondaryContainer)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.contacto, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(DateUtils.getRelativeTimeSpanString(a.fecha).toString(), style = MaterialTheme.typography.labelSmall.suave)
                }
                PastillaEstado(a.estado)
            }
            Burbuja(a.recibido, propia = false)
            if (a.respuesta.isNotBlank()) {
                Burbuja(a.respuesta, propia = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { BotonReportar(a.respuesta) }
            }
            if (a.estado == Estado.ERROR && a.detalle.isNotBlank()) {
                Text(a.detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
