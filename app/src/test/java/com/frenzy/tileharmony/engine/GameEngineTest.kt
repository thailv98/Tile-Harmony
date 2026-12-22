package com.frenzy.tileharmony.engine

import com.frenzy.tileharmony.data.LevelRepository
import com.frenzy.tileharmony.engine.SelectResult.MATCHED
import com.frenzy.tileharmony.engine.SelectResult.MOVED
import com.frenzy.tileharmony.engine.SelectResult.REJECTED
import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.BoardPosition
import com.frenzy.tileharmony.model.Level
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.TileType
import com.frenzy.tileharmony.model.TileType.BELL
import com.frenzy.tileharmony.model.TileType.CLOUD
import com.frenzy.tileharmony.model.TileType.DROP
import com.frenzy.tileharmony.model.TileType.LEAF
import com.frenzy.tileharmony.model.TileType.LOTUS
import com.frenzy.tileharmony.model.TileType.MOON
import com.frenzy.tileharmony.model.TileType.STAR
import com.frenzy.tileharmony.model.TileType.SUN
import com.frenzy.tileharmony.model.Tray
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    /** Tiles side by side on one layer, so all are available; ids are their indices. */
    private fun flat(vararg types: TileType) = engine(types.mapIndexed { i, type -> tile(i, type, x = i * 2) })

    private fun tile(id: Int, type: TileType, layer: Int = 0, x: Int = 0) = Tile(id, type, BoardPosition(layer, x, 0))

    private fun engine(tiles: List<Tile>) = GameEngine(Level(1, Board(tiles.size, 1, tiles)))

    private fun triples(vararg types: TileType) = types.flatMap { listOf(it, it, it) }.toTypedArray()

    private fun GameEngine.select(vararg ids: Int) = ids.map(::selectTile)

    private val GameEngine.trayTypes get() = state.tray.tiles.map { it.type }

    // Selection and matching

    @Test
    fun `selecting moves a tile from the board to the tray`() {
        val engine = flat(*triples(SUN))
        assertEquals(MOVED, engine.selectTile(1))
        assertEquals(listOf(0, 2), engine.state.board.tiles.map { it.id })
        assertEquals(listOf(1), engine.state.tray.tiles.map { it.id })
        assertEquals(0, engine.state.score)
    }

    @Test
    fun `third identical tile removes the triple and scores`() {
        val engine = flat(*triples(SUN, MOON))
        assertEquals(listOf(MOVED, MOVED, MOVED, MATCHED), engine.select(0, 3, 1, 2))
        assertEquals(listOf(MOON), engine.trayTypes)
        assertEquals(listOf(0, 1, 2), engine.state.tray.justMatched.map { it.id })
        assertEquals(GameEngine.MATCH_SCORE, engine.state.score)
    }

    @Test
    fun `new tile is placed next to its own type`() {
        val engine = flat(*triples(SUN, MOON))
        engine.select(0, 3, 1)
        assertEquals(listOf(SUN, SUN, MOON), engine.trayTypes)
    }

    @Test
    fun `matched tiles are reported only for the move that matched`() {
        val engine = flat(*triples(SUN, MOON))
        engine.select(0, 1, 2, 3)
        assertTrue(engine.state.tray.justMatched.isEmpty())
    }

    // Invalid actions

    @Test
    fun `duplicate and unknown selections change nothing`() {
        val engine = flat(*triples(SUN, MOON))
        engine.selectTile(0)
        val before = engine.state
        assertEquals(listOf(REJECTED, REJECTED, REJECTED), engine.select(0, 99, -1))
        assertEquals(before, engine.state)
    }

    @Test
    fun `covered tile is rejected until every tile above it is gone`() {
        val engine = engine(
            listOf(
                tile(0, SUN, layer = 0, x = 2),
                tile(1, SUN, layer = 1, x = 1),
                tile(2, SUN, layer = 2, x = 3)
            )
        )
        val before = engine.state
        assertEquals(REJECTED, engine.selectTile(0))
        assertEquals(before, engine.state)
        assertEquals(MOVED, engine.selectTile(1))
        assertEquals("still covered from two layers up", REJECTED, engine.selectTile(0))
        assertEquals(MOVED, engine.selectTile(2))
        assertEquals(MATCHED, engine.selectTile(0))
    }

    @Test
    fun `level with incomplete triples, repeated ids or no tiles is refused`() {
        assertThrows(IllegalArgumentException::class.java) { flat(SUN, SUN) }
        assertThrows(IllegalArgumentException::class.java) { flat() }
        assertThrows(IllegalArgumentException::class.java) { engine(List(3) { tile(0, SUN, x = it * 2) }) }
    }

    // Tray capacity, winning and losing

    /** Ids of one tile of each of the first [count] types in a board made with [triples]. */
    private fun oneOfEach(count: Int) = IntArray(count) { it * 3 }

    private fun eightTypes() = flat(*triples(SUN, MOON, STAR, CLOUD, LEAF, LOTUS, DROP, BELL))

    @Test
    fun `game is lost when the seventh slot fills without a match`() {
        val engine = eightTypes()
        engine.select(*oneOfEach(6))
        assertEquals(GameStatus.PLAYING, engine.state.status)
        assertEquals(MOVED, engine.selectTile(18))
        assertEquals(GameStatus.LOST, engine.state.status)
        assertEquals(Tray.CAPACITY, engine.state.tray.tiles.size)
    }

    @Test
    fun `a match on the seventh slot keeps the game going`() {
        val engine = flat(*triples(SUN, MOON, STAR, CLOUD, LEAF))
        engine.select(0, 1, 3, 6, 9, 12)
        assertEquals(6, engine.state.tray.tiles.size)
        assertEquals(MATCHED, engine.selectTile(2))
        assertEquals(GameStatus.PLAYING, engine.state.status)
        assertEquals(4, engine.state.tray.tiles.size)
    }

    @Test
    fun `clearing the board wins with an empty tray`() {
        val engine = flat(*triples(SUN, MOON))
        engine.select(0, 1, 2, 3, 4)
        assertEquals(GameStatus.PLAYING, engine.state.status)
        engine.selectTile(5)
        assertEquals(GameStatus.WON, engine.state.status)
        assertTrue(engine.state.tray.tiles.isEmpty())
        assertEquals(2 * GameEngine.MATCH_SCORE, engine.state.score)
    }

    @Test
    fun `nothing is possible after the game ends`() {
        val lost = eightTypes().apply { select(*oneOfEach(7)) }
        val won = flat(*triples(SUN)).apply { select(0, 1, 2) }
        listOf(lost, won).forEach { engine ->
            val before = engine.state
            assertEquals(REJECTED, engine.selectTile(21))
            assertFalse(engine.undo())
            assertFalse(engine.shuffle())
            assertFalse(engine.hint())
            assertEquals(before, engine.state)
        }
    }

    // Undo

    @Test
    fun `undo restores board, tray and score of the previous move`() {
        val engine = flat(*triples(SUN, MOON))
        engine.select(3, 0, 1)
        val before = engine.state
        engine.selectTile(2)
        assertTrue(engine.undo())
        assertEquals(before.afterUsing(Booster.UNDO), engine.state)
    }

    @Test
    fun `undo covers the tiles below again`() {
        val engine = engine(listOf(tile(0, SUN, 0, 0), tile(1, SUN, 1, 0), tile(2, SUN, 0, 4)))
        engine.selectTile(1)
        engine.undo()
        assertEquals(REJECTED, engine.selectTile(0))
        assertEquals(MOVED, engine.selectTile(1))
    }

    @Test
    fun `undo needs a move and stops after its uses are spent`() {
        val engine = eightTypes()
        assertFalse(engine.undo())
        assertEquals(GameEngine.FREE_USES, engine.state.usesLeft(Booster.UNDO))
        engine.select(*oneOfEach(5))
        repeat(GameEngine.FREE_USES) { assertTrue(engine.undo()) }
        assertFalse(engine.undo())
        assertEquals(2, engine.state.tray.tiles.size)
    }

    @Test
    fun `undo after a shuffle returns the tile and keeps the types balanced`() {
        val engine = GameEngine(LevelRepository.level(MIXED_LEVEL))
        val typesBefore = engine.state.board.tiles.groupingBy { it.type }.eachCount()
        val tile = engine.state.board.availableTiles.first()
        engine.selectTile(tile.id)
        engine.shuffle()
        engine.undo()
        assertEquals(tile, engine.state.board.find(tile.id))
        assertEquals(typesBefore, engine.state.board.tiles.groupingBy { it.type }.eachCount())
        assertTrue(engine.state.tray.tiles.isEmpty())
    }

    /** One tile of each type is covered: sun 2 by a moon, moon 5 by a star and star 8 by a sun. */
    private fun noTripleReady() = engine(
        listOf(
            tile(0, SUN, 0, 0), tile(1, SUN, 1, 20), tile(2, SUN, 0, 4),
            tile(3, MOON, 1, 4), tile(4, MOON, 0, 8), tile(5, MOON, 0, 12),
            tile(6, STAR, 1, 12), tile(7, STAR, 0, 16), tile(8, STAR, 0, 20)
        )
    )

    // Shuffle

    @Test
    fun `shuffle changes types but not positions, tray or score`() {
        val engine = GameEngine(LevelRepository.level(MIXED_LEVEL))
        engine.selectTile(engine.state.board.availableTiles.first().id)
        val before = engine.state
        assertTrue(engine.shuffle())
        val after = engine.state
        assertNotEquals(before.board, after.board)
        assertEquals(before.board.tiles.map { it.id to it.position }, after.board.tiles.map { it.id to it.position })
        assertEquals(before.board.tiles.map { it.type }.sorted(), after.board.tiles.map { it.type }.sorted())
        assertEquals(before.tray, after.tray)
        assertEquals(before.score, after.score)
        assertEquals(before.usesLeft(Booster.SHUFFLE) - 1, after.usesLeft(Booster.SHUFFLE))
    }

    @Test
    fun `shuffle always changes even the smallest mixed board`() {
        repeat(50) { seed ->
            val tiles = listOf(SUN, SUN, SUN, MOON, MOON, MOON).mapIndexed { i, type -> tile(i, type, x = i * 2) }
            val engine = GameEngine(Level(seed, Board(6, 1, tiles)))
            engine.select(0, 1, 3, 4)
            val before = engine.state.board
            assertTrue(engine.shuffle())
            assertNotEquals(before, engine.state.board)
        }
    }

    @Test
    fun `shuffle makes a triple reachable`() {
        val engine = noTripleReady()
        assertTrue(HintFinder.findTriple(engine.state.board, engine.state.tray).isEmpty())
        assertTrue(engine.shuffle())
        assertTrue(HintFinder.findTriple(engine.state.board, engine.state.tray).isNotEmpty())
    }

    @Test
    fun `shuffle is refused when only one type is left or its uses are spent`() {
        val single = flat(*triples(SUN))
        assertFalse(single.shuffle())
        assertEquals(GameEngine.FREE_USES, single.state.usesLeft(Booster.SHUFFLE))

        val engine = eightTypes()
        repeat(GameEngine.FREE_USES) { assertTrue(engine.shuffle()) }
        assertFalse(engine.shuffle())
    }

    // Hint

    @Test
    fun `hint prefers the triple that needs the fewest tiles`() {
        val engine = flat(*triples(SUN, MOON))
        engine.select(3, 4)
        assertTrue(engine.hint())
        assertEquals(setOf(5), engine.state.hintedTileIds)
        assertEquals(GameEngine.FREE_USES - 1, engine.state.usesLeft(Booster.HINT))
    }

    @Test
    fun `hint never points at covered tiles`() {
        val engine = engine(
            List(3) { tile(it, SUN, layer = 0, x = it * 2) } + List(3) { tile(3 + it, MOON, layer = 1, x = it * 2) }
        )
        engine.hint()
        assertEquals(setOf(3, 4, 5), engine.state.hintedTileIds)
    }

    @Test
    fun `hint remains while followed and clears on another move`() {
        val engine = flat(*triples(SUN, MOON))
        engine.hint()
        assertFalse("a second hint is refused while one is showing", engine.hint())
        engine.selectTile(0)
        assertEquals(setOf(1, 2), engine.state.hintedTileIds)
        engine.selectTile(3)
        assertTrue(engine.state.hintedTileIds.isEmpty())
    }

    @Test
    fun `hint falls back to a safe tile when no triple is ready`() {
        val engine = noTripleReady()
        engine.selectTile(4)
        assertTrue(engine.hint())
        assertEquals("the other available moon", setOf(3), engine.state.hintedTileIds)
    }

    @Test
    fun `hint is refused, and not spent, when every selection would lose`() {
        val engine = eightTypes()
        engine.select(*oneOfEach(6))
        // One slot is left and every type in the tray still needs two tiles.
        assertFalse(engine.hint())
        assertEquals(GameEngine.FREE_USES, engine.state.usesLeft(Booster.HINT))
    }

    // Whole games

    @Test
    fun `same actions always give the same game`() {
        fun play() = GameEngine(LevelRepository.level(MIXED_LEVEL)).apply {
            val random = Random(7)
            repeat(60) { step ->
                state.board.availableTiles.randomOrNull(random)?.let { selectTile(it.id) }
                if (step % 5 == 0) shuffle()
                if (step % 7 == 0) undo()
            }
        }
        assertEquals(play().state, play().state)
    }

    @Test
    fun `random play never reaches an invalid state`() {
        val total = LevelRepository.level(MIXED_LEVEL).board.tiles.size
        repeat(300) { seed ->
            val random = Random(seed)
            val engine = GameEngine(LevelRepository.level(MIXED_LEVEL))
            repeat(150) {
                val before = engine.state
                val changed = when (random.nextInt(12)) {
                    0 -> engine.undo()
                    1 -> engine.shuffle()
                    2 -> engine.hint()
                    3 -> engine.selectTile(random.nextInt(total)) != REJECTED
                    else -> {
                        val ids = engine.state.hintedTileIds.ifEmpty { engine.state.board.availableTiles.map { it.id } }
                        ids.randomOrNull(random)?.let { engine.selectTile(it) != REJECTED } ?: false
                    }
                }
                val state = engine.state
                if (!changed) assertEquals(before, state)

                val matches = state.score / GameEngine.MATCH_SCORE
                assertEquals(total, state.board.tiles.size + state.tray.tiles.size + matches * Tray.MATCH_SIZE)
                assertTrue(state.tray.tiles.groupBy { it.type }.values.all { it.size < Tray.MATCH_SIZE })
                assertEquals(state.tray.isFull, state.status == GameStatus.LOST)
                assertEquals(state.board.tiles.isEmpty(), state.status == GameStatus.WON)
                val available = state.board.availableTiles.map { it.id }
                assertTrue(available.containsAll(state.hintedTileIds))
                val remaining = (state.board.tiles + state.tray.tiles).groupBy { it.type }
                assertTrue(remaining.values.all { it.size % Tray.MATCH_SIZE == 0 })
            }
        }
    }

    @Test
    fun `stars depend on the help used`() {
        fun win(help: GameEngine.() -> Unit) = flat(*triples(SUN, MOON)).run {
            help()
            while (state.isPlaying) selectTile(state.board.availableTiles.sortedBy { it.type }.first().id)
            state.stars
        }
        assertEquals(3, win { })
        assertEquals(2, win { hint() })
        assertEquals(2, win { repeat(3) { shuffle() } })
        assertEquals(1, win { repeat(3) { shuffle() }; hint() })
        assertEquals("a lost game has no stars", 0, eightTypes().apply { select(*oneOfEach(7)) }.state.stars)
    }

    @Test
    fun `a bought use works once and counts as help`() = Booster.values().forEach { booster ->
        val engine = GameEngine(LevelRepository.level(MIXED_LEVEL), usesPerBooster = 0)
        engine.selectTile(engine.state.board.availableTiles.first().id)
        assertTrue(engine.state.isUseful(booster))
        assertFalse(booster.name, engine.use(booster))

        engine.addUse(booster)
        assertEquals(0, engine.state.helpUsed)
        assertTrue(booster.name, engine.use(booster))
        assertEquals(1, engine.state.helpUsed)
        assertEquals(0, engine.state.usesLeft(booster))
        assertFalse(booster.name, engine.use(booster))
    }

    @Test
    fun `premium games start with more uses but the same board`() {
        val level = LevelRepository.level(MIXED_LEVEL)
        val premium = GameEngine(level, GameEngine.PREMIUM_USES).state
        Booster.values().forEach { assertEquals(GameEngine.PREMIUM_USES, premium.usesLeft(it)) }
        assertEquals(GameEngine(level).state.board, premium.board)
    }

    private companion object {
        /** A level with many tiles, layers and types. */
        const val MIXED_LEVEL = 40
    }
}
