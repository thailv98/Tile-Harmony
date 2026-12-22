package com.frenzy.tileharmony.ui.game

import android.animation.ObjectAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.model.Tile
import com.frenzy.tileharmony.model.Tray
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders a [Tray] as a row of [Tray.CAPACITY] slots, filled from the start.
 *
 * Tiles lie on top of the slots. Each one is laid out in the first slot and moved from there by
 * translation, so tiles can slide, fly in from the board and leave independently. The animations
 * only ever catch up with [tray]: a new value may arrive at any moment and takes over.
 */
class TrayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    /** Settable from layouts through data binding (`app:tray`). */
    var tray: Tray? = null
        set(value) {
            if (field == value) return
            val previous = field
            field = value
            if (previous != null && isLaidOut) animateFrom(previous) else showImmediately()
            updateDescription()
        }

    private class Origin(val x: Float, val y: Float, val scale: Float)

    private val gap = resources.getDimensionPixelSize(R.dimen.tray_slot_gap)
    private val slots = List(Tray.CAPACITY) { TileView(context).apply { showEmptySlot() } }

    /** Views of the tiles in the tray, by tile id. Matched tiles leave this map at once. */
    private val tileViews = mutableMapOf<Int, TileView>()
    private val origins = mutableMapOf<Int, Origin>()

    init {
        setBackgroundResource(R.drawable.bg_tray)
        clipChildren = false
        clipToPadding = false
        slots.forEach(::addView)
        updateDescription()
    }

    /** Makes the tile fly in from [source], a view elsewhere in the window, when it arrives. */
    fun setOrigin(tileId: Int, source: View) {
        val from = IntArray(2).also(source::getLocationInWindow)
        val own = IntArray(2).also(::getLocationInWindow)
        val slot = slots.first()
        if (slot.width == 0) return
        origins[tileId] = Origin(
            x = from[0] - own[0] + source.width / 2f - (slot.left + slot.width / 2f),
            y = from[1] - own[1] + source.height / 2f - (slot.top + slot.height / 2f),
            scale = source.width.toFloat() / slot.width
        )
    }

    fun shake() {
        val distance = gap * 5f
        ObjectAnimator.ofFloat(this, TRANSLATION_X, 0f, -distance, distance, -distance, distance, 0f)
            .setDuration(SHAKE_MS).start()
    }

    private fun showImmediately() {
        for (i in childCount - 1 downTo slots.size) removeViewAt(i)
        tileViews.clear()
        origins.clear()
        tray?.tiles.orEmpty().forEachIndexed { index, tile -> addTileView(tile).translationX = slotOffset(index) }
    }

    private fun animateFrom(previous: Tray) {
        val current = tray ?: return showImmediately()
        val matched = current.justMatched
        val matchedIds = matched.map { it.id }.toSet()
        // Two of the matched tiles were in the tray already; the triple forms where they were.
        val matchStart = previous.tiles.indexOfFirst { it.id in matchedIds }

        if (matchStart >= 0) {
            matched.forEachIndexed { index, tile ->
                val view = tileViews[tile.id] ?: addArrivingTile(tile, matchStart + index)
                tileViews.remove(tile.id)
                moveTo(view, matchStart + index) { clear(view) }
            }
        }
        val currentIds = current.tiles.map { it.id }.toSet()
        tileViews.keys.filter { it !in currentIds }.forEach { id -> tileViews.remove(id)?.let(::shrinkAway) }

        current.tiles.forEachIndexed { index, tile ->
            val view = tileViews[tile.id] ?: addArrivingTile(tile, index)
            if (matchStart in 0..index) {
                // Make room for the triple first, then close the gap it leaves.
                moveTo(view, index + Tray.MATCH_SIZE) { moveTo(view, index, delay = CLEAR_MS) }
            } else {
                moveTo(view, index)
            }
        }
        origins.clear()
    }

    /** Adds a view at the tile's origin or, without one, invisibly small in its slot. */
    private fun addArrivingTile(tile: Tile, slotIndex: Int): TileView = addTileView(tile).apply {
        val origin = origins[tile.id]
        translationX = origin?.x ?: slotOffset(slotIndex)
        translationY = origin?.y ?: 0f
        scaleX = origin?.scale ?: 0f
        scaleY = scaleX
    }

    private fun addTileView(tile: Tile): TileView = TileView(context).also {
        it.showTile(tile)
        tileViews[tile.id] = it
        addView(it)
    }

    private fun moveTo(view: View, slotIndex: Int, delay: Long = 0, onArrived: () -> Unit = {}) {
        view.animate().cancel()
        view.animate()
            .translationX(slotOffset(slotIndex)).translationY(0f)
            .scaleX(1f).scaleY(1f)
            .setInterpolator(DecelerateInterpolator())
            .setStartDelay(delay).setDuration(MOVE_MS)
            .withEndAction(onArrived)
    }

    /** A matched tile swells, fades and bursts into stars. */
    private fun clear(view: View) {
        burst(view.translationX)
        view.animate().scaleX(CLEAR_SCALE).scaleY(CLEAR_SCALE).alpha(0f)
            .setStartDelay(0).setDuration(CLEAR_MS)
            .withEndAction { removeView(view) }
    }

    private fun shrinkAway(view: View) {
        view.animate().cancel()
        view.animate().scaleX(0f).scaleY(0f)
            .setStartDelay(0).setDuration(CLEAR_MS)
            .withEndAction { removeView(view) }
    }

    private fun burst(offsetX: Float) {
        val reach = slots.first().width * BURST_REACH
        repeat(BURST_STARS) { index ->
            val angle = 2 * PI * index / BURST_STARS - PI / 2
            val star = ImageView(context).apply {
                setImageResource(R.drawable.ic_star_on)
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                translationX = offsetX
            }
            addView(star)
            star.animate()
                .translationXBy((reach * cos(angle)).toFloat()).translationYBy((reach * sin(angle)).toFloat())
                .rotation(BURST_ROTATION).alpha(0f)
                .setInterpolator(DecelerateInterpolator()).setDuration(BURST_MS)
                .withEndAction { removeView(star) }
        }
    }

    private fun updateDescription() {
        contentDescription =
            resources.getString(R.string.tray_description, tray?.tiles.orEmpty().size, Tray.CAPACITY)
    }

    private fun slotPitch(): Float = (width - paddingLeft - paddingRight).toFloat() / Tray.CAPACITY

    private fun slotOffset(index: Int): Float = index * slotPitch()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val slotWidth = ((width - paddingLeft - paddingRight) / Tray.CAPACITY - 2 * gap).coerceAtLeast(0)
        val slotSpec = MeasureSpec.makeMeasureSpec(slotWidth, MeasureSpec.EXACTLY)
        val starSpec = MeasureSpec.makeMeasureSpec((slotWidth * STAR_SIZE).roundToInt(), MeasureSpec.EXACTLY)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child is TileView) child.measure(slotSpec, MeasureSpec.UNSPECIFIED) else child.measure(starSpec, starSpec)
        }
        setMeasuredDimension(width, slots.first().measuredHeight + paddingTop + paddingBottom)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        slots.forEachIndexed { index, slot -> layoutInFirstSlot(slot, slotOffset(index).roundToInt()) }
        for (i in slots.size until childCount) layoutInFirstSlot(getChildAt(i), 0)
        if (changed) {
            tray?.tiles.orEmpty().forEachIndexed { index, tile ->
                tileViews[tile.id]?.let { view ->
                    view.animate().cancel()
                    view.translationX = slotOffset(index)
                    view.translationY = 0f
                    view.scaleX = 1f
                    view.scaleY = 1f
                }
            }
        }
    }

    /** Lays [child] out centred on the first slot, moved right by [offset]. */
    private fun layoutInFirstSlot(child: View, offset: Int) {
        val slot = slots.first()
        val left = paddingLeft + gap + (slot.measuredWidth - child.measuredWidth) / 2 + offset
        val top = paddingTop + (slot.measuredHeight - child.measuredHeight) / 2
        child.layout(left, top, left + child.measuredWidth, top + child.measuredHeight)
    }

    private companion object {
        const val MOVE_MS = 240L
        const val CLEAR_MS = 180L
        const val BURST_MS = 420L
        const val SHAKE_MS = 400L
        const val CLEAR_SCALE = 1.25f
        const val BURST_STARS = 5
        const val BURST_REACH = 0.9f
        const val BURST_ROTATION = 120f
        const val STAR_SIZE = 0.3f
    }
}
