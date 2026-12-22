package com.frenzy.tileharmony.billing

import android.app.Activity
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.frenzy.tileharmony.data.ProgressRepository
import com.frenzy.tileharmony.progress.PlayerProgress
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PurchaseManagerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "progress.preferences_pb") }
    private val store = FakeStore()

    /** Behaves like Google Play: remembers purchases until they are consumed or refunded. */
    private class FakeStore : BillingGateway {
        private val channel = Channel<PurchaseUpdate>(Channel.UNLIMITED)
        override val updates = channel.receiveAsFlow()

        var connection = BillingStatus.OK
        var launchStatus = BillingStatus.OK
        var confirmationStatus = BillingStatus.OK
        val owned = mutableMapOf<String, StorePurchase>()
        var launches = 0

        fun report(status: BillingStatus, vararg purchases: StorePurchase) {
            purchases.forEach { owned[it.token] = it }
            channel.trySend(PurchaseUpdate(status, purchases.toList()))
        }

        override suspend fun connect() = connection
        override suspend fun queryPrices() = ShopItem.values().associateWith { "$1" }
        override suspend fun queryPurchases() = owned.values.toList()

        override fun launchPurchase(activity: Activity, item: ShopItem): BillingStatus {
            launches++
            return launchStatus
        }

        override suspend fun acknowledge(token: String) = confirmationStatus.also {
            if (it == BillingStatus.OK) owned[token] = owned.getValue(token).copy(acknowledged = true)
        }

        override suspend fun consume(token: String) = confirmationStatus.also {
            if (it == BillingStatus.OK) owned.remove(token)
        }
    }

    private class App(val manager: PurchaseManager, private val repository: ProgressRepository) {
        suspend fun progress(): PlayerProgress = repository.progress.first()

        suspend fun message(): ShopMessage = withTimeout(5_000) {
            manager.state.first { it.message != null }.message!!.also { manager.messageShown() }
        }
    }

    /** Runs the app in a fresh process on the same saved data. */
    private fun appRun(block: suspend App.() -> Unit) = runBlocking {
        val job = Job()
        val scope = CoroutineScope(Dispatchers.Default + job)
        val repository = ProgressRepository(PreferenceDataStoreFactory.create(scope = scope) { file })
        App(PurchaseManager(store, repository, scope), repository).block()
        job.cancelAndJoin()
    }

    private val premium = StorePurchase("p", listOf(ShopItem.PREMIUM))
    private val coins = StorePurchase("c", listOf(ShopItem.COINS_SMALL))

    @Test
    fun `buying premium grants it, confirms it and lasts`() {
        appRun {
            manager.buy(Activity(), ShopItem.PREMIUM)
            assertTrue(manager.state.value.purchasing)
            store.report(BillingStatus.OK, premium)
            assertEquals(ShopMessage.PREMIUM_BOUGHT, message())
            assertFalse(manager.state.value.purchasing)
            assertTrue(progress().premium)
        }
        assertTrue(store.owned.getValue("p").acknowledged)
        store.connection = BillingStatus.OFFLINE
        appRun {
            manager.sync().join()
            assertTrue("premium must work offline", progress().premium)
        }
    }

    @Test
    fun `coin packs can be bought repeatedly`() = appRun {
        listOf("c1", "c2").forEach {
            store.report(BillingStatus.OK, coins.copy(token = it))
            assertEquals(ShopMessage.COINS_BOUGHT, message())
        }
        store.report(BillingStatus.OK, StorePurchase("c3", listOf(ShopItem.COINS_LARGE), quantity = 2))
        assertEquals(ShopMessage.COINS_BOUGHT, message())
        assertEquals(500 + 500 + 2 * 5000, progress().coins)
        assertTrue("packs must be used up", store.owned.isEmpty())
        assertFalse(progress().premium)
    }

    @Test
    fun `cancelled and failed purchases grant nothing`() = appRun {
        mapOf(
            BillingStatus.CANCELLED to ShopMessage.CANCELLED,
            BillingStatus.FAILED to ShopMessage.FAILED,
            BillingStatus.UNAVAILABLE to ShopMessage.FAILED,
            BillingStatus.OFFLINE to ShopMessage.OFFLINE
        ).forEach { (status, expected) ->
            // Reported after the dialog, or when it cannot even be opened.
            store.launchStatus = BillingStatus.OK
            manager.buy(Activity(), ShopItem.COINS_SMALL)
            store.report(status)
            assertEquals(expected, message())
            store.launchStatus = status
            manager.buy(Activity(), ShopItem.COINS_SMALL)
            assertEquals(expected, message())
            assertFalse(manager.state.value.purchasing)
        }
        assertEquals(PlayerProgress(), progress())
    }

    @Test
    fun `a double tap starts one purchase`() = appRun {
        repeat(2) { manager.buy(Activity(), ShopItem.PREMIUM) }
        assertEquals(1, store.launches)
    }

    @Test
    fun `a pending purchase is granted once it is paid`() {
        appRun {
            store.report(BillingStatus.OK, premium.copy(pending = true), coins.copy(pending = true))
            assertEquals(ShopMessage.PENDING, message())
            manager.sync().join()
            assertEquals(PlayerProgress(), progress())
        }
        store.owned["p"] = premium
        store.owned["c"] = coins
        appRun {
            manager.sync().join()
            assertTrue(progress().premium)
            assertEquals(500, progress().coins)
        }
    }

    @Test
    fun `an interrupted purchase is finished later without paying out twice`() {
        store.confirmationStatus = BillingStatus.OFFLINE
        appRun {
            store.report(BillingStatus.OK, coins, premium)
            message()
            assertEquals(500, progress().coins)
        }
        assertEquals("not confirmed yet", setOf("c", "p"), store.owned.keys)
        store.confirmationStatus = BillingStatus.OK
        appRun {
            manager.sync().join()
            assertEquals(500, progress().coins)
        }
        assertEquals(setOf("p"), store.owned.keys)
        assertTrue(store.owned.getValue("p").acknowledged)
    }

    @Test
    fun `restoring brings premium back on a new installation`() {
        store.owned["p"] = premium.copy(acknowledged = true)
        appRun {
            assertFalse(progress().premium)
            manager.restore().join()
            assertEquals(ShopMessage.RESTORED, message())
            assertTrue(progress().premium)
        }
    }

    @Test
    fun `restoring reports when there is nothing or no connection`() = appRun {
        manager.restore().join()
        assertEquals(ShopMessage.NOTHING_TO_RESTORE, message())
        store.connection = BillingStatus.OFFLINE
        manager.restore().join()
        assertEquals(ShopMessage.OFFLINE, message())
    }

    @Test
    fun `buying premium again restores it`() = appRun {
        store.owned["p"] = premium
        store.launchStatus = BillingStatus.ALREADY_OWNED
        manager.buy(Activity(), ShopItem.PREMIUM)
        assertEquals(ShopMessage.RESTORED, message())
        assertTrue(progress().premium)
    }

    @Test
    fun `a refund ends premium but keeps the coins`() {
        appRun {
            store.report(BillingStatus.OK, premium, coins)
            message()
        }
        store.owned.remove("p")
        appRun {
            manager.sync().join()
            assertFalse(progress().premium)
            assertEquals(500, progress().coins)
        }
    }

    @Test
    fun `prices are loaded, and kept when the connection is lost`() = appRun {
        manager.loadPrices().join()
        assertEquals(ShopItem.values().toSet(), manager.state.value.prices.keys)
        store.connection = BillingStatus.OFFLINE
        manager.loadPrices().join()
        assertEquals(ShopItem.values().toSet(), manager.state.value.prices.keys)
        assertFalse(manager.state.value.loading)
    }
}
