package com.frenzy.tileharmony.engine

import com.frenzy.tileharmony.model.Level
import com.frenzy.tileharmony.model.TileType
import com.frenzy.tileharmony.model.Tray
import kotlin.random.Random

enum class SelectResult { REJECTED, MOVED, MATCHED }

/**
 * The rules of Triple Tile, free of Android dependencies.
 *
 * Every action either applies completely and replaces [state], or is invalid and leaves [state]
 * untouched. The only randomness is seeded by the level, so the same actions always give the same
 * game. Not thread-safe: call it from one thread.
 */
class GameEngine(level: Level) {

    var state = GameState(level.board)
        private set

    private val random = Random(level.number)

    init {
        val tiles = level.board.tiles
        require(tiles.isNotEmpty()) { "A level needs tiles" }
        require(tiles.distinctBy { it.id }.size == tiles.size) { "Tile ids must be unique" }
        require(tiles.groupBy { it.type }.values.all { it.size % Tray.MATCH_SIZE == 0 }) {
            "Every tile type must come in complete triples"
        }
    }

    /**
     * Moves a tile from the board to the tray. Rejected if the game is over, or if the tile is
     * covered or no longer on the board (for example on a double tap).
     */
    fun selectTile(tileId: Int): SelectResult {
        val current = state
        val tile = current.board.find(tileId)
        if (!current.isPlaying || tile == null || current.board.isCovered(tile)) return SelectResult.REJECTED

        val board = current.board.without(tile)
        val tray = current.tray.add(tile)
        val matched = tray.justMatched.isNotEmpty()
        state = current.copy(
            board = board,
            tray = tray,
            score = current.score + if (matched) MATCH_SCORE else 0,
            status = when {
                // Tiles come in triples, so an empty board means the tray is empty too.
                board.tiles.isEmpty() -> GameStatus.WON
                tray.isFull -> GameStatus.LOST
                else -> GameStatus.PLAYING
            },
            // Keep pointing at the rest of a hinted triple while the player follows it.
            hintedTileIds = if (tileId in current.hintedTileIds) current.hintedTileIds - tileId else emptySet(),
            moves = current.moves + Move(tile, current.tray, current.score)
        )
        return if (matched) SelectResult.MATCHED else SelectResult.MOVED
    }

    /**
     * Takes back the latest selection, including any match it made. Shuffles are not undone: the
     * tile returns to its own place, which is still free.
     */
    fun undo(): Boolean {
        val current = state
        if (!current.canUndo) return false
        val move = current.moves.last()
        state = current.copy(
            board = current.board.with(move.tile),
            tray = move.trayBefore.copy(justMatched = emptyList()),
            score = move.scoreBefore,
            hintedTileIds = emptySet(),
            undosLeft = current.undosLeft - 1,
            moves = current.moves.dropLast(1)
        )
        return true
    }

    /**
     * Redistributes the types of the tiles left on the board; the tray and the layout stay as they
     * are. Always changes the board, and makes a triple reachable if it finds such an arrangement.
     */
    fun shuffle(): Boolean {
        val current = state
        if (!current.canShuffle) return false
        val tiles = current.board.tiles
        val types = tiles.map { it.type }

        fun boardWith(newTypes: List<TileType>) =
            current.board.copy(tiles = tiles.zip(newTypes) { tile, type -> tile.copy(type = type) })

        val candidates = List(SHUFFLE_ATTEMPTS) { types.shuffled(random) }.filter { it != types }
        // Moving every type along by one differs from the original whenever there are two types.
        val fallback = candidates.firstOrNull() ?: (types.drop(1) + types.first())
        val board = candidates.map(::boardWith)
            .firstOrNull { HintFinder.findTriple(it, current.tray).isNotEmpty() }
            ?: boardWith(fallback)

        state = current.copy(
            board = board,
            hintedTileIds = emptySet(),
            shufflesLeft = current.shufflesLeft - 1
        )
        return true
    }

    /**
     * Points at tiles worth selecting. Returns false, without using up a hint, if none can be
     * given or no selection is safe.
     */
    fun hint(): Boolean {
        val current = state
        if (!current.canHint) return false
        val tiles = HintFinder.findTriple(current.board, current.tray)
            .ifEmpty { listOfNotNull(HintFinder.findSafeTile(current.board, current.tray)) }
        if (tiles.isEmpty()) return false
        state = current.copy(
            hintedTileIds = tiles.map { it.id }.toSet(),
            hintsLeft = current.hintsLeft - 1
        )
        return true
    }

    companion object {
        const val MATCH_SCORE = 100
        private const val SHUFFLE_ATTEMPTS = 20
    }
}
