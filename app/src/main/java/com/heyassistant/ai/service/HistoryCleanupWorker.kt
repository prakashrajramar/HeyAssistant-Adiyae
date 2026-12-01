package com.heyassistant.ai.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.heyassistant.ai.HeyAssistantApp
import java.util.concurrent.TimeUnit

/**
 * Periodically prunes local Room conversation history older than the user's configured
 * retention window (default 30 days; 0 disables auto-pruning).
 */
class HistoryCleanupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? HeyAssistantApp ?: return Result.success()
        val settings = app.container.settingsRepository.getSettingsOnce()
        val retentionDays = settings.autoCleanupDays
        if (retentionDays <= 0) {
            return Result.success()
        }

        val cutoffMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays.toLong())
        return runCatching {
            app.container.conversationRepository.pruneOlderThan(cutoffMillis)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "hey_assistant_history_cleanup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<HistoryCleanupWorker>(1, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
