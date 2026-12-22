package com.frenzy.tileharmony.ui.game

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.audio.Sound
import com.frenzy.tileharmony.databinding.ActivityGameBinding
import com.frenzy.tileharmony.databinding.DialogExtraUseBinding
import com.frenzy.tileharmony.databinding.DialogPauseBinding
import com.frenzy.tileharmony.engine.Booster
import com.frenzy.tileharmony.engine.GameState
import com.frenzy.tileharmony.engine.GameStatus
import com.frenzy.tileharmony.engine.SelectResult
import com.frenzy.tileharmony.model.GameMode
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.progress.ProgressRules
import com.frenzy.tileharmony.ui.common.applyEdgeToEdge
import com.frenzy.tileharmony.ui.common.onTap
import com.frenzy.tileharmony.ui.home.HomeActivity
import com.frenzy.tileharmony.ui.result.ResultActivity
import com.frenzy.tileharmony.ui.shop.ShopActivity

class GameActivity : AppCompatActivity() {

    private val viewModel: GameViewModel by viewModels()
    private lateinit var binding: ActivityGameBinding
    private var dialog: Dialog? = null
    private val showResult = Runnable { openResult() }

    /** Null while the board is being prepared. */
    private val status: GameStatus?
        get() = viewModel.state.value?.status

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyEdgeToEdge(binding.root)
        binding.tileBoard.isHapticFeedbackEnabled = viewModel.settings.vibrationEnabled
        binding.tileBoard.onTileClick = ::onTileClick
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        boosterButtons().forEach { (booster, button) -> button.setOnClickListener { onBoosterClick(booster) } }
        binding.btnPause.onTap { showPauseDialog() }
        onBackPressedDispatcher.addCallback(this) { showPauseDialog() }

