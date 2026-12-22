package com.frenzy.tileharmony.ui.common

import android.view.View
import com.frenzy.tileharmony.app
import com.frenzy.tileharmony.audio.Sound

/** Like setOnClickListener, with the sound of the game's buttons. */
fun View.onTap(action: () -> Unit) = setOnClickListener {
    context.app.audio.play(Sound.TAP)
    action()
}
