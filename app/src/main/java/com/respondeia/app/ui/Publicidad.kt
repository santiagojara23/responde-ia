package com.respondeia.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.respondeia.app.BuildConfig
import com.respondeia.app.monetizacion.Anuncios
import com.respondeia.app.monetizacion.Compras

/** Banner adaptable al ancho de la pantalla. No se muestra si el usuario compró la versión sin anuncios. */
@Composable
fun BannerAnuncio(modifier: Modifier = Modifier) {
    val sinAnuncios by Compras.sinAnuncios.collectAsStateWithLifecycle()
    val listos by Anuncios.listos.collectAsStateWithLifecycle()
    if (sinAnuncios || !listos) return

    val ancho = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, ancho))
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}

/** Busca la Activity a partir de un Context de Compose. */
fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
