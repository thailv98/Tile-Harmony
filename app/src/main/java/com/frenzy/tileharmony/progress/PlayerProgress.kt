package com.frenzy.tileharmony.progress

import com.frenzy.tileharmony.data.LevelRepository

/** Everything the player has achieved so far. */
data class PlayerProgress(
    /** Best stars (1 to 3) of each completed level. Levels unlock in order, so there are no gaps. */
    val levelStars: List<Int> = emptyList(),
    val coins: Int = 0,
    val bestScore: Int = 0,
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val winStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val tilesMatched: Int = 0,
    /** Days whose challenge was completed, counted in days since 1970. */
    val dailyDays: Set<Int> = emptySet(),
    val achievements: Set<Achievement> = emptySet(),
    /** Bought in the shop. Kept here so that it also works offline. */
    val premium: Boolean = false
) {
    val levelsCompleted: Int
        get() = levelStars.size

    val allLevelsCompleted: Boolean
        get() = levelsCompleted == LevelRepository.LEVEL_COUNT

    /** The level to play next; the last one once everything is completed. */
    val currentLevel: Int
        get() = (levelsCompleted + 1).coerceAtMost(LevelRepository.LEVEL_COUNT)

    val totalStars: Int
        get() = levelStars.sum()

    fun isUnlocked(level: Int): Boolean = level in 1..currentLevel

    /** Best stars of [level], or 0 if it is not completed. */
    fun starsOf(level: Int): Int = levelStars.getOrElse(level - 1) { 0 }

    /** Days in a row with a completed challenge, up to [today]. Today may still be open. */
    fun dailyStreak(today: Int): Int {
        val last = if (today in dailyDays) today else today - 1
        return generateSequence(last) { it - 1 }.takeWhile { it in dailyDays }.count()
    }
}
