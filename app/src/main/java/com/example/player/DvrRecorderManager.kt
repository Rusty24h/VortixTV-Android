package com.example.player

import android.content.Context
import com.example.data.local.DvrDao
import com.example.data.model.DvrRecordingEntity
import com.example.data.model.DvrStatus
import com.example.data.model.StreamItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.concurrent.ConcurrentHashMap

data class ActiveRecordingState(
    val recordingId: Long,
    val channelId: Long,
    val channelTitle: String,
    val bytesWritten: Long,
    val elapsedSeconds: Long
)

class DvrRecorderManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val dvrDao: DvrDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<Long, Job>()
    private val activeCalls = ConcurrentHashMap<Long, Call>()
    private val activeChannelIds = ConcurrentHashMap.newKeySet<Long>()

    private val _activeRecordings = MutableStateFlow<Map<Long, ActiveRecordingState>>(emptyMap())
    val activeRecordings: StateFlow<Map<Long, ActiveRecordingState>> = _activeRecordings.asStateFlow()

    fun isRecordingChannel(channelId: Long): Boolean =
        activeChannelIds.contains(channelId) || _activeRecordings.value.values.any { it.channelId == channelId }

    fun startRecording(
        channel: StreamItemEntity,
        resolvedUrl: String,
        programTitle: String
    ) {
        if (!activeChannelIds.add(channel.id)) return

        scope.launch {
            val dir = File(context.getExternalFilesDir("recordings") ?: context.filesDir, "dvr").apply { mkdirs() }
            val safeName = channel.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
            val ext = if (resolvedUrl.contains(".mp4", ignoreCase = true)) "mp4" else "ts"
            val startedAt = System.currentTimeMillis()
            val outFile = File(dir, "${safeName}_$startedAt.$ext")

            val initial = DvrRecordingEntity(
                channelId = channel.id,
                channelTitle = channel.title,
                programTitle = programTitle.ifBlank { channel.title },
                streamUrl = resolvedUrl,
                filePath = outFile.absolutePath,
                startedAtMs = startedAt,
                status = DvrStatus.RECORDING
            )
            val recId = try {
                dvrDao.insert(initial)
            } catch (e: Exception) {
                activeChannelIds.remove(channel.id)
                return@launch
            }
            emitProgress(recId, channel, 0L, 0L)
            val headers = VortixDrmEngine.parseJsonMap(channel.httpHeadersJson)

            val job = launch {
                var totalBytes = 0L
                try {
                    FileOutputStream(outFile).use { fos ->
                        if (resolvedUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)) {
                            recordHlsLoop(resolvedUrl, headers, fos, startedAt, recId, channel) { written ->
                                totalBytes = written
                            }
                        } else {
                            recordDirectStream(resolvedUrl, headers, fos, startedAt, recId, channel) { written ->
                                totalBytes = written
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Handled uniformly in NonCancellable finally block below
                } finally {
                    val endMs = System.currentTimeMillis()
                    val finalLen = outFile.length().coerceAtLeast(totalBytes)
                    val finalStatus = if (finalLen > 0L) DvrStatus.COMPLETED else DvrStatus.FAILED
                    activeCalls.remove(recId)
                    jobs.remove(recId)
                    activeChannelIds.remove(channel.id)
                    _activeRecordings.value = _activeRecordings.value - recId
                    withContext(NonCancellable) {
                        dvrDao.update(
                            initial.copy(
                                id = recId,
                                endedAtMs = endMs,
                                durationMs = (endMs - startedAt).coerceAtLeast(1000L),
                                fileSizeBytes = finalLen,
                                status = finalStatus
                            )
                        )
                    }
                    if (finalStatus == DvrStatus.FAILED && outFile.length() == 0L) {
                        runCatching { outFile.delete() }
                    }
                }
            }
            jobs[recId] = job
        }
    }

    fun stopRecordingByChannel(channelId: Long) {
        val active = _activeRecordings.value.values.firstOrNull { it.channelId == channelId } ?: return
        stopRecording(active.recordingId)
    }

    fun stopRecording(recordingId: Long) {
        activeCalls.remove(recordingId)?.cancel()
        jobs[recordingId]?.cancel()
    }

    fun deleteRecording(recording: DvrRecordingEntity) {
        stopRecording(recording.id)
        scope.launch {
            runCatching { File(recording.filePath).delete() }
            dvrDao.deleteById(recording.id)
        }
    }

    private suspend fun CoroutineScope.recordDirectStream(
        url: String,
        headers: Map<String, String>,
        fos: FileOutputStream,
        startedAt: Long,
        recId: Long,
        channel: StreamItemEntity,
        onBytes: (Long) -> Unit
    ) {
        val reqBuilder = Request.Builder().url(url).header("User-Agent", headers["User-Agent"] ?: "VortixTV-DVR/1.0")
        headers.forEach { (k, v) -> if (!k.equals("User-Agent", true)) reqBuilder.header(k, v) }
        val call = okHttpClient.newCall(reqBuilder.build())
        activeCalls[recId] = call
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Empty stream")
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                var lastEmit = 0L
                while (isActive) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    fos.write(buffer, 0, read)
                    total += read
                    onBytes(total)
                    val now = System.currentTimeMillis()
                    if (now - lastEmit >= 1000L) {
                        lastEmit = now
                        emitProgress(recId, channel, total, (now - startedAt) / 1000L)
                    }
                }
                fos.flush()
            }
        } finally {
            activeCalls.remove(recId, call)
        }
    }

    private suspend fun CoroutineScope.recordHlsLoop(
        playlistUrl: String,
        headers: Map<String, String>,
        fos: FileOutputStream,
        startedAt: Long,
        recId: Long,
        channel: StreamItemEntity,
        onBytes: (Long) -> Unit
    ) {
        var mediaPlaylistUrl = playlistUrl
        val seenSegments = LinkedHashSet<String>()
        var total = 0L

        while (isActive) {
            val playlistText = fetchText(recId, mediaPlaylistUrl, headers)
            val lines = playlistText.lines().map { it.trim() }.filter { it.isNotEmpty() }

            // If Master Playlist, descend into first variant stream
            if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
                val variantLine = lines.firstOrNull { !it.startsWith("#") }
                if (variantLine != null) {
                    mediaPlaylistUrl = resolveRelativeUrl(mediaPlaylistUrl, variantLine)
                    continue
                }
            }

            val segments = lines.filter { !it.startsWith("#") }
            var downloadedAny = false
            for (seg in segments) {
                if (!isActive) break
                val segUrl = resolveRelativeUrl(mediaPlaylistUrl, seg)
                if (seenSegments.add(segUrl)) {
                    // Cap seen segments cache to avoid unbounded memory growth during multi-hour recordings
                    if (seenSegments.size > 200) {
                        val oldest = seenSegments.iterator()
                        if (oldest.hasNext()) {
                            oldest.next()
                            oldest.remove()
                        }
                    }
                    val bytes = fetchBytes(recId, segUrl, headers)
                    if (bytes.isNotEmpty()) {
                        fos.write(bytes)
                        total += bytes.size
                        onBytes(total)
                        downloadedAny = true
                        emitProgress(recId, channel, total, (System.currentTimeMillis() - startedAt) / 1000L)
                    }
                }
            }
            if (lines.any { it.startsWith("#EXT-X-ENDLIST") } && !downloadedAny) break
            delay(2500L)
        }
        fos.flush()
    }

    private fun fetchText(recId: Long, url: String, headers: Map<String, String>): String {
        val req = Request.Builder().url(url).apply {
            header("User-Agent", headers["User-Agent"] ?: "VortixTV-DVR/1.0")
            headers.forEach { (k, v) -> if (!k.equals("User-Agent", true)) header(k, v) }
        }.build()
        val call = okHttpClient.newCall(req)
        activeCalls[recId] = call
        return try {
            call.execute().use { it.body?.string().orEmpty() }
        } finally {
            activeCalls.remove(recId, call)
        }
    }

    private fun fetchBytes(recId: Long, url: String, headers: Map<String, String>): ByteArray {
        val req = Request.Builder().url(url).apply {
            header("User-Agent", headers["User-Agent"] ?: "VortixTV-DVR/1.0")
            headers.forEach { (k, v) -> if (!k.equals("User-Agent", true)) header(k, v) }
        }.build()
        val call = okHttpClient.newCall(req)
        activeCalls[recId] = call
        return try {
            call.execute().use { it.body?.bytes() ?: ByteArray(0) }
        } finally {
            activeCalls.remove(recId, call)
        }
    }

    private fun resolveRelativeUrl(baseUrl: String, ref: String): String {
        if (ref.startsWith("http://", true) || ref.startsWith("https://", true)) return ref
        return runCatching { URI(baseUrl).resolve(ref).toString() }.getOrDefault(ref)
    }

    private fun emitProgress(recId: Long, channel: StreamItemEntity, bytes: Long, elapsedSec: Long) {
        _activeRecordings.value = _activeRecordings.value + (
            recId to ActiveRecordingState(
                recordingId = recId,
                channelId = channel.id,
                channelTitle = channel.title,
                bytesWritten = bytes,
                elapsedSeconds = elapsedSec
            )
            )
    }
}
