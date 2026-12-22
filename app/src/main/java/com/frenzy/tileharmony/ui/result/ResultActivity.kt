package com.frenzy.tileharmony.ui.result

import android.content.Context
import android.content.Intent
import android.os.Bundle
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

        binding.btnPlayAgain.setOnClickListener {
            startActivity(GameActivity.newIntent(this))
            finish()
        }
        // The game screen finished itself, so Home is directly underneath.
        binding.btnHome.setOnClickListener { finish() }
    }

    companion object {
        fun newIntent(context: Context, outcome: GameOutcome, score: Int): Intent =
            Intent(context, ResultActivity::class.java)
                .putExtra(ResultViewModel.EXTRA_OUTCOME, outcome.name)
                .putExtra(ResultViewModel.EXTRA_SCORE, score)
    }
}
