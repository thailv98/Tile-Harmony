package com.frenzy.tileharmony.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.frenzy.tileharmony.progress.Achievement
import com.frenzy.tileharmony.progress.GameResult
import com.frenzy.tileharmony.progress.GameSummary
import com.frenzy.tileharmony.progress.PlayerProgress
import com.frenzy.tileharmony.progress.ProgressRules
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Persists [PlayerProgress] on the device. */
class ProgressRepository(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.progressStore)

    /** The saved progress, followed by every change. */
    val progress: Flow<PlayerProgress> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::read)

    /** Applies a finished game in one atomic step. Call it exactly once per game. */
    suspend fun record(result: GameResult): GameSummary {
        lateinit var summary: GameSummary
        store.edit { preferences ->
            val (progress, recorded) = ProgressRules.record(read(preferences), result)
            write(preferences, progress)
            summary = recorded
        }
        return summary
    }

    /** Takes [amount] coins if the player has that many, and returns whether it did. */
    suspend fun spendCoins(amount: Int): Boolean {
        var spent = false
        store.edit { preferences ->
            val coins = preferences[COINS] ?: 0
            spent = coins >= amount
            if (spent) preferences[COINS] = coins - amount
        }
        return spent
    }

    /**
     * Adds bought coins. A purchase is reported again until Google Play knows that it was used up, so
     * its token is saved together with the coins. Returns false if it was credited before.
     */
    suspend fun creditPurchase(token: String, coins: Int): Boolean {
        var isNew = false
        store.edit { preferences ->
            val credited = preferences[CREDITED_PURCHASES].orEmpty()
            isNew = token !in credited
            if (isNew) {
                preferences[CREDITED_PURCHASES] = credited + token
                preferences[COINS] = (preferences[COINS] ?: 0) + coins
            }
        }
        return isNew
    }

    suspend fun setPremium(premium: Boolean) {
        store.edit { it[PREMIUM] = premium }
    }

    private fun read(preferences: Preferences) = PlayerProgress(
        levelStars = preferences[LEVEL_STARS].orEmpty().split(SEPARATOR)
            .map { it.toIntOrNull() }.takeWhile { it in 1..3 }.filterNotNull()
            .take(LevelRepository.LEVEL_COUNT),
        coins = preferences[COINS] ?: 0,
        bestScore = preferences[BEST_SCORE] ?: 0,
        gamesPlayed = preferences[GAMES_PLAYED] ?: 0,
        gamesWon = preferences[GAMES_WON] ?: 0,
        winStreak = preferences[WIN_STREAK] ?: 0,
        bestWinStreak = preferences[BEST_WIN_STREAK] ?: 0,
        tilesMatched = preferences[TILES_MATCHED] ?: 0,
        dailyDays = preferences[DAILY_DAYS].orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
        achievements = preferences[ACHIEVEMENTS].orEmpty()
            .mapNotNull { name -> Achievement.values().find { it.name == name } }.toSet(),
        premium = preferences[PREMIUM] ?: false
    )

    /** Writes everything a game can change; [PlayerProgress.premium] is not part of that. */
    private fun write(preferences: MutablePreferences, progress: PlayerProgress) {
        preferences[LEVEL_STARS] = progress.levelStars.joinToString(SEPARATOR)
        preferences[COINS] = progress.coins
        preferences[BEST_SCORE] = progress.bestScore
        preferences[GAMES_PLAYED] = progress.gamesPlayed
        preferences[GAMES_WON] = progress.gamesWon
        preferences[WIN_STREAK] = progress.winStreak
        preferences[BEST_WIN_STREAK] = progress.bestWinStreak
        preferences[TILES_MATCHED] = progress.tilesMatched
        preferences[DAILY_DAYS] = progress.dailyDays.map { it.toString() }.toSet()
        preferences[ACHIEVEMENTS] = progress.achievements.map { it.name }.toSet()
    }

    private companion object {
        const val SEPARATOR = ","
        val LEVEL_STARS = stringPreferencesKey("level_stars")
        val COINS = intPreferencesKey("coins")
        val BEST_SCORE = intPreferencesKey(GamePreferences.KEY_BEST_SCORE)
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val GAMES_WON = intPreferencesKey("games_won")
        val WIN_STREAK = intPreferencesKey("win_streak")
        val BEST_WIN_STREAK = intPreferencesKey("best_win_streak")
        val TILES_MATCHED = intPreferencesKey("tiles_matched")
        val DAILY_DAYS = stringSetPreferencesKey("daily_days")
        val ACHIEVEMENTS = stringSetPreferencesKey("achievements")
        val PREMIUM = booleanPreferencesKey("premium")
        val CREDITED_PURCHASES = stringSetPreferencesKey("credited_purchases")

        /** The best score used to live next to the settings; it is moved over on first use. */
        val Context.progressStore by preferencesDataStore(
            name = "progress",
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceMigrations = { context ->
                listOf(
                    SharedPreferencesMigration(
                        context, GamePreferences.FILE_NAME, setOf(GamePreferences.KEY_BEST_SCORE)
                    )
                )
            }
        )
    }
}
