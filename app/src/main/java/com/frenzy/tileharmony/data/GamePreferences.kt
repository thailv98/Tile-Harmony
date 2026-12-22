package com.frenzy.tileharmony.data

import android.content.Context
import com.frenzy.tileharmony.model.GameSettings

/** Local persistence for settings. Progress is kept in [ProgressRepository]. */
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

    companion object {
        internal const val FILE_NAME = "tile_harmony"

        /** Written by earlier versions; now only read to move the value to [ProgressRepository]. */
        internal const val KEY_BEST_SCORE = "best_score"

        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
    }
}
