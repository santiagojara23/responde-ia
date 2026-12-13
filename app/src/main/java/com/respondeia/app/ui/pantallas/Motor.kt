@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.respondeia.app.ui.pantallas

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.respondeia.app.data.Repositorio
import com.respondeia.app.ia.Mensaje
import com.respondeia.app.ia.ModeloLocal
import com.respondeia.app.ia.MotorIA
import com.respondeia.app.ia.Proveedor
import com.respondeia.app.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Color de identificación de cada motor (no son logotipos oficiales). */
private fun fondoDe(p: Proveedor, oscuro: Boolean): Brush = when (p) {
    Proveedor.INTEGRADA -> DegradadoMarca
    Proveedor.OPENAI -> SolidColor(Color(0xFF10A37F))
    Proveedor.CLAUDE -> SolidColor(Color(0xFFD97757))
    Proveedor.GEMINI -> Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFF9B72CB)))
    Proveedor.GROK -> SolidColor(if (oscuro) Color(0xFF45444F) else Color(0xFF16161D))
    Proveedor.DEEPSEEK -> SolidColor(Color(0xFF4D6BFE))
    Proveedor.PERSONALIZADO -> SolidColor(Color(0xFF6B7280))
}

@Composable
fun LogoProveedor(p: Proveedor, tam: androidx.compose.ui.unit.Dp = 44.dp) {
    Box(Modifier.size(tam).clip(CircleShape).background(fondoDe(p, esOscuro)), contentAlignment = Alignment.Center) {
        when (p) {
            Proveedor.INTEGRADA -> Icon(Icons.Rounded.PhoneAndroid, null, tint = Color.White, modifier = Modifier.size(tam * 0.5f))
            Proveedor.PERSONALIZADO -> Icon(Icons.Rounded.Hub, null, tint = Color.White, modifier = Modifier.size(tam * 0.5f))
            else -> Text(p.nombre.take(1), color = Color.White, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Lista de motores + configuración del elegido. Se usa en Ajustes y en la bienvenida. */
@Composable
fun ContenidoMotor() {
    val ctx = LocalContext.current
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { ModeloLocal.revisar(ctx) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Proveedor.entries.forEach { p ->
            val sel = ajustes.proveedor == p
            Surface(
                onClick = { Repositorio.actualizarAjustes { it.copy(proveedor = p) } },
                shape = MaterialTheme.shapes.large,
                color = if (sel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = if (sel) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                shadowElevation = if (sel) 0.dp else 1.dp,
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LogoProveedor(p)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p.nombre, style = MaterialTheme.typography.titleMedium)
                            if (p == Proveedor.INTEGRADA) {
                                Spacer(Modifier.width(8.dp))
                                Text("GRATIS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.clip(CircleShape).background(Turquesa)
                                        .padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Text(p.empresa, style = MaterialTheme.typography.labelMedium.suave)
                        Text(p.descripcion, style = MaterialTheme.typography.bodySmall.suave)
                    }
                    RadioButton(selected = sel, onClick = { Repositorio.actualizarAjustes { it.copy(proveedor = p) } })
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        val p = ajustes.proveedor
        Seccion(titulo = "Configurar ${p.nombre}", icono = Icons.Rounded.Tune) {
            if (p == Proveedor.INTEGRADA) PanelIntegrada() else PanelNube(p)
        }
    }
}

@Composable
private fun PanelIntegrada() {
    val ctx = LocalContext.current
    val estado by ModeloLocal.estado.collectAsStateWithLifecycle()
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) ModeloLocal.importar(ctx, uri)
    }

    when (val e = estado) {
        is ModeloLocal.Estado.Listo -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("IA lista: ${e.nombre}", style = MaterialTheme.typography.titleSmall)
                    Text("Funciona sin internet. Tus mensajes no salen del teléfono.",
                        style = MaterialTheme.typography.bodySmall.suave)
                }
            }
            // Si tiene la versión liviana pero el teléfono aguanta la mejor, sugerir el cambio
            val recomendada = remember { ModeloLocal.recomendada(ctx) }
            if (e.nombre != recomendada.nombre && recomendada == ModeloLocal.opciones[1]) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tu teléfono puede usar la versión Equilibrado", style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Escribe mucho mejor y se equivoca menos. Ocupa ≈ ${recomendada.tamanoMb} MB.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        FilledTonalButton(onClick = { ModeloLocal.descargar(ctx, recomendada) }) { Text("Cambiar a Equilibrado") }
                    }
                }
            }
            OutlinedButton(onClick = { ModeloLocal.eliminar(ctx) }) {
                Icon(Icons.Rounded.DeleteOutline, null); Spacer(Modifier.width(8.dp)); Text("Eliminar y liberar espacio")
            }
        }
        is ModeloLocal.Estado.Descargando -> {
            Text("Descargando IA… ${(e.progreso * 100).toInt()} %", style = MaterialTheme.typography.titleSmall)
            LinearProgressIndicator(progress = { e.progreso }, modifier = Modifier.fillMaxWidth())
            Text("Mantén la app abierta. Se recomienda usar Wi-Fi.", style = MaterialTheme.typography.bodySmall.suave)
            TextButton(onClick = { ModeloLocal.cancelarDescarga() }) { Text("Cancelar") }
        }
        else -> {
            if (e is ModeloLocal.Estado.Fallo) {
                Text(e.mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Text("Se descarga una sola vez. Elige una versión:", style = MaterialTheme.typography.bodyMedium)
            val recomendada = remember { ModeloLocal.recomendada(ctx) }
            ModeloLocal.opciones.forEach { o ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(o.nombre, style = MaterialTheme.typography.titleSmall)
                                if (o == recomendada) {
                                    Spacer(Modifier.width(8.dp))
                                    Text("RECOMENDADO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.clip(CircleShape).background(Turquesa)
                                            .padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Text(o.detalle, style = MaterialTheme.typography.bodySmall.suave)
                            Text("≈ ${o.tamanoMb} MB", style = MaterialTheme.typography.labelSmall.suave)
                        }
                        FilledTonalButton(onClick = { ModeloLocal.descargar(ctx, o) }) { Text("Descargar") }
                    }
                }
            }
            TextButton(onClick = { importar.launch(arrayOf("*/*")) }) {
                Icon(Icons.Rounded.FileOpen, null); Spacer(Modifier.width(8.dp)); Text("Importar un modelo .task")
            }
        }
    }
}

