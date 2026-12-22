package com.frenzy.tileharmony.ui.home

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.databinding.ActivityHomeBinding
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.game.GameActivity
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

        binding.btnPlay.setOnClickListener { startActivity(GameActivity.newIntent(this)) }
        binding.btnSettings.setOnClickListener { startActivity(SettingsActivity.newIntent(this)) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }
}
