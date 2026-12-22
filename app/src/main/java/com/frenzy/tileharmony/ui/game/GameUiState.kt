package com.frenzy.tileharmony.ui.game

import com.frenzy.tileharmony.engine.GameState
import com.frenzy.tileharmony.model.GameMode

data class GameUiState(val mode: GameMode, val number: Int, val game: GameState) {
    val isDaily: Boolean
        get() = mode == GameMode.DAILY
}
