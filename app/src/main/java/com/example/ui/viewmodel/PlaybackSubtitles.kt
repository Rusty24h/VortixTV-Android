package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.PreferencesRepository
import com.example.data.model.SubtitleEncoding
import com.example.data.model.VortixSettings
import com.example.data.remote.OnlineSubtitleClient
import com.example.data.remote.OnlineSubtitleResult
import java.io.File
import java.nio.charset.Charset
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PlaybackSubtitles(
    private val scope: CoroutineScope,
    private val preferencesRepository: PreferencesRepository,
    private val settings: StateFlow<VortixSettings>,
    private val appContext: Context?,
    private val onlineSubtitleClient: OnlineSubtitleClient?,
    private val activeSession: MutableStateFlow<PlaybackSession?>,
    private val showStatus: (String) -> Unit
) {
    private var rawSidecarSubtitleBytes: ByteArray? = null
    private var rawSidecarSubtitleExt: String = "srt"
    private var rawSidecarSubtitleLabel: String = ""
    private var rawSidecarSubtitleAlreadyUtf8: Boolean = false
    private var lastOnlineSubtitleResult: OnlineSubtitleResult? = null
    private var sidecarSubtitleRenderJob: Job? = null

    private val _onlineSubtitleResults = MutableStateFlow<List<OnlineSubtitleResult>>(emptyList())
    val onlineSubtitleResults: StateFlow<List<OnlineSubtitleResult>> = _onlineSubtitleResults.asStateFlow()

    private val _isSearchingOnlineSubtitles = MutableStateFlow(false)
    val isSearchingOnlineSubtitles: StateFlow<Boolean> = _isSearchingOnlineSubtitles.asStateFlow()

    private val _onlineSubtitleStatus = MutableStateFlow("")
    val onlineSubtitleStatus: StateFlow<String> = _onlineSubtitleStatus.asStateFlow()

    // Online Subtitles Search & Download
    fun clearOnlineSubtitleState() {
        _onlineSubtitleResults.value = emptyList()
        _onlineSubtitleStatus.value = ""
        _isSearchingOnlineSubtitles.value = false
    }

    fun searchOnlineSubtitles(customQuery: String = "", languageOverride: String? = null) {
        val client = onlineSubtitleClient ?: return
        val session = activeSession.value ?: return
        val queryTitle = customQuery.trim().ifBlank { session.stream.title }
        val lang = languageOverride ?: settings.value.preferredSubtitleLanguage
        scope.launch {
            _isSearchingOnlineSubtitles.value = true
            _onlineSubtitleStatus.value = "Searching online subtitles…"
            client.searchSubtitles(
                rawTitle = queryTitle,
                languageCode = lang,
                year = session.stream.year,
                season = session.activeEpisode?.seasonNumber,
                episode = session.activeEpisode?.episodeNumber,
                freeProvidersEnabled = settings.value.onlineSubtitlesFreeEnabled,
                openSubtitlesApiKey = settings.value.openSubtitlesApiKey
            ).onSuccess { list ->
                _onlineSubtitleResults.value = list
                _onlineSubtitleStatus.value = if (list.isEmpty()) "No matching online subtitles found" else "Found ${list.size} subtitles"
            }.onFailure { err ->
                _onlineSubtitleResults.value = emptyList()
                _onlineSubtitleStatus.value = "Search failed: ${err.message ?: "Network error"}"
            }
            _isSearchingOnlineSubtitles.value = false
        }
    }

    fun clearSidecarSubtitleCache() {
        sidecarSubtitleRenderJob?.cancel()
        sidecarSubtitleRenderJob = null
        rawSidecarSubtitleBytes = null
        rawSidecarSubtitleExt = "srt"
        rawSidecarSubtitleLabel = ""
        rawSidecarSubtitleAlreadyUtf8 = false
        lastOnlineSubtitleResult = null
    }

    private fun resolveDisplayName(ctx: Context, uri: Uri): String {
        var name: String? = null
        if (uri.scheme.equals("content", ignoreCase = true)) {
            runCatching {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            name = cursor.getString(idx)
                        }
                    }
                }
            }
        }
        return name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Local Subtitle"
    }

    private fun extractSubtitleExtension(fileNameOrPath: String): String {
        val ext = fileNameOrPath
            .substringBefore('?')
            .substringAfterLast('/', fileNameOrPath)
            .substringAfterLast('.', "")
            .lowercase(Locale.US)
        return when (ext) {
            "vtt", "ass", "ssa", "ttml", "xml", "srt" -> ext
            else -> "srt"
        }
    }

    private suspend fun renderSidecarSubtitleToCache(
        ctx: Context,
        rawBytes: ByteArray,
        ext: String,
        encoding: SubtitleEncoding,
        offsetMs: Long
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val charset = runCatching { Charset.forName(encoding.charsetName) }.getOrDefault(Charsets.UTF_8)
            val decoded = OnlineSubtitleClient.decodeSubtitleBytes(rawBytes, charset)
            val shifted = OnlineSubtitleClient.shiftSubtitleTimestamps(decoded, offsetMs)
            val subDir = File(ctx.cacheDir, "subtitles").apply { mkdirs() }
            val nonce = System.nanoTime()
            val safeExt = ext.lowercase(Locale.US).ifBlank { "srt" }
            val outFile = File(subDir, "active_sub_$nonce.$safeExt")
            outFile.writeText(shifted, Charsets.UTF_8)
            subDir.listFiles { f -> f.name.startsWith("active_sub_") && f.name != outFile.name }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(1)
                ?.forEach { old -> runCatching { old.delete() } }
            Uri.fromFile(outFile)
        }.getOrNull()
    }

    private fun reprocessActiveSidecarSubtitle(
        encoding: SubtitleEncoding,
        offsetMs: Long,
        encodingChanged: Boolean
    ) {
        if (activeSession.value == null) return
        val bytes = rawSidecarSubtitleBytes ?: return
        val ctx = appContext ?: return
        val ext = rawSidecarSubtitleExt
        val label = rawSidecarSubtitleLabel.ifBlank { activeSession.value?.localSubtitleLabel.orEmpty() }
        val onlineResult = lastOnlineSubtitleResult
        val alreadyUtf8 = rawSidecarSubtitleAlreadyUtf8

        sidecarSubtitleRenderJob?.cancel()
        sidecarSubtitleRenderJob = scope.launch {
            if (encodingChanged && onlineResult != null && onlineSubtitleClient != null) {
                val redownloaded = onlineSubtitleClient.downloadSubtitle(onlineResult, encoding).getOrNull()
                if (redownloaded != null) {
                    val freshBytes = withContext(Dispatchers.IO) {
                        runCatching { redownloaded.path?.let { File(it).readBytes() } }.getOrNull()
                    }
                    if (freshBytes != null && freshBytes.isNotEmpty()) {
                        rawSidecarSubtitleBytes = freshBytes
                        rawSidecarSubtitleAlreadyUtf8 = true
                        val outUri = renderSidecarSubtitleToCache(
                            ctx = ctx,
                            rawBytes = freshBytes,
                            ext = ext,
                            encoding = SubtitleEncoding.UTF_8,
                            offsetMs = offsetMs
                        )
                        val latest = activeSession.value ?: return@launch
                        activeSession.value = latest.copy(
                            localSubtitleUri = outUri ?: redownloaded,
                            localSubtitleLabel = label
                        )
                        return@launch
                    }
                }
            }

            val effectiveEncoding = if (alreadyUtf8 && !encodingChanged) SubtitleEncoding.UTF_8 else encoding
            val outUri = renderSidecarSubtitleToCache(
                ctx = ctx,
                rawBytes = bytes,
                ext = ext,
                encoding = effectiveEncoding,
                offsetMs = offsetMs
            ) ?: return@launch
            val latest = activeSession.value ?: return@launch
            activeSession.value = latest.copy(
                localSubtitleUri = outUri,
                localSubtitleLabel = label
            )
        }
    }

    fun downloadAndAttachOnlineSubtitle(result: OnlineSubtitleResult) {
        val client = onlineSubtitleClient ?: return
        sidecarSubtitleRenderJob?.cancel()
        sidecarSubtitleRenderJob = scope.launch {
            _onlineSubtitleStatus.value = "Downloading ${result.languageName} (${result.format.uppercase(Locale.US)})…"
            val encoding = settings.value.subtitleEncoding
            val offsetMs = settings.value.subtitleOffsetMs
            client.downloadSubtitle(result, encoding, settings.value.openSubtitlesApiKey)
                .onSuccess { uri ->
                    if (activeSession.value == null) return@onSuccess
                    val label = "${result.languageName} • ${result.title.take(24)}"
                    val ext = extractSubtitleExtension(uri.path ?: ".${result.format}")
                    val downloadedBytes = withContext(Dispatchers.IO) {
                        runCatching {
                            uri.path?.let { path ->
                                val f = File(path)
                                if (f.exists()) f.readBytes() else null
                            } ?: appContext?.contentResolver?.openInputStream(uri)?.use { it.readBytes() }
                        }.getOrNull()
                    }
                    var finalUri = uri
                    if (downloadedBytes != null && downloadedBytes.isNotEmpty()) {
                        rawSidecarSubtitleBytes = downloadedBytes
                        rawSidecarSubtitleExt = ext
                        rawSidecarSubtitleLabel = label
                        rawSidecarSubtitleAlreadyUtf8 = true
                        lastOnlineSubtitleResult = result
                        val ctx = appContext
                        if (ctx != null && offsetMs != 0L) {
                            renderSidecarSubtitleToCache(
                                ctx = ctx,
                                rawBytes = downloadedBytes,
                                ext = ext,
                                encoding = SubtitleEncoding.UTF_8,
                                offsetMs = offsetMs
                            )?.let { shiftedUri ->
                                finalUri = shiftedUri
                            }
                        }
                    }
                    val current = activeSession.value ?: return@onSuccess
                    activeSession.value = current.copy(
                        localSubtitleUri = finalUri,
                        localSubtitleLabel = label
                    )
                    _onlineSubtitleStatus.value = "Loaded: ${result.languageName}"
                    showStatus("Subtitle attached: ${result.languageName}")
                }
                .onFailure { err ->
                    _onlineSubtitleStatus.value = "Download failed: ${err.message}"
                    showStatus("Subtitle download failed")
                }
        }
    }

    // Local sidecar subtitle attachment during playback
    fun attachUploadedSubtitleBytes(fileName: String, bytes: ByteArray): Pair<Boolean, String> {
        val current = activeSession.value ?: return false to "Start playing a video on TV first"
        val ctx = appContext ?: return false to "Storage unavailable"
        if (bytes.isEmpty()) return false to "Subtitle file is empty"
        val label = fileName.trim().ifBlank { "Companion Subtitle.srt" }
        val ext = extractSubtitleExtension(label)
        sidecarSubtitleRenderJob?.cancel()
        sidecarSubtitleRenderJob = scope.launch {
            rawSidecarSubtitleBytes = bytes
            rawSidecarSubtitleExt = ext
            rawSidecarSubtitleLabel = label
            rawSidecarSubtitleAlreadyUtf8 = false
            lastOnlineSubtitleResult = null
            val cfg = settings.value
            val outUri = renderSidecarSubtitleToCache(
                ctx = ctx,
                rawBytes = bytes,
                ext = ext,
                encoding = cfg.subtitleEncoding,
                offsetMs = cfg.subtitleOffsetMs
            )
            val latest = activeSession.value ?: return@launch
            if (outUri != null) {
                activeSession.value = latest.copy(
                    localSubtitleUri = outUri,
                    localSubtitleLabel = label
                )
                showStatus("Phone subtitle loaded: $label")
            }
        }
        return true to "Loaded $label on TV"
    }

    fun attachLocalSubtitle(uri: Uri) {
        val current = activeSession.value ?: return
        val ctx = appContext
        if (ctx == null) {
            val label = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Local Subtitle" } ?: "Local Subtitle"
            activeSession.value = current.copy(localSubtitleUri = uri, localSubtitleLabel = label)
            showStatus("Loaded subtitle: $label")
            return
        }
        sidecarSubtitleRenderJob?.cancel()
        sidecarSubtitleRenderJob = scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val displayName = resolveDisplayName(ctx, uri)
                    val ext = extractSubtitleExtension(displayName)
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Cannot read subtitle file")
                    if (bytes.isEmpty()) error("Subtitle file is empty")
                    Triple(bytes, ext, displayName)
                }
            }
            loaded.onSuccess { (bytes, ext, label) ->
                if (activeSession.value == null) return@onSuccess
                rawSidecarSubtitleBytes = bytes
                rawSidecarSubtitleExt = ext
                rawSidecarSubtitleLabel = label
                rawSidecarSubtitleAlreadyUtf8 = false
                lastOnlineSubtitleResult = null
                val cfg = settings.value
                val outUri = renderSidecarSubtitleToCache(
                    ctx = ctx,
                    rawBytes = bytes,
                    ext = ext,
                    encoding = cfg.subtitleEncoding,
                    offsetMs = cfg.subtitleOffsetMs
                )
                val latest = activeSession.value ?: return@onSuccess
                activeSession.value = latest.copy(
                    localSubtitleUri = outUri ?: uri,
                    localSubtitleLabel = label
                )
                showStatus("Loaded subtitle: $label")
            }.onFailure { err ->
                showStatus("Subtitle load failed: ${err.message ?: "Unreadable file"}")
            }
        }
    }

    fun setSubtitleEncoding(enc: SubtitleEncoding) = scope.launch {
        preferencesRepository.update { it.copy(subtitleEncoding = enc) }
        if (activeSession.value != null && rawSidecarSubtitleBytes != null) {
            reprocessActiveSidecarSubtitle(
                encoding = enc,
                offsetMs = settings.value.subtitleOffsetMs,
                encodingChanged = true
            )
        }
    }

    fun setSubtitleFontSize(sp: Int) = scope.launch {
        preferencesRepository.update { it.copy(subtitleFontSizeSp = sp.coerceIn(12, 32)) }
    }

    fun setSubtitleOffsetMs(offsetMs: Long) = scope.launch {
        val clamped = offsetMs.coerceIn(-5000L, 5000L)
        preferencesRepository.update { it.copy(subtitleOffsetMs = clamped) }
        if (activeSession.value != null && rawSidecarSubtitleBytes != null) {
            reprocessActiveSidecarSubtitle(
                encoding = settings.value.subtitleEncoding,
                offsetMs = clamped,
                encodingChanged = false
            )
        }
    }

    fun setSubtitleBgOpacity(opacity: Float) = scope.launch {
        preferencesRepository.update { it.copy(subtitleBgOpacity = opacity.coerceIn(0f, 1f)) }
    }
}
