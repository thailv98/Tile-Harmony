package com.frenzy.tileharmony.progress

import com.frenzy.tileharmony.model.GameMode
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressRulesTest {

    private fun level(number: Int, stars: Int = 3, score: Int = 500, tiles: Int = 15) =
        GameResult(GameMode.LEVEL, number, stars, score, tiles)

    private fun daily(day: Int, stars: Int = 3) = GameResult(GameMode.DAILY, day, stars, 2000, 60)

    private fun play(vararg results: GameResult, from: PlayerProgress = PlayerProgress()) =
        results.fold(from) { progress, result -> ProgressRules.record(progress, result).first }

    // Levels

    @Test
    fun `only the first level is unlocked at the start`() {
        val progress = PlayerProgress()
        assertEquals(listOf(1), (0..61).filter(progress::isUnlocked))
        assertEquals(1, progress.currentLevel)
    }

    @Test
    fun `levels unlock one at a time up to the last`() {
        var progress = PlayerProgress()
        (1..60).forEach { number ->
            assertEquals((1..number).toList(), (0..61).filter(progress::isUnlocked))
            progress = play(level(number), from = progress)
            assertEquals(number, progress.levelsCompleted)
        }
        assertTrue(progress.allLevelsCompleted)
        assertEquals(60, progress.currentLevel)
        assertFalse(progress.isUnlocked(61))
    }

    @Test
    fun `losing unlocks and pays nothing`() {
        val (progress, summary) = ProgressRules.record(PlayerProgress(), level(1, stars = 0))
        assertEquals(0, progress.levelsCompleted)
        assertEquals(0, progress.coins)
        assertNull(summary.nextLevel)
        assertEquals(1, progress.gamesPlayed)
        assertEquals(15, progress.tilesMatched)
    }

    @Test
    fun `a locked level cannot be completed`() {
        assertEquals(emptyList<Int>(), play(level(2)).levelStars)
    }

    @Test
    fun `replaying keeps the best stars and pays only for new ones`() {
        val first = play(level(1, stars = 1))
        val (better, summary) = ProgressRules.record(first, level(1, stars = 3))
        assertEquals(listOf(3), better.levelStars)
        assertEquals(2 * ProgressRules.COINS_PER_NEW_STAR, summary.coinsEarned)

        val (worse, nothing) = ProgressRules.record(better, level(1, stars = 2))
        assertEquals(listOf(3), worse.levelStars)
        assertEquals(0, nothing.coinsEarned)
    }

    @Test
    fun `replaying an old level leaves later ones alone`() {
        val progress = play(level(1, 1), level(2, 2), level(3, 1), level(2, 3))
        assertEquals(listOf(1, 3, 1), progress.levelStars)
    }

    @Test
    fun `summary offers the next level except after the last`() {
        assertEquals(2, ProgressRules.record(PlayerProgress(), level(1)).second.nextLevel)
        val almostDone = PlayerProgress(levelStars = List(59) { 1 })
        assertNull(ProgressRules.record(almostDone, level(60)).second.nextLevel)
    }

    @Test
    fun `coins in the summary add up to the balance`() {
        val before = PlayerProgress(coins = 5)
        val (after, summary) = ProgressRules.record(before, level(1))
        assertEquals(ProgressRules.COINS_FIRST_CLEAR + 3 * ProgressRules.COINS_PER_NEW_STAR, summary.coinsEarned)
        assertEquals(before.coins + summary.coinsEarned + summary.newAchievements.sumOf { it.coins }, after.coins)
        assertEquals(after.coins, summary.totalCoins)
    }

    @Test
    fun `premium doubles coins for playing but changes nothing else`() {
        val (free, freeSummary) = ProgressRules.record(PlayerProgress(), level(1))
        val (premium, premiumSummary) = ProgressRules.record(PlayerProgress(premium = true), level(1))
        assertEquals(2 * freeSummary.coinsEarned, premiumSummary.coinsEarned)
        assertEquals(free, premium.copy(premium = false, coins = free.coins))

        val daily = ProgressRules.record(PlayerProgress(premium = true), daily(100)).second
        assertEquals(2 * ProgressRules.COINS_DAILY, daily.coinsEarned)
    }

    // Statistics

    @Test
    fun `a loss ends the win streak but not the record`() {
        val progress = play(level(1), level(2), daily(1), level(3, stars = 0), level(3))
        assertEquals(1, progress.winStreak)
        assertEquals(3, progress.bestWinStreak)
        assertEquals(4, progress.gamesWon)
        assertEquals(5, progress.gamesPlayed)
    }

    // Daily challenge

    @Test
    fun `daily challenge pays once a day and does not touch levels`() {
        val (first, summary) = ProgressRules.record(PlayerProgress(), daily(100))
        assertEquals(ProgressRules.COINS_DAILY, summary.coinsEarned)
        assertEquals(setOf(100), first.dailyDays)
        assertEquals(0, first.levelsCompleted)
        assertNull(summary.nextLevel)

        assertEquals(0, ProgressRules.record(first, daily(100)).second.coinsEarned)
        assertEquals(ProgressRules.COINS_DAILY, ProgressRules.record(first, daily(101)).second.coinsEarned)
    }

    @Test
    fun `losing the daily challenge leaves it open`() {
        val lost = play(daily(100, stars = 0))
        assertTrue(lost.dailyDays.isEmpty())
        assertEquals(ProgressRules.COINS_DAILY, ProgressRules.record(lost, daily(100)).second.coinsEarned)
    }

    @Test
    fun `daily streak counts days in a row and survives an open today`() {
        val progress = PlayerProgress(dailyDays = setOf(5, 7, 8, 9))
        assertEquals(3, progress.dailyStreak(today = 9))
        assertEquals(3, progress.dailyStreak(today = 10))
        assertEquals(0, progress.dailyStreak(today = 11))
    }

    @Test
    fun `a new day starts at local midnight`() {
        val hanoi = TimeZone.getTimeZone("GMT+7")
        val newYork = TimeZone.getTimeZone("GMT-5")
        val midnightInHanoi = 20_000L * DAY_MS - 7 * HOUR_MS
        assertEquals(19_999, DailyChallenge.dayOf(midnightInHanoi - 1, hanoi))
        assertEquals(20_000, DailyChallenge.dayOf(midnightInHanoi, hanoi))
        assertEquals(20_000, DailyChallenge.dayOf(midnightInHanoi + DAY_MS - 1, hanoi))
        assertEquals(19_999, DailyChallenge.dayOf(midnightInHanoi, newYork))
    }

    // Achievements

    @Test
    fun `each achievement unlocks exactly when its target is reached`() {
        fun progressWith(goal: AchievementGoal, value: Int) = when (goal) {
            AchievementGoal.LEVELS -> PlayerProgress(levelStars = List(value) { 1 })
            AchievementGoal.WIN_STREAK -> PlayerProgress(bestWinStreak = value)
            AchievementGoal.DAILY -> PlayerProgress(dailyDays = (1..value).toSet())
            AchievementGoal.TILES -> PlayerProgress(tilesMatched = value)
            AchievementGoal.STARS ->
                PlayerProgress(levelStars = List(value / 3) { 3 } + listOf(value % 3).filter { it > 0 })
            AchievementGoal.PERFECT -> PlayerProgress(levelStars = List(value) { 3 })
            AchievementGoal.GAMES -> PlayerProgress(gamesPlayed = value)
        }
        Achievement.values().forEach {
            assertFalse(it.name, it.isReachedIn(progressWith(it.goal, it.target - 1)))
            assertTrue(it.name, it.isReachedIn(progressWith(it.goal, it.target)))
        }
    }

    @Test
    fun `an achievement is announced and paid once`() {
        val (first, summary) = ProgressRules.record(PlayerProgress(), level(1))
        assertEquals(listOf(Achievement.LEVELS_1, Achievement.PERFECT_1), summary.newAchievements)
        val (second, next) = ProgressRules.record(first, level(2))
        assertTrue(next.newAchievements.isEmpty())
        assertEquals(first.achievements, second.achievements)
    }

    @Test
    fun `a lost game can still unlock achievements for tiles`() {
        val before = PlayerProgress(tilesMatched = 290)
        val summary = ProgressRules.record(before, level(1, stars = 0, tiles = 12)).second
        assertEquals(listOf(Achievement.TILES_300), summary.newAchievements)
    }

    @Test
    fun `playing everything perfectly unlocks every achievement`() {
        val levels = (1..60).map { level(it, tiles = 66) }
        val days = (1..30).map { daily(it) }
        val progress = play(*(levels + days).toTypedArray())
        assertEquals(Achievement.values().toSet(), progress.achievements)
        val expected = 60 * 50 + 30 * ProgressRules.COINS_DAILY + Achievement.values().sumOf { it.coins }
        assertEquals(expected, progress.coins)
    }

    private companion object {
        const val HOUR_MS = 3_600_000L
        const val DAY_MS = 24 * HOUR_MS
    }
}
