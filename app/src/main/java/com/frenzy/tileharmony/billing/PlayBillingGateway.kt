package com.frenzy.tileharmony.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withTimeoutOrNull

class PlayBillingGateway(context: Context) : BillingGateway {

    private val updateChannel = Channel<PurchaseUpdate>(Channel.UNLIMITED)
    override val updates: Flow<PurchaseUpdate> = updateChannel.receiveAsFlow()

    private val details = ConcurrentHashMap<ShopItem, ProductDetails>()

    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases ->
            updateChannel.trySend(PurchaseUpdate(result.status(), purchases.orEmpty().map(::toStorePurchase)))
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override suspend fun connect(): BillingStatus {
        if (client.isReady) return BillingStatus.OK
        return await { complete ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) = complete(result.status())

                override fun onBillingServiceDisconnected() = complete(BillingStatus.OFFLINE)
            })
        } ?: BillingStatus.OFFLINE
    }

    override suspend fun queryPrices(): Map<ShopItem, String>? {
        val products = ShopItem.values().map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it.id).setProductType(BillingClient.ProductType.INAPP).build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        val found = await<List<ProductDetails>?> { complete ->
            client.queryProductDetailsAsync(params) { result, response ->
                complete(response.productDetailsList.takeIf { result.status() == BillingStatus.OK })
            }
        } ?: return null

        val prices = mutableMapOf<ShopItem, String>()
        found.forEach { product ->
            val item = itemOf(product.productId) ?: return@forEach
            val offer = product.oneTimePurchaseOfferDetails ?: return@forEach
            details[item] = product
            prices[item] = offer.formattedPrice
        }
        return prices
    }

    override suspend fun queryPurchases(): List<StorePurchase>? {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        return await { complete ->
            client.queryPurchasesAsync(params) { result, purchases ->
                complete(if (result.status() == BillingStatus.OK) purchases.map(::toStorePurchase) else null)
            }
        }
    }

    override fun launchPurchase(activity: Activity, item: ShopItem): BillingStatus {
        val product = details[item] ?: return BillingStatus.UNAVAILABLE
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product)
        product.oneTimePurchaseOfferDetails?.offerToken?.takeIf { it.isNotEmpty() }
            ?.let(productParams::setOfferToken)
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams.build())).build()
        return client.launchBillingFlow(activity, params).status()
    }

    override suspend fun acknowledge(token: String): BillingStatus = await { complete ->
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
        client.acknowledgePurchase(params) { complete(it.status()) }
    } ?: BillingStatus.OFFLINE

    override suspend fun consume(token: String): BillingStatus = await { complete ->
        val params = ConsumeParams.newBuilder().setPurchaseToken(token).build()
        client.consumeAsync(params) { result, _ -> complete(result.status()) }
    } ?: BillingStatus.OFFLINE

    /** Waits for a callback, which may come more than once; null if it does not come in time. */
    private suspend fun <T> await(start: (complete: (T) -> Unit) -> Unit): T? =
        withTimeoutOrNull(TIMEOUT_MS) {
            CompletableDeferred<T>().also { deferred -> start { deferred.complete(it) } }.await()
        }

    private fun toStorePurchase(purchase: Purchase) = StorePurchase(
        token = purchase.purchaseToken,
        items = purchase.products.mapNotNull(::itemOf),
        quantity = purchase.quantity,
        pending = purchase.purchaseState != Purchase.PurchaseState.PURCHASED,
        acknowledged = purchase.isAcknowledged
    )

    private fun itemOf(productId: String): ShopItem? = ShopItem.values().find { it.id == productId }

    private fun BillingResult.status(): BillingStatus = when (responseCode) {
        BillingResponseCode.OK -> BillingStatus.OK
        BillingResponseCode.USER_CANCELED -> BillingStatus.CANCELLED
        BillingResponseCode.ITEM_ALREADY_OWNED -> BillingStatus.ALREADY_OWNED
        BillingResponseCode.NETWORK_ERROR,
        BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingResponseCode.SERVICE_DISCONNECTED -> BillingStatus.OFFLINE
        BillingResponseCode.BILLING_UNAVAILABLE,
        BillingResponseCode.ITEM_UNAVAILABLE,
        BillingResponseCode.FEATURE_NOT_SUPPORTED -> BillingStatus.UNAVAILABLE
        else -> BillingStatus.FAILED
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
