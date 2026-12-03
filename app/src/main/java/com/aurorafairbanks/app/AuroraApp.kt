package com.aurorafairbanks.app

import android.app.Application
import com.aurorafairbanks.app.data.SettingsStore
import com.aurorafairbanks.app.notify.Notifier
import com.aurorafairbanks.app.work.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AuroraApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannels(this)
        appScope.launch { Scheduler.apply(this@AuroraApp, SettingsStore(this@AuroraApp).current()) }
    }
}
