package com.respondeia.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.respondeia.app.ui.pantallas.*

private data class Pestana(val ruta: String, val nombre: String, val icono: ImageVector, val iconoActivo: ImageVector)

private val pestanas = listOf(
    Pestana("inicio", "Inicio", Icons.Outlined.Home, Icons.Rounded.Home),
    Pestana("estilos", "Estilos", Icons.Outlined.Palette, Icons.Rounded.Palette),
    Pestana("probar", "Probar", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome),
    Pestana("ajustes", "Ajustes", Icons.Outlined.Settings, Icons.Rounded.Settings),
)

@Composable
fun AppPrincipal() {
    val nav = rememberNavController()
    val actual by nav.currentBackStackEntryAsState()
    val ruta = actual?.destination?.route

    fun irA(destino: String) = nav.navigate(destino) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (pestanas.any { it.ruta == ruta }) Column {
                BannerAnuncio()
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    pestanas.forEach { p ->
                        val sel = ruta == p.ruta
                        NavigationBarItem(
                            selected = sel,
                            onClick = { irA(p.ruta) },
                            icon = { Icon(if (sel) p.iconoActivo else p.icono, contentDescription = p.nombre) },
                            label = { Text(p.nombre) },
                        )
                    }
                }
            }
        },
    ) { relleno ->
        NavHost(nav, startDestination = "inicio", modifier = Modifier.padding(relleno)) {
            composable("inicio") {
                PantallaInicio(irAEstilos = { irA("estilos") }, irAMotor = { nav.navigate("motor") })
            }
            composable("estilos") {
                PantallaEstilos(editar = { id -> nav.navigate("estilo/$id") })
            }
            composable("estilo/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                EditorEstilo(
                    id = e.arguments?.getString("id") ?: "nuevo",
                    volver = { nav.popBackStack() },
                )
            }
            composable("probar") { PantallaProbar() }
            composable("ajustes") { PantallaAjustes(irAMotor = { nav.navigate("motor") }) }
            composable("motor") { PantallaMotor(volver = { nav.popBackStack() }) }
        }
    }
}
