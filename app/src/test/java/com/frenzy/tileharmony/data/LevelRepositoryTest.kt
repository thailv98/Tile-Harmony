package com.frenzy.tileharmony.data

import com.frenzy.tileharmony.engine.GameEngine
import com.frenzy.tileharmony.engine.GameStatus
import com.frenzy.tileharmony.engine.HintFinder
import com.frenzy.tileharmony.engine.SelectResult
import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.BoardPosition
import com.frenzy.tileharmony.model.Level
import com.frenzy.tileharmony.model.Tray
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelRepositoryTest {

    private val numbers = 1..LevelRepository.LEVEL_COUNT
    private val levels = numbers.map(LevelRepository::level)

    @Test
    fun `there are 60 levels and no others`() {
        assertEquals(60, LevelRepository.LEVEL_COUNT)
        listOf(0, 61, -1).forEach {
            assertThrows(IllegalArgumentException::class.java) { LevelRepository.level(it) }
        }
    }

    @Test
    fun `every level matches its configuration`() = numbers.forEach { number ->
        val config = LevelCatalog.LEVELS[number - 1]
        val board = levels[number - 1].board
        assertEquals("layers of $number", config.layers, board.tiles.distinctBy { it.position.layer }.size)
        assertEquals("types of $number", config.types, board.tiles.distinctBy { it.type }.size)
        assertValid(board, "level $number")
    }

    @Test
    fun `every layout is different`() {
        assertEquals(60, levels.distinctBy { level -> level.board.tiles.map { it.position } }.size)
    }

    @Test
    fun `every level is solved by its built-in solution without help`() = numbers.forEach { number ->
        assertSolves(LevelRepository.level(number), LevelRepository.generateLevel(number).solution, "level $number")
    }

    @Test
    fun `levels are the same on every visit`() {
        assertEquals(levels, numbers.map(LevelRepository::level))
    }

    @Test
    fun `size, height and variety grow from chapter to chapter`() {
        fun assertGrows(name: String, value: (Level) -> Int) {
            val chapters = levels.chunked(10) { chapter -> chapter.map(value).average() }
            chapters.zipWithNext { a, b -> assertTrue("$name: $chapters", b >= a) }
            assertTrue("$name: $chapters", chapters.last() > chapters.first())
        }
        assertGrows("tiles") { it.board.tiles.size }
        assertGrows("layers") { level -> level.board.tiles.maxOf { it.position.layer } }
        assertGrows("types") { level -> level.board.tiles.distinctBy { it.type }.size }
    }

    @Test
    fun `later levels are harder to win for a simple player`() {
        val winRates = levels.chunked(10) { chapter ->
            chapter.map { level -> (0 until GAMES).count { winsWithSimplePlay(level, Random(it)) } }.average() / GAMES
        }
        println("Simple player's win rate per ten levels: $winRates")
        assertTrue("$winRates", winRates.first() > 0.5)
        assertTrue("$winRates", winRates.take(3).average() > 2 * winRates.takeLast(3).average())
    }

    /** Completes a triple if one is ready; otherwise takes a tile that fits the tray, or any. */
    private fun winsWithSimplePlay(level: Level, random: Random): Boolean {
        val engine = GameEngine(level)
        while (engine.state.isPlaying) {
            val (board, tray) = engine.state
            val tile = HintFinder.findTriple(board, tray).firstOrNull()
                ?: board.availableTiles.shuffled(random).maxByOrNull { tile ->
                    tray.tiles.count { it.type == tile.type }
                }!!
            engine.selectTile(tile.id)
        }
        return engine.state.status == GameStatus.WON
    }

    // Daily challenge

    @Test
    fun `daily boards are fixed per day and change every day`() {
        val days = 20_000 until 20_400
        days.forEach { assertEquals(LevelRepository.daily(it), LevelRepository.daily(it)) }
        days.zipWithNext { a, b -> assertNotEquals(LevelRepository.daily(a).board, LevelRepository.daily(b).board) }
    }

    @Test
    fun `three years of daily boards are valid and solvable`() = (20_000 until 21_100).forEach { day ->
        val generated = LevelRepository.generateDaily(day)
        assertValid(generated.board, "day $day")
        assertSolves(LevelRepository.daily(day), generated.solution, "day $day")
    }

    private fun assertSolves(level: Level, solution: List<Int>, name: String) {
        val engine = GameEngine(level)
        solution.forEach { assertNotEquals(name, SelectResult.REJECTED, engine.selectTile(it)) }
        assertEquals(name, GameStatus.WON, engine.state.status)
        assertEquals(name, 3, engine.state.stars)
    }

    private fun assertValid(board: Board, name: String) {
        board.tiles.groupBy { it.type }.values.forEach { assertEquals(name, 0, it.size % Tray.MATCH_SIZE) }
        assertEquals(name, board.tiles.size, board.tiles.distinctBy { it.position }.size)
        board.tiles.forEach { (_, _, position) ->
            assertTrue(name, position.x in 0..(board.columns - 1) * BoardPosition.TILE_SPAN)
            assertTrue(name, position.y in 0..(board.rows - 1) * BoardPosition.TILE_SPAN)
        }
    }

    private companion object {
        const val GAMES = 20
    }
}
