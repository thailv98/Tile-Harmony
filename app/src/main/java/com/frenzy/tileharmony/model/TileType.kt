package com.frenzy.tileharmony.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.frenzy.tileharmony.R

/** The motifs a tile can carry. Three tiles of the same type form a triple. */
enum class TileType(@DrawableRes val icon: Int, @StringRes val label: Int) {
    SUN(R.drawable.tile_sun, R.string.tile_sun),
    MOON(R.drawable.tile_moon, R.string.tile_moon),
    STAR(R.drawable.tile_star, R.string.tile_star),
    CLOUD(R.drawable.tile_cloud, R.string.tile_cloud),
    LEAF(R.drawable.tile_leaf, R.string.tile_leaf),
    LOTUS(R.drawable.tile_lotus, R.string.tile_lotus),
    WAVE(R.drawable.tile_wave, R.string.tile_wave),
    DROP(R.drawable.tile_drop, R.string.tile_drop),
    MOUNTAIN(R.drawable.tile_mountain, R.string.tile_mountain),
    NOTE(R.drawable.tile_note, R.string.tile_note),
    BELL(R.drawable.tile_bell, R.string.tile_bell),
    HEART(R.drawable.tile_heart, R.string.tile_heart)
}
