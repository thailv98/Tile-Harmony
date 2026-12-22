package com.frenzy.tileharmony.ui.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.databinding.ActivityHomeBinding
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.ui.achievements.AchievementsActivity
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.game.GameActivity
import com.frenzy.tileharmony.ui.levels.LevelsActivity
import com.frenzy.tileharmony.ui.settings.SettingsActivity

class HomeActivity : AppCompatActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.content)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        binding.btnPlay.setOnClickListener { play() }
        binding.btnDaily.setOnClickListener { playDaily() }
        binding.btnLevels.setOnClickListener { startActivity(LevelsActivity.newIntent(this)) }
        binding.btnAchievements.setOnClickListener { startActivity(AchievementsActivity.newIntent(this)) }
        binding.btnSettings.setOnClickListener { startActivity(SettingsActivity.newIntent(this)) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDay()
    }

    private fun play() {
        val progress = viewModel.progress.value ?: return
        startActivity(
            if (progress.allLevelsCompleted) LevelsActivity.newIntent(this)
            else GameActivity.newIntent(this, GameMode.LEVEL, progress.currentLevel)
        )
    }

    private fun playDaily() {
        // The day may have changed while this screen was open.
        viewModel.refreshDay()
        val day = viewModel.today.value ?: return
        if (viewModel.progress.value?.dailyDays?.contains(day) != false) return
        startActivity(GameActivity.newIntent(this, GameMode.DAILY, day))
    }

    companion object {
        /** Returns to the home screen that is already open, closing everything above it. */
        fun newIntent(context: Context): Intent = Intent(context, HomeActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
