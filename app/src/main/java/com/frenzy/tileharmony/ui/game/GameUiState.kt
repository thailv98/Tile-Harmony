package com.frenzy.tileharmony.ui.game

import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.Tray

data class GameUiState(
    val levelNumber: Int,
    val board: Board,
    val tray: Tray = Tray(),
    val score: Int = 0
)
