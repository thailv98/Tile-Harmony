package com.frenzy.tileharmony.data

import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.BoardPosition
import com.frenzy.tileharmony.model.Level
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.TileType
import kotlin.random.Random

/** Source of level definitions. Phase 1 ships a single three-layer level. */
object LevelRepository {

    const val FIRST_LEVEL = 1
    const val MATCH_SIZE = 3

    private const val COLUMNS = 6
    private const val ROWS = 7

    /**
     * One map per layer, bottom first; '#' is a tile. Odd layers are offset by half a tile
     * right and down.
     */
    private val LAYERS = listOf(
        listOf(
            ".####.",
            "######",
            "######",
            "######",
            "######",
            "######",
            ".####."
        ),
        listOf(
            ".###.",
            "#####",
            "#####",
            "#####",
            "#####",
            ".###."
        ),
        listOf(
            "......",
            "......",
            "..##..",
            ".####.",
            "..##..",
            "......",
            "......"
        )
    )

    fun firstLevel(): Level = Level(FIRST_LEVEL, Board(COLUMNS, ROWS, createTiles(seed = FIRST_LEVEL)))

    /** Deals every type in complete triples; the seed keeps a level identical on each visit. */
    private fun createTiles(seed: Int): List<Tile> {
        val positions = LAYERS.flatMapIndexed(::parseLayer)
        val types = List(positions.size) { TileType.values()[it / MATCH_SIZE % TileType.values().size] }
            .shuffled(Random(seed))
        return positions.mapIndexed { index, position -> Tile(index, types[index], position) }
    }

    private fun parseLayer(layer: Int, map: List<String>): List<BoardPosition> {
        val offset = layer % 2
        return map.flatMapIndexed { row, line ->
            line.indices.filter { line[it] == '#' }.map { column ->
                BoardPosition(
                    layer = layer,
                    x = column * BoardPosition.TILE_SPAN + offset,
                    y = row * BoardPosition.TILE_SPAN + offset
                )
            }
        }
    }
}
