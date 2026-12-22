package com.frenzy.tileharmony.ui.levels

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.data.LevelRepository
import com.frenzy.tileharmony.databinding.ItemLevelBinding
import com.frenzy.tileharmony.progress.PlayerProgress

/** Shows each level as a tile: locked, next to play, or completed with its stars. */
class LevelAdapter : BaseAdapter() {

    var progress = PlayerProgress()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun getCount(): Int = LevelRepository.LEVEL_COUNT

    /** The level number. */
    override fun getItem(position: Int): Int = position + 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun areAllItemsEnabled(): Boolean = false

    /** Locked levels cannot be tapped. */
    override fun isEnabled(position: Int): Boolean = progress.isUnlocked(getItem(position))

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val binding = convertView?.tag as? ItemLevelBinding
            ?: ItemLevelBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                .also { it.root.tag = it }
        val number = getItem(position)
        val stars = progress.starsOf(number)
        val unlocked = progress.isUnlocked(number)
        val isNext = unlocked && stars == 0

        binding.root.setBackgroundResource(if (isNext) R.drawable.bg_tile_hint else R.drawable.bg_tile)
        binding.root.isEnabled = unlocked
        binding.tvNumber.text = number.toString()
        binding.tvNumber.visibility = if (unlocked) View.VISIBLE else View.GONE
        binding.ivLock.visibility = if (unlocked) View.GONE else View.VISIBLE
        binding.stars.visibility = if (stars > 0) View.VISIBLE else View.GONE
        listOf(binding.star1, binding.star2, binding.star3).forEachIndexed { index, star ->
            star.setImageResource(if (index < stars) R.drawable.ic_star_on_tile else R.drawable.ic_star_off_tile)
        }
        binding.root.contentDescription = parent.resources.run {
            when {
                !unlocked -> getString(R.string.level_locked, number)
                isNext -> getString(R.string.level_next, number)
                else -> getString(R.string.level_completed, number, stars)
            }
        }
        return binding.root
    }
}
