package com.frenzy.tileharmony.model

/** Immutable snapshot of the tiles on the board. [columns] and [rows] are in whole tiles. */
data class Board(val columns: Int, val rows: Int, val tiles: List<Tile>) {

    /** Tiles that nothing covers, in board order. */
    val availableTiles: List<Tile>
        get() = tiles.filterNot(::isCovered)

    fun isCovered(tile: Tile): Boolean = tiles.any { it.position.covers(tile.position) }

    fun find(tileId: Int): Tile? = tiles.find { it.id == tileId }

    fun without(tile: Tile): Board = copy(tiles = tiles.filter { it.id != tile.id })

    /** Puts [tile] back; tiles stay ordered by id so the result does not depend on history. */
    fun with(tile: Tile): Board = copy(tiles = (tiles + tile).sortedBy { it.id })
}
