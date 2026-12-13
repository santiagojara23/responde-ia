package com.respondeia.app.monetizacion

import android.app.Activity
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Consentimiento (obligatorio en Europa/Reino Unido) e inicio de AdMob.
 * Primero se pide consentimiento si hace falta, y solo después se inicia el SDK de anuncios.
 */
object Anuncios {
    private val iniciado = AtomicBoolean(false)
    private val _listos = MutableStateFlow(false)
    /** true cuando ya se pueden cargar anuncios. */
    val listos: StateFlow<Boolean> = _listos

    private lateinit var consentimiento: ConsentInformation

    fun iniciar(activity: Activity) {
        consentimiento = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()
        consentimiento.requestConsentInfoUpdate(
            activity, params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    if (consentimiento.canRequestAds()) iniciarSdk(activity)
                }
            },
            { _ -> if (consentimiento.canRequestAds()) iniciarSdk(activity) },
        )
        // Si ya había consentimiento de una sesión anterior, no hace falta esperar
        if (consentimiento.canRequestAds()) iniciarSdk(activity)
    }

    private fun iniciarSdk(activity: Activity) {
        if (!iniciado.compareAndSet(false, true)) return
        val app = activity.applicationContext
        Thread {
            MobileAds.initialize(app) { _listos.value = true }
        }.start()
    }

    /** ¿El usuario debe poder cambiar su consentimiento desde Ajustes? */
    fun requiereOpcionesPrivacidad(): Boolean =
        ::consentimiento.isInitialized &&
            consentimiento.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun mostrarOpcionesPrivacidad(activity: Activity) =
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
}
