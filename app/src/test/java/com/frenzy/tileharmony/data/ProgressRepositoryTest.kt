package com.frenzy.tileharmony.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.progress.Achievement
import com.frenzy.tileharmony.progress.GameResult
import com.frenzy.tileharmony.progress.PlayerProgress
import com.frenzy.tileharmony.progress.ProgressRules
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProgressRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "progress.preferences_pb") }

    /** Opens the file with a new store, as a fresh app process would, and closes it afterwards. */
    private fun <T> appRun(block: suspend (ProgressRepository) -> T): T = runBlocking {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }
        block(ProgressRepository(store)).also { job.cancelAndJoin() }
    }

    private fun win(level: Int, stars: Int) = GameResult(GameMode.LEVEL, level, stars, level * 100, 15)

    @Test
    fun `a new player starts empty`() {
        assertEquals(PlayerProgress(), appRun { it.progress.first() })
    }

    @Test
    fun `everything is restored after a restart`() {
        val results = listOf(
            win(1, 3), win(2, 1), GameResult(GameMode.DAILY, 20_000, 2, 2000, 60), win(3, 0), win(3, 2)
        )
        val expected = results.fold(PlayerProgress()) { p, result -> ProgressRules.record(p, result).first }
        appRun { repository -> results.forEach { repository.record(it) } }

        val restored = appRun { it.progress.first() }
        assertEquals(expected, restored)
        assertEquals(4, restored.currentLevel)
        assertEquals(setOf(20_000), restored.dailyDays)
    }

    @Test
    fun `rewards are not paid again after a restart`() {
        val daily = GameResult(GameMode.DAILY, 20_000, 3, 2000, 60)
        appRun { it.record(daily) }
        val summary = appRun { it.record(daily) }
        assertEquals(0, summary.coinsEarned)
        assertEquals(emptyList<Achievement>(), summary.newAchievements)
    }

    @Test
    fun `games recorded at the same time are all counted`() {
        appRun { repository ->
            runBlocking { List(20) { async(Dispatchers.Default) { repository.record(win(1, 3)) } }.awaitAll() }
        }
        val progress = appRun { it.progress.first() }
        assertEquals(20, progress.gamesPlayed)
        assertEquals(listOf(3), progress.levelStars)
    }

    @Test
    fun `coins can only be spent if there are enough`() {
        appRun { it.creditPurchase("a", 50) }
        assertEquals(listOf(true, false), appRun { listOf(it.spendCoins(30), it.spendCoins(30)) })
        assertEquals(20, appRun { it.progress.first().coins })
    }

    @Test
    fun `a purchase is credited once, even after a restart`() {
        assertEquals(true, appRun { it.creditPurchase("a", 500) })
        assertEquals(false, appRun { it.creditPurchase("a", 500) })
        assertEquals(true, appRun { it.creditPurchase("b", 500) })
        assertEquals(1000, appRun { it.progress.first().coins })
    }

    @Test
    fun `premium and bought coins survive playing and a restart`() {
        appRun {
            it.setPremium(true)
            it.creditPurchase("a", 500)
            it.record(win(1, 3))
        }
        val progress = appRun { it.progress.first() }
        assertEquals(true, progress.premium)
        // Twice the 50 for the level, and two achievements.
        assertEquals(500 + 100 + 20, progress.coins)
        assertEquals(false, appRun { it.creditPurchase("a", 500) })
    }

    @Test
    fun `damaged values are ignored`() {
        runBlocking {
            val job = Job()
            PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { file }.edit {
                it[stringPreferencesKey("level_stars")] = "3,2,9,1"
                it[stringSetPreferencesKey("achievements")] = setOf("LEVELS_1", "REMOVED")
                it[stringSetPreferencesKey("daily_days")] = setOf("7", "x")
            }
            job.cancelAndJoin()
        }
        val progress = appRun { it.progress.first() }
        assertEquals(listOf(3, 2), progress.levelStars)
        assertEquals(setOf(Achievement.LEVELS_1), progress.achievements)
        assertEquals(setOf(7), progress.dailyDays)
    }
}
