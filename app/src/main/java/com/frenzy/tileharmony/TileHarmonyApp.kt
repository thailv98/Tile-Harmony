package com.frenzy.tileharmony

import android.app.Application
import android.content.Context
import com.frenzy.tileharmony.audio.GameAudio
import com.frenzy.tileharmony.billing.PlayBillingGateway
import com.frenzy.tileharmony.billing.PurchaseManager
import com.frenzy.tileharmony.data.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Holds what has to outlive a single screen. */
class TileHarmonyApp : Application() {

    val audio by lazy { GameAudio(this) }

    /** Lives as long as the app, because a purchase may be completed on any screen. */
    val purchases by lazy {
        PurchaseManager(
            gateway = PlayBillingGateway(this),
            repository = ProgressRepository(this),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        )
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(audio.musicLifecycle)
    }
}

val Context.app: TileHarmonyApp
    get() = applicationContext as TileHarmonyApp
