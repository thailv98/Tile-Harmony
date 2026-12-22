package com.frenzy.tileharmony.ui.game

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.AppCompatImageView
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.model.Tile
import kotlin.math.roundToInt

/** A single tile, used on the board and in the tray. */
class TileView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {

    /** The tile being shown, or null for an empty slot. */
    var tile: Tile? = null
        private set

    private var hinted = false
    private var pulse: ObjectAnimator? = null

    init {
        scaleType = ScaleType.FIT_CENTER
    }

    /** Shows [tile]; a [covered] tile is dimmed and disabled, a [hinted] one is highlighted. */
    fun showTile(tile: Tile, covered: Boolean = false, hinted: Boolean = false) {
        // Boards have over a hundred tiles and most stay the same from move to move, so resources
        // are only loaded when they change.
        val previous = this.tile
        this.tile = tile
        if (previous == null || hinted != this.hinted) {
            background = sharedDrawable(if (hinted) R.drawable.bg_tile_hint else R.drawable.bg_tile)
        }
        if (previous?.type != tile.type) {
            setImageDrawable(sharedDrawable(tile.type.icon))
            contentDescription = context.getString(tile.type.label)
        }
        this.hinted = hinted
        isEnabled = !covered
        imageAlpha = if (covered) COVERED_ALPHA else OPAQUE
        setPulsing(hinted)
    }

    /** Shows an empty tray slot. */
    fun showEmptySlot() {
        tile = null
        setBackgroundResource(R.drawable.bg_tray_slot)
        setImageDrawable(null)
        contentDescription = null
        isEnabled = false
    }

    /** Like loading the drawable, but reads each resource only once: a board shows a few images many times. */
    private fun sharedDrawable(@DrawableRes id: Int): Drawable? =
        drawableStates[id]?.newDrawable(resources)
            ?: AppCompatResources.getDrawable(context, id)?.also { drawable ->
                drawable.constantState?.let { drawableStates[id] = it }
            }

    private fun setPulsing(pulsing: Boolean) {
        if (pulsing == (pulse != null)) return
        pulse?.cancel()
        pulse = null
        if (pulsing) {
            pulse = ObjectAnimator.ofPropertyValuesHolder(
                this,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, PULSE_SCALE),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, PULSE_SCALE)
            ).apply {
                duration = PULSE_MS
                repeatMode = ValueAnimator.REVERSE
                repeatCount = PULSE_REPEATS
                start()
            }
        } else {
            scaleX = 1f
            scaleY = 1f
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, (width * HEIGHT_RATIO).roundToInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val inset = (w * ICON_INSET).roundToInt()
        // The extra bottom padding keeps the icon centred on the face, above the tile's edge.
        setPadding(inset, inset, inset, inset + (h - w).coerceAtLeast(0))
    }

    companion object {
        private val drawableStates = mutableMapOf<Int, Drawable.ConstantState>()

        /** Tiles are slightly taller than wide to leave room for their visible edge. */
        const val HEIGHT_RATIO = 1.1f

        private const val ICON_INSET = 0.16f
        private const val COVERED_ALPHA = 110
        private const val OPAQUE = 255
        private const val PULSE_SCALE = 1.08f
        private const val PULSE_MS = 320L

        /** An odd number, so that the last pass ends back at the normal size. */
        private const val PULSE_REPEATS = 5
    }
}
