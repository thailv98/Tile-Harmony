package com.frenzy.tileharmony.ui.home

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import com.frenzy.tileharmony.progress.DailyChallenge
import com.frenzy.tileharmony.progress.ProgressRules
import com.frenzy.tileharmony.ui.common.ProgressViewModel

class HomeViewModel(application: Application) : ProgressViewModel(application) {

    val dailyReward: LiveData<Int> = progress.map(ProgressRules::dailyReward)

    private val _today = MutableLiveData(DailyChallenge.dayOf())

    /** The day whose challenge is on offer. */
    val today: LiveData<Int> = _today

    /** Moves on to the next challenge if the day has changed. */
    fun refreshDay() {
        val day = DailyChallenge.dayOf()
        if (day != _today.value) _today.value = day
    }
}
