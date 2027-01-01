package com.example.player

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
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
import java.io.OutputStream
import java.net.URI
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

typealias HlsKeyInfo = DvrRecorderManager.HlsKeyInfo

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

    @Volatile
    var onRecordingCompleted: (suspend (DvrRecordingEntity) -> Unit)? = null

    data class HlsKeyInfo(
        val method: String,
        val keyUri: String,
        val explicitIv: ByteArray?
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is HlsKeyInfo) return false
            if (method != other.method) return false
            if (keyUri != other.keyUri) return false
            if (explicitIv != null) {
                if (other.explicitIv == null) return false
                if (!explicitIv.contentEquals(other.explicitIv)) return false
            } else if (other.explicitIv != null) {
                return false
            }
            return true
        }

        override fun hashCode(): Int {
            var result = method.hashCode()
            result = 31 * result + keyUri.hashCode()
            result = 31 * result + (explicitIv?.contentHashCode() ?: 0)
            return result
        }
    }

    fun isRecordingChannel(channelId: Long): Boolean =
        activeChannelIds.contains(channelId) || _activeRecordings.value.values.any { it.channelId == channelId }

    fun startRecording(
        channel: StreamItemEntity,
        resolvedUrl: String,
        programTitle: String,
        customFolderTreeUri: String = ""
    ) {
        if (!activeChannelIds.add(channel.id)) return

        scope.launch {
            val safeName = channel.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "recording" }
            val ext = if (resolvedUrl.contains(".mp4", ignoreCase = true)) "mp4" else "ts"
            val mimeType = if (ext == "mp4") "video/mp4" else "video/mp2t"
            val startedAt = System.currentTimeMillis()
            val fileName = "${safeName}_$startedAt.$ext"

            var safDocUri: Uri? = null
            var outFile: File? = null
            var openedStream: OutputStream? = null

            if (customFolderTreeUri.isNotBlank() && customFolderTreeUri.startsWith("content://", ignoreCase = true)) {
                val created = runCatching {
                    val treeUri = Uri.parse(customFolderTreeUri)
                    val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
                    val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
                    DocumentsContract.createDocument(context.contentResolver, parentDocUri, mimeType, fileName)
                }.getOrNull()
                if (created != null) {
                    val os = runCatching { context.contentResolver.openOutputStream(created) }.getOrNull()
                    if (os != null) {
                        safDocUri = created
                        openedStream = os
                    } else {
                        runCatching { DocumentsContract.deleteDocument(context.contentResolver, created) }
                    }
                }
            }

            if (openedStream == null) {
                val localResult = runCatching {
                    val dir = File(context.getExternalFilesDir("recordings") ?: context.filesDir, "dvr").apply { mkdirs() }
                    val file = File(dir, fileName)
                    file to FileOutputStream(file)
                }.getOrNull()
                if (localResult == null) {
                    activeChannelIds.remove(channel.id)
                    return@launch
                }
                outFile = localResult.first
                openedStream = localResult.second
            }

            val storedPath = safDocUri?.toString() ?: outFile!!.absolutePath
            val initial = DvrRecordingEntity(
                channelId = channel.id,
                channelTitle = channel.title,
                programTitle = programTitle.ifBlank { channel.title },
                streamUrl = resolvedUrl,
                filePath = storedPath,
                startedAtMs = startedAt,
                status = DvrStatus.RECORDING
            )
            val recId = try {
                dvrDao.insert(initial)
            } catch (e: Exception) {
                runCatching { openedStream.close() }
                if (safDocUri != null) {
                    runCatching { DocumentsContract.deleteDocument(context.contentResolver, safDocUri) }
                } else {
                    runCatching { outFile?.delete() }
                }
                activeChannelIds.remove(channel.id)
                return@launch
            }
            emitProgress(recId, channel, 0L, 0L)
            val headers = VortixDrmEngine.parseJsonMap(channel.httpHeadersJson)
            val outputStream = openedStream

            val job = launch {
                var totalBytes = 0L
                try {
                    outputStream.use { out ->
                        if (resolvedUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true)) {
                            recordHlsLoop(resolvedUrl, headers, out, startedAt, recId, channel) { written ->
                                totalBytes = written
                            }
                        } else {
                            recordDirectStream(resolvedUrl, headers, out, startedAt, recId, channel) { written ->
                                totalBytes = written
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Handled uniformly in NonCancellable finally block below
                } finally {
                    val endMs = System.currentTimeMillis()
                    val finalLen = (outFile?.length() ?: 0L).coerceAtLeast(totalBytes)
                    val finalStatus = if (finalLen > 0L) DvrStatus.COMPLETED else DvrStatus.FAILED
                    activeCalls.remove(recId)
                    jobs.remove(recId)
                    activeChannelIds.remove(channel.id)
                    _activeRecordings.value = _activeRecordings.value - recId
                    val completedEntity = initial.copy(
                        id = recId,
                        endedAtMs = endMs,
                        durationMs = (endMs - startedAt).coerceAtLeast(1000L),
                        fileSizeBytes = finalLen,
                        status = finalStatus
                    )
                    withContext(NonCancellable) {
                        dvrDao.update(completedEntity)
                        if (finalStatus == DvrStatus.COMPLETED) {
                            val callback = onRecordingCompleted
                            if (callback != null) {
                                runCatching { callback.invoke(completedEntity) }
                            }
                        }
                    }
                    if (finalStatus == DvrStatus.FAILED && finalLen == 0L) {
                        if (safDocUri != null) {
                            runCatching { DocumentsContract.deleteDocument(context.contentResolver, safDocUri) }
                        } else {
                            runCatching { outFile?.delete() }
                        }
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
            if (recording.filePath.startsWith("content://", ignoreCase = true)) {
                runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(recording.filePath))
                }
            } else {
                runCatching { File(recording.filePath).delete() }
            }
            dvrDao.deleteById(recording.id)
        }
    }

    private suspend fun CoroutineScope.recordDirectStream(
        url: String,
        headers: Map<String, String>,
        fos: OutputStream,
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
        fos: OutputStream,
        startedAt: Long,
        recId: Long,
        channel: StreamItemEntity,
        onBytes: (Long) -> Unit
    ) {
        var mediaPlaylistUrl = playlistUrl
        val seenSegments = LinkedHashSet<String>()
        val keyCache = HashMap<String, ByteArray>()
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

            var mediaSequence = 0L
            var currentKey: HlsKeyInfo? = null
            var segIdxInPlaylist = 0
            var downloadedAny = false

            for (line in lines) {
                if (!isActive) break
                when {
                    line.startsWith("#EXT-X-MEDIA-SEQUENCE:", ignoreCase = true) -> {
                        line.substringAfter(':').trim().toLongOrNull()?.let { mediaSequence = it }
                    }
                    line.startsWith("#EXT-X-KEY:", ignoreCase = true) -> {
                        val parsedKey = parseHlsKeyTag(line, mediaPlaylistUrl)
                        if (parsedKey != null) {
                            currentKey = if (parsedKey.method.equals("AES-128", ignoreCase = true)) {
                                parsedKey
                            } else {
                                null
                            }
                        }
                    }
                    line.startsWith("#") -> Unit
                    else -> {
                        val segmentSequence = mediaSequence + segIdxInPlaylist
                        segIdxInPlaylist++
                        val segUrl = resolveRelativeUrl(mediaPlaylistUrl, line)
                        if (seenSegments.add(segUrl)) {
                            // Cap seen segments cache to avoid unbounded memory growth during multi-hour recordings
                            if (seenSegments.size > 200) {
                                val oldest = seenSegments.iterator()
                                if (oldest.hasNext()) {
                                    oldest.next()
                                    oldest.remove()
                                }
                            }
                            val rawBytes = fetchBytes(recId, segUrl, headers)
                            if (rawBytes.isNotEmpty()) {
                                val activeKey = currentKey
                                val outputBytes: ByteArray? = if (
                                    activeKey != null &&
                                    activeKey.method.equals("AES-128", ignoreCase = true) &&
                                    activeKey.keyUri.isNotBlank()
                                ) {
                                    val keyBytes = keyCache[activeKey.keyUri] ?: run {
                                        val fetchedKey = runCatching {
                                            fetchBytes(recId, activeKey.keyUri, headers)
                                        }.getOrNull()
                                        if (fetchedKey != null && fetchedKey.size == 16) {
                                            if (keyCache.size >= 64) {
                                                keyCache.clear()
                                            }
                                            keyCache[activeKey.keyUri] = fetchedKey
                                            fetchedKey
                                        } else {
                                            null
                                        }
                                    }
                                    if (keyBytes != null) {
                                        val ivBytes = activeKey.explicitIv ?: mediaSequenceToIv(segmentSequence)
                                        try {
                                            decryptAes128Segment(rawBytes, keyBytes, ivBytes)
                                        } catch (_: Exception) {
                                            // Safely skip corrupt or undecryptable segment without crashing DVR
                                            null
                                        }
                                    } else {
                                        null
                                    }
                                } else {
                                    rawBytes
                                }
                                if (outputBytes != null && outputBytes.isNotEmpty()) {
                                    fos.write(outputBytes)
                                    total += outputBytes.size
                                    onBytes(total)
                                    downloadedAny = true
                                    emitProgress(recId, channel, total, (System.currentTimeMillis() - startedAt) / 1000L)
                                }
                            }
                        }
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
            call.execute().use { resp ->
                if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
            }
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
            call.execute().use { resp ->
                if (!resp.isSuccessful) ByteArray(0) else resp.body?.bytes() ?: ByteArray(0)
            }
        } finally {
            activeCalls.remove(recId, call)
        }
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

    companion object {
        fun parseHlsKeyTag(line: String, playlistUrl: String): HlsKeyInfo? {
            val trimmed = line.trim()
            if (!trimmed.startsWith("#EXT-X-KEY:", ignoreCase = true)) return null
            val attrPayload = trimmed.substringAfter(':').trim()
            if (attrPayload.isEmpty()) return null

            val attrs = splitHlsAttributes(attrPayload)
            val method = attrs["METHOD"]?.trim()?.uppercase(Locale.US).orEmpty()
            if (method.isEmpty()) return null
            if (method == "NONE") {
                return HlsKeyInfo(method = "NONE", keyUri = "", explicitIv = null)
            }

            val rawUri = attrs["URI"]?.trim().orEmpty()
            if (rawUri.isEmpty()) return null
            val resolvedUri = resolveRelativeUrl(playlistUrl, rawUri)

            val rawIv = attrs["IV"]?.trim().orEmpty()
            val explicitIv = if (rawIv.isNotEmpty()) parseHexIv16(rawIv) else null

            return HlsKeyInfo(
                method = method,
                keyUri = resolvedUri,
                explicitIv = explicitIv
            )
        }

        fun mediaSequenceToIv(sequence: Long): ByteArray {
            val iv = ByteArray(16)
            for (i in 0 until 8) {
                iv[8 + i] = ((sequence ushr (56 - i * 8)) and 0xFFL).toByte()
            }
            return iv
        }

        fun decryptAes128Segment(encrypted: ByteArray, key16: ByteArray, iv16: ByteArray): ByteArray {
            require(key16.size == 16) { "AES-128 key must be 16 bytes (got ${key16.size})" }
            require(iv16.size == 16) { "AES-128 IV must be 16 bytes (got ${iv16.size})" }
            if (encrypted.isEmpty()) return encrypted
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key16, "AES"), IvParameterSpec(iv16))
            return cipher.doFinal(encrypted)
        }

        internal fun resolveRelativeUrl(baseUrl: String, ref: String): String {
            if (ref.startsWith("http://", true) || ref.startsWith("https://", true)) return ref
            return runCatching { URI(baseUrl).resolve(ref).toString() }.getOrDefault(ref)
        }

        private fun splitHlsAttributes(payload: String): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            var start = 0
            var inQuotes = false
            fun consume(endExclusive: Int) {
                val segment = payload.substring(start, endExclusive).trim()
                val eqIdx = segment.indexOf('=')
                if (eqIdx > 0) {
                    val key = segment.substring(0, eqIdx).trim().uppercase(Locale.US)
                    var value = segment.substring(eqIdx + 1).trim()
                    if (value.length >= 2 && value.startsWith('"') && value.endsWith('"')) {
                        value = value.substring(1, value.length - 1)
                    }
                    if (key.isNotEmpty()) {
                        out[key] = value
                    }
                }
            }
            for (i in payload.indices) {
                val ch = payload[i]
                if (ch == '"') {
                    inQuotes = !inQuotes
                } else if (ch == ',' && !inQuotes) {
                    consume(i)
                    start = i + 1
                }
            }
            if (start <= payload.length) {
                consume(payload.length)
            }
            return out
        }

        private fun parseHexIv16(rawIv: String): ByteArray? {
            var hex = rawIv.trim()
            if (hex.startsWith("0x", ignoreCase = true)) {
                hex = hex.substring(2)
            }
            if (hex.isEmpty() || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                return null
            }
            val padded = if (hex.length >= 32) hex.takeLast(32) else hex.padStart(32, '0')
            val out = ByteArray(16)
            for (i in 0 until 16) {
                val hi = Character.digit(padded[i * 2], 16)
                val lo = Character.digit(padded[i * 2 + 1], 16)
                if (hi < 0 || lo < 0) return null
                out[i] = ((hi shl 4) or lo).toByte()
            }
            return out
        }
    }
}
