package com.frenzy.tileharmony.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.frenzy.tileharmony.data.GamePreferences
import com.frenzy.tileharmony.model.GameSettings

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = GamePreferences(application)

    private val _settings = MutableLiveData(preferences.settings)
    val settings: LiveData<GameSettings> = _settings

    fun setSoundEnabled(enabled: Boolean) = update { it.copy(soundEnabled = enabled) }

    fun setMusicEnabled(enabled: Boolean) = update { it.copy(musicEnabled = enabled) }

    fun setVibrationEnabled(enabled: Boolean) = update { it.copy(vibrationEnabled = enabled) }

    private fun update(change: (GameSettings) -> GameSettings) {
        val current = preferences.settings
        val updated = change(current)
        if (updated == current) return
        preferences.settings = updated
        _settings.value = updated
    }
}
