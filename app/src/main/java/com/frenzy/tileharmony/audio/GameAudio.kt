package com.frenzy.tileharmony.audio

import android.app.Activity
import android.app.Application
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Bundle
import androidx.annotation.RawRes
import com.frenzy.tileharmony.R
import com.frenzy.tileharmony.data.GamePreferences

enum class Sound(@RawRes val resource: Int) {
    TAP(R.raw.tap),
    TILE(R.raw.tile),
    MATCH(R.raw.match),
    UNDO(R.raw.undo),
    SHUFFLE(R.raw.shuffle),
    HINT(R.raw.hint),
    WIN(R.raw.win),
    LOSE(R.raw.lose),
    REWARD(R.raw.reward)
}

/** Plays sound effects, and music while the app is on screen, as far as the settings allow. */
class GameAudio(private val context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val soundPool = SoundPool.Builder().setMaxStreams(MAX_STREAMS).setAudioAttributes(attributes).build()
    private val soundIds = Sound.values().associateWith { soundPool.load(context, it.resource, 1) }

    private var settings = GamePreferences(context).settings
    private var music: MediaPlayer? = null
    private var isAppVisible = false

    fun play(sound: Sound) {
        if (settings.soundEnabled) soundIds[sound]?.let { soundPool.play(it, 1f, 1f, 1, 0, 1f) }
    }

    fun onSettingsChanged() {
        settings = GamePreferences(context).settings
        updateMusic(force = true)
    }

    /** Leaves the player's own music or podcast alone, unless [force] is set. */
    private fun updateMusic(force: Boolean = false) {
        if (!isAppVisible || !settings.musicEnabled) {
            music?.takeIf { it.isPlaying }?.pause()
            return
        }
        if (music?.isPlaying == true) return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (!force && audioManager.isMusicActive) return
        val player = music ?: MediaPlayer.create(
            context, R.raw.music, attributes, audioManager.generateAudioSessionId()
        )?.also {
            it.isLooping = true
            it.setVolume(MUSIC_VOLUME, MUSIC_VOLUME)
            music = it
        }
        player?.start()
    }

    /** Pauses the music when the last screen disappears, not when one replaces another. */
    val musicLifecycle = object : Application.ActivityLifecycleCallbacks {
        private var visibleActivities = 0

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            activity.volumeControlStream = AudioManager.STREAM_MUSIC
        }

        override fun onActivityStarted(activity: Activity) {
            visibleActivities++
            isAppVisible = true
            updateMusic()
        }

        override fun onActivityStopped(activity: Activity) {
            visibleActivities--
            isAppVisible = visibleActivities > 0
            updateMusic()
        }

        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    private companion object {
        const val MAX_STREAMS = 5
        const val MUSIC_VOLUME = 0.4f
    }
}
