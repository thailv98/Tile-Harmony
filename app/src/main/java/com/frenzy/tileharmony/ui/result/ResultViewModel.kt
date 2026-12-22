package com.frenzy.tileharmony.ui.result

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.frenzy.tileharmony.data.GamePreferences
import com.frenzy.tileharmony.model.GameOutcome

/** Reads the finished game from the launching intent's extras and records its score. */
class ResultViewModel(application: Application, handle: SavedStateHandle) : AndroidViewModel(application) {

    private val preferences = GamePreferences(application)

    val won: Boolean = handle.get<String>(EXTRA_OUTCOME) == GameOutcome.WON.name
    val score: Int = handle[EXTRA_SCORE] ?: 0
    val bestScore: Int

    init {
        preferences.recordScore(score)
        bestScore = preferences.bestScore
    }

    companion object {
        const val EXTRA_OUTCOME = "outcome"
        const val EXTRA_SCORE = "score"
    }
}
