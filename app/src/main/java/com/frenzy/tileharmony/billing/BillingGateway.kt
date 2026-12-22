package com.frenzy.tileharmony.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow

/** What the shop sells. The ids must match the one-time products in the Play Console. */
enum class ShopItem(val id: String, val coins: Int) {
    /** Bought once and kept for good. */
    PREMIUM("premium", 0),
    COINS_SMALL("coins_500", 500),
    COINS_MEDIUM("coins_1500", 1500),
    COINS_LARGE("coins_5000", 5000);

    companion object {
        val COIN_PACKS = values().filter { it.coins > 0 }
    }
}

enum class BillingStatus {
    OK,
    CANCELLED,
    ALREADY_OWNED,

    /** Temporarily out of reach, usually because there is no connection. */
    OFFLINE,

    /** This device or account cannot buy anything, for example without Google Play. */
    UNAVAILABLE,
    FAILED
}

data class StorePurchase(
    val token: String,
    val items: List<ShopItem>,
    val quantity: Int = 1,
    /** Not paid yet, for example when paying in cash at a shop. Nothing may be granted until it is. */
    val pending: Boolean = false,
    val acknowledged: Boolean = false
)

/** The outcome of a purchase the player started, or a pending one that has been paid. */
class PurchaseUpdate(val status: BillingStatus, val purchases: List<StorePurchase> = emptyList())

/** The part of Google Play Billing the game uses. Tests replace it with a fake. */
interface BillingGateway {

    val updates: Flow<PurchaseUpdate>

    /** Connects to the store if necessary. The other functions need a connection. */
    suspend fun connect(): BillingStatus

    /** Formatted local prices. Items that are not on sale are missing; null if the request failed. */
    suspend fun queryPrices(): Map<ShopItem, String>?

    /** All purchases that are owned or pending; null if they could not be determined. */
    suspend fun queryPurchases(): List<StorePurchase>?

    /** Opens the store's purchase dialog. If it returns OK, the outcome follows in [updates]. */
    fun launchPurchase(activity: Activity, item: ShopItem): BillingStatus

    /** Confirms a permanent purchase; Google Play refunds it after three days otherwise. */
    suspend fun acknowledge(token: String): BillingStatus

    /** Uses up a purchase, so that the same item can be bought again. */
    suspend fun consume(token: String): BillingStatus
}
