package com.frenzy.tileharmony.ui.common

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.frenzy.tileharmony.data.ProgressRepository
import com.frenzy.tileharmony.progress.PlayerProgress
import kotlinx.coroutines.launch

/** Exposes the player's saved progress; it is null until it has been loaded. */
open class ProgressViewModel(application: Application) : AndroidViewModel(application) {

    protected val progressRepository = ProgressRepository(application)

    private val _progress = MutableLiveData<PlayerProgress>()
    val progress: LiveData<PlayerProgress> = _progress

    init {
        viewModelScope.launch { progressRepository.progress.collect { _progress.value = it } }
    }
}
