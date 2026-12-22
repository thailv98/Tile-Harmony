package com.frenzy.tileharmony.ui.game

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.frenzy.tileharmony.BuildConfig
import com.frenzy.tileharmony.databinding.ActivityGameBinding
import com.frenzy.tileharmony.databinding.DialogPauseBinding
import com.frenzy.tileharmony.model.GameOutcome
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.result.ResultActivity

class GameActivity : AppCompatActivity() {

    private val viewModel: GameViewModel by viewModels()
    private var pauseDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        binding.btnPause.setOnClickListener { showPauseDialog() }
        onBackPressedDispatcher.addCallback(this) { showPauseDialog() }
    }

    override fun onDestroy() {
        pauseDialog?.dismiss()
        super.onDestroy()
    }

    private fun showPauseDialog() {
        if (pauseDialog?.isShowing == true) return
        val content = DialogPauseBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this).setView(content.root).create()
        content.btnResume.setOnClickListener { dialog.dismiss() }
        content.btnEndGame.setOnClickListener { openResult(GameOutcome.LOST) }
        content.btnHome.setOnClickListener { finish() }
        // There are no win rules yet, so debug builds get a shortcut to the win screen.
        content.btnPreviewWin.visibility = if (BuildConfig.DEBUG) View.VISIBLE else View.GONE
        content.btnPreviewWin.setOnClickListener { openResult(GameOutcome.WON) }
        dialog.show()
        pauseDialog = dialog
    }

    private fun openResult(outcome: GameOutcome) {
        startActivity(ResultActivity.newIntent(this, outcome, viewModel.state.value?.score ?: 0))
        finish()
    }

    companion object {
        fun newIntent(context: Context) = Intent(context, GameActivity::class.java)
    }
}
