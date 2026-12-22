package com.frenzy.tileharmony.progress

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.frenzy.tileharmony.R

/** What an achievement counts. [description] takes the target as its argument. */
enum class AchievementGoal(
    @DrawableRes val icon: Int,
    @StringRes val description: Int,
    val valueOf: (PlayerProgress) -> Int
) {
    LEVELS(R.drawable.tile_mountain, R.string.goal_levels, { it.levelsCompleted }),
    WIN_STREAK(R.drawable.tile_sun, R.string.goal_win_streak, { it.bestWinStreak }),
    DAILY(R.drawable.tile_moon, R.string.goal_daily, { it.dailyDays.size }),
    TILES(R.drawable.tile_lotus, R.string.goal_tiles, { it.tilesMatched }),
    STARS(R.drawable.tile_star, R.string.goal_stars, { it.totalStars }),
    PERFECT(R.drawable.tile_heart, R.string.goal_perfect, { p -> p.levelStars.count { it == 3 } }),
    GAMES(R.drawable.tile_bell, R.string.goal_games, { it.gamesPlayed })
}

/** Saved by name, so entries must not be renamed. */
enum class Achievement(
    val goal: AchievementGoal,
    val target: Int,
    val coins: Int,
    @StringRes val title: Int
) {
    LEVELS_1(AchievementGoal.LEVELS, 1, 10, R.string.achievement_levels_1),
    LEVELS_10(AchievementGoal.LEVELS, 10, 50, R.string.achievement_levels_10),
    LEVELS_30(AchievementGoal.LEVELS, 30, 100, R.string.achievement_levels_30),
    LEVELS_60(AchievementGoal.LEVELS, 60, 300, R.string.achievement_levels_60),
    STREAK_3(AchievementGoal.WIN_STREAK, 3, 20, R.string.achievement_streak_3),
    STREAK_10(AchievementGoal.WIN_STREAK, 10, 100, R.string.achievement_streak_10),
    DAILY_1(AchievementGoal.DAILY, 1, 20, R.string.achievement_daily_1),
    DAILY_7(AchievementGoal.DAILY, 7, 70, R.string.achievement_daily_7),
    DAILY_30(AchievementGoal.DAILY, 30, 200, R.string.achievement_daily_30),
    TILES_300(AchievementGoal.TILES, 300, 30, R.string.achievement_tiles_300),
    TILES_1500(AchievementGoal.TILES, 1500, 80, R.string.achievement_tiles_1500),
    TILES_5000(AchievementGoal.TILES, 5000, 200, R.string.achievement_tiles_5000),
    PERFECT_1(AchievementGoal.PERFECT, 1, 10, R.string.achievement_perfect_1),
    PERFECT_20(AchievementGoal.PERFECT, 20, 100, R.string.achievement_perfect_20),
    STARS_90(AchievementGoal.STARS, 90, 100, R.string.achievement_stars_90),
    STARS_180(AchievementGoal.STARS, 180, 300, R.string.achievement_stars_180),
    GAMES_50(AchievementGoal.GAMES, 50, 50, R.string.achievement_games_50);

    /** Progress towards [target], never more than it. */
    fun progressIn(progress: PlayerProgress): Int = goal.valueOf(progress).coerceAtMost(target)

    fun isReachedIn(progress: PlayerProgress): Boolean = progressIn(progress) == target
}
