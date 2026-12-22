package com.frenzy.tileharmony.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.BuildConfig
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.databinding.ActivitySettingsBinding
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap

class SettingsActivity : AppCompatActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        viewModel.settings.observe(this) { app.audio.onSettingsChanged() }
        binding.tvVersion.text = getString(R.string.version_format, BuildConfig.VERSION_NAME)
        binding.btnBack.onTap { finish() }
    }

    companion object {
        fun newIntent(context: Context) = Intent(context, SettingsActivity::class.java)
    }
}
