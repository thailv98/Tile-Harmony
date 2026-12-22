package com.frenzy.tileharmony.model

enum class GameMode { LEVEL, DAILY }

/** A board to play. For daily challenges, [number] is the day it belongs to, not a level. */
data class Level(val number: Int, val board: Board, val mode: GameMode = GameMode.LEVEL)
