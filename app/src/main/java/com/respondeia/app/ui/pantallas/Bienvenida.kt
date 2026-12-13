package com.respondeia.app.ui.pantallas

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.respondeia.app.data.Repositorio
import com.respondeia.app.ui.DegradadoMarca
import com.respondeia.app.ui.Permisos
import com.respondeia.app.ui.suave

/** Flujo de primera apertura: presentación, aviso de privacidad, permiso y clave. */
@Composable
fun Bienvenida() {
    var paso by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    var permiso by remember { mutableStateOf(Permisos.lecturaActiva(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permiso = Permisos.lecturaActiva(ctx) }
    fun terminar() = Repositorio.actualizarAjustes { it.copy(bienvenidaVista = true) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
    ) {
        // Indicador de pasos
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { i ->
                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(50))
                    .background(if (i <= paso) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
            }
        }

        AnimatedContent(
            targetState = paso,
            transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "paso",
        ) { p ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (p) {
                    0 -> {
                        Logo(Icons.Rounded.AutoAwesome)
                        Titulo("Responde IA", "Tu asistente que contesta mensajes por ti, con tu propio estilo.")
                        Ventaja(Icons.Rounded.Bolt, "Respuestas al instante", "La IA redacta una respuesta natural en segundos.")
                        Ventaja(Icons.Rounded.Palette, "Tu forma de hablar", "Crea estilos: amable, profesional, divertido… o el tuyo.")
                        Ventaja(Icons.Rounded.TouchApp, "Tú decides", "Revisa antes de enviar o deja que responda solo.")
                        Ventaja(Icons.Rounded.People, "Reglas por contacto", "Un estilo para el trabajo, otro para amigos, y a quién ignorar.")
                    }
                    1 -> {
                        Logo(Icons.Rounded.Shield)
                        Titulo("Tu privacidad", "Antes de empezar, es importante que sepas cómo funciona.")
                        Aviso(Icons.Rounded.Notifications,
                            "Responde IA lee el contenido de las notificaciones de tus apps de mensajería " +
                            "(nombre del chat y texto del mensaje) para poder responderlas.")
                        Aviso(Icons.Rounded.Cloud,
                            "Si eliges una IA en la nube (ChatGPT, Claude, Gemini, etc.), el texto del mensaje se envía a ese servicio " +
                            "con tu propia clave, solo para generar la respuesta. Con la IA integrada, nada sale del teléfono.")
                        Aviso(Icons.Rounded.PhoneAndroid,
                            "Tu configuración e historial se guardan únicamente en este teléfono. No tenemos servidores propios.")
                        Aviso(Icons.Rounded.ToggleOn,
                            "Puedes pausar la app o quitar el permiso cuando quieras.")
                    }
                    2 -> {
                        Logo(if (permiso) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive)
                        Titulo("Activa el acceso", "Para leer y responder mensajes, Android necesita que permitas " +
                            "el acceso a notificaciones para Responde IA.")
                        if (permiso) {
                            Text("¡Listo! Permiso activado ✅", style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary)
                        } else {
                            Pasos(listOf("Toca \"Abrir ajustes\"", "Busca Responde IA en la lista", "Activa el interruptor y confirma"))
                            Spacer(Modifier.height(16.dp))
                            FilledTonalButton(onClick = { Permisos.abrirAjustesLectura(ctx) }) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null); Spacer(Modifier.width(8.dp)); Text("Abrir ajustes")
                            }
                        }
                    }
                    else -> {
                        Logo(Icons.Rounded.Psychology)
                        Titulo("Elige tu IA", "Usa la IA integrada gratis, sin internet, o conecta tu propia cuenta " +
                            "de ChatGPT, Claude, Gemini, Grok u otra. Puedes cambiarla cuando quieras.")
                        ContenidoMotor()
                    }
                }
            }
        }

        // Botones inferiores
        val textoBoton = when (paso) { 0 -> "Comenzar"; 1 -> "Acepto y continúo"; 2 -> if (permiso) "Continuar" else "Lo haré después"; else -> "Empezar a usar" }
        Button(
            onClick = { if (paso < 3) paso++ else terminar() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
        ) { Text(textoBoton, style = MaterialTheme.typography.titleMedium) }
        if (paso in 1..3) {
            TextButton(onClick = { paso-- }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Atrás") }
        }
    }
}

@Composable
private fun Logo(icono: ImageVector) {
    Box(Modifier.size(96.dp).clip(CircleShape).background(DegradadoMarca), contentAlignment = Alignment.Center) {
        Icon(icono, null, tint = Color.White, modifier = Modifier.size(48.dp))
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun Titulo(titulo: String, texto: String) {
    Text(titulo, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    Text(texto, style = MaterialTheme.typography.bodyLarge.suave, textAlign = TextAlign.Center)
    Spacer(Modifier.height(28.dp))
}

@Composable
private fun Ventaja(icono: ImageVector, titulo: String, texto: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        com.respondeia.app.ui.IconoRedondo(icono, tam = 44.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            Text(texto, style = MaterialTheme.typography.bodyMedium.suave)
        }
    }
}

@Composable
private fun Aviso(icono: ImageVector, texto: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Icon(icono, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Pasos(pasos: List<String>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pasos.forEachIndexed { i, t ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.width(12.dp))
                Text(t, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
