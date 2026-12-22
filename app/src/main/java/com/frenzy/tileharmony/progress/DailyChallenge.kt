package com.frenzy.tileharmony.progress

import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DailyChallenge {

    /** The player's local calendar day as days since 1970; a new challenge starts at midnight. */
    fun dayOf(millis: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Int =
        (millis + zone.getOffset(millis)).floorDiv(TimeUnit.DAYS.toMillis(1)).toInt()
}