@Composable
private fun PanelNube(p: Proveedor) {
    val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
    val enlaces = LocalUriHandler.current
    var clave by remember(p) { mutableStateOf(ajustes.clave(p)) }
    var modelo by remember(p) { mutableStateOf(ajustes.modelo(p)) }
    var url by remember(p) { mutableStateOf(ajustes.urlPersonalizada) }
    var ver by remember { mutableStateOf(false) }

    if (p == Proveedor.PERSONALIZADO) {
        OutlinedTextField(
            value = url, onValueChange = { url = it; Repositorio.actualizarAjustes { a -> a.copy(urlPersonalizada = it.trim()) } },
            label = { Text("Dirección del servicio") }, placeholder = { Text("https://openrouter.ai/api/v1") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
    }
    OutlinedTextField(
        value = clave, onValueChange = { clave = it; Repositorio.actualizarAjustes { a -> a.conClave(p, it) } },
        label = { Text(if (p == Proveedor.PERSONALIZADO) "Clave de API (opcional)" else "Clave de API") },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (ver) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { ver = !ver }) {
                Icon(if (ver) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Mostrar clave")
            }
        },
    )
    if (p.urlClave.isNotBlank()) {
        TextButton(onClick = { enlaces.openUri(p.urlClave) }, contentPadding = PaddingValues(0.dp)) {
            Text("Conseguir una clave de ${p.empresa}")
        }
    }

    Text("Modelo", style = MaterialTheme.typography.labelLarge)
    if (p.modelosSugeridos.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            p.modelosSugeridos.forEach { m ->
                FilterChip(
                    selected = modelo == m,
                    onClick = { modelo = m; Repositorio.actualizarAjustes { a -> a.conModelo(p, m) } },
                    label = { Text(m) },
                )
            }
        }
    }
    OutlinedTextField(
        value = modelo, onValueChange = { modelo = it; Repositorio.actualizarAjustes { a -> a.conModelo(p, it) } },
        label = { Text("Nombre del modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        supportingText = { Text("Puedes escribir cualquier modelo que ofrezca tu cuenta") },
    )
    Text("Tu clave se guarda solo en este teléfono y se usa únicamente para hablar con ${p.empresa}.",
        style = MaterialTheme.typography.bodySmall.suave)
}

/** Pantalla completa del motor de IA, con prueba de conexión. */
@Composable
fun PantallaMotor(volver: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var probando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Motor de IA") },
                navigationIcon = { IconButton(onClick = volver) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver") } },
                windowInsets = WindowInsets(0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { relleno ->
        Column(
            Modifier.padding(relleno).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Elige qué inteligencia artificial escribe tus respuestas. Puedes usar la IA integrada " +
                "gratis o conectar tu propia cuenta.", style = MaterialTheme.typography.bodyMedium.suave)
            ContenidoMotor()
            Button(
                onClick = {
                    probando = true
                    scope.launch {
                        resultado = try {
                            val r = withContext(Dispatchers.IO) {
                                MotorIA.responder(ctx, Repositorio.ajustes.value, Repositorio.estiloPredeterminado(),
                                    "Prueba", false, listOf(Mensaje("user", "Hola, ¿cómo estás?")))
                            }
                            "✅ Funciona. Respuesta de ejemplo:\n\n$r"
                        } catch (e: Exception) { "❌ ${e.message}" }
                        probando = false
                    }
                },
                enabled = !probando,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (probando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else { Icon(Icons.Rounded.Bolt, null); Spacer(Modifier.width(8.dp)); Text("Probar conexión") }
            }
        }
    }
    resultado?.let { r ->
        AlertDialog(onDismissRequest = { resultado = null }, confirmButton = {
            TextButton(onClick = { resultado = null }) { Text("Entendido") }
        }, text = { Text(r) })
    }
}
