package com.respondeia.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

/**
 * Fuente única de datos de la app. Guarda todo en SharedPreferences como JSON
 * y lo expone como StateFlow para que la interfaz se actualice sola.
 */
object Repositorio {
    private const val MAX_HISTORIAL = 150

    private lateinit var sp: SharedPreferences
    private val contador = AtomicInteger(0)

    private val _ajustes = MutableStateFlow(Ajustes())
    private val _estilos = MutableStateFlow(Estilo.iniciales())
    private val _reglas = MutableStateFlow<List<Regla>>(emptyList())
    private val _actividad = MutableStateFlow<List<Actividad>>(emptyList())

    val ajustes: StateFlow<Ajustes> = _ajustes
    val estilos: StateFlow<List<Estilo>> = _estilos
    val reglas: StateFlow<List<Regla>> = _reglas
    val actividad: StateFlow<List<Actividad>> = _actividad

    /** Solo para capturas de pantalla: simula que el permiso está concedido. */
    @Volatile var modoDemo = false

    @Synchronized
    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.applicationContext.getSharedPreferences("datos", Context.MODE_PRIVATE)
        sp.getString("ajustes", null)?.let { _ajustes.value = Ajustes.deJson(JSONObject(it)) }
        sp.getString("estilos", null)?.let { s ->
            leerLista(s) { Estilo.deJson(it) }.takeIf { it.isNotEmpty() }?.let { _estilos.value = it }
        }
        sp.getString("reglas", null)?.let { s -> _reglas.value = leerLista(s) { Regla.deJson(it) } }
        sp.getString("actividad", null)?.let { s -> _actividad.value = leerLista(s) { Actividad.deJson(it) } }
        contador.set(sp.getInt("contador", 1000))
    }

    private fun <T> leerLista(s: String, f: (JSONObject) -> T): List<T> = try {
        val arr = JSONArray(s)
        (0 until arr.length()).map { f(arr.getJSONObject(it)) }
    } catch (e: Exception) { emptyList() }

    private fun guardar(clave: String, lista: List<JSONObject>) =
        sp.edit().putString(clave, JSONArray(lista).toString()).apply()

    // ---------- Ajustes ----------

    fun actualizarAjustes(cambio: (Ajustes) -> Ajustes) {
        _ajustes.update(cambio)
        sp.edit().putString("ajustes", _ajustes.value.aJson().toString()).apply()
    }

    // ---------- Estilos ----------

    /** Cantidad máxima de ejemplos de escritura que se guardan (los más recientes). */
    const val MAX_EJEMPLOS = 8

    /** Guarda un mensaje escrito por el usuario para que la IA imite su forma de escribir. */
    fun agregarEjemplo(recibido: String, respuesta: String) {
        val r = respuesta.trim()
        if (r.isEmpty()) return
        actualizarAjustes { a ->
            val resto = a.ejemplos.filter { it.respuesta != r }
            a.copy(ejemplos = (listOf(Ejemplo(recibido.trim(), r)) + resto).take(MAX_EJEMPLOS))
        }
    }

    fun quitarEjemplo(e: Ejemplo) = actualizarAjustes { it.copy(ejemplos = it.ejemplos - e) }

    fun estilo(id: String?): Estilo? = _estilos.value.firstOrNull { it.id == id }

    fun estiloPredeterminado(): Estilo = estilo(_ajustes.value.estiloPredeterminado) ?: _estilos.value.first()

    fun guardarEstilo(e: Estilo) {
        _estilos.update { lista ->
            if (lista.any { it.id == e.id }) lista.map { if (it.id == e.id) e else it } else lista + e
        }
        guardar("estilos", _estilos.value.map { it.aJson() })
    }

    /** Elimina un estilo (siempre queda al menos uno). */
    fun eliminarEstilo(id: String) {
        if (_estilos.value.size <= 1) return
        _estilos.update { lista -> lista.filterNot { it.id == id } }
        guardar("estilos", _estilos.value.map { it.aJson() })
        if (_ajustes.value.estiloPredeterminado == id) {
            actualizarAjustes { it.copy(estiloPredeterminado = _estilos.value.first().id) }
        }
        // Las reglas que usaban ese estilo pasan al predeterminado
        _reglas.update { lista -> lista.map { if (it.estiloId == id) it.copy(estiloId = null) else it } }
        guardar("reglas", _reglas.value.map { it.aJson() })
    }

    // ---------- Reglas por contacto ----------

    fun guardarRegla(r: Regla) {
        _reglas.update { lista ->
            if (lista.any { it.id == r.id }) lista.map { if (it.id == r.id) r else it } else lista + r
        }
        guardar("reglas", _reglas.value.map { it.aJson() })
    }

    fun eliminarRegla(id: String) {
        _reglas.update { lista -> lista.filterNot { it.id == id } }
        guardar("reglas", _reglas.value.map { it.aJson() })
    }

    /** Busca la regla que aplica a un chat (coincidencia por nombre, sin distinguir mayúsculas). */
    fun reglaPara(chat: String): Regla? = _reglas.value.firstOrNull {
        it.contacto.isNotBlank() && chat.contains(it.contacto.trim(), ignoreCase = true)
    }

    // ---------- Historial ----------

    @Synchronized
    fun registrar(contacto: String, recibido: String, respuesta: String, estado: Estado, detalle: String = ""): Int {
        val id = contador.incrementAndGet()
        sp.edit().putInt("contador", id).apply()
        val a = Actividad(id, System.currentTimeMillis(), contacto, recibido, respuesta, estado, detalle)
        _actividad.update { (listOf(a) + it).take(MAX_HISTORIAL) }
        guardar("actividad", _actividad.value.map { it.aJson() })
        return id
    }

    @Synchronized
    fun cambiarEstado(id: Int, estado: Estado, respuesta: String? = null) {
        _actividad.update { lista ->
            lista.map { if (it.id == id) it.copy(estado = estado, respuesta = respuesta ?: it.respuesta) else it }
        }
        guardar("actividad", _actividad.value.map { it.aJson() })
    }

    fun borrarHistorial() {
        _actividad.value = emptyList()
        guardar("actividad", emptyList())
    }

    // ---------- Datos de ejemplo para capturas ----------

    fun cargarDemo() {
        modoDemo = true
        actualizarAjustes {
            it.copy(bienvenidaVista = true, activo = true, automatico = false,
                proveedor = com.respondeia.app.ia.Proveedor.CLAUDE,
                claves = mapOf("CLAUDE" to "demo"),
                sobreMi = "Me llamo Andrés. Trabajo de 9 a 18 h y tengo una tienda de ropa.",
                ejemplos = listOf(
                    Ejemplo("¿Venís hoy a la noche?", "sii, tipo 9 estoy por ahí"),
                    Ejemplo("", "dale, después te aviso 👍"),
                ))
        }
        borrarHistorial()
        _reglas.value = emptyList()
        guardarRegla(Regla(contacto = "Jefe", estiloId = "trabajo"))
        guardarRegla(Regla(contacto = "Grupo Fútbol", ignorar = true))
        val ahora = System.currentTimeMillis()
        val ejemplos = listOf(
            Triple("Lucía", "¿Sigue en pie lo del sábado? 🥳", "¡Claro que sí! Nos vemos el sábado, ya tengo todo listo 😊"),
            Triple("Jefe", "¿Me pasas el informe antes de las 5?", "Por supuesto, se lo envío antes de las 17:00."),
            Triple("Mamá", "¿Ya comiste?", "Sí, ya comí. ¡Gracias por preguntar! ¿Y tú cómo estás?"),
            Triple("Carlos", "¿Tienen la camisa azul en talla M?", "¡Hola Carlos! Déjame revisar el stock y te confirmo en un rato."),
        )
        ejemplos.forEachIndexed { i, (c, m, r) ->
            val id = registrar(c, m, r, if (i == 0) Estado.SUGERIDA else Estado.ENVIADA)
            _actividad.update { lista -> lista.map { if (it.id == id) it.copy(fecha = ahora - i * 23 * 60_000L) else it } }
        }
    }
}
