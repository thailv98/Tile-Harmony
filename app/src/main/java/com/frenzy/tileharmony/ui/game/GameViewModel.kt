package com.frenzy.tileharmony.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.frenzy.tileharmony.data.GamePreferences
import com.frenzy.tileharmony.data.LevelRepository
import com.frenzy.tileharmony.data.ProgressRepository
import com.frenzy.tileharmony.engine.GameEngine
import com.frenzy.tileharmony.engine.SelectResult
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.model.GameSettings
import com.frenzy.tileharmony.model.Tray
import com.frenzy.tileharmony.progress.GameResult
import com.frenzy.tileharmony.progress.GameSummary
import java.io.IOException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Passes the player's actions to the [GameEngine], publishes its state and records the result. */
class GameViewModel(application: Application, handle: SavedStateHandle) : AndroidViewModel(application) {

    val settings: GameSettings = GamePreferences(application).settings

    private val progressRepository = ProgressRepository(application)

    private val level = run {
        val number = handle[EXTRA_NUMBER] ?: 1
        if (handle.get<GameMode>(EXTRA_MODE) == GameMode.DAILY) LevelRepository.daily(number)
        else LevelRepository.level(number)
    }
    private val engine = GameEngine(level)

    /** Set as soon as the game is over or given up; nothing can be played after that. */
    private var finished = false

    private val _state = MutableLiveData(GameUiState(level.mode, level.number, engine.state))
    val state: LiveData<GameUiState> = _state

    private val _summary = MutableLiveData<GameSummary>()

    /** Available once the finished game has been saved. */
    val summary: LiveData<GameSummary> = _summary

    fun selectTile(tileId: Int): SelectResult {
        if (finished) return SelectResult.REJECTED
        val result = engine.selectTile(tileId)
        if (result != SelectResult.REJECTED) publish()
        if (!engine.state.isPlaying) finish()
        return result
    }

    fun undo(): Boolean = act(engine::undo)

    fun shuffle(): Boolean = act(engine::shuffle)

    fun hint(): Boolean = act(engine::hint)

    private fun act(action: () -> Boolean): Boolean = (!finished && action()).also { if (it) publish() }

    private fun publish() {
        _state.value = GameUiState(level.mode, level.number, engine.state)
    }

    /** Ends the game and records it, once. Giving up an unfinished game counts as a loss. */
    fun finish() {
        if (finished) return
        finished = true
        val game = engine.state
        val result = GameResult(
            mode = level.mode,
            number = level.number,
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
