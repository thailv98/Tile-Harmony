package com.frenzy.tileharmony.ui.result

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.progress.GameSummary

/** Presents a finished game, which the game screen has already recorded. */
class ResultViewModel(handle: SavedStateHandle) : ViewModel() {

    val summary: GameSummary = requireNotNull(handle[EXTRA_SUMMARY]) { "Result opened without a summary" }

    val result = summary.result
    val won: Boolean = result.won
    val isDaily: Boolean = result.mode == GameMode.DAILY
    val hasNextLevel: Boolean = summary.nextLevel != null

    /** A completed daily challenge is over for the day. */
    val canPlayAgain: Boolean = !(isDaily && won)

    @StringRes
    val message: Int = when {
        !won -> R.string.result_lost_message
        isDaily -> R.string.result_daily_message
        result.stars == 3 -> R.string.result_won_message
        else -> R.string.result_stars_message
    }

    companion object {
        const val EXTRA_SUMMARY = "summary"
    }
}
