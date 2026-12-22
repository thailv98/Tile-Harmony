package com.frenzy.tileharmony.ui.game

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.databinding.ActivityGameBinding
import com.frenzy.tileharmony.databinding.DialogPauseBinding
import com.frenzy.tileharmony.engine.GameStatus
import com.frenzy.tileharmony.engine.SelectResult
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.home.HomeActivity
import com.frenzy.tileharmony.ui.result.ResultActivity

class GameActivity : AppCompatActivity() {

    private val viewModel: GameViewModel by viewModels()
    private lateinit var binding: ActivityGameBinding
    private var pauseDialog: AlertDialog? = null
    private val showResult = Runnable { openResult() }

    private val status: GameStatus
        get() = viewModel.state.value!!.game.status

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.tileBoard.isHapticFeedbackEnabled = viewModel.settings.vibrationEnabled
        binding.tileBoard.isSoundEffectsEnabled = viewModel.settings.soundEnabled
        binding.tileBoard.onTileClick = ::onTileClick
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        binding.btnUndo.setOnClickListener { viewModel.undo() }
        binding.btnShuffle.setOnClickListener { viewModel.shuffle() }
        binding.btnHint.setOnClickListener {
            if (!viewModel.hint()) Toast.makeText(this, R.string.no_hint, Toast.LENGTH_SHORT).show()
        }
        binding.btnPause.setOnClickListener { showPauseDialog() }
        onBackPressedDispatcher.addCallback(this) { showPauseDialog() }
        viewModel.summary.observe(this) {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) scheduleResult()
        }
    }

    override fun onResume() {
        super.onResume()
        // The game may have ended just before the app went to the background.
        if (viewModel.summary.value != null) scheduleResult()
    }

    override fun onPause() {
        binding.root.removeCallbacks(showResult)
        super.onPause()
    }

    override fun onDestroy() {
        pauseDialog?.dismiss()
        super.onDestroy()
    }

    private fun onTileClick(view: TileView, tile: Tile) {
        // Measured first, because the view leaves the board once the tile is selected.
        binding.tray.setOrigin(tile.id, view)
        val result = viewModel.selectTile(tile.id)
        if (result == SelectResult.REJECTED) return
        view.performHapticFeedback(
            if (result == SelectResult.MATCHED) HapticFeedbackConstants.LONG_PRESS
            else HapticFeedbackConstants.VIRTUAL_KEY
        )
        if (status == GameStatus.LOST) {
            binding.tileBoard.animate().alpha(LOST_BOARD_ALPHA)
            binding.tray.shake()
        }
    }

    /** Leaves time for the last move's animation, unless the player gave up. */
    private fun scheduleResult() {
        binding.root.removeCallbacks(showResult)
        binding.root.postDelayed(showResult, if (status == GameStatus.PLAYING) 0 else RESULT_DELAY_MS)
    }

    private fun showPauseDialog() {
        if (status != GameStatus.PLAYING || pauseDialog?.isShowing == true) return
        val content = DialogPauseBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this).setView(content.root).create()
        content.btnResume.setOnClickListener { dialog.dismiss() }
        content.btnEndGame.setOnClickListener { viewModel.finish() }
        content.btnHome.setOnClickListener { startActivity(HomeActivity.newIntent(this)) }
        dialog.show()
        pauseDialog = dialog
    }

    private fun openResult() {
        val summary = viewModel.summary.value
        if (isFinishing || summary == null) return
        val fade = ActivityOptionsCompat.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
        startActivity(ResultActivity.newIntent(this, summary), fade.toBundle())
        finish()
    }

    companion object {
        private const val RESULT_DELAY_MS = 1000L
        private const val LOST_BOARD_ALPHA = 0.35f

        /** [number] is the level, or the day for a daily challenge. */
        fun newIntent(context: Context, mode: GameMode, number: Int): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(GameViewModel.EXTRA_MODE, mode)
                .putExtra(GameViewModel.EXTRA_NUMBER, number)
    }
}
