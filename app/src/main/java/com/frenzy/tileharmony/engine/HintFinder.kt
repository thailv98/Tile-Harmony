package com.frenzy.tileharmony.engine

import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.Tray

/** Picks tiles worth selecting. Ties are broken by tile id, so results are deterministic. */
internal object HintFinder {

    /**
     * Available tiles that complete a triple, preferring the triple that needs the fewest.
     * Empty if no triple can be completed from the available tiles before the tray fills up.
     */
    fun findTriple(board: Board, tray: Tray): List<Tile> {
        val freeSlots = Tray.CAPACITY - tray.tiles.size
        return board.availableTiles
            .groupBy { it.type }
            .mapNotNull { (type, tiles) ->
                val needed = Tray.MATCH_SIZE - tray.tiles.count { it.type == type }
                tiles.sortedBy { it.id }.take(needed).takeIf { it.size == needed && needed <= freeSlots }
            }
            .minWithOrNull(compareBy({ it.size }, { it.first().id }))
            .orEmpty()
    }

    /**
     * The best single tile when no triple is ready: one whose type is already in the tray, then
     * the one that uncovers the most tiles. Null if any selection would fill the tray.
     */
    fun findSafeTile(board: Board, tray: Tray): Tile? {
        if (tray.tiles.size + 1 >= Tray.CAPACITY) return null
        return board.availableTiles.minWithOrNull(
            compareBy(
                { tile -> -tray.tiles.count { it.type == tile.type } },
                { tile -> -board.without(tile).availableTiles.size },
                { it.id }
            )
        )
    }
}
