package com.frenzy.tileharmony.progress

import com.frenzy.tileharmony.data.LevelRepository
import com.frenzy.tileharmony.model.GameMode

/** Decides what a finished game is worth. Pure functions, without storage or Android. */
object ProgressRules {

    const val COINS_FIRST_CLEAR = 20
    const val COINS_PER_NEW_STAR = 10
    const val COINS_DAILY = 50
    const val PREMIUM_COIN_FACTOR = 2

    /** Price of one more use of a booster in the current game. */
    const val EXTRA_USE_PRICE = 30

    /** Returns the updated progress and what to show the player. */
    fun record(before: PlayerProgress, result: GameResult): Pair<PlayerProgress, GameSummary> {
        val winStreak = if (result.won) before.winStreak + 1 else 0
        val played = before.copy(
            bestScore = maxOf(before.bestScore, result.score),
            gamesPlayed = before.gamesPlayed + 1,
            gamesWon = before.gamesWon + if (result.won) 1 else 0,
            winStreak = winStreak,
            bestWinStreak = maxOf(before.bestWinStreak, winStreak),
            tilesMatched = before.tilesMatched + result.tilesMatched
        )
        val rewarded = when {
            !result.won -> played
            result.mode == GameMode.DAILY -> completeDaily(played, result.number)
            else -> completeLevel(played, result.number, result.stars)
        }
        val unlocked = Achievement.values().filter { it !in before.achievements && it.isReachedIn(rewarded) }
        val after = rewarded.copy(
            coins = rewarded.coins + unlocked.sumOf { it.coins },
            achievements = before.achievements + unlocked
        )
        return after to GameSummary(
            result = result,
            bestScore = after.bestScore,
            coinsEarned = rewarded.coins - before.coins,
            totalCoins = after.coins,
            newAchievements = unlocked,
            nextLevel = (result.number + 1).takeIf {
                result.won && result.mode == GameMode.LEVEL && it <= LevelRepository.LEVEL_COUNT
            }
        )
    }

    /** Pays for the first clear and for every star beyond the previous best, so replays can't farm. */
    private fun completeLevel(progress: PlayerProgress, level: Int, stars: Int): PlayerProgress {
        if (!progress.isUnlocked(level)) return progress
        val previous = progress.starsOf(level)
        val best = maxOf(previous, stars)
        val firstClear = if (previous == 0) COINS_FIRST_CLEAR else 0
        return progress.copy(
            levelStars = progress.levelStars.take(level - 1) + best + progress.levelStars.drop(level),
            coins = progress.coins + reward(firstClear + (best - previous) * COINS_PER_NEW_STAR, progress)
        )
    }

    /** Pays once per day. */
    private fun completeDaily(progress: PlayerProgress, day: Int): PlayerProgress {
        if (day in progress.dailyDays) return progress
        return progress.copy(dailyDays = progress.dailyDays + day, coins = progress.coins + dailyReward(progress))
    }

    /** What completing a daily challenge pays this player. */
    fun dailyReward(progress: PlayerProgress): Int = reward(COINS_DAILY, progress)

    /** Premium players earn more by playing; achievements pay everyone the same. */
    private fun reward(coins: Int, progress: PlayerProgress): Int =
        if (progress.premium) coins * PREMIUM_COIN_FACTOR else coins
}
