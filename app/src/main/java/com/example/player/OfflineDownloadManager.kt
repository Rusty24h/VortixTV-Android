package com.example.player

import android.content.Context
import android.os.Environment
import com.example.data.local.OfflineDownloadDao
import com.example.data.model.DownloadStatus
import com.example.data.model.OfflineDownloadEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * OwnTV-inspired Offline VOD & Episode Download Manager.
 * Downloads movies and series episodes into app-private storage with HTTP Range resume,
 * live Room progress updates, pause/resume/cancel, and zero broad storage permissions.
 */
class OfflineDownloadManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val downloadDao: OfflineDownloadDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val activeCalls = ConcurrentHashMap<Long, Call>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()

    val downloadsFlow: Flow<List<OfflineDownloadEntity>> = downloadDao.observeAll()

    private fun downloadDirectory(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        return File(base, "vortix_offline").apply { mkdirs() }
    }

    fun startOrResumeDownload(
        streamId: Long,
        episodeId: Long = 0L,
        title: String,
        subtitle: String = "",
        posterUrl: String = "",
        sourceUrl: String,
        containerExt: String = "mp4",
        httpHeadersJson: String = ""
    ) {
        if (sourceUrl.isBlank()) return
        scope.launch {
            val existing = downloadDao.findExisting(streamId, episodeId)
            val entity = if (existing != null) {
                if (existing.status == DownloadStatus.COMPLETED && File(existing.filePath).exists()) return@launch
                if (activeJobs.containsKey(existing.id)) return@launch
                existing.copy(status = DownloadStatus.DOWNLOADING)
            } else {
                val safeExt = containerExt.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "mp4" }
                val safeName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(42)
                val outFile = File(downloadDirectory(), "${safeName}_${streamId}_${episodeId}.$safeExt")
                val newItem = OfflineDownloadEntity(
                    streamId = streamId,
                    episodeId = episodeId,
                    title = title,
                    subtitle = subtitle,
                    posterUrl = posterUrl,
                    sourceUrl = sourceUrl,
                    filePath = outFile.absolutePath,
                    status = DownloadStatus.DOWNLOADING
                )
                val id = downloadDao.insert(newItem)
                newItem.copy(id = id)
            }
            pausedIds.remove(entity.id)
            downloadDao.update(entity)
            launchTransfer(entity, httpHeadersJson)
        }
    }

    fun resumeById(downloadId: Long) {
        scope.launch {
            if (activeJobs.containsKey(downloadId)) return@launch
            val existing = downloadDao.getById(downloadId) ?: return@launch
            if (existing.status == DownloadStatus.COMPLETED && File(existing.filePath).exists()) return@launch
            pausedIds.remove(downloadId)
            val updated = existing.copy(status = DownloadStatus.DOWNLOADING)
            downloadDao.update(updated)
            launchTransfer(updated, "")
        }
    }

    fun pauseDownload(downloadId: Long) {
        pausedIds.add(downloadId)
        activeCalls.remove(downloadId)?.cancel()
        val runningJob = activeJobs.remove(downloadId)
        runningJob?.cancel()
        if (runningJob == null) {
            scope.launch {
                val existing = downloadDao.getById(downloadId) ?: return@launch
                val fileBytes = File(existing.filePath).takeIf { it.exists() }?.length() ?: existing.bytesDownloaded
                downloadDao.updateProgress(downloadId, fileBytes, existing.totalBytes, DownloadStatus.PAUSED)
            }
        }
    }

    fun deleteDownload(entity: OfflineDownloadEntity) {
        pausedIds.remove(entity.id)
        activeCalls.remove(entity.id)?.cancel()
        activeJobs.remove(entity.id)?.cancel()
        scope.launch {
            runCatching { File(entity.filePath).delete() }
            downloadDao.deleteById(entity.id)
        }
    }

    private fun launchTransfer(entity: OfflineDownloadEntity, httpHeadersJson: String) {
        val job = scope.launch {
            val targetFile = File(entity.filePath)
            targetFile.parentFile?.mkdirs()
            val existingBytes = if (targetFile.exists()) targetFile.length() else 0L
            var knownTotalBytes = entity.totalBytes

            try {
                val headers = VortixDrmEngine.parseJsonMap(httpHeadersJson)
                val reqBuilder = Request.Builder()
                    .url(entity.sourceUrl)
                    .header("User-Agent", headers["User-Agent"] ?: "VortixTV/2.0 (Android)")
                headers.forEach { (k, v) -> if (!k.equals("User-Agent", true)) reqBuilder.header(k, v) }
                if (existingBytes > 0L) {
                    reqBuilder.header("Range", "bytes=$existingBytes-")
                }

                val call = okHttpClient.newCall(reqBuilder.build())
                activeCalls[entity.id] = call

                call.execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        error("HTTP ${resp.code}")
                    }
                    val appendMode = resp.code == 206 && existingBytes > 0L
                    val body = resp.body ?: error("Empty download body")
                    val contentLen = body.contentLength()
                    knownTotalBytes = when {
                        contentLen > 0L && appendMode -> existingBytes + contentLen
                        contentLen > 0L -> contentLen
                        else -> entity.totalBytes
                    }

                    var written = if (appendMode) existingBytes else 0L
                    var lastFlushMs = System.currentTimeMillis()
                    val buf = ByteArray(32 * 1024)

                    FileOutputStream(targetFile, appendMode).use { fos ->
                        body.byteStream().use { ins ->
                            while (isActive && !pausedIds.contains(entity.id)) {
                                val read = ins.read(buf)
                                if (read == -1) break
                                fos.write(buf, 0, read)
                                written += read

                                val now = System.currentTimeMillis()
                                if (now - lastFlushMs >= 450L) {
                                    downloadDao.updateProgress(entity.id, written, knownTotalBytes, DownloadStatus.DOWNLOADING)
                                    lastFlushMs = now
                                }
                            }
                            fos.flush()
                        }
                    }

                    if (!isActive || pausedIds.contains(entity.id)) {
                        withContext(NonCancellable) {
                            downloadDao.updateProgress(entity.id, written, knownTotalBytes, DownloadStatus.PAUSED)
                        }
                        return@launch
                    }

                    downloadDao.updateProgress(
                        id = entity.id,
                        bytes = written,
                        total = knownTotalBytes.coerceAtLeast(written),
                        status = DownloadStatus.COMPLETED
                    )
                }
            } catch (ce: CancellationException) {
                val currentLen = targetFile.takeIf { it.exists() }?.length() ?: existingBytes
                withContext(NonCancellable) {
                    downloadDao.updateProgress(entity.id, currentLen, knownTotalBytes, DownloadStatus.PAUSED)
                }
                throw ce
            } catch (_: Exception) {
                val currentLen = targetFile.takeIf { it.exists() }?.length() ?: existingBytes
                val status = if (pausedIds.contains(entity.id)) DownloadStatus.PAUSED else DownloadStatus.FAILED
                withContext(NonCancellable) {
                    downloadDao.updateProgress(entity.id, currentLen, knownTotalBytes, status)
                }
            } finally {
                activeCalls.remove(entity.id)
                activeJobs.remove(entity.id)
            }
        }
        activeJobs[entity.id] = job
    }
}
