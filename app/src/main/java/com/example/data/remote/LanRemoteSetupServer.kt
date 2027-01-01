package com.example.data.remote

import com.example.data.model.ProviderType
import com.example.data.model.StbModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.random.Random

data class RemoteSourcePayload(
    val name: String,
    val type: ProviderType,
    val url: String,
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val stbModel: StbModel = StbModel.MAG254,
    val epgUrl: String = "",
    val rawM3uContent: String = ""
)

data class CompanionNowPlaying(
    val title: String = "",
    val subtitle: String = "",
    val channelId: Long = 0L,
    val isPlaying: Boolean = false
)

data class CompanionChannelEntry(
    val id: Long,
    val number: Int,
    val title: String,
    val category: String
)

data class CompanionDvrEntry(
    val id: Long,
    val title: String,
    val filePath: String,
    val fileSizeBytes: Long
)

sealed interface LanRemoteCommand {
    data class KeyPress(val key: String) : LanRemoteCommand
    data class SearchText(val query: String) : LanRemoteCommand
}

data class LanPortalState(
    val isRunning: Boolean = false,
    val portalUrl: String = "",
    val sessionPin: String = "",
    val statusText: String = "Starting…"
)

/**
 * Phone-to-TV Wi-Fi Companion Server:
 * - PIN-protected LAN web portal accessible at `/` and `/setup` by scanning a QR code on the TV.
 * - Add/Upload M3U, Xtream Codes, or Stalker MAG portals.
 * - Living-Room TV Remote Control Pad + Live Now Playing & Channel Switcher + Phone Keyboard.
 * - External Subtitle Upload (.srt / .vtt).
 * - Push VTX1 Sync Code, TMDB & OpenSubtitles API Keys.
 * - DVR Recording Downloads (.ts) & 1-Tap JSON Backup/Restore.
 */
