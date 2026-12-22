package com.frenzy.tileharmony.ui.game

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.model.Tile
import kotlin.math.roundToInt

/** A single tile, used on the board and in the tray. */
class TileView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {

    init {
        scaleType = ScaleType.FIT_CENTER
    }

    /** Shows [tile]; a [covered] tile is dimmed and disabled. */
    fun showTile(tile: Tile, covered: Boolean = false) {
        setBackgroundResource(R.drawable.bg_tile)
        setImageResource(tile.type.icon)
        contentDescription = context.getString(tile.type.label)
        isEnabled = !covered
        imageAlpha = if (covered) COVERED_ALPHA else OPAQUE
    }

    /** Shows an empty tray slot. */
    fun showEmptySlot() {
        setBackgroundResource(R.drawable.bg_tray_slot)
        setImageDrawable(null)
        contentDescription = null
        isEnabled = false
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
        /** Tiles are slightly taller than wide to leave room for their visible edge. */
        const val HEIGHT_RATIO = 1.1f

        private const val ICON_INSET = 0.16f
        private const val COVERED_ALPHA = 110
        private const val OPAQUE = 255
    }
}
