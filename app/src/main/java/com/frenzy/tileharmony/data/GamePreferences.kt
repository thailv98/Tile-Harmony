package com.frenzy.tileharmony.data

import android.content.Context
import com.frenzy.tileharmony.model.GameSettings

/** Local persistence for settings and the best score. */
class GamePreferences(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var settings: GameSettings
        get() = GameSettings(
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true)
        )
        set(value) = prefs.edit()
            .putBoolean(KEY_SOUND, value.soundEnabled)
            .putBoolean(KEY_MUSIC, value.musicEnabled)
            .putBoolean(KEY_VIBRATION, value.vibrationEnabled)
            .apply()

    val bestScore: Int
        get() = prefs.getInt(KEY_BEST_SCORE, 0)

    /** Stores [score] if it beats the current best. */
    fun recordScore(score: Int) {
        if (score > bestScore) prefs.edit().putInt(KEY_BEST_SCORE, score).apply()
    }

    private companion object {
        const val FILE_NAME = "tile_harmony"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_MUSIC = "music_enabled"
        const val KEY_VIBRATION = "vibration_enabled"
        const val KEY_BEST_SCORE = "best_score"
    }
}
