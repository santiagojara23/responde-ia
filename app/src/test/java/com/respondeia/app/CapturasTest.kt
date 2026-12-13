package com.respondeia.app

import android.content.Context
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.respondeia.app.data.Repositorio
import com.respondeia.app.monetizacion.Compras
import com.respondeia.app.ui.AppPrincipal
import com.respondeia.app.ui.TemaApp
import com.respondeia.app.ui.pantallas.Bienvenida
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Genera capturas de cada pantalla con datos de ejemplo (sin emulador).
 * Las imágenes quedan en app/build/capturas/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
class CapturasTest {

    @get:Rule
    val compose = createComposeRule()

    // Se agrega al nombre de cada captura (por ejemplo "-oscuro")
    private var sufijo = ""

    private fun foto(nombre: String) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/capturas/$nombre$sufijo.png")
    }

    @Test
    fun bienvenida() = recorrerBienvenida()

    @Test
    @Config(qualifiers = "+night")
    fun bienvenidaOscuro() {
        sufijo = "-oscuro"
        recorrerBienvenida()
    }

    @Test
    fun recorridoPrincipal() = recorrerPrincipal()

    @Test
    @Config(qualifiers = "+night")
    fun recorridoPrincipalOscuro() {
        sufijo = "-oscuro"
        recorrerPrincipal()
    }

    private fun recorrerBienvenida() {
        Repositorio.init(ApplicationProvider.getApplicationContext<Context>())
        compose.setContent { TemaApp { Bienvenida() } }
        foto("1-bienvenida")
        compose.onNodeWithText("Comenzar").performClick()
        foto("2-privacidad")
        compose.onNodeWithText("Acepto y continúo").performClick()
        // El texto del botón depende de si el permiso ya está concedido
        compose.onAllNodes(hasText("Lo haré después") or hasText("Continuar")).onFirst().performClick()
        foto("3-elige-ia")
    }

    private fun recorrerPrincipal() {
        Repositorio.init(ApplicationProvider.getApplicationContext<Context>())
        Repositorio.cargarDemo()
        Compras.modoDemo("US$ 2,99")
        compose.setContent { TemaApp { AppPrincipal() } }
        foto("4-inicio")

        pestana("Estilos")
        foto("5-estilos")
        compose.onAllNodesWithText("Trabajo").onFirst().performClick()
        foto("6-editor-estilo")
        compose.onNodeWithContentDescription("Volver").performClick()

        pestana("Probar")
        foto("7-probar")

        pestana("Ajustes")
        foto("8-ajustes")
        compose.onNodeWithText("Tu forma de escribir").performScrollTo()
        foto("8b-forma-de-escribir")
        compose.onAllNodesWithText("Motor de IA").onFirst().performClick()
        foto("9-motor-ia")
    }

    // En la barra inferior el ícono no expone descripción: se busca la pestaña por su texto
    private fun pestana(nombre: String) {
        compose.onNode(hasText(nombre) and hasClickAction()).performClick()
    }
}
