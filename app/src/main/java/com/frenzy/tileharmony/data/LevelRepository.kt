package com.frenzy.tileharmony.data

import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.model.Level
import kotlin.random.Random

/** Source of boards: the numbered levels and one challenge per day. Works entirely offline. */
object LevelRepository {

    val LEVEL_COUNT = LevelCatalog.LEVELS.size

    /** Layouts used for daily challenges: varied, but neither trivial nor the hardest. */
    private val DAILY_LAYOUTS = LevelCatalog.LEVELS.subList(20, 45)
    private const val DAILY_TYPES = 9
    private const val DAILY_SEED_OFFSET = 1_000_000

    fun level(number: Int): Level = Level(number, generateLevel(number).board)

    /** The challenge of [day], counted in days since 1970. The same day always gives the same board. */
    fun daily(day: Int): Level = Level(day, generateDaily(day).board, GameMode.DAILY)

    internal fun generateLevel(number: Int): GeneratedBoard {
        require(number in 1..LEVEL_COUNT) { "There is no level $number" }
        return BoardGenerator.generate(LevelCatalog.LEVELS[number - 1], seed = number)
    }

    internal fun generateDaily(day: Int): GeneratedBoard {
        val seed = DAILY_SEED_OFFSET + day
        val config = DAILY_LAYOUTS.random(Random(seed)).copy(types = DAILY_TYPES)
        return BoardGenerator.generate(config, seed)
    }
}
