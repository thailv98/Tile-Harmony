package com.frenzy.tileharmony.ui.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.databinding.ActivityHomeBinding
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.ui.achievements.AchievementsActivity
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap
import com.frenzy.tileharmony.ui.game.GameActivity
import com.frenzy.tileharmony.ui.levels.LevelsActivity
import com.frenzy.tileharmony.ui.settings.SettingsActivity
import com.frenzy.tileharmony.ui.shop.ShopActivity

class HomeActivity : AppCompatActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.content)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        binding.btnPlay.onTap { play() }
        binding.btnDaily.onTap { playDaily() }
        binding.btnLevels.onTap { startActivity(LevelsActivity.newIntent(this)) }
        binding.btnAchievements.onTap { startActivity(AchievementsActivity.newIntent(this)) }
        binding.btnSettings.onTap { startActivity(SettingsActivity.newIntent(this)) }
        binding.btnShop.onTap { startActivity(ShopActivity.newIntent(this)) }

        if (savedInstanceState == null) {
            binding.hero.scaleX = 0.7f
            binding.hero.scaleY = 0.7f
            binding.hero.animate().scaleX(1f).scaleY(1f)
                .setInterpolator(OvershootInterpolator()).setDuration(HERO_ENTRANCE_MS)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDay()
        app.purchases.sync()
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
        private const val HERO_ENTRANCE_MS = 450L

        /** Returns to the home screen that is already open, closing everything above it. */
        fun newIntent(context: Context): Intent = Intent(context, HomeActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
