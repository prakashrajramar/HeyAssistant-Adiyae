package com.heyassistant.ai

import android.app.Application
import android.os.Build
import androidx.work.Configuration
import com.heyassistant.ai.di.AppContainer
import com.heyassistant.ai.service.HistoryCleanupWorker

class HeyAssistantApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            HistoryCleanupWorker.schedule(this)
        }
    }
}