class LanRemoteSetupServer(
    private val onSourceReceived: (RemoteSourcePayload) -> Unit,
    private val onRemoteCommand: (LanRemoteCommand) -> Unit = {},
    private val onExportBackupJson: () -> String = { "{}" },
    private val onRestoreBackupJson: (String) -> Pair<Boolean, String> = { false to "Restore unavailable" },
    private val onGetNowPlaying: () -> CompanionNowPlaying = { CompanionNowPlaying() },
    private val onGetLiveChannels: (query: String) -> List<CompanionChannelEntry> = { emptyList() },
    private val onSwitchChannelId: (Long) -> Pair<Boolean, String> = { false to "Channel switch unavailable" },
    private val onUploadSubtitle: (fileName: String, contentBytes: ByteArray) -> Pair<Boolean, String> = { _, _ -> false to "Subtitle upload unavailable" },
    private val onPushSyncConfig: (vtx1Code: String, tmdbKey: String, openSubKey: String) -> Pair<Boolean, String> = { _, _, _ -> false to "Config sync unavailable" },
    private val onGetDvrRecordings: () -> List<CompanionDvrEntry> = { emptyList() }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _state = MutableStateFlow(LanPortalState())
    val state: StateFlow<LanPortalState> = _state.asStateFlow()

    fun start(preferredPort: Int = 8765) {
        stop()
        val pin = Random.nextInt(1000, 10000).toString()
        acceptJob = scope.launch {
            runCatching {
                val socket = runCatching { ServerSocket(preferredPort) }.getOrElse { ServerSocket(0) }
                if (!isActive) {
                    runCatching { socket.close() }
                    return@runCatching
                }
                serverSocket = socket
                socket.use { activeSocket ->
                    val ip = detectLocalIpv4Address() ?: "127.0.0.1"
                    val url = "http://$ip:${activeSocket.localPort}/"
                    _state.value = LanPortalState(
                        isRunning = true,
                        portalUrl = url,
                        sessionPin = pin,
                        statusText = "Ready — scan QR for Setup, Remote, Subtitles & DVR"
                    )

                    while (isActive && !activeSocket.isClosed) {
                        val client = runCatching { activeSocket.accept() }.getOrNull() ?: break
                        launch {
                            handleClient(client, pin)
                        }
                    }
                }
            }.onFailure { err ->
                if (isActive) {
                    _state.value = LanPortalState(
                        isRunning = false,
                        statusText = "Portal error: ${err.message}"
                    )
                }
            }
        }
    }

    fun stop() {
        val socketToClose = serverSocket
        serverSocket = null
        runCatching { socketToClose?.close() }
        acceptJob?.cancel()
        acceptJob = null
        _state.value = LanPortalState(isRunning = false)
    }

    fun destroy() {
        stop()
        scope.cancel()
    }

    private fun handleClient(socket: Socket, expectedPin: String) {
        socket.use { s ->
            s.soTimeout = 15_000
            val input = BufferedInputStream(s.getInputStream())
            val output = s.getOutputStream()

            val headerBytes = readUntilHeaderEnd(input) ?: return
            val headerText = headerBytes.toString(Charsets.UTF_8)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull()?.split(" ") ?: return
            if (requestLine.size < 2) return
            val method = requestLine[0].uppercase()
            val fullTarget = requestLine[1]
            val path = fullTarget.substringBefore('?')
            val queryParams = parseQueryParams(fullTarget.substringAfter('?', ""))

            val headers = HashMap<String, String>()
            lines.drop(1).forEach { line ->
                val idx = line.indexOf(':')
                if (idx > 0) {
                    headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                }
            }

            fun resolveGetPin(): String =
                queryParams["pin"]?.trim() ?: headers["x-vortix-pin"]?.trim().orEmpty()

            fun resolvePostPin(json: JSONObject): String =
                json.optString("pin").trim().ifBlank { headers["x-vortix-pin"]?.trim().orEmpty() }

            when {
                method == "GET" && (path == "/" || path == "/index.html" || path == "/setup" || path == "/setup/") -> {
                    writeHttpResponse(output, 200, "OK", "text/html; charset=utf-8", PORTAL_HTML)
                }

                method == "GET" && path == "/api/now-playing" -> {
                    if (resolveGetPin() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val np = runCatching { onGetNowPlaying() }.getOrElse { CompanionNowPlaying() }
                    val resp = JSONObject().apply {
                        put("ok", true)
                        put("title", np.title)
                        put("subtitle", np.subtitle)
                        put("channelId", np.channelId)
                        put("isPlaying", np.isPlaying)
                    }
                    writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", resp.toString())
                }

                method == "GET" && path == "/api/channels" -> {
                    if (resolveGetPin() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val q = queryParams["q"]?.trim().orEmpty()
                    val raw = runCatching { onGetLiveChannels(q) }.getOrDefault(emptyList())
                    val filtered = if (q.isNotBlank()) {
                        raw.filter {
                            it.title.contains(q, ignoreCase = true) ||
                                it.category.contains(q, ignoreCase = true) ||
                                it.number.toString() == q
                        }
                    } else {
                        raw
                    }.take(250)
                    val arr = JSONArray()
                    filtered.forEach { ch ->
                        arr.put(
                            JSONObject().apply {
                                put("id", ch.id)
                                put("number", ch.number)
                                put("title", ch.title)
                                put("category", ch.category)
                            }
                        )
                    }
                    val resp = JSONObject().apply {
                        put("ok", true)
                        put("channels", arr)
                    }
                    writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", resp.toString())
                }

                method == "POST" && path == "/api/switch-channel" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (resolvePostPin(json) != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val channelId = json.optLong("channelId", 0L).takeIf { it > 0L }
                        ?: optStringField(json, "channelId").trim().toLongOrNull()
                        ?: 0L
                    if (channelId <= 0L) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid channelId"}""")
                        return
                    }
                    val (ok, msg) = runCatching { onSwitchChannelId(channelId) }
                        .getOrElse { false to (it.message ?: "Channel switch failed") }
                    val resp = JSONObject().apply {
                        put("ok", ok)
                        put("channelId", channelId)
                        put("message", msg)
                        if (!ok) put("error", msg)
                    }
                    writeHttpResponse(output, if (ok) 200 else 400, if (ok) "OK" else "Bad Request", "application/json; charset=utf-8", resp.toString())
                    if (ok) {
                        _state.value = _state.value.copy(statusText = msg.ifBlank { "Switched to channel #$channelId" })
                    }
                }

                method == "POST" && path == "/api/subtitle" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (resolvePostPin(json) != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val rawFileName = optStringField(json, "fileName", "companion.srt").trim()
                    val safeFileName = rawFileName
                        .substringAfterLast('/')
                        .substringAfterLast('\\')
                        .replace("..", "")
                        .trim()
                        .ifBlank { "companion.srt" }
                    val contentBase64 = optStringField(json, "contentBase64").trim()
                    val plainText = optStringField(json, "text")
                    val bytes: ByteArray? = when {
                        contentBase64.isNotBlank() -> {
                            val stripped = if (contentBase64.contains(",")) {
                                contentBase64.substringAfter(',')
                            } else {
                                contentBase64
                            }
                            decodeBase64Bytes(stripped)
                        }
                        plainText.isNotBlank() -> plainText.toByteArray(Charsets.UTF_8)
                        else -> null
                    }
                    if (bytes == null || bytes.isEmpty()) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Subtitle content is empty or invalid base64"}""")
                        return
                    }
                    val (ok, msg) = runCatching { onUploadSubtitle(safeFileName, bytes) }
                        .getOrElse { false to (it.message ?: "Subtitle upload failed") }
                    val resp = JSONObject().apply {
                        put("ok", ok)
                        put("fileName", safeFileName)
                        put("bytes", bytes.size)
                        put("message", msg)
                        if (!ok) put("error", msg)
                    }
                    writeHttpResponse(output, if (ok) 200 else 400, if (ok) "OK" else "Bad Request", "application/json; charset=utf-8", resp.toString())
                    if (ok) {
                        _state.value = _state.value.copy(statusText = msg.ifBlank { "Loaded subtitle: $safeFileName" })
                    }
                }

                method == "POST" && path == "/api/sync-config" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (resolvePostPin(json) != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val vtx1Code = optStringField(json, "vtx1Code").trim()
                    val tmdbKey = optStringField(json, "tmdbKey").trim()
                    val openSubKey = optStringField(json, "openSubKey").trim()
                    if (vtx1Code.isBlank() && tmdbKey.isBlank() && openSubKey.isBlank()) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Provide a VTX1 code, TMDB key, or OpenSubtitles key"}""")
                        return
                    }
                    val (ok, msg) = runCatching { onPushSyncConfig(vtx1Code, tmdbKey, openSubKey) }
                        .getOrElse { false to (it.message ?: "Sync config failed") }
                    val resp = JSONObject().apply {
                        put("ok", ok)
                        put("message", msg)
                        if (!ok) put("error", msg)
                    }
                    writeHttpResponse(output, if (ok) 200 else 400, if (ok) "OK" else "Bad Request", "application/json; charset=utf-8", resp.toString())
                    if (ok) {
                        _state.value = _state.value.copy(statusText = msg.ifBlank { "Config pushed to TV" })
                    }
                }

                method == "GET" && path == "/api/recordings" -> {
                    if (resolveGetPin() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val recordings = runCatching { onGetDvrRecordings() }.getOrDefault(emptyList())
                    val arr = JSONArray()
                    recordings.forEach { rec ->
                        val localFile = resolveLocalRecordingFile(rec.filePath)
                        arr.put(
                            JSONObject().apply {
                                put("id", rec.id)
                                put("title", rec.title)
                                put("filePath", rec.filePath)
                                put("fileSizeBytes", localFile?.length() ?: rec.fileSizeBytes)
                                put("downloadable", localFile != null)
                            }
                        )
                    }
                    val resp = JSONObject().apply {
                        put("ok", true)
                        put("recordings", arr)
                    }
                    writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", resp.toString())
                }

                method == "GET" && path == "/api/recordings/download" -> {
                    if (resolveGetPin() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val recId = queryParams["id"]?.trim()?.toLongOrNull()
                    if (recId == null || recId <= 0L) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid recording id"}""")
                        return
                    }
                    val rec = runCatching { onGetDvrRecordings() }.getOrDefault(emptyList()).firstOrNull { it.id == recId }
                    if (rec == null) {
                        writeHttpResponse(output, 404, "Not Found", "application/json", """{"ok":false,"error":"Recording not found"}""")
                        return
                    }
                    val file = resolveLocalRecordingFile(rec.filePath)
                    if (file == null) {
                        writeHttpResponse(output, 404, "Not Found", "application/json", """{"ok":false,"error":"Recording file not readable"}""")
                        return
                    }
                    val safeName = sanitizeDownloadFilename(rec.title, rec.id)
                    s.soTimeout = 120_000
                    writeFileStreamResponse(
                        out = output,
                        file = file,
                        contentType = "video/mp2t",
                        downloadFileName = safeName
                    )
                    _state.value = _state.value.copy(statusText = "Downloaded DVR: ${rec.title}")
                }

                method == "POST" && path == "/api/source" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (resolvePostPin(json) != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }

                    val type = runCatching { ProviderType.valueOf(optStringField(json, "type", "M3U").uppercase()) }
                        .getOrDefault(ProviderType.M3U)
                    val stb = runCatching { StbModel.valueOf(optStringField(json, "stbModel", "MAG254").uppercase()) }
                        .getOrDefault(StbModel.MAG254)
                    val payload = RemoteSourcePayload(
                        name = optStringField(json, "name").trim(),
                        type = type,
                        url = optStringField(json, "url").trim(),
                        username = optStringField(json, "username").trim(),
                        password = optStringField(json, "password").trim(),
                        macAddress = optStringField(json, "mac").trim(),
                        stbModel = stb,
                        epgUrl = optStringField(json, "epgUrl").trim(),
                        rawM3uContent = optStringField(json, "m3uContent")
                    )

                    if (payload.url.isBlank() && payload.rawM3uContent.isBlank()) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"URL or M3U file required"}""")
                        return
                    }

                    writeHttpResponse(output, 200, "OK", "application/json", """{"ok":true}""")
                    _state.value = _state.value.copy(statusText = "Received ${payload.name.ifBlank { payload.type.label }}")
                    onSourceReceived(payload)
                }

                method == "POST" && path == "/api/remote" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (resolvePostPin(json) != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }

                    val action = optStringField(json, "action").trim().lowercase()
                    when (action) {
                        "key" -> {
                            val key = optStringField(json, "key").trim().lowercase()
                            if (key.isBlank()) {
                                writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Missing key"}""")
                                return
                            }
                            writeHttpResponse(output, 200, "OK", "application/json", """{"ok":true,"key":"$key"}""")
                            _state.value = _state.value.copy(statusText = "Remote key: ${key.uppercase()}")
                            onRemoteCommand(LanRemoteCommand.KeyPress(key))
                        }

                        "search" -> {
                            val query = optStringField(json, "query").trim()
                            if (query.isBlank()) {
                                writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Missing search query"}""")
                                return
                            }
                            writeHttpResponse(output, 200, "OK", "application/json", """{"ok":true}""")
                            _state.value = _state.value.copy(statusText = "Searching TV: \"$query\"")
                            onRemoteCommand(LanRemoteCommand.SearchText(query))
                        }

                        else -> {
                            writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Unknown action"}""")
                        }
                    }
                }

                method == "GET" && path == "/api/backup" -> {
                    if (resolveGetPin() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val backupJson = runCatching { onExportBackupJson() }.getOrElse { """{"error":"Export failed"}""" }
                    writeHttpResponse(
                        out = output,
                        code = 200,
                        reason = "OK",
                        contentType = "application/json; charset=utf-8",
                        body = backupJson,
                        extraHeaders = "Content-Disposition: attachment; filename=\"vortixtv-backup.vortix.json\"\r\n"
                    )
                    _state.value = _state.value.copy(statusText = "Backup exported to phone")
                }

                method == "POST" && path == "/api/restore" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (resolvePostPin(json) != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val backupJson = optStringField(json, "backupJson").trim()
                    if (backupJson.isBlank()) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Backup JSON is empty"}""")
                        return
                    }
                    val (ok, msg) = runCatching { onRestoreBackupJson(backupJson) }
                        .getOrElse { false to (it.message ?: "Restore failed") }
                    val respObj = JSONObject().apply {
                        put("ok", ok)
                        put("message", msg)
                        if (!ok) put("error", msg)
                    }
                    writeHttpResponse(output, if (ok) 200 else 400, if (ok) "OK" else "Bad Request", "application/json", respObj.toString())
                    if (ok) {
                        _state.value = _state.value.copy(statusText = msg)
                    }
                }

                else -> {
                    writeHttpResponse(output, 404, "Not Found", "text/plain", "Not Found")
                }
            }
        }
    }

    private fun resolveLocalRecordingFile(filePath: String): File? {
        val cleaned = filePath.trim()
        if (cleaned.isEmpty() || cleaned.startsWith("content://", ignoreCase = true)) return null
        val candidate = File(cleaned.removePrefix("file://"))
        return if (candidate.exists() && candidate.isFile && candidate.canRead()) candidate else null
    }

    private fun sanitizeDownloadFilename(title: String, id: Long): String {
        val base = title.trim()
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            .replace(Regex("\\s+"), "_")
            .trim('_')
            .ifBlank { "recording_$id" }
        return if (base.endsWith(".ts", ignoreCase = true)) base else "$base.ts"
    }

    private fun writeFileStreamResponse(
        out: OutputStream,
        file: File,
        contentType: String,
        downloadFileName: String
    ) {
        val headers = "HTTP/1.1 200 OK\r\n" +
            "Content-Type: $contentType\r\n" +
            "Content-Disposition: attachment; filename=\"$downloadFileName\"\r\n" +
            "Content-Length: ${file.length()}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.US_ASCII))
        FileInputStream(file).use { fis ->
            val buf = ByteArray(65_536)
            while (true) {
                val n = fis.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
            }
        }
        out.flush()
    }

    private fun readJsonBody(input: BufferedInputStream, headers: Map<String, String>): JSONObject? {
        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 12 * 1024 * 1024) ?: 0
        val bodyBytes = ByteArray(contentLength)
        var readTotal = 0
        while (readTotal < contentLength) {
            val n = input.read(bodyBytes, readTotal, contentLength - readTotal)
            if (n <= 0) break
            readTotal += n
        }
        val bodyStr = String(bodyBytes, 0, readTotal, Charsets.UTF_8)
        return runCatching { JSONObject(bodyStr) }.getOrNull()
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val out = HashMap<String, String>()
        rawQuery.split('&').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(part.substring(0, idx), "UTF-8") }.getOrDefault(part.substring(0, idx))
                val v = runCatching { URLDecoder.decode(part.substring(idx + 1), "UTF-8") }.getOrDefault(part.substring(idx + 1))
                out[k] = v
            }
        }
        return out
    }

    private fun optStringField(json: JSONObject, key: String, default: String = ""): String {
        val raw: Any? = json.opt(key)
        return when (raw) {
            null -> default
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> default
        }
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): ByteArray? {
        val baos = ByteArrayOutputStream()
        var matched = 0
        val target = byteArrayOf(13, 10, 13, 10) // \r\n\r\n
        while (baos.size() < 32_768) {
            val b = input.read()
            if (b == -1) return null
            baos.write(b)
            matched = if (b.toByte() == target[matched]) matched + 1 else if (b.toByte() == target[0]) 1 else 0
            if (matched == 4) return baos.toByteArray()
        }
        return null
    }

    private fun writeHttpResponse(
        out: OutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: String,
        extraHeaders: String = ""
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val headers = "HTTP/1.1 $code $reason\r\n" +
            "Content-Type: $contentType\r\n" +
            extraHeaders +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    companion object {
        internal fun decodeBase64Bytes(input: String): ByteArray? {
            val out = ByteArrayOutputStream()
            var acc = 0
            var bits = 0
            for (ch in input) {
                if (ch.isWhitespace() || ch == '=') continue
                val v = when (ch) {
                    in 'A'..'Z' -> ch.code - 'A'.code
                    in 'a'..'z' -> ch.code - 'a'.code + 26
                    in '0'..'9' -> ch.code - '0'.code + 52
                    '+', '-' -> 62
                    '/', '_' -> 63
                    else -> return null
                }
                acc = (acc shl 6) or v
                bits += 6
                if (bits >= 8) {
                    bits -= 8
                    out.write((acc ushr bits) and 0xFF)
                }
            }
            return out.toByteArray()
        }

        fun detectLocalIpv4Address(): String? {
            return runCatching {
                val candidates = ArrayList<String>()
                val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
                while (ifaces.hasMoreElements()) {
                    val iface = ifaces.nextElement()
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val host = addr.hostAddress ?: continue
                            candidates.add(host)
                        }
                    }
                }
                candidates.firstOrNull { it.startsWith("192.168.") || it.startsWith("10.") || it.startsWith("172.") }
                    ?: candidates.firstOrNull()
            }.getOrNull()
        }

        fun encodeQrMatrix(content: String, size: Int = 33): Array<BooleanArray> {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            return Array(bitMatrix.height) { y ->
                BooleanArray(bitMatrix.width) { x -> bitMatrix.get(x, y) }
            }
        }

        private const val PORTAL_HTML = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>VortixTV Companion</title>
