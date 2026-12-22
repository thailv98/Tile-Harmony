package com.frenzy.tileharmony.data

import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.BoardPosition
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.TileType
import com.frenzy.tileharmony.model.Tray
import kotlin.random.Random

/** A board together with the ids of its tiles in an order that wins without any help. */
internal class GeneratedBoard(val board: Board, val solution: List<Int>)

/**
 * Builds boards that are always solvable: it clears the empty layout tile by tile, the way a
 * player would, and decides each tile's type as it is picked up so that the tray never fills.
 * The same config and seed always give the same board.
 */
internal object BoardGenerator {

    fun generate(config: LevelConfig, seed: Int): GeneratedBoard {
        require(config.spread in 1..Tray.CAPACITY - 2) { "Spread ${config.spread} could fill the tray" }
        val random = Random(seed)
        val positions = positions(config)
        val solution = mutableListOf<Int>()
        val types = arrayOfNulls<TileType>(positions.size)

        // Worked out once: the tiles below each tile, and how many tiles still cover it.
        val below = positions.map { top -> positions.indices.filter { top.covers(positions[it]) } }
        val coverCount = IntArray(positions.size)
        below.forEach { ids -> ids.forEach { coverCount[it]++ } }

        val remaining = positions.indices.toMutableSet()
        val waitingTypes = triples(positions.size / Tray.MATCH_SIZE, config.types, random)
        /** Types with one or two tiles in the tray, and how many. */
        val held = linkedMapOf<TileType, Int>()

        while (remaining.isNotEmpty()) {
            val heldTiles = held.values.sum()
            val newType = waitingTypes.firstOrNull { it !in held }?.takeIf { heldTiles < config.spread }
            // With one slot left only a pair may be continued, because that clears it.
            val continuable = held.filterValues { it == 2 || heldTiles < Tray.CAPACITY - 1 }.keys.toList()
            val type = when {
                newType == null -> continuable.random(random)
                continuable.isEmpty() || random.nextBoolean() -> newType.also { waitingTypes.remove(it) }
                else -> continuable.random(random)
            }
            val count = (held[type] ?: 0) + 1
            if (count == Tray.MATCH_SIZE) held.remove(type) else held[type] = count

            val picked = remaining.filter { coverCount[it] == 0 }.random(random)
            types[picked] = type
            remaining.remove(picked)
            below[picked].forEach { coverCount[it]-- }
            solution += picked
        }

        val tiles = positions.mapIndexed { id, position -> Tile(id, types[id]!!, position) }
        return GeneratedBoard(Board(Silhouette.COLUMNS, Silhouette.ROWS, tiles), solution)
    }

    /** One entry per triple, spread evenly over [typeCount] types. */
    private fun triples(count: Int, typeCount: Int, random: Random): MutableList<TileType> {
        val types = TileType.values().toList().shuffled(random).take(typeCount)
        return List(count) { types[it % types.size] }.shuffled(random).toMutableList()
    }

    /** All positions of a layout, bottom layer first, trimmed to complete triples. */
    private fun positions(config: LevelConfig): List<BoardPosition> {
        var layer = config.silhouette.rows.map { row -> row.map { it == '#' } }
        val positions = mutableListOf<BoardPosition>()
        repeat(config.layers) { index ->
            if (index > 0) layer = nextLayer(layer, index, config.stacking)
            // Odd layers are offset by half a tile right and down.
            val offset = index % 2
            layer.forEachIndexed { row, cells ->
                cells.forEachIndexed { column, filled ->
                    if (filled) positions += BoardPosition(
                        layer = index,
                        x = column * BoardPosition.TILE_SPAN + offset,
                        y = row * BoardPosition.TILE_SPAN + offset
                    )
                }
            }
        }
        return positions.dropLast(positions.size % Tray.MATCH_SIZE)
    }

    private fun nextLayer(below: List<List<Boolean>>, index: Int, stacking: Stacking): List<List<Boolean>> {
        // An odd layer sits inside the grid of the even layer below it, and the other way round.
        val inset = index % 2
        return List(Silhouette.ROWS - inset) { row ->
            List(Silhouette.COLUMNS - inset) { column ->
                val under = listOf(0, 1).flatMap { dy -> listOf(0, 1).map { dx -> row + dy to column + dx } }
                under.count { (y, x) ->
                    below.getOrNull(y - 1 + inset)?.getOrNull(x - 1 + inset) == true
                } >= stacking.support
            }
        }
    }
}
