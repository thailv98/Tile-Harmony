package com.frenzy.tileharmony.ui.levels

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.audio.Sound
import com.frenzy.tileharmony.databinding.ActivityLevelsBinding
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.ui.common.ProgressViewModel
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap
import com.frenzy.tileharmony.ui.game.GameActivity

class LevelsActivity : AppCompatActivity() {

    private val viewModel: ProgressViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityLevelsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        val adapter = LevelAdapter()
        binding.levelGrid.adapter = adapter
        binding.levelGrid.setOnItemClickListener { _, _, position, _ ->
            app.audio.play(Sound.TAP)
            startActivity(GameActivity.newIntent(this, GameMode.LEVEL, adapter.getItem(position)))
        }
        var scrolled = savedInstanceState != null
        viewModel.progress.observe(this) { progress ->
            adapter.progress = progress
            if (!scrolled) binding.levelGrid.setSelection(progress.currentLevel - 1)
            scrolled = true
        }
        binding.btnBack.onTap { finish() }
    }

    companion object {
        fun newIntent(context: Context) = Intent(context, LevelsActivity::class.java)
    }
}
