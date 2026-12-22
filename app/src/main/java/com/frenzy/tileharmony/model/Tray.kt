package com.frenzy.tileharmony.model

/** Immutable snapshot of the tray that collected tiles go to. */
data class Tray(val tiles: List<Tile> = emptyList()) {

    init {
        require(tiles.size <= CAPACITY) { "Tray holds at most $CAPACITY tiles, got ${tiles.size}" }
    }

    companion object {
        const val CAPACITY = 7
    }
}
