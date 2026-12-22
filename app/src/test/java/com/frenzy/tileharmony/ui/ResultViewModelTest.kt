package com.frenzy.tileharmony.ui

import androidx.lifecycle.SavedStateHandle
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.progress.GameResult
import com.frenzy.tileharmony.progress.PlayerProgress
import com.frenzy.tileharmony.progress.ProgressRules
import com.frenzy.tileharmony.ui.result.ResultViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultViewModelTest {

    private fun viewModel(mode: GameMode, stars: Int): ResultViewModel {
        val summary = ProgressRules.record(PlayerProgress(), GameResult(mode, 1, stars, 500, 15)).second
        return ResultViewModel(SavedStateHandle(mapOf(ResultViewModel.EXTRA_SUMMARY to summary)))
    }

    @Test
    fun `message fits the result`() {
        assertEquals(R.string.result_lost_message, viewModel(GameMode.LEVEL, 0).message)
        assertEquals(R.string.result_lost_message, viewModel(GameMode.DAILY, 0).message)
        assertEquals(R.string.result_stars_message, viewModel(GameMode.LEVEL, 2).message)
        assertEquals(R.string.result_won_message, viewModel(GameMode.LEVEL, 3).message)
        assertEquals(R.string.result_daily_message, viewModel(GameMode.DAILY, 3).message)
    }

    @Test
    fun `only a won daily challenge cannot be played again`() {
        assertEquals(true, viewModel(GameMode.LEVEL, 3).canPlayAgain)
        assertEquals(true, viewModel(GameMode.DAILY, 0).canPlayAgain)
        assertEquals(false, viewModel(GameMode.DAILY, 3).canPlayAgain)
    }

    @Test
    fun `only a won level offers the next one`() {
        assertEquals(true, viewModel(GameMode.LEVEL, 1).hasNextLevel)
        assertEquals(false, viewModel(GameMode.LEVEL, 0).hasNextLevel)
        assertEquals(false, viewModel(GameMode.DAILY, 3).hasNextLevel)
    }
}