        // Null when the game is new, so that only a new board makes an entrance.
        if (viewModel.state.value == null) binding.tileBoard.alpha = 0f
        binding.tileBoard.onReady = ::showBoard
        viewModel.state.observe(this) { state ->
            boosterButtons().forEach { (booster, button) -> showBooster(button, booster, state) }
        }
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
        dialog?.dismiss()
        super.onDestroy()
    }

    private fun showBoard() {
        binding.loading.visibility = View.GONE
        if (binding.tileBoard.alpha == 1f) return
        binding.tileBoard.scaleX = ENTRANCE_SCALE
        binding.tileBoard.scaleY = ENTRANCE_SCALE
        binding.tileBoard.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setInterpolator(DecelerateInterpolator()).setDuration(ENTRANCE_MS)
    }

    private fun onTileClick(view: TileView, tile: Tile) {
        if (binding.loading.visibility == View.VISIBLE) return
        // Measured first, because the view leaves the board once the tile is selected.
        binding.tray.setOrigin(tile.id, view)
        val result = viewModel.selectTile(tile.id)
        if (result == SelectResult.REJECTED) return
        view.performHapticFeedback(
            if (result == SelectResult.MATCHED) HapticFeedbackConstants.LONG_PRESS
            else HapticFeedbackConstants.VIRTUAL_KEY
        )
        when (status) {
            GameStatus.WON -> {
                app.audio.play(Sound.WIN)
                showEnding(R.string.board_cleared)
            }
            GameStatus.LOST -> {
                app.audio.play(Sound.LOSE)
                binding.tileBoard.animate().alpha(LOST_BOARD_ALPHA)
                binding.tray.shake()
                showEnding(R.string.tray_full)
            }
            else -> app.audio.play(if (result == SelectResult.MATCHED) Sound.MATCH else Sound.TILE)
        }
    }

    /** Says how the game ended until the result screen takes over. */
    private fun showEnding(@StringRes message: Int) {
        binding.tvEnding.setText(message)
        binding.tvEnding.visibility = View.VISIBLE
        binding.tvEnding.scaleX = 0f
        binding.tvEnding.scaleY = 0f
        binding.tvEnding.animate().scaleX(1f).scaleY(1f)
            .setInterpolator(OvershootInterpolator()).setDuration(ENTRANCE_MS)
    }

    private fun boosterButtons(): Map<Booster, Button> = mapOf(
        Booster.UNDO to binding.btnUndo,
        Booster.SHUFFLE to binding.btnShuffle,
        Booster.HINT to binding.btnHint
    )

    /** Shows the uses left, or a plus sign if another use has to be bought. */
    private fun showBooster(button: Button, booster: Booster, state: GameState) {
        val left = state.usesLeft(booster)
        button.isEnabled = state.isUseful(booster)
        button.alpha = if (button.isEnabled) 1f else DISABLED_ALPHA
        button.text = if (left > 0) left.toString() else getString(R.string.buy_use)
        button.contentDescription =
            if (left > 0) getString(R.string.booster_description, getString(booster.label), left)
            else getString(R.string.booster_buy_description, getString(booster.label), ProgressRules.EXTRA_USE_PRICE)
    }

    private fun onBoosterClick(booster: Booster) {
        val state = viewModel.state.value ?: return
        if (state.usesLeft(booster) > 0) use(booster) else showExtraUseDialog(booster)
    }

    private fun use(booster: Booster) {
        if (viewModel.use(booster)) {
            app.audio.play(booster.sound)
        } else if (booster == Booster.HINT) {
            Toast.makeText(this, R.string.no_hint, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showExtraUseDialog(booster: Booster) {
        val coins = viewModel.progress.value?.coins ?: return
        if (dialog?.isShowing == true) return
        val content = DialogExtraUseBinding.inflate(layoutInflater)
        val dialog = showDialog(content.root)
        val affordable = coins >= ProgressRules.EXTRA_USE_PRICE
        content.tvTitle.text = getString(R.string.extra_use_title, getString(booster.label))
        content.tvCoins.text = getString(R.string.extra_use_balance, coins)
        content.btnConfirm.text =
            if (affordable) getString(R.string.extra_use_confirm, ProgressRules.EXTRA_USE_PRICE)
            else getString(R.string.get_coins)
        content.btnConfirm.onTap {
            dialog.dismiss()
            if (affordable) viewModel.buyUse(booster) { use(booster) }
            else startActivity(ShopActivity.newIntent(this))
        }
        content.btnCancel.onTap { dialog.dismiss() }
    }

    /** Leaves time for the last move's animation, unless the player gave up. */
    private fun scheduleResult() {
        binding.root.removeCallbacks(showResult)
        binding.root.postDelayed(showResult, if (status == GameStatus.PLAYING) 0 else RESULT_DELAY_MS)
    }

    private fun showPauseDialog() {
        if (status == null) finish()
        if (status != GameStatus.PLAYING || dialog?.isShowing == true) return
        val content = DialogPauseBinding.inflate(layoutInflater)
        val dialog = showDialog(content.root)
        content.btnResume.onTap { dialog.dismiss() }
        content.btnEndGame.onTap { viewModel.finish() }
        content.btnHome.onTap { startActivity(HomeActivity.newIntent(this)) }
    }

    private fun showDialog(content: View): Dialog =
        AlertDialog.Builder(this).setView(content).show().also { dialog = it }

    private fun openResult() {
        val summary = viewModel.summary.value
        if (isFinishing || summary == null) return
        startActivity(ResultActivity.newIntent(this, summary))
        finish()
    }

    private val Booster.label: Int
        @StringRes get() = when (this) {
            Booster.UNDO -> R.string.undo
            Booster.SHUFFLE -> R.string.shuffle
            Booster.HINT -> R.string.hint
        }

    private val Booster.sound: Sound
        get() = when (this) {
            Booster.UNDO -> Sound.UNDO
            Booster.SHUFFLE -> Sound.SHUFFLE
            Booster.HINT -> Sound.HINT
        }

    companion object {
        private const val RESULT_DELAY_MS = 1300L
        private const val LOST_BOARD_ALPHA = 0.35f
        private const val DISABLED_ALPHA = 0.4f
        private const val ENTRANCE_MS = 350L
        private const val ENTRANCE_SCALE = 0.85f

        /** [number] is the level, or the day for a daily challenge. */
        fun newIntent(context: Context, mode: GameMode, number: Int): Intent =
            Intent(context, GameActivity::class.java)
                .putExtra(GameViewModel.EXTRA_MODE, mode)
                .putExtra(GameViewModel.EXTRA_NUMBER, number)
    }
}
