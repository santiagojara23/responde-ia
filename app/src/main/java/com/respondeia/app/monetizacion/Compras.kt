package com.respondeia.app.monetizacion

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Compra única "Quitar anuncios" con Google Play Billing.
 * Es un producto no consumible: se paga una vez y queda para siempre en la cuenta de Google.
 */
object Compras : PurchasesUpdatedListener {
    const val PRODUCTO_SIN_ANUNCIOS = "quitar_anuncios"

    sealed interface Estado {
        data object Cargando : Estado
        data class Disponible(val precio: String) : Estado
        data object NoDisponible : Estado
        data object Pendiente : Estado
    }

    private val _sinAnuncios = MutableStateFlow(false)
    /** true si el usuario compró la versión sin anuncios. */
    val sinAnuncios: StateFlow<Boolean> = _sinAnuncios

    private val _estado = MutableStateFlow<Estado>(Estado.Cargando)
    val estado: StateFlow<Estado> = _estado

    private var cliente: BillingClient? = null
    private var detalles: ProductDetails? = null
    private lateinit var app: Context

    fun iniciar(ctx: Context) {
        if (cliente != null) return
        app = ctx.applicationContext
        // Valor guardado para no mostrar anuncios mientras se conecta con Play
        _sinAnuncios.value = app.getSharedPreferences("compras", Context.MODE_PRIVATE).getBoolean("sin_anuncios", false)

        cliente = BillingClient.newBuilder(app)
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
        cliente?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingResponseCode.OK) {
                    consultarProducto()
                    restaurar()
                } else {
                    _estado.value = Estado.NoDisponible
                }
            }

            override fun onBillingServiceDisconnected() {
                // La reconexión automática está activada
            }
        })
    }

    private fun consultarProducto() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCTO_SIN_ANUNCIOS)
                    .setProductType(ProductType.INAPP)
                    .build()
            ))
            .build()
        cliente?.queryProductDetailsAsync(params) { resultado, respuesta ->
            val d = respuesta.productDetailsList.firstOrNull()
            if (resultado.responseCode == BillingResponseCode.OK && d != null) {
                detalles = d
                val precio = d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
                    ?: d.oneTimePurchaseOfferDetails?.formattedPrice ?: ""
                if (!_sinAnuncios.value && _estado.value !is Estado.Pendiente) _estado.value = Estado.Disponible(precio)
            } else if (_estado.value is Estado.Cargando) {
                _estado.value = Estado.NoDisponible
            }
        }
    }

    /** Revisa compras anteriores (al abrir la app o al reinstalarla). */
    fun restaurar() {
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        cliente?.queryPurchasesAsync(params) { resultado, compras ->
            if (resultado.responseCode == BillingResponseCode.OK) procesar(compras, desdeRestaurar = true)
        }
    }

    /** Solo para capturas de pantalla: simula que el producto está a la venta. */
    fun modoDemo(precio: String) {
        _sinAnuncios.value = false
        _estado.value = Estado.Disponible(precio)
    }

    /** Abre la pantalla de pago de Google Play. */
    fun comprar(activity: Activity): Boolean {
        val d = detalles ?: return false
        val oferta = d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
        val producto = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        if (!oferta.isNullOrBlank()) producto.setOfferToken(oferta)
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(producto.build())).build()
        return cliente?.launchBillingFlow(activity, params)?.responseCode == BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        if (billingResult.responseCode == BillingResponseCode.OK && purchases != null) {
            procesar(purchases, desdeRestaurar = false)
        } else if (billingResult.responseCode == BillingResponseCode.ITEM_ALREADY_OWNED) {
            restaurar()
        }
    }

    @Suppress("DEPRECATION")
    private fun procesar(compras: List<Purchase>, desdeRestaurar: Boolean) {
        val nuestra = compras.filter { PRODUCTO_SIN_ANUNCIOS in it.products }
        val pagada = nuestra.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        when {
            pagada != null -> {
                guardar(true)
                // Hay que reconocer la compra antes de 3 días o Google la reembolsa
                if (!pagada.isAcknowledged) {
                    val ack = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(pagada.purchaseToken).build()
                    cliente?.acknowledgePurchase(ack) { }
                }
            }
            nuestra.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> _estado.value = Estado.Pendiente
            desdeRestaurar -> guardar(false) // Sin compra válida (por ejemplo, fue reembolsada)
        }
    }

    private fun guardar(valor: Boolean) {
        _sinAnuncios.value = valor
        app.getSharedPreferences("compras", Context.MODE_PRIVATE).edit().putBoolean("sin_anuncios", valor).apply()
        if (!valor && detalles != null && _estado.value !is Estado.Disponible) consultarProducto()
    }
}
