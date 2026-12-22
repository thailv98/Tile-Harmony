package com.frenzy.tileharmony.ui.result

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.databinding.ActivityResultBinding
import com.frenzy.tileharmony.model.GameOutcome
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.game.GameActivity

class ResultActivity : AppCompatActivity() {

    private val viewModel: ResultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.viewModel = viewModel

        if (viewModel.won && savedInstanceState == null) popInStars(binding)

        binding.btnPlayAgain.setOnClickListener {
            startActivity(GameActivity.newIntent(this))
            finish()
        }
        // The game screen finished itself, so Home is directly underneath.
        binding.btnHome.setOnClickListener { finish() }
    }

    private fun popInStars(binding: ActivityResultBinding) {
        listOf(binding.starLeft, binding.starMiddle, binding.starRight).forEachIndexed { index, star ->
            star.scaleX = 0f
            star.scaleY = 0f
            star.animate().scaleX(1f).scaleY(1f)
                .setInterpolator(OvershootInterpolator())
                .setStartDelay(STAR_FIRST_DELAY_MS + index * STAR_STAGGER_MS).setDuration(STAR_POP_MS)
        }
    }

    companion object {
        private const val STAR_FIRST_DELAY_MS = 250L
        private const val STAR_STAGGER_MS = 160L
        private const val STAR_POP_MS = 380L

        fun newIntent(context: Context, outcome: GameOutcome, score: Int): Intent =
            Intent(context, ResultActivity::class.java)
                .putExtra(ResultViewModel.EXTRA_OUTCOME, outcome.name)
                .putExtra(ResultViewModel.EXTRA_SCORE, score)
    }
}
