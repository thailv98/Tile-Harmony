package com.frenzy.tileharmony.engine

import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.Tray

enum class GameStatus { PLAYING, WON, LOST }

/** The kinds of help, each with a limited number of uses per game. */
enum class Booster { UNDO, SHUFFLE, HINT }

/** A tile selection, with what is needed to take it back. */
data class Move(val tile: Tile, val trayBefore: Tray, val scoreBefore: Int)

/** Immutable snapshot of a game in progress. */
data class GameState(
    val board: Board,
    val tray: Tray = Tray(),
    val score: Int = 0,
    val status: GameStatus = GameStatus.PLAYING,
    /** Tiles the current hint points at; picking all of them completes a triple if there are several. */
    val hintedTileIds: Set<Int> = emptySet(),
    val usesLeft: Map<Booster, Int> = emptyMap(),
    /** How often help was used, whether free or bought. */
    val helpUsed: Int = 0,
    val moves: List<Move> = emptyList()
) {
    val isPlaying: Boolean
        get() = status == GameStatus.PLAYING

    /** Whether [booster] would do something now, regardless of the uses left. */
    fun isUseful(booster: Booster): Boolean = isPlaying && when (booster) {
        Booster.UNDO -> moves.isNotEmpty()
        // Shuffling a single remaining type would change nothing.
        Booster.SHUFFLE -> board.tiles.distinctBy { it.type }.size > 1
        // Not while a hint is already showing.
        Booster.HINT -> hintedTileIds.isEmpty()
    }

    fun usesLeft(booster: Booster): Int = usesLeft[booster] ?: 0

    fun canUse(booster: Booster): Boolean = isUseful(booster) && usesLeft(booster) > 0

    internal fun afterUsing(booster: Booster) = copy(
        usesLeft = usesLeft + (booster to usesLeft(booster) - 1),
        helpUsed = helpUsed + 1
    )

    /** Stars for a won game: three without help, two with little help, else one. */
    val stars: Int
        get() = when {
            status != GameStatus.WON -> 0
            helpUsed == 0 -> 3
            helpUsed <= HELP_FOR_TWO_STARS -> 2
            else -> 1
        }

    private companion object {
        const val HELP_FOR_TWO_STARS = 3
    }
}
