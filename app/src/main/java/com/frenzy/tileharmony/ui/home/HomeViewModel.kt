package com.frenzy.tileharmony.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.frenzy.tileharmony.data.GamePreferences

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = GamePreferences(application)

    private val _bestScore = MutableLiveData(preferences.bestScore)
    val bestScore: LiveData<Int> = _bestScore

    /** Re-reads the best score, which may have changed while another screen was open. */
    fun refresh() {
        _bestScore.value = preferences.bestScore
    }
}
