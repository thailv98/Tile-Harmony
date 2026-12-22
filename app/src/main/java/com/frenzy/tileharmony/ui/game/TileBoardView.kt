package com.frenzy.tileharmony.ui.game

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import com.frenzy.tileharmony.model.Board
import com.frenzy.tileharmony.model.BoardPosition
import com.frenzy.tileharmony.model.Tile
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders a [Board] as layered [TileView]s, scaled to the largest size that fits and centred.
 * When the board changes, only the affected tiles are updated, with an animation. The first board is
 * built over several frames, because large ones would otherwise freeze slow devices.
 */
class TileBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    /** Settable from layouts through data binding (`app:board`). */
    var board: Board? = null
        set(value) {
            if (field == value) return
            val previous = field
            field = value
            if (previous == null) addNextTiles() else updateTiles(animate = isLaidOut)
        }

    /** Ids of the tiles to highlight. Settable from layouts (`app:hintedTiles`). */
    var hintedTiles: Set<Int>? = null
        set(value) {
            val changed = field.orEmpty() != value.orEmpty()
            field = value
            if (changed) tileViews().forEach { view -> view.tile?.let { show(view, it) } }
        }

    /** Called when an uncovered tile is tapped. */
    var onTileClick: ((TileView, Tile) -> Unit)? = null

    /** Called once, when all tiles of the first board have been added. */
    var onReady: (() -> Unit)? = null

    private val addNextTiles = Runnable { addNextTiles() }

    init {
        clipChildren = false
    }

    private fun tileViews(): List<TileView> = List(childCount) { getChildAt(it) as TileView }

    private fun addNextTiles() {
        val tiles = board?.tiles.orEmpty().sortedWith(DRAWING_ORDER)
        tiles.drop(childCount).take(TILES_PER_FRAME).forEach { addView(createTileView(it, popIn = false)) }
        if (childCount < tiles.size) postOnAnimation(addNextTiles) else reportReady()
    }

    private fun reportReady() {
        onReady?.invoke()
        onReady = null
    }

    private fun updateTiles(animate: Boolean) {
        // Also adds the tiles that addNextTiles() has not added yet.
        removeCallbacks(addNextTiles)
        val tiles = board?.tiles.orEmpty().associateBy { it.id }
        val existing = tileViews().associateBy { it.tile?.id }
        // Removed tiles disappear at once: the tray takes over and shows them flying in.
        existing.forEach { (id, view) -> if (id !in tiles) removeView(view) }

        tiles.values.sortedWith(DRAWING_ORDER).forEachIndexed { index, tile ->
            val view = existing[tile.id]
            when {
                view == null -> addView(createTileView(tile, popIn = animate), index)
                animate && view.tile?.type != tile.type -> flip(view, tile)
                else -> show(view, tile)
            }
        }
        reportReady()
    }

    private fun createTileView(tile: Tile, popIn: Boolean) = TileView(context).also { view ->
        view.isHapticFeedbackEnabled = isHapticFeedbackEnabled
        // The game plays its own sounds.
        view.isSoundEffectsEnabled = false
        show(view, tile)
        view.setOnClickListener { view.tile?.let { onTileClick?.invoke(view, it) } }
        if (popIn) {
            view.scaleX = 0f
            view.scaleY = 0f
            view.animate().scaleX(1f).scaleY(1f)
                .setInterpolator(OvershootInterpolator()).setDuration(POP_IN_MS)
        }
    }

    /** Turns [view] over to reveal the new type. */
    private fun flip(view: TileView, tile: Tile) {
        view.animate().cancel()
        view.scaleY = 1f
        view.animate().scaleX(0f).setInterpolator(null).setDuration(HALF_FLIP_MS).withEndAction {
            view.animate().scaleX(1f).setInterpolator(null).setDuration(HALF_FLIP_MS)
        }
        // Not part of the animation, so the right tile is shown even if the flip is interrupted.
        view.postDelayed({ board?.find(tile.id)?.let { show(view, it) } }, HALF_FLIP_MS)
    }

    private fun show(view: TileView, tile: Tile) {
        val current = board ?: return
        view.showTile(tile, covered = current.isCovered(tile), hinted = tile.id in hintedTiles.orEmpty())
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
        tileViews().forEach { view ->
            val position = view.tile?.position ?: return@forEach
            val left = (startX + position.x * stepX).roundToInt()
            val top = (startY + position.y * stepY).roundToInt()
            view.layout(left, top, left + view.measuredWidth, top + view.measuredHeight)
        }
    }

    private fun tileWidth(): Float {
        val current = board ?: return 0f
        return min(
            measuredWidth.toFloat() / current.columns,
            measuredHeight / (current.rows * TileView.HEIGHT_RATIO)
        )
    }

    private companion object {
        /** Lower layers first, so that upper layers are drawn, and tapped, on top. */
        val DRAWING_ORDER = compareBy<Tile>({ it.position.layer }, { it.id })
        const val TILES_PER_FRAME = 8
        const val POP_IN_MS = 240L
        const val HALF_FLIP_MS = 130L
    }
}
