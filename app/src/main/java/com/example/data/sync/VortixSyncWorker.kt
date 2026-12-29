package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.di.AppContainer
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager background worker that refreshes EPG guides (and XMLTV aliases)
 * for all connected playlists on unmetered/connected networks while the TV is idle.
 */
class VortixSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            val container = AppContainer(applicationContext)
            container.repository.refreshAllEpg()
            Result.success()
        }.getOrElse {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}

object VortixSyncScheduler {
    const val UNIQUE_EPG_SYNC_WORK = "vortix_periodic_epg_sync"

    fun schedulePeriodicEpgSync(context: Context, intervalHours: Int) {
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        if (intervalHours <= 0) {
            wm.cancelUniqueWork(UNIQUE_EPG_SYNC_WORK)
            return
        }
        val clampedHours = intervalHours.coerceIn(1, 72).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<VortixSyncWorker>(clampedHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            UNIQUE_EPG_SYNC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateBackgroundSync(context: Context) {
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<VortixSyncWorker>()
            .setConstraints(constraints)
            .build()
        wm.enqueue(request)
    }
}
