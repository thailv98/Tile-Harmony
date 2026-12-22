package com.frenzy.tileharmony.model

/** Immutable snapshot of the tiles on the board. [columns] and [rows] are in whole tiles. */
data class Board(val columns: Int, val rows: Int, val tiles: List<Tile>) {

    fun isCovered(tile: Tile): Boolean = tiles.any { it.position.covers(tile.position) }
}
