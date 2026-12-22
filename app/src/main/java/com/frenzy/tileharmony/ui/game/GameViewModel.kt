package com.frenzy.tileharmony.ui.game

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.frenzy.tileharmony.data.LevelRepository

/** Holds what the gameplay screen shows. Triple Tile rules will update [state] in Phase 2. */
class GameViewModel : ViewModel() {

    private val _state = MutableLiveData(
        LevelRepository.firstLevel().let { GameUiState(levelNumber = it.number, board = it.board) }
    )
    val state: LiveData<GameUiState> = _state
}
