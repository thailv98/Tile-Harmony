package com.frenzy.tileharmony.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.frenzy.tileharmony.data.GamePreferences
import com.frenzy.tileharmony.data.LevelRepository
import com.frenzy.tileharmony.engine.GameEngine
import com.frenzy.tileharmony.engine.SelectResult
import com.frenzy.tileharmony.model.GameSettings

/** Passes the player's actions to the [GameEngine] and publishes the resulting state. */
class GameViewModel(application: Application) : AndroidViewModel(application) {

    val settings: GameSettings = GamePreferences(application).settings

    private val level = LevelRepository.firstLevel()
    private val engine = GameEngine(level)

    private val _state = MutableLiveData(GameUiState(level.number, engine.state))
    val state: LiveData<GameUiState> = _state

    fun selectTile(tileId: Int): SelectResult =
        engine.selectTile(tileId).also { if (it != SelectResult.REJECTED) publish() }

    fun undo(): Boolean = engine.undo().also { if (it) publish() }

    fun shuffle(): Boolean = engine.shuffle().also { if (it) publish() }

    fun hint(): Boolean = engine.hint().also { if (it) publish() }

    private fun publish() {
        _state.value = GameUiState(level.number, engine.state)
    }
}
