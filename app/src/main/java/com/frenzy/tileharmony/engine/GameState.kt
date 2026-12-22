package com.frenzy.tileharmony.engine

import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.Tray

enum class GameStatus { PLAYING, WON, LOST }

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
    val undosLeft: Int = USES_PER_GAME,
    val shufflesLeft: Int = USES_PER_GAME,
    val hintsLeft: Int = USES_PER_GAME,
    val moves: List<Move> = emptyList()
) {
    val isPlaying: Boolean
        get() = status == GameStatus.PLAYING

    val canUndo: Boolean
        get() = isPlaying && undosLeft > 0 && moves.isNotEmpty()

    /** Shuffling a single remaining type would change nothing. */
    val canShuffle: Boolean
        get() = isPlaying && shufflesLeft > 0 && board.tiles.distinctBy { it.type }.size > 1

    /** False while a hint is already showing. */
    val canHint: Boolean
        get() = isPlaying && hintsLeft > 0 && hintedTileIds.isEmpty()

    /** Stars for a won game: three without help, two with up to three uses of help, else one. */
    val stars: Int
        get() = when {
            status != GameStatus.WON -> 0
            helpUsed == 0 -> 3
            helpUsed <= USES_PER_GAME -> 2
            else -> 1
        }

    private val helpUsed: Int
        get() = 3 * USES_PER_GAME - undosLeft - shufflesLeft - hintsLeft

    companion object {
        /** How often each of Undo, Shuffle and Hint can be used in one game. */
        const val USES_PER_GAME = 3
    }
}