<style>
  *{box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif}
  body{margin:0;background:#06080D;color:#F6F8FC;padding:16px;display:flex;justify-content:center}
  .shell{width:100%;max-width:540px;display:flex;flex-direction:column;gap:14px}
  .card{width:100%;background:#0E1420;border:1px solid rgba(255,255,255,.12);border-radius:18px;padding:18px}
  .subcard{background:#090D16;border:1px solid rgba(255,255,255,.10);border-radius:14px;padding:14px;margin-top:12px}
  h1{margin:0 0 10px;font-size:20px;letter-spacing:1.4px;display:flex;justify-content:space-between;align-items:center}
  h2{margin:0 0 8px;font-size:15px;letter-spacing:.4px;color:#E2E8F0;display:flex;justify-content:space-between;align-items:center}
  .badge{font-size:11px;padding:3px 9px;border-radius:99px;background:rgba(59,130,246,.22);color:#93C5FD;letter-spacing:.6px;font-weight:700}
  .badge.live{background:rgba(16,185,129,.22);color:#6EE7B7}
  .main-tabs{display:flex;flex-wrap:wrap;gap:6px;margin-top:12px}
  .tabs{display:flex;gap:6px;margin-bottom:12px}
  .main-tab,.tab{flex:1 1 auto;padding:9px 8px;border-radius:10px;border:1px solid rgba(255,255,255,.14);background:#151E30;color:#A0AEC0;font-weight:600;font-size:12.5px;cursor:pointer;text-align:center}
  .main-tab.active,.tab.active{background:#FFFFFF;color:#06080D;border-color:#FFFFFF}
  label{display:block;font-size:12px;color:#A0AEC0;margin:10px 0 4px}
  input,select,textarea{width:100%;padding:11px 12px;border-radius:10px;border:1px solid rgba(255,255,255,.15);background:#06080D;color:#FFF;font-size:14.5px}
  textarea{min-height:84px;resize:vertical;font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:12.5px}
  button.primary{width:100%;margin-top:12px;padding:12px;border-radius:10px;border:none;background:#FFFFFF;color:#06080D;font-weight:700;font-size:14.5px;cursor:pointer}
  button.secondary{width:100%;margin-top:10px;padding:10px 12px;border-radius:10px;border:1px solid rgba(255,255,255,.2);background:#151E30;color:#FFF;font-weight:600;font-size:13.5px;cursor:pointer}
  button.mini{padding:7px 10px;border-radius:8px;border:1px solid rgba(255,255,255,.18);background:#151E30;color:#FFF;font-weight:600;font-size:12px;cursor:pointer}
  button.mini.accent{background:#3B82F6;border-color:#60A5FA}
  .dpad{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin:12px 0}
  .rbtn{padding:13px 8px;border-radius:12px;border:1px solid rgba(255,255,255,.14);background:#151E30;color:#FFF;font-weight:700;font-size:14px;cursor:pointer}
  .rbtn:active{background:#3B82F6}
  .rbtn.ok{background:#3B82F6;border-color:#60A5FA}
  .nav-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:6px;margin-top:10px}
  .row{display:flex;gap:8px;align-items:center}
  .list{display:flex;flex-direction:column;gap:8px;max-height:260px;overflow-y:auto;margin-top:10px}
  .list-item{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:10px 12px;border-radius:10px;background:#11192A;border:1px solid rgba(255,255,255,.08)}
  .item-meta{min-width:0;flex:1}
  .item-title{font-size:13.5px;font-weight:600;color:#FFF;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
  .item-sub{font-size:11.5px;color:#94A3B8;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;margin-top:2px}
  .np-box{display:flex;justify-content:space-between;align-items:center;gap:10px;padding:10px 12px;border-radius:12px;background:#090D16;border:1px solid rgba(59,130,246,.28);margin-top:10px}
  .muted{font-size:12px;color:#94A3B8}
  .status{margin-top:4px;font-size:13.5px;min-height:20px;padding:0 4px}
  .hidden{display:none}
</style>
</head>
<body>
<div class="shell">
  <div class="card">
    <h1>VORTIX TV <span class="badge">COMPANION</span></h1>
    <label>4-Digit TV PIN</label>
    <input id="pin" inputmode="numeric" maxlength="4" placeholder="Enter PIN shown on TV" oninput="savePin()">

    <div class="main-tabs">
      <button type="button" class="main-tab active" onclick="setSection('source',this)">Add Source</button>
      <button type="button" class="main-tab" onclick="setSection('remote',this)">Remote &amp; Channels</button>
      <button type="button" class="main-tab" onclick="setSection('subtitle',this)">Subtitles</button>
      <button type="button" class="main-tab" onclick="setSection('keys',this)">Sync &amp; Keys</button>
      <button type="button" class="main-tab" onclick="setSection('dvr',this)">DVR &amp; Backup</button>
    </div>
  </div>

  <!-- SECTION 1: ADD SOURCE -->
  <div id="sec-source" class="card">
    <h2>Add Playlist or Portal <span class="badge">SOURCE</span></h2>
    <div class="tabs">
      <button type="button" class="tab active" onclick="setType('M3U',this)">M3U</button>
      <button type="button" class="tab" onclick="setType('XTREAM',this)">Xtream</button>
      <button type="button" class="tab" onclick="setType('STALKER',this)">Stalker</button>
    </div>
    <label>Name</label>
    <input id="name" placeholder="My IPTV">
    <label id="urlLabel">Playlist URL</label>
    <input id="url" placeholder="https://...">
    <div id="m3uFields">
      <label>Or Upload .m3u / .m3u8 File</label>
      <input id="file" type="file" accept=".m3u,.m3u8,text/plain">
      <label>EPG URL (Optional)</label>
      <input id="epgUrl" placeholder="https://.../guide.xml.gz">
    </div>
    <div id="xtreamFields" class="hidden">
      <label>Username</label><input id="username">
      <label>Password</label><input id="password" type="password">
    </div>
    <div id="stalkerFields" class="hidden">
      <label>MAC Address</label><input id="mac" value="00:1A:79:">
      <label>STB Model</label>
      <select id="stbModel"><option value="MAG254">MAG254</option><option value="MAG250">MAG250</option><option value="MAG322">MAG322</option></select>
    </div>
    <button class="primary" onclick="submitSource()">Send to TV</button>
  </div>

  <!-- SECTION 2: REMOTE + LIVE NOW PLAYING & CHANNEL SWITCHER -->
  <div id="sec-remote" class="card hidden">
    <h2>Live Now Playing <button type="button" class="mini" onclick="refreshNowPlaying()">Refresh</button></h2>
    <div class="np-box">
      <div class="item-meta">
        <div id="npTitle" class="item-title">Tap Refresh to check playback</div>
        <div id="npSub" class="item-sub">Idle</div>
      </div>
      <span id="npBadge" class="badge">IDLE</span>
    </div>

    <div class="subcard">
      <h2>Channel Switcher <button type="button" class="mini accent" onclick="loadChannels()">Load</button></h2>
      <div class="row">
        <input id="chQuery" placeholder="Filter channel name, category or #..." onkeydown="if(event.key==='Enter')loadChannels()">
        <button type="button" class="mini" onclick="loadChannels()">Go</button>
      </div>
      <div id="chList" class="list">
        <div class="muted">Enter PIN and tap Load to browse live TV channels.</div>
      </div>
    </div>

    <div class="subcard">
      <h2>TV Remote &amp; Keyboard</h2>
      <div class="row">
        <input id="tvSearch" placeholder="Channel, movie, series, or EPG show...">
        <button type="button" class="rbtn ok" style="width:92px;padding:11px 8px" onclick="sendSearch()">Search</button>
      </div>
      <div class="nav-grid">
        <button type="button" class="rbtn" onclick="sendKey('home')">Home</button>
        <button type="button" class="rbtn" onclick="sendKey('live')">Live TV</button>
        <button type="button" class="rbtn" onclick="sendKey('search')">Search</button>
        <button type="button" class="rbtn" onclick="sendKey('movies')">Movies</button>
        <button type="button" class="rbtn" onclick="sendKey('series')">Series</button>
        <button type="button" class="rbtn" onclick="sendKey('settings')">Settings</button>
      </div>
      <div class="dpad">
        <button type="button" class="rbtn" onclick="sendKey('back')">Back</button>
        <button type="button" class="rbtn" onclick="sendKey('up')">▲</button>
        <button type="button" class="rbtn" onclick="sendKey('ch_up')">CH +</button>
        <button type="button" class="rbtn" onclick="sendKey('left')">◀</button>
        <button type="button" class="rbtn ok" onclick="sendKey('ok')">OK</button>
        <button type="button" class="rbtn" onclick="sendKey('right')">▶</button>
        <button type="button" class="rbtn" onclick="sendKey('playpause')">⏯</button>
        <button type="button" class="rbtn" onclick="sendKey('down')">▼</button>
        <button type="button" class="rbtn" onclick="sendKey('ch_down')">CH −</button>
      </div>
      <div class="row">
        <button type="button" class="secondary" style="margin-top:0" onclick="sendKey('info')">Telemetry Info</button>
        <button type="button" class="secondary" style="margin-top:0" onclick="sendKey('pip')">PiP Mode</button>
      </div>
    </div>
  </div>

  <!-- SECTION 3: SUBTITLE UPLOAD -->
  <div id="sec-subtitle" class="card hidden">
    <h2>Subtitle Upload <span class="badge">.SRT / .VTT</span></h2>
    <div class="muted">Upload an external subtitle track straight to the active TV player.</div>
    <label>Choose Subtitle File (.srt, .vtt, .ass)</label>
    <input id="subFile" type="file" accept=".srt,.vtt,.ass,.ssa,text/plain">
    <label>Or Paste Subtitle Text Directly</label>
    <input id="subFileName" placeholder="track.srt" value="companion.srt">
    <textarea id="subText" placeholder="1&#10;00:00:01,000 --> 00:00:04,000&#10;Hello from VortixTV Companion"></textarea>
    <button type="button" class="primary" onclick="uploadSubtitle()">Send Subtitle to TV</button>
  </div>

  <!-- SECTION 4: PUSH VTX1 SYNC CODE & API KEYS -->
  <div id="sec-keys" class="card hidden">
    <h2>Push Sync Code &amp; API Keys <span class="badge">VTX1</span></h2>
    <div class="muted">Avoid typing long keys on the TV remote — paste and push them over LAN.</div>
    <label>VTX1: Sync Code</label>
    <textarea id="vtx1Code" placeholder="VTX1:..."></textarea>
    <label>TMDB API Key</label>
    <input id="tmdbKey" placeholder="Optional TMDB v3 API key">
    <label>OpenSubtitles API Key</label>
    <input id="openSubKey" placeholder="Optional OpenSubtitles REST API key">
    <button type="button" class="primary" onclick="pushSyncConfig()">Push Keys &amp; Config to TV</button>
  </div>

  <!-- SECTION 5: DVR DOWNLOADS & BACKUP / RESTORE -->
  <div id="sec-dvr" class="card hidden">
    <h2>DVR Recordings (.ts) <button type="button" class="mini accent" onclick="loadRecordings()">Load</button></h2>
    <div id="dvrList" class="list">
      <div class="muted">Tap Load to view recorded DVR clips available for download.</div>
    </div>

    <div class="subcard">
      <h2>Backup &amp; Restore <span class="badge">JSON</span></h2>
      <button type="button" class="primary" onclick="downloadBackup()">Download Backup (.json)</button>
      <label style="margin-top:14px">Restore Backup JSON to TV</label>
      <input id="backupFile" type="file" accept=".json,application/json">
      <button type="button" class="secondary" onclick="uploadRestore()">Restore Backup to TV</button>
    </div>
  </div>

  <div id="status" class="status"></div>
</div>
<script>
let currentType = 'M3U';
(function initPin() {
  try {
    const saved = sessionStorage.getItem('vortix_pin');
    if (saved) document.getElementById('pin').value = saved;
  } catch (_) {}
})();
function savePin() {
  try { sessionStorage.setItem('vortix_pin', document.getElementById('pin').value.trim()); } catch (_) {}
}
function getPin() { return document.getElementById('pin').value.trim(); }
function setStatus(msg, ok) {
  const st = document.getElementById('status');
  st.style.color = ok === true ? '#10B981' : (ok === false ? '#EF4444' : '#93C5FD');
  st.textContent = msg;
}
function setSection(sec, btn) {
  document.querySelectorAll('.main-tab').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
  ['source','remote','subtitle','keys','dvr'].forEach(id => {
    document.getElementById('sec-' + id).classList.toggle('hidden', id !== sec);
  });
  if (sec === 'remote' && getPin().length === 4) { refreshNowPlaying(); }
  if (sec === 'dvr' && getPin().length === 4) { loadRecordings(); }
}
function setType(t, btn) {
  currentType = t;
  document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
  document.getElementById('m3uFields').classList.toggle('hidden', t !== 'M3U');
  document.getElementById('xtreamFields').classList.toggle('hidden', t !== 'XTREAM');
  document.getElementById('stalkerFields').classList.toggle('hidden', t !== 'STALKER');
  document.getElementById('urlLabel').textContent = t === 'M3U' ? 'Playlist URL' : (t === 'XTREAM' ? 'Server URL' : 'Portal URL');
}
async function submitSource() {
  setStatus('Sending...', null);
  let m3uContent = '';
  const f = document.getElementById('file').files[0];
  if (currentType === 'M3U' && f) m3uContent = await f.text();
  const payload = {
    pin: getPin(),
    type: currentType,
    name: document.getElementById('name').value.trim(),
    url: document.getElementById('url').value.trim(),
    username: document.getElementById('username').value.trim(),
    password: document.getElementById('password').value.trim(),
    mac: document.getElementById('mac').value.trim(),
    stbModel: document.getElementById('stbModel').value,
    epgUrl: document.getElementById('epgUrl').value.trim(),
    m3uContent
  };
  try {
    const r = await fetch('/api/source', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)});
    const j = await r.json();
    setStatus(j.ok ? 'Sent to TV. Syncing now.' : (j.error || 'Failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
async function refreshNowPlaying() {
  const pin = getPin();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  try {
    const r = await fetch('/api/now-playing?pin=' + encodeURIComponent(pin));
    const j = await r.json();
    if (!j.ok) { setStatus(j.error || 'Failed to query playback', false); return; }
    document.getElementById('npTitle').textContent = j.title || 'Nothing Playing';
    document.getElementById('npSub').textContent = j.subtitle || (j.isPlaying ? 'Playing on TV' : 'Idle');
    const badge = document.getElementById('npBadge');
    badge.textContent = j.isPlaying ? 'PLAYING' : 'IDLE';
    badge.className = j.isPlaying ? 'badge live' : 'badge';
  } catch (e) { setStatus('Connection failed', false); }
}
async function loadChannels() {
  const pin = getPin();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  const q = document.getElementById('chQuery').value.trim();
  const list = document.getElementById('chList');
  list.textContent = 'Loading...';
  try {
    const r = await fetch('/api/channels?pin=' + encodeURIComponent(pin) + '&q=' + encodeURIComponent(q));
    const j = await r.json();
    if (!j.ok) { list.textContent = j.error || 'Failed'; setStatus(j.error || 'Failed', false); return; }
    list.innerHTML = '';
    const arr = j.channels || [];
    if (arr.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'muted';
      empty.textContent = 'No matching channels.';
      list.appendChild(empty);
      return;
    }
    arr.forEach(ch => {
      const row = document.createElement('div');
      row.className = 'list-item';
      const meta = document.createElement('div');
      meta.className = 'item-meta';
      const t = document.createElement('div');
      t.className = 'item-title';
      t.textContent = (ch.number > 0 ? ('#' + ch.number + '  ') : '') + ch.title;
      const s = document.createElement('div');
      s.className = 'item-sub';
      s.textContent = ch.category || 'Live TV';
      meta.appendChild(t);
      meta.appendChild(s);
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'mini accent';
      btn.textContent = 'Tune';
      btn.onclick = () => switchChannel(ch.id, ch.title);
      row.appendChild(meta);
      row.appendChild(btn);
      list.appendChild(row);
    });
    setStatus('Loaded ' + arr.length + ' channels', true);
  } catch (e) { list.textContent = 'Connection failed'; setStatus('Connection failed', false); }
}
async function switchChannel(channelId, title) {
  const pin = getPin();
  try {
    const r = await fetch('/api/switch-channel', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,channelId})});
    const j = await r.json();
    setStatus(j.ok ? ('Tuned: ' + title) : (j.error || 'Switch failed'), !!j.ok);
    if (j.ok) setTimeout(refreshNowPlaying, 600);
  } catch (e) { setStatus('Connection failed', false); }
}
async function sendKey(k) {
  const pin = getPin();
  try {
    const r = await fetch('/api/remote', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,action:'key',key:k})});
    const j = await r.json();
    setStatus(j.ok ? ('Sent: ' + k.toUpperCase()) : (j.error || 'Failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
async function sendSearch() {
  const pin = getPin();
  const query = document.getElementById('tvSearch').value.trim();
  if (!query) return;
  try {
    const r = await fetch('/api/remote', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,action:'search',query})});
    const j = await r.json();
    setStatus(j.ok ? ('Searching TV for "' + query + '"') : (j.error || 'Failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
function fileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const res = String(reader.result || '');
      resolve(res.indexOf(',') >= 0 ? res.slice(res.indexOf(',') + 1) : res);
    };
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}
async function uploadSubtitle() {
  const pin = getPin();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  const f = document.getElementById('subFile').files[0];
  const text = document.getElementById('subText').value;
  let payload = { pin };
  try {
    if (f) {
      payload.fileName = f.name;
      payload.contentBase64 = await fileToBase64(f);
    } else if (text.trim()) {
      payload.fileName = document.getElementById('subFileName').value.trim() || 'companion.srt';
      payload.text = text;
    } else {
      setStatus('Choose a subtitle file or paste subtitle text first', false);
      return;
    }
    setStatus('Uploading subtitle...', null);
    const r = await fetch('/api/subtitle', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)});
    const j = await r.json();
    setStatus(j.ok ? (j.message || ('Uploaded ' + payload.fileName)) : (j.error || 'Upload failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
async function pushSyncConfig() {
  const pin = getPin();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  const payload = {
    pin,
    vtx1Code: document.getElementById('vtx1Code').value.trim(),
    tmdbKey: document.getElementById('tmdbKey').value.trim(),
    openSubKey: document.getElementById('openSubKey').value.trim()
  };
  setStatus('Pushing config to TV...', null);
  try {
    const r = await fetch('/api/sync-config', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)});
    const j = await r.json();
    setStatus(j.ok ? (j.message || 'Config synced to TV!') : (j.error || 'Sync failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
async function loadRecordings() {
  const pin = getPin();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  const list = document.getElementById('dvrList');
  list.textContent = 'Loading...';
  try {
    const r = await fetch('/api/recordings?pin=' + encodeURIComponent(pin));
    const j = await r.json();
    if (!j.ok) { list.textContent = j.error || 'Failed'; setStatus(j.error || 'Failed', false); return; }
    list.innerHTML = '';
    const arr = j.recordings || [];
    if (arr.length === 0) {
      const empty = document.createElement('div');
      empty.className = 'muted';
      empty.textContent = 'No DVR recordings found on TV.';
      list.appendChild(empty);
      return;
    }
    arr.forEach(rec => {
      const row = document.createElement('div');
      row.className = 'list-item';
      const meta = document.createElement('div');
      meta.className = 'item-meta';
      const t = document.createElement('div');
      t.className = 'item-title';
      t.textContent = rec.title || ('Recording #' + rec.id);
      const mb = ((rec.fileSizeBytes || 0) / 1048576).toFixed(1);
      const s = document.createElement('div');
      s.className = 'item-sub';
      s.textContent = mb + ' MB' + (rec.downloadable === false ? ' • External Storage' : ' • MPEG-TS');
      meta.appendChild(t);
      meta.appendChild(s);
      row.appendChild(meta);
      if (rec.downloadable !== false) {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'mini accent';
        btn.textContent = 'Download .ts';
        btn.onclick = () => {
          window.location.href = '/api/recordings/download?pin=' + encodeURIComponent(pin) + '&id=' + encodeURIComponent(rec.id);
        };
        row.appendChild(btn);
      }
      list.appendChild(row);
    });
    setStatus('Loaded ' + arr.length + ' DVR recordings', true);
  } catch (e) { list.textContent = 'Connection failed'; setStatus('Connection failed', false); }
}
function downloadBackup() {
  const pin = getPin();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  window.location.href = '/api/backup?pin=' + encodeURIComponent(pin);
  setStatus('Downloading backup JSON...', true);
}
async function uploadRestore() {
  const pin = getPin();
  const f = document.getElementById('backupFile').files[0];
  if (!f) { setStatus('Select a .json backup file first', false); return; }
  setStatus('Restoring backup on TV...', null);
  try {
    const backupJson = await f.text();
    const r = await fetch('/api/restore', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,backupJson})});
    const j = await r.json();
    setStatus(j.ok ? (j.message || 'Backup restored!') : (j.error || 'Restore failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
</script>
</body>
</html>"""
    }
}
