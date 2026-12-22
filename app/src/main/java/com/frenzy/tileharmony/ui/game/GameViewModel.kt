package com.frenzy.tileharmony.ui.game

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.frenzy.tileharmony.data.GamePreferences
import com.frenzy.tileharmony.data.LevelRepository
import com.frenzy.tileharmony.engine.Booster
import com.frenzy.tileharmony.engine.GameEngine
import com.frenzy.tileharmony.engine.GameState
import com.frenzy.tileharmony.engine.SelectResult
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.model.GameSettings
import com.frenzy.tileharmony.model.Tray
import com.frenzy.tileharmony.progress.GameResult
import com.frenzy.tileharmony.progress.GameSummary
import com.frenzy.tileharmony.progress.ProgressRules
import com.frenzy.tileharmony.ui.common.ProgressViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Passes the player's actions to the [GameEngine], publishes its state and records the result. */
class GameViewModel(application: Application, handle: SavedStateHandle) : ProgressViewModel(application) {

    val settings: GameSettings = GamePreferences(application).settings

    val mode: GameMode = handle[EXTRA_MODE] ?: GameMode.LEVEL
    val number: Int = handle[EXTRA_NUMBER] ?: 1

    /** Null while the board is being prepared. */
    private var engine: GameEngine? = null

    /** Set as soon as the game is over or given up; nothing can be played after that. */
    private var finished = false

    private val _state = MutableLiveData<GameState>()

    /** Null while the board is being prepared. */
    val state: LiveData<GameState> = _state

    private val _summary = MutableLiveData<GameSummary>()

    /** Available once the finished game has been saved. */
    val summary: LiveData<GameSummary> = _summary

    init {
        viewModelScope.launch {
            val premium = progressRepository.progress.first().premium
            engine = withContext(Dispatchers.Default) {
                val level = if (mode == GameMode.DAILY) LevelRepository.daily(number) else LevelRepository.level(number)
                GameEngine(level, if (premium) GameEngine.PREMIUM_USES else GameEngine.FREE_USES)
            }
            publish()
        }
    }

    fun selectTile(tileId: Int): SelectResult {
        val engine = engine.takeUnless { finished } ?: return SelectResult.REJECTED
        val result = engine.selectTile(tileId)
        if (result != SelectResult.REJECTED) publish()
        if (!engine.state.isPlaying) finish()
        return result
    }

    fun use(booster: Booster): Boolean {
        val engine = engine.takeUnless { finished } ?: return false
        return engine.use(booster).also { if (it) publish() }
    }

    /** Buys one more use of [booster] for this game; [onBought] is called if the coins were enough. */
    fun buyUse(booster: Booster, onBought: () -> Unit) {
        viewModelScope.launch {
            val paid = try {
                progressRepository.spendCoins(ProgressRules.EXTRA_USE_PRICE)
            } catch (e: IOException) {
                false
            }
            if (!paid) return@launch
            engine?.addUse(booster)
            publish()
            onBought()
        }
    }

    private fun publish() {
        _state.value = engine?.state
    }

    /** Ends the game and records it, once. Giving up an unfinished game counts as a loss. */
    fun finish() {
        val game = engine?.state
        if (finished || game == null) return
        finished = true
        val result = GameResult(
            mode = mode,
            number = number,
            stars = game.stars,
            score = game.score,
            tilesMatched = game.score / GameEngine.MATCH_SCORE * Tray.MATCH_SIZE
        )
        viewModelScope.launch {
            _summary.value = try {
                // Must complete even if the player leaves the screen right away.
                withContext(NonCancellable) { progressRepository.record(result) }
            } catch (e: IOException) {
                // Nothing was saved, so nothing is promised; the player still sees the result.
                GameSummary(result, bestScore = result.score)
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_NUMBER = "number"
    }
}
