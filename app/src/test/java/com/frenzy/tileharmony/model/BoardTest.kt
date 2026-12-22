package com.frenzy.tileharmony.model

import com.frenzy.tileharmony.data.LevelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTest {

    private fun tile(id: Int, layer: Int, x: Int, y: Int) = Tile(id, TileType.SUN, BoardPosition(layer, x, y))

    @Test
    fun `tile is covered only by overlapping tiles on higher layers`() {
        val base = tile(0, layer = 0, x = 0, y = 0)
        val neighbour = tile(1, layer = 0, x = 2, y = 0)
        val far = tile(2, layer = 0, x = 4, y = 0)
        val top = tile(3, layer = 1, x = 1, y = 1)
        val board = Board(3, 2, listOf(base, neighbour, far, top))

        assertTrue(board.isCovered(base))
        assertTrue(board.isCovered(neighbour))
        assertFalse(board.isCovered(far))
        assertFalse(board.isCovered(top))
    }

    @Test
    fun `first level deals complete triples inside the board`() {
        val board = LevelRepository.firstLevel().board

        board.tiles.groupBy { it.type }.values.forEach {
            assertEquals(0, it.size % LevelRepository.MATCH_SIZE)
        }
        assertEquals(board.tiles.size, board.tiles.distinctBy { it.position }.size)
        board.tiles.forEach { (_, _, position) ->
            assertTrue(position.x in 0..(board.columns - 1) * BoardPosition.TILE_SPAN)
            assertTrue(position.y in 0..(board.rows - 1) * BoardPosition.TILE_SPAN)
        }
    }

    @Test
    fun `first level is the same on every visit`() {
        assertEquals(LevelRepository.firstLevel(), LevelRepository.firstLevel())
    }

    @Test
    fun `tray rejects more than seven tiles`() {
        val tiles = List(Tray.CAPACITY + 1) { tile(it, 0, 0, 0) }
        assertEquals(7, Tray(tiles.drop(1)).tiles.size)
        assertThrows(IllegalArgumentException::class.java) { Tray(tiles) }
    }
}
