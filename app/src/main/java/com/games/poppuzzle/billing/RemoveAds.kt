package com.games.poppuzzle.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.games.poppuzzle.analytics.AnalyticsLogger
import com.games.poppuzzle.data.ProgressStore
import com.games.poppuzzle.observability.Diagnostics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Estado da compra "remover anúncios" para a tela inicial. */
sealed interface RemoveAdsState {
    /** Ainda consultando o Google Play, ou produto indisponível (sem conta, país, app fora da Play). */
    data object Unavailable : RemoveAdsState
    data class ForSale(val price: String) : RemoveAdsState
    data object Pending : RemoveAdsState
    data object Owned : RemoveAdsState
}

/** Compra única (não consumível) que desliga os intersticiais. Os premiados continuam, porque são opcionais. */
interface RemoveAdsBilling {
    val state: StateFlow<RemoveAdsState>
    fun purchase(activity: Activity)
    /** Reconsulta as compras (chamar no onResume): pega compras feitas fora do app e reembolsos. */
    fun refresh()
}

/** Previews e testes. */
class NoRemoveAdsBilling(initial: RemoveAdsState = RemoveAdsState.Unavailable) : RemoveAdsBilling {
    override val state: StateFlow<RemoveAdsState> = MutableStateFlow(initial)
    override fun purchase(activity: Activity) = Unit
    override fun refresh() = Unit
}

/**
 * Google Play Billing. O produto "remove_ads" precisa existir e estar ATIVO na Play Console
 * (Monetizar → Produtos → Produtos no app). A compra só é entregue depois de confirmada (acknowledge);
 * sem isso o Google reembolsa em 3 dias.
 */
class PlayRemoveAdsBilling(
    context: Context,
    private val progress: ProgressStore,
    private val analytics: AnalyticsLogger,
) : RemoveAdsBilling {

    private val _state = MutableStateFlow<RemoveAdsState>(
        if (progress.adsRemoved) RemoveAdsState.Owned else RemoveAdsState.Unavailable
    )
    override val state: StateFlow<RemoveAdsState> = _state.asStateFlow()

    private var details: ProductDetails? = null

    private val listener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingResponseCode.OK -> handle(purchases.orEmpty(), fromQuery = false)
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            BillingResponseCode.USER_CANCELED -> analytics.log("remove_ads_cancel")
            else -> Diagnostics.log("billing: compra falhou ${result.responseCode} ${result.debugMessage}")
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(listener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingResponseCode.OK) {
                    queryProduct()
                    refresh()
                } else {
                    Diagnostics.log("billing: conexão ${result.responseCode} ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() = Unit // reconexão automática
        })
    }

    override fun refresh() {
        if (!client.isReady) return
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingResponseCode.OK) handle(purchases, fromQuery = true)
        }
    }

    override fun purchase(activity: Activity) {
        val product = details ?: return queryProduct()
        val offer = product.oneTimePurchaseOfferDetailsList?.firstOrNull() ?: return
        analytics.log("remove_ads_click", mapOf("price" to offer.formattedPrice))
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(product)
        // O token da oferta pode vir nulo em produto único sem ofertas extras; nesse caso não é obrigatório.
        val offerToken: String? = offer.offerToken
        if (!offerToken.isNullOrEmpty()) productParams.setOfferToken(offerToken)
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams.build()))
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingResponseCode.OK) {
            Diagnostics.log("billing: launchBillingFlow ${result.responseCode} ${result.debugMessage}")
        }
    }

    private fun queryProduct() {
        if (!client.isReady) return
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ID)
                        .setProductType(ProductType.INAPP)
                        .build()
                )
            )
            .build()
        client.queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode != BillingResponseCode.OK) {
                Diagnostics.log("billing: produto ${result.responseCode} ${result.debugMessage}")
                return@queryProductDetailsAsync
            }
            details = queryResult.productDetailsList.firstOrNull { it.productId == PRODUCT_ID }
            val price = details?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
            if (price == null) Diagnostics.log("billing: produto $PRODUCT_ID não encontrado/ativo na Play Console")
            if (_state.value !is RemoveAdsState.Owned && _state.value !is RemoveAdsState.Pending) {
                _state.value = price?.let { RemoveAdsState.ForSale(it) } ?: RemoveAdsState.Unavailable
            }
        }
    }

    private fun handle(purchases: List<Purchase>, fromQuery: Boolean) {
        val mine = purchases.filter { p -> p.productsList.any { it.productId == PRODUCT_ID } }
        val purchased = mine.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        when {
            purchased != null -> {
                grant()
                if (!purchased.isAcknowledged) acknowledge(purchased)
                if (!fromQuery) analytics.log("remove_ads_purchased")
            }
            mine.any { it.purchaseState == Purchase.PurchaseState.PENDING } ->
                _state.value = RemoveAdsState.Pending
            fromQuery && progress.adsRemoved -> {
                // A Play não devolve mais a compra (reembolso ou estorno): volta a mostrar anúncios.
                progress.adsRemoved = false
                Diagnostics.log("billing: compra não encontrada; anúncios reativados")
                _state.value = details?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
                    ?.let { RemoveAdsState.ForSale(it) } ?: RemoveAdsState.Unavailable
            }
        }
    }

    private fun grant() {
        progress.adsRemoved = true
        _state.value = RemoveAdsState.Owned
        Diagnostics.setKey("ads_removed", true)
    }

    private fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        client.acknowledgePurchase(params) { result ->
            if (result.responseCode != BillingResponseCode.OK) {
                Diagnostics.log("billing: acknowledge ${result.responseCode} ${result.debugMessage}")
            }
        }
    }

    companion object {
        /** ID do produto na Play Console (Monetizar → Produtos → Produtos no app). */
        const val PRODUCT_ID = "remove_ads"
    }
}
