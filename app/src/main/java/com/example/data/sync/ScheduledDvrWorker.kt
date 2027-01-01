package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.model.DvrStatus
import com.example.data.model.ScheduledDvrEntity
import com.example.di.AppContainer
import kotlinx.coroutines.delay
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that wakes up at the scheduled EPG program's start time, resolves
 * a fresh stream URL, records via DvrRecorderManager for the exact program duration,
 * and marks the scheduled DVR entry COMPLETED.
 */
class ScheduledDvrWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val scheduledId = inputData.getLong(KEY_SCHEDULED_ID, -1L)
        if (scheduledId <= 0L) return Result.failure()

        val container = AppContainer(applicationContext)
        val schedDao = container.database.scheduledDvrDao()
        val scheduled = schedDao.getById(scheduledId) ?: return Result.success()
        val channel = container.repository.getStreamById(scheduled.channelId)
        if (channel == null) {
            schedDao.updateStatus(scheduledId, DvrStatus.FAILED)
            return Result.failure()
        }

        val now = System.currentTimeMillis()
        val remainingMs = (scheduled.endTimeMs - now).coerceIn(60_000L, 6L * 3_600_000L)

        return runCatching {
            schedDao.updateStatus(scheduledId, DvrStatus.RECORDING)
            val cfg = container.preferencesRepository.getCurrent()
            val resolvedUrl = container.repository.resolvePlayableUrl(channel, cfg.preferredStreamFormat)
            container.dvrRecorderManager.startRecording(
                channel = channel,
                resolvedUrl = resolvedUrl,
                programTitle = scheduled.programTitle,
                customFolderTreeUri = cfg.dvrFolderTreeUri
            )
            delay(remainingMs)
            container.dvrRecorderManager.stopRecordingByChannel(channel.id)
            schedDao.updateStatus(scheduledId, DvrStatus.COMPLETED)
            Result.success()
        }.getOrElse {
            container.dvrRecorderManager.stopRecordingByChannel(channel.id)
            schedDao.updateStatus(scheduledId, DvrStatus.FAILED)
            Result.failure()
        }
    }

    companion object {
        const val KEY_SCHEDULED_ID = "scheduled_dvr_id"
    }
}

object ScheduledDvrScheduler {

    fun schedule(context: Context, scheduled: ScheduledDvrEntity): String {
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return ""
        val delayMs = (scheduled.startTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val input = Data.Builder()
            .putLong(ScheduledDvrWorker.KEY_SCHEDULED_ID, scheduled.id)
            .build()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<ScheduledDvrWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setInputData(input)
            .addTag("vortix_scheduled_dvr_${scheduled.id}")
            .build()
        wm.enqueue(req)
        return req.id.toString()
    }

    fun cancel(context: Context, workRequestId: String) {
        if (workRequestId.isBlank()) return
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        runCatching { wm.cancelWorkById(UUID.fromString(workRequestId)) }
    }
}
