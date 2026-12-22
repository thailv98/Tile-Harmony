package com.frenzy.tileharmony.ui.achievements

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.databinding.ActivityAchievementsBinding
import com.frenzy.tileharmony.databinding.HeaderStatisticsBinding
import com.frenzy.tileharmony.ui.common.ProgressViewModel
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap

/** The player's statistics and achievements. */
class AchievementsActivity : AppCompatActivity() {

    private val viewModel: ProgressViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityAchievementsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        val header = HeaderStatisticsBinding.inflate(layoutInflater, binding.list, false)
        header.lifecycleOwner = this
        header.viewModel = viewModel
        binding.list.addHeaderView(header.root, null, false)
        val adapter = AchievementAdapter()
        binding.list.adapter = adapter
        viewModel.progress.observe(this) { adapter.progress = it }
        binding.btnBack.onTap { finish() }
    }

    companion object {
        fun newIntent(context: Context) = Intent(context, AchievementsActivity::class.java)
    }
}
