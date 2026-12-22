package com.frenzy.tileharmony.data

import com.frenzy.tileharmony.data.Silhouette.BOAT
import com.frenzy.tileharmony.data.Silhouette.BRIDGE
import com.frenzy.tileharmony.data.Silhouette.BUD
import com.frenzy.tileharmony.data.Silhouette.BUTTERFLY
import com.frenzy.tileharmony.data.Silhouette.CROSS
import com.frenzy.tileharmony.data.Silhouette.CROWN
import com.frenzy.tileharmony.data.Silhouette.DIAMOND
import com.frenzy.tileharmony.data.Silhouette.EYES
import com.frenzy.tileharmony.data.Silhouette.FAN
import com.frenzy.tileharmony.data.Silhouette.GARDEN
import com.frenzy.tileharmony.data.Silhouette.GATE
import com.frenzy.tileharmony.data.Silhouette.GEM
import com.frenzy.tileharmony.data.Silhouette.HEART
import com.frenzy.tileharmony.data.Silhouette.HOURGLASS
import com.frenzy.tileharmony.data.Silhouette.HOUSE
import com.frenzy.tileharmony.data.Silhouette.ISLANDS
import com.frenzy.tileharmony.data.Silhouette.KEY
import com.frenzy.tileharmony.data.Silhouette.LANTERN
import com.frenzy.tileharmony.data.Silhouette.PILLARS
import com.frenzy.tileharmony.data.Silhouette.RING
import com.frenzy.tileharmony.data.Silhouette.TERRACES
import com.frenzy.tileharmony.data.Silhouette.STEEPLE
import com.frenzy.tileharmony.data.Silhouette.TREE
import com.frenzy.tileharmony.data.Silhouette.VASE
import com.frenzy.tileharmony.data.Stacking.PYRAMID
import com.frenzy.tileharmony.data.Stacking.TERRACE
import com.frenzy.tileharmony.data.Stacking.TOWER

/** The levels in playing order. Boards grow in size and height, and use more and more motifs. */
internal object LevelCatalog {

    val LEVELS = listOf(
        // 1-10
        LevelConfig(BUD, 2, PYRAMID, types = 3, spread = 2),
        LevelConfig(KEY, 2, TERRACE, types = 3, spread = 2),
        LevelConfig(ISLANDS, 2, PYRAMID, types = 3, spread = 2),
        LevelConfig(GEM, 2, PYRAMID, types = 3, spread = 2),
        LevelConfig(FAN, 2, TOWER, types = 3, spread = 2),
        LevelConfig(EYES, 2, PYRAMID, types = 3, spread = 2),
        LevelConfig(TREE, 2, PYRAMID, types = 4, spread = 2),
        LevelConfig(BOAT, 2, PYRAMID, types = 4, spread = 2),
        LevelConfig(CROSS, 2, PYRAMID, types = 4, spread = 2),
        LevelConfig(BUD, 3, TOWER, types = 4, spread = 2),
        // 11-20
        LevelConfig(PILLARS, 2, PYRAMID, types = 4, spread = 2),
        LevelConfig(TERRACES, 2, PYRAMID, types = 5, spread = 2),
        LevelConfig(CROWN, 2, PYRAMID, types = 5, spread = 2),
        LevelConfig(STEEPLE, 2, PYRAMID, types = 5, spread = 2),
        LevelConfig(TREE, 3, PYRAMID, types = 5, spread = 2),
        LevelConfig(HEART, 2, PYRAMID, types = 5, spread = 3),
        LevelConfig(DIAMOND, 2, PYRAMID, types = 6, spread = 3),
        LevelConfig(GATE, 2, TERRACE, types = 6, spread = 3),
        LevelConfig(GEM, 3, TOWER, types = 6, spread = 3),
        LevelConfig(HOURGLASS, 3, PYRAMID, types = 6, spread = 3),
        // 21-30
        LevelConfig(BRIDGE, 3, PYRAMID, types = 6, spread = 3),
        LevelConfig(VASE, 3, PYRAMID, types = 7, spread = 3),
        LevelConfig(BUTTERFLY, 3, PYRAMID, types = 7, spread = 3),
        LevelConfig(CROSS, 3, TERRACE, types = 7, spread = 3),
        LevelConfig(HOUSE, 3, TERRACE, types = 7, spread = 3),
        LevelConfig(RING, 3, TERRACE, types = 7, spread = 3),
        LevelConfig(LANTERN, 3, PYRAMID, types = 8, spread = 3),
        LevelConfig(CROWN, 4, TERRACE, types = 8, spread = 3),
        LevelConfig(BOAT, 4, TERRACE, types = 8, spread = 3),
        LevelConfig(EYES, 3, TOWER, types = 8, spread = 3),
        // 31-40
        LevelConfig(STEEPLE, 4, TERRACE, types = 8, spread = 4),
        LevelConfig(HEART, 3, TERRACE, types = 8, spread = 4),
        LevelConfig(HOUSE, 4, TERRACE, types = 9, spread = 4),
        LevelConfig(GARDEN, 3, PYRAMID, types = 9, spread = 4),
        LevelConfig(HOURGLASS, 3, TERRACE, types = 9, spread = 4),
        LevelConfig(BRIDGE, 4, TERRACE, types = 9, spread = 4),
        LevelConfig(TREE, 4, TERRACE, types = 9, spread = 4),
        LevelConfig(DIAMOND, 4, TERRACE, types = 10, spread = 4),
        LevelConfig(VASE, 4, TERRACE, types = 10, spread = 4),
        LevelConfig(HEART, 4, TERRACE, types = 10, spread = 4),
        // 41-50
        LevelConfig(LANTERN, 4, TERRACE, types = 10, spread = 4),
        LevelConfig(GARDEN, 4, PYRAMID, types = 10, spread = 4),
        LevelConfig(HOURGLASS, 4, TERRACE, types = 11, spread = 4),
        LevelConfig(EYES, 4, TOWER, types = 11, spread = 4),
        LevelConfig(BUTTERFLY, 4, TERRACE, types = 11, spread = 4),
        LevelConfig(RING, 3, TOWER, types = 11, spread = 5),
        LevelConfig(TERRACES, 3, TOWER, types = 11, spread = 5),
        LevelConfig(DIAMOND, 5, TERRACE, types = 12, spread = 5),
        LevelConfig(LANTERN, 5, TERRACE, types = 12, spread = 5),
        LevelConfig(GARDEN, 4, TERRACE, types = 12, spread = 5),
        // 51-60
        LevelConfig(CROSS, 4, TOWER, types = 12, spread = 5),
        LevelConfig(BOAT, 4, TOWER, types = 12, spread = 5),
        LevelConfig(BUTTERFLY, 5, TERRACE, types = 12, spread = 5),
        LevelConfig(TREE, 4, TOWER, types = 12, spread = 5),
        LevelConfig(CROWN, 4, TOWER, types = 12, spread = 5),
        LevelConfig(PILLARS, 4, TOWER, types = 12, spread = 5),
        LevelConfig(KEY, 6, TOWER, types = 12, spread = 5),
        LevelConfig(HOUSE, 4, TOWER, types = 12, spread = 5),
        LevelConfig(STEEPLE, 4, TOWER, types = 12, spread = 5),
        LevelConfig(VASE, 4, TOWER, types = 12, spread = 5)
    )
}
