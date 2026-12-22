package com.frenzy.tileharmony.ui.achievements

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.databinding.ItemAchievementBinding
import com.frenzy.tileharmony.progress.Achievement
import com.frenzy.tileharmony.progress.PlayerProgress

class AchievementAdapter : BaseAdapter() {

    var progress = PlayerProgress()
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun getCount(): Int = Achievement.values().size

    override fun getItem(position: Int): Achievement = Achievement.values()[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun isEnabled(position: Int): Boolean = false

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val binding = convertView?.tag as? ItemAchievementBinding
            ?: ItemAchievementBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                .also { it.root.tag = it }
        val achievement = getItem(position)
        val unlocked = achievement in progress.achievements
        val value = achievement.progressIn(progress)
        val resources = parent.resources

        binding.icon.setImageResource(achievement.goal.icon)
        binding.icon.isEnabled = unlocked
        binding.icon.imageAlpha = if (unlocked) 255 else 110
        binding.tvTitle.setText(achievement.title)
        binding.tvDescription.text = resources.getString(achievement.goal.description, achievement.target)
        binding.progressBar.max = achievement.target
        binding.progressBar.progress = value
        binding.tvProgress.text =
            if (unlocked) resources.getString(R.string.achievement_done)
            else resources.getString(R.string.progress_format, value, achievement.target)
        binding.tvCoins.text = resources.getString(R.string.coins_gain, achievement.coins)
        return binding.root
    }
}
