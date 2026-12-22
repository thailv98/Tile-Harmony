package com.frenzy.tileharmony.billing

import android.app.Activity
import com.frenzy.tileharmony.data.ProgressRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class ShopMessage { PREMIUM_BOUGHT, COINS_BOUGHT, PENDING, CANCELLED, FAILED, OFFLINE, RESTORED, NOTHING_TO_RESTORE }

data class ShopState(
    val loading: Boolean = false,
    /** Prices of the items on sale; empty while the shop cannot be reached. */
    val prices: Map<ShopItem, String> = emptyMap(),
    /** True from tapping a price until its outcome is known. */
    val purchasing: Boolean = false,
    /** News for the player, until [PurchaseManager.messageShown]. */
    val message: ShopMessage? = null
)

/**
 * Turns purchases into coins and Premium.
 *
 * Google Play is the source of truth for what was bought and [ProgressRepository] for what was
 * granted. Purchases are granted first and confirmed to Google Play afterwards. If that is
 * interrupted, the next [sync] finds the purchase again and finishes the job without granting twice.
 */
class PurchaseManager(
    private val gateway: BillingGateway,
    private val repository: ProgressRepository,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(ShopState())
    val state: StateFlow<ShopState> = _state.asStateFlow()

    /** Keeps an older list of purchases from overwriting the result of a newer purchase. */
    private val mutex = Mutex()

    init {
        scope.launch { gateway.updates.collect(::onUpdate) }
    }

    /** Catches up with purchases made, paid or refunded elsewhere. Offline, nothing changes. */
    fun sync(): Job = scope.launch {
        if (gateway.connect() == BillingStatus.OK) processOwned()
    }

    fun loadPrices(): Job = scope.launch {
        if (_state.value.loading) return@launch
        _state.update { it.copy(loading = true) }
        val prices = if (gateway.connect() == BillingStatus.OK) gateway.queryPrices() else null
        _state.update { it.copy(loading = false, prices = prices ?: it.prices) }
    }

    fun buy(activity: Activity, item: ShopItem) {
        if (_state.value.purchasing) return
        _state.update { it.copy(purchasing = true) }
        val status = gateway.launchPurchase(activity, item)
        if (status != BillingStatus.OK) scope.launch { onUpdate(PurchaseUpdate(status)) }
    }

    /** Call when the shop is visible again: no purchase dialog can be open any more. */
    fun purchaseDialogClosed() = _state.update { it.copy(purchasing = false) }

    fun restore(): Job = scope.launch {
        val owned = if (gateway.connect() == BillingStatus.OK) processOwned() else null
        show(
            when {
                owned == null -> ShopMessage.OFFLINE
                owned.any { !it.pending } -> ShopMessage.RESTORED
                owned.isNotEmpty() -> ShopMessage.PENDING
                else -> ShopMessage.NOTHING_TO_RESTORE
            }
        )
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private suspend fun onUpdate(update: PurchaseUpdate) {
        when (update.status) {
            BillingStatus.OK -> {
                val granted = mutex.withLock { update.purchases.map { grant(it) } }
                val paid = update.purchases.filterNot { it.pending }
                show(
                    when {
                        false in granted -> ShopMessage.FAILED
                        paid.isEmpty() -> ShopMessage.PENDING
                        paid.any { ShopItem.PREMIUM in it.items } -> ShopMessage.PREMIUM_BOUGHT
                        else -> ShopMessage.COINS_BOUGHT
                    }
                )
            }
            BillingStatus.CANCELLED -> show(ShopMessage.CANCELLED)
            // Bought on another device, or an earlier purchase was not finished.
            BillingStatus.ALREADY_OWNED -> restore()
            BillingStatus.OFFLINE -> show(ShopMessage.OFFLINE)
            BillingStatus.UNAVAILABLE, BillingStatus.FAILED -> show(ShopMessage.FAILED)
        }
    }

    private fun show(message: ShopMessage) = _state.update { it.copy(purchasing = false, message = message) }

    /** Brings the game in line with everything the player owns; null if that is unknown. */
    private suspend fun processOwned(): List<StorePurchase>? = mutex.withLock {
        val purchases = gateway.queryPurchases() ?: return null
        purchases.forEach { grant(it) }
        // Premium ends if the purchase was refunded.
        val ownsPremium = purchases.any { !it.pending && ShopItem.PREMIUM in it.items }
        if (!ownsPremium) save { repository.setPremium(false) }
        purchases
    }

    /** Returns false if the purchase could not be saved; it is then tried again by the next [sync]. */
    private suspend fun grant(purchase: StorePurchase): Boolean {
        if (purchase.pending) return true
        if (ShopItem.PREMIUM in purchase.items) {
            if (!save { repository.setPremium(true) }) return false
            if (!purchase.acknowledged) gateway.acknowledge(purchase.token)
        }
        val coins = purchase.items.sumOf { it.coins } * purchase.quantity
        if (coins > 0) {
            if (!save { repository.creditPurchase(purchase.token, coins) }) return false
            gateway.consume(purchase.token)
        }
        return true
    }

    private suspend fun save(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (e: IOException) {
        false
    }
}
