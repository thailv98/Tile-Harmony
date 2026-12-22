package com.frenzy.tileharmony.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.BoardPosition
import com.frenzy.tileharmony.model.Tile
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders a [Board] as layered [TileView]s, scaled to the largest size that fits and centred.
 * Each tile is its own child so later phases can click and animate tiles individually.
 */
class TileBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    /** Settable from layouts through data binding (`app:board`). */
    var board: Board? = null
        set(value) {
            if (field == value) return
            field = value
            rebuildTiles()
        }

    /** Tiles in drawing order: lower layers first. */
    private var orderedTiles: List<Tile> = emptyList()

    private fun rebuildTiles() {
        removeAllViews()
        val current = board
        orderedTiles = current?.tiles.orEmpty().sortedBy { it.position.layer }
        orderedTiles.forEach { tile ->
            addView(TileView(context).apply { showTile(tile, covered = current!!.isCovered(tile)) })
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            View.getDefaultSize(suggestedMinimumWidth, widthMeasureSpec),
            View.getDefaultSize(suggestedMinimumHeight, heightMeasureSpec)
        )
        val tileWidth = MeasureSpec.makeMeasureSpec(tileWidth().roundToInt(), MeasureSpec.EXACTLY)
        for (i in 0 until childCount) getChildAt(i).measure(tileWidth, MeasureSpec.UNSPECIFIED)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val current = board ?: return
        val stepX = tileWidth() / BoardPosition.TILE_SPAN
        val stepY = stepX * TileView.HEIGHT_RATIO
        val startX = (measuredWidth - current.columns * BoardPosition.TILE_SPAN * stepX) / 2
        val startY = (measuredHeight - current.rows * BoardPosition.TILE_SPAN * stepY) / 2
        orderedTiles.forEachIndexed { index, tile ->
            val child = getChildAt(index)
            val left = (startX + tile.position.x * stepX).roundToInt()
            val top = (startY + tile.position.y * stepY).roundToInt()
            child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
        }
    }

    private fun tileWidth(): Float {
        val current = board ?: return 0f
        return min(
            measuredWidth.toFloat() / current.columns,
            measuredHeight / (current.rows * TileView.HEIGHT_RATIO)
        )
    }
}
