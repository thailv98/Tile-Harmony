package com.frenzy.tileharmony.ui.game

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.model.Tray

/** Renders a [Tray] as a row of [Tray.CAPACITY] slots, filled from the start. */
class TrayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    /** Settable from layouts through data binding (`app:tray`). */
    var tray: Tray? = null
        set(value) {
            field = value
            showTiles()
        }

    private val slots = List(Tray.CAPACITY) { TileView(context) }

    init {
        orientation = HORIZONTAL
        isBaselineAligned = false
        setBackgroundResource(R.drawable.bg_tray)
        val gap = resources.getDimensionPixelSize(R.dimen.tray_slot_gap)
        slots.forEach { slot ->
            addView(slot, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(gap, 0, gap, 0) })
        }
        showTiles()
    }

    private fun showTiles() {
        val tiles = tray?.tiles.orEmpty()
        slots.forEachIndexed { index, slot ->
            tiles.getOrNull(index)?.let { slot.showTile(it) } ?: slot.showEmptySlot()
        }
        contentDescription = resources.getString(R.string.tray_description, tiles.size, Tray.CAPACITY)
    }
}
