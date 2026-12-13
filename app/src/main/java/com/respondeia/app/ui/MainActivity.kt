package com.respondeia.app.ui

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.respondeia.app.BuildConfig
import com.respondeia.app.data.Repositorio
import com.respondeia.app.monetizacion.Anuncios
import com.respondeia.app.monetizacion.Compras
import com.respondeia.app.ui.pantallas.Bienvenida

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Repositorio.init(this)
        com.respondeia.app.ia.ModeloLocal.revisar(this)
        Compras.iniciar(this)
        // Si ya compró la versión sin anuncios, no se pide consentimiento ni se cargan anuncios
        if (!Compras.sinAnuncios.value) Anuncios.iniciar(this)

        // Datos de ejemplo para capturas de pantalla (solo en compilaciones de prueba)
        if (BuildConfig.DEBUG && intent.getBooleanExtra("demo", false)) Repositorio.cargarDemo()

        // Se pide una sola vez al abrir (no al girar la pantalla o cambiar a modo oscuro) y solo si falta
        val permiso = android.Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 33 && savedInstanceState == null &&
            checkSelfPermission(permiso) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(permiso), 1)
        }

        setContent {
            TemaApp {
                val ajustes by Repositorio.ajustes.collectAsStateWithLifecycle()
                if (!ajustes.bienvenidaVista) Bienvenida() else AppPrincipal()
            }
        }
    }
}
