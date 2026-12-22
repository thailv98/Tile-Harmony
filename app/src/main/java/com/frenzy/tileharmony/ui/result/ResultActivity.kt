package com.frenzy.tileharmony.ui.result

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.audio.Sound
import com.frenzy.tileharmony.databinding.ActivityResultBinding
import com.frenzy.tileharmony.databinding.ItemUnlockedAchievementBinding
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.progress.GameSummary
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap
import com.frenzy.tileharmony.ui.game.GameActivity
import com.frenzy.tileharmony.ui.home.HomeActivity

class ResultActivity : AppCompatActivity() {

    private val viewModel: ResultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.viewModel = viewModel

        val animate = savedInstanceState == null
        if (viewModel.won && animate) {
            listOf(binding.starLeft, binding.starMiddle, binding.starRight).forEachIndexed(::popIn)
        }
        if (animate) riseIn(binding.rewards)
        if (animate && viewModel.summary.newAchievements.isNotEmpty()) {
            binding.root.postDelayed({ app.audio.play(Sound.REWARD) }, POP_FIRST_DELAY_MS + STAR_COUNT * POP_STAGGER_MS)
        }
        viewModel.summary.newAchievements.forEachIndexed { index, achievement ->
            val item = ItemUnlockedAchievementBinding.inflate(layoutInflater, binding.achievements, true)
            item.icon.setImageResource(achievement.goal.icon)
            item.tvTitle.setText(achievement.title)
            item.tvCoins.text = getString(R.string.coins_gain, achievement.coins)
            // After the three stars.
            if (animate) popIn(STAR_COUNT + index, item.root)
        }

        binding.btnNext.onTap { viewModel.summary.nextLevel?.let { play(GameMode.LEVEL, it) } }
        binding.btnPlayAgain.onTap { play(viewModel.result.mode, viewModel.result.number) }
        binding.btnHome.onTap { startActivity(HomeActivity.newIntent(this)) }
    }

    private fun play(mode: GameMode, number: Int) {
        startActivity(GameActivity.newIntent(this, mode, number))
        finish()
    }

    /** Pops [view] in; a higher [order] starts later. */
    private fun popIn(order: Int, view: View) {
        view.scaleX = 0f
        view.scaleY = 0f
        view.animate().scaleX(1f).scaleY(1f)
            .setInterpolator(OvershootInterpolator())
            .setStartDelay(POP_FIRST_DELAY_MS + order * POP_STAGGER_MS).setDuration(POP_MS)
    }

    private fun riseIn(view: View) {
        view.alpha = 0f
        view.translationY = resources.getDimension(R.dimen.rise_distance)
        view.animate().alpha(1f).translationY(0f).setStartDelay(RISE_DELAY_MS).setDuration(POP_MS)
    }

    companion object {
        private const val RISE_DELAY_MS = 150L
        private const val STAR_COUNT = 3
        private const val POP_FIRST_DELAY_MS = 250L
        private const val POP_STAGGER_MS = 160L
        private const val POP_MS = 380L

        fun newIntent(context: Context, summary: GameSummary): Intent =
            Intent(context, ResultActivity::class.java).putExtra(ResultViewModel.EXTRA_SUMMARY, summary)
    }
}
