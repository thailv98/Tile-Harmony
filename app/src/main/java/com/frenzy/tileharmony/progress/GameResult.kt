package com.frenzy.tileharmony.progress

import com.frenzy.tileharmony.model.GameMode
import java.io.Serializable

/** How a game ended. [number] is the level, or the day of a daily challenge. */
data class GameResult(
    val mode: GameMode,
    val number: Int,
    /** 0 if the game was lost. */
    val stars: Int,
    val score: Int,
    val tilesMatched: Int
) : Serializable {
    val won: Boolean
        get() = stars > 0
}

/** A finished game and what the player got for it, for the result screen. */
data class GameSummary(
    val result: GameResult,
    val bestScore: Int,
    /** Coins for the game itself; achievements bring their own. */
    val coinsEarned: Int = 0,
    val totalCoins: Int = 0,
    val newAchievements: List<Achievement> = emptyList(),
    val nextLevel: Int? = null
) : Serializable
