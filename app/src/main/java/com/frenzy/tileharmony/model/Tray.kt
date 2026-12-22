package com.frenzy.tileharmony.model

/**
 * Immutable snapshot of the tray that collected tiles go to.
 *
 * [justMatched] holds the triple that the latest move completed, in tray order. Those tiles are
 * no longer in the tray; they are kept only so the UI can show them leaving.
 */
data class Tray(val tiles: List<Tile> = emptyList(), val justMatched: List<Tile> = emptyList()) {

    val isFull: Boolean
        get() = tiles.size == CAPACITY

    init {
        require(tiles.size <= CAPACITY) { "Tray holds at most $CAPACITY tiles, got ${tiles.size}" }
    }

    /** Adds [tile] next to others of its type, then removes that type if it forms a triple. */
    fun add(tile: Tile): Tray {
        check(!isFull) { "Tray is full" }
        val lastOfType = tiles.indexOfLast { it.type == tile.type }
        val index = if (lastOfType >= 0) lastOfType + 1 else tiles.size
        val filled = tiles.take(index) + tile + tiles.drop(index)
        val (sameType, others) = filled.partition { it.type == tile.type }
        return if (sameType.size == MATCH_SIZE) Tray(others, justMatched = sameType) else Tray(filled)
    }

    companion object {
        const val CAPACITY = 7
        const val MATCH_SIZE = 3
    }
}
