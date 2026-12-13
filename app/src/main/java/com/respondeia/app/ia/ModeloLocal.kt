package com.respondeia.app.ia

import android.content.Context
import android.net.Uri
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * IA integrada: un modelo de lenguaje abierto que corre dentro del teléfono con MediaPipe.
 * No necesita internet ni clave una vez descargado.
 */
object ModeloLocal {

    data class Opcion(val id: String, val nombre: String, val detalle: String, val tamanoMb: Int, val url: String)

    // Modelos abiertos (licencia Apache 2.0) en formato .task de MediaPipe
    val opciones = listOf(
        Opcion(
            "qwen05", "Ligero", "Rápido y liviano. Ideal para respuestas cortas.", 550,
            "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        ),
        Opcion(
            "qwen15", "Equilibrado", "Mejores respuestas. Necesita un teléfono más potente.", 1600,
            "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        ),
    )

    sealed interface Estado {
        data object SinModelo : Estado
        data class Descargando(val progreso: Float) : Estado
        data class Listo(val nombre: String) : Estado
        data class Fallo(val mensaje: String) : Estado
    }

    private val _estado = MutableStateFlow<Estado>(Estado.SinModelo)
    val estado: StateFlow<Estado> = _estado

    private var motor: LlmInference? = null
    private var cancelar = false

    private fun archivo(ctx: Context) = File(ctx.filesDir, "modelos/modelo.task")
    private fun archivoNombre(ctx: Context) = File(ctx.filesDir, "modelos/nombre.txt")

    fun revisar(ctx: Context) {
        if (_estado.value is Estado.Descargando) return
        val f = archivo(ctx)
        _estado.value = if (f.exists() && f.length() > 0)
            Estado.Listo(archivoNombre(ctx).takeIf { it.exists() }?.readText() ?: "Modelo propio")
        else Estado.SinModelo
    }

    fun estaListo(ctx: Context): Boolean = archivo(ctx).let { it.exists() && it.length() > 0 }

    /** Descarga el modelo elegido en segundo plano, informando el progreso. */
    fun descargar(ctx: Context, opcion: Opcion) {
        if (_estado.value is Estado.Descargando) return
        cancelar = false
        _estado.value = Estado.Descargando(0f)
        val app = ctx.applicationContext
        Thread {
            val destino = archivo(app)
            val temporal = File(destino.parentFile, "descarga.tmp")
            try {
                destino.parentFile?.mkdirs()
                var url = URL(opcion.url)
                var con: HttpURLConnection
                // Seguir redirecciones manualmente (el servidor redirige a su CDN)
                var saltos = 0
                while (true) {
                    con = url.openConnection() as HttpURLConnection
                    con.instanceFollowRedirects = false
                    con.connectTimeout = 20_000
                    con.readTimeout = 60_000
                    val c = con.responseCode
                    if (c in 300..399 && saltos < 5) {
                        url = URL(url, con.getHeaderField("Location")); con.disconnect(); saltos++
                    } else break
                }
                if (con.responseCode !in 200..299) throw ErrorIA("No se pudo descargar (código ${con.responseCode})")
                val total = con.contentLengthLong.takeIf { it > 0 } ?: (opcion.tamanoMb * 1_000_000L)
                con.inputStream.use { entrada ->
                    temporal.outputStream().use { salida ->
                        val buffer = ByteArray(256 * 1024)
                        var leido = 0L
                        while (true) {
                            if (cancelar) throw ErrorIA("Descarga cancelada")
                            val n = entrada.read(buffer)
                            if (n < 0) break
                            salida.write(buffer, 0, n)
                            leido += n
                            _estado.value = Estado.Descargando((leido.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
                cerrarMotor()
                temporal.renameTo(destino)
                archivoNombre(app).writeText(opcion.nombre)
                _estado.value = Estado.Listo(opcion.nombre)
            } catch (e: Exception) {
                temporal.delete()
                _estado.value = Estado.Fallo(e.message ?: "Error al descargar")
            }
        }.start()
    }

    fun cancelarDescarga() { cancelar = true }

    /** Importa un archivo .task que el usuario ya tenga en el teléfono. */
    fun importar(ctx: Context, uri: Uri) {
        val app = ctx.applicationContext
        _estado.value = Estado.Descargando(0f)
        Thread {
            try {
                val destino = archivo(app)
                destino.parentFile?.mkdirs()
                cerrarMotor()
                app.contentResolver.openInputStream(uri)?.use { e -> destino.outputStream().use { e.copyTo(it) } }
                    ?: throw ErrorIA("No se pudo abrir el archivo")
                archivoNombre(app).writeText("Modelo importado")
                _estado.value = Estado.Listo("Modelo importado")
            } catch (e: Exception) {
                _estado.value = Estado.Fallo(e.message ?: "Error al importar")
            }
        }.start()
    }

    fun eliminar(ctx: Context) {
        cerrarMotor()
        archivo(ctx).delete()
        archivoNombre(ctx).delete()
        _estado.value = Estado.SinModelo
    }

    @Synchronized
    private fun cerrarMotor() {
        motor?.close()
        motor = null
    }

    /** Genera una respuesta con el modelo del teléfono. */
    @Synchronized
    fun generar(ctx: Context, sistema: String, historial: List<Mensaje>): String {
        val f = archivo(ctx)
        if (!f.exists()) throw ErrorIA("Primero descarga la IA integrada en Ajustes › Motor de IA")
        val llm = motor ?: LlmInference.createFromOptions(
            ctx.applicationContext,
            LlmInference.LlmInferenceOptions.builder()
                .setModelPath(f.absolutePath)
                .setMaxTokens(1280)
                .build(),
        ).also { motor = it }

        // Plantilla de chat de los modelos Qwen
        val prompt = buildString {
            append("<|im_start|>system\n").append(sistema).append("<|im_end|>\n")
            historial.takeLast(6).forEach {
                append("<|im_start|>").append(it.rol).append('\n').append(it.texto).append("<|im_end|>\n")
            }
            append("<|im_start|>assistant\n")
        }
        return try {
            llm.generateResponse(prompt).substringBefore("<|im_end|>").trim()
        } catch (e: Exception) {
            throw ErrorIA("La IA integrada no pudo responder: ${e.message}")
        }
    }
}
