package com.frenzy.tileharmony.model

import kotlin.math.abs

/**
 * Where a tile sits on the board. [x] and [y] are in half-tile steps, so a tile on an upper
 * layer can straddle the tiles below it without needing fractional coordinates.
 */
data class BoardPosition(val layer: Int, val x: Int, val y: Int) {

    /** True when this position is on a higher layer and overlaps [other]. */
    fun covers(other: BoardPosition): Boolean =
        layer > other.layer && abs(x - other.x) < TILE_SPAN && abs(y - other.y) < TILE_SPAN

    companion object {
        /** Width and height of one tile, in half-tile steps. */
        const val TILE_SPAN = 2
    }
}

data class Tile(val id: Int, val type: TileType, val position: BoardPosition)
