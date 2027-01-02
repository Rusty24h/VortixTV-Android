package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.data.model.BufferProfile
import com.example.data.model.DrmScheme
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamTelemetry
import okhttp3.OkHttpClient
import java.util.Locale

enum class VideoAspectMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    ZOOM("Zoom", AspectRatioFrameLayout.RESIZE_MODE_ZOOM);

    fun next(): VideoAspectMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class TrackOption(
    val id: String,
    val label: String,
    val language: String,
    val group: TrackGroup,
    val trackIndex: Int,
    val isSelected: Boolean,
    val trackType: Int
)

data class VideoQualityOption(
    val id: String,
    val label: String,
    val height: Int,
    val bitrateKbps: Int,
    val group: TrackGroup,
    val trackIndex: Int,
    val isSelected: Boolean,
    val shortLabel: String = if (height >= 2160) "4K" else if (height > 0) "${height}p" else "HD",
    val width: Int = 0,
    val frameRate: Float = 0f,
    val codec: String = "",
    val isSupported: Boolean = true
)

@OptIn(UnstableApi::class)
object VortixPlayerFactory {

    fun detectFfmpegAudioAvailable(): Boolean {
        return runCatching {
            val clazz = Class.forName("androidx.media3.decoder.ffmpeg.FfmpegLibrary")
            val isAvail = clazz.getMethod("isAvailable")
            (isAvail.invoke(null) as? Boolean) == true
        }.getOrDefault(false)
    }

    fun createPlayer(
        context: Context,
        bufferProfile: BufferProfile = BufferProfile.BALANCED,
        preferHardwareDecoding: Boolean = true,
        autoFrameRateEnabled: Boolean = true,
        preferredAudioLanguage: String = "",
        preferredSubtitleLanguage: String = "",
        audioSyncProcessor: AudioSyncOffsetProcessor? = null,
        timeshiftBackBufferMinutes: Int = 0,
        handleAudioFocus: Boolean = true,
        audioPassthroughEnabled: Boolean = false,
        live: Boolean = false
    ): ExoPlayer {
        val backBufferMs = (timeshiftBackBufferMinutes.coerceIn(0, 30) * 60_000)
        val loadControlBuilder = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferProfile.minBufferMs,
                bufferProfile.maxBufferMs,
                PlaybackRecovery.startBufferMs(bufferProfile, live),
                bufferProfile.bufferForRebufferMs
            )
        if (backBufferMs > 0) {
            val maxHeap = Runtime.getRuntime().maxMemory().coerceAtLeast(128L * 1024L * 1024L)
            val safeBackBytes = (maxHeap / 10L).coerceIn(16L * 1024L * 1024L, 48L * 1024L * 1024L).toInt()
            loadControlBuilder
                .setBackBuffer(backBufferMs, true)
                .setTargetBufferBytes(safeBackBytes)
                .setPrioritizeTimeOverSizeThresholds(false)
        }
        val loadControl = loadControlBuilder.build()

        val audioSyncOffsetMs = audioSyncProcessor?.getOffsetMs() ?: 0L
        val useDirectPassthrough = audioPassthroughEnabled && audioSyncOffsetMs == 0L

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                ctx: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink? {
                if (useDirectPassthrough) {
                    // Omit PCM AudioSyncOffsetProcessor so Media3 passes AC3/E-AC3/DTS bitstreams directly over HDMI
                    return DefaultAudioSink.Builder(ctx)
                        .setEnableFloatOutput(false)
                        .setEnableAudioTrackPlaybackParams(false)
                        .build()
                }
                if (audioSyncProcessor == null) {
                    return super.buildAudioSink(ctx, enableFloatOutput, enableAudioTrackPlaybackParams)
                }
                return DefaultAudioSink.Builder(ctx)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioSyncProcessor))
                    .build()
            }
        }.apply {
            setExtensionRendererMode(
                if (useDirectPassthrough || preferHardwareDecoding) {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                } else {
                    DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                }
            )
            setEnableDecoderFallback(true)
            if (!preferHardwareDecoding) {
                setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
                    val decoders = MediaCodecSelector.DEFAULT.getDecoderInfos(
                        mimeType,
                        requiresSecureDecoder,
                        requiresTunnelingDecoder
                    )
                    decoders.sortedBy { info ->
                        val name = info.name.lowercase(Locale.US)
                        val isSw = info.softwareOnly || name.startsWith("c2.android.") || name.startsWith("omx.google.")
                        if (isSw) 0 else 1
                    }
                }
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val player = ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(true)
            .setVideoChangeFrameRateStrategy(
                if (autoFrameRateEnabled) {
                    C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
                } else {
                    C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
                }
            )
            .build()
        applyPreferredLanguages(player, preferredAudioLanguage, preferredSubtitleLanguage)
        return player
    }

    fun applyPreferredLanguages(
        player: ExoPlayer,
        preferredAudioLanguage: String,
        preferredSubtitleLanguage: String
    ) {
        val builder = player.trackSelectionParameters.buildUpon()
        val audioCode = preferredAudioLanguage.trim().lowercase(Locale.US)
        if (audioCode.isNotEmpty() && audioCode != "auto") {
            builder.setPreferredAudioLanguages(audioCode)
        } else {
            builder.setPreferredAudioLanguages()
        }
        val subCode = preferredSubtitleLanguage.trim().lowercase(Locale.US)
        if (subCode.isEmpty() || subCode == "off") {
            builder.setPreferredTextLanguages()
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
        } else {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setPreferredTextLanguages(subCode)
        }
        player.trackSelectionParameters = builder.build()
    }

    private val TS_EXT_PATH_RE = Regex("""\.ts(?=$|[?#])""", RegexOption.IGNORE_CASE)
    private val TS_QUERY_EXT_RE = Regex("""([?&](?:extension|output|format|type)=)(?:mpegts|ts)(?=$|[&#])""", RegexOption.IGNORE_CASE)
    private val XTREAM_LIVE_NO_EXT_RE = Regex("""^(https?://[^/?#]+)(/live)?(/[^/?#]+/[^/?#]+/\d+)(/?)$""", RegexOption.IGNORE_CASE)
    private val NON_TS_MEDIA_EXT_RE = Regex("""\.(?:m3u8|mpd|ism|mp4|mkv|avi|mov|webm|flv|mp3|aac|flac|ogg)(?=$|[?#])""", RegexOption.IGNORE_CASE)

    /**
     * Converts a failed MPEG-TS live stream URL into its equivalent HLS (`.m3u8`) fallback URL.
     * Supports explicit `.ts` paths, query parameters (`extension=ts`, `output=ts`, `output=mpegts`,
     * `format=ts`, `type=ts`), pipe-header suffixes (`url|User-Agent=...`), and extensionless
     * Xtream raw MPEG-TS endpoints (`/user/pass/12345` or `/live/user/pass/12345`).
     * Returns `null` if the URL is already HLS/DASH/VOD or cannot safely be rewritten to HLS.
     */
    fun buildTsToHlsFallbackUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val pipeIdx = trimmed.indexOf('|')
        val basePart = if (pipeIdx >= 0) trimmed.substring(0, pipeIdx) else trimmed
        val pipeSuffix = if (pipeIdx >= 0) trimmed.substring(pipeIdx) else ""

        // Never rewrite URLs that are already HLS, DASH, or VOD containers
        if (NON_TS_MEDIA_EXT_RE.containsMatchIn(basePart) ||
            basePart.contains("extension=m3u8", ignoreCase = true) ||
            basePart.contains("output=m3u8", ignoreCase = true) ||
            basePart.contains("output=hls", ignoreCase = true) ||
            basePart.contains("format=m3u8", ignoreCase = true)
        ) {
            return null
        }

        // 1. Explicit query parameter: extension=ts / output=ts / output=mpegts / format=ts / type=ts
        if (TS_QUERY_EXT_RE.containsMatchIn(basePart)) {
            val rewritten = TS_QUERY_EXT_RE.replace(basePart) { m ->
                val prefix = m.groupValues[1]
                val replacement = if (m.value.endsWith("mpegts", ignoreCase = true) &&
                    prefix.contains("output=", ignoreCase = true)
                ) "hls" else "m3u8"
                "$prefix$replacement"
            }
            if (rewritten != basePart) return rewritten + pipeSuffix
        }

        // 2. Explicit `.ts` path segment before query/fragment/end
        if (TS_EXT_PATH_RE.containsMatchIn(basePart)) {
            val rewritten = TS_EXT_PATH_RE.replaceFirst(basePart, ".m3u8")
            if (rewritten != basePart) return rewritten + pipeSuffix
        }

        // 3. Extensionless Xtream MPEG-TS live endpoint: http://host/user/pass/12345 or /live/user/pass/12345
        val qIdx = basePart.indexOf('?')
        val pathOnly = if (qIdx >= 0) basePart.substring(0, qIdx) else basePart
        val querySuffix = if (qIdx >= 0) basePart.substring(qIdx) else ""
        val xtMatch = XTREAM_LIVE_NO_EXT_RE.matchEntire(pathOnly)
        if (xtMatch != null) {
            val host = xtMatch.groupValues[1]
            val rest = xtMatch.groupValues[3]
            return "$host/live$rest.m3u8$querySuffix$pipeSuffix"
        }

        return null
    }

    fun prepareStream(
        player: ExoPlayer,
        context: Context,
        okHttpClient: OkHttpClient,
        stream: StreamItemEntity,
        resolvedUrl: String,
        startPositionMs: Long = 0L,
        localSubtitleUri: Uri? = null,
        defaultUserAgent: String = "VortixTV-Android/2.0 (ExoPlayer/Media3)",
        credentialRefresher: ((reason: String) -> RefreshedStreamCredentials?)? = null,
        onSessionCreated: ((StreamSessionState) -> Unit)? = null
    ) {
        val mediaSourceFactory = VortixDrmEngine.buildMediaSourceFactory(
            context = context,
            okHttpClient = okHttpClient,
            stream = stream,
            defaultUserAgent = defaultUserAgent,
            resolvedUrl = resolvedUrl,
            credentialRefresher = credentialRefresher,
            onSessionCreated = onSessionCreated
        )
        val mediaItem = VortixDrmEngine.buildMediaItem(stream, resolvedUrl, localSubtitleUri)
        val mediaSource = mediaSourceFactory.createMediaSource(mediaItem)
        if (localSubtitleUri != null) {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .build()
        }
        if (startPositionMs > 0L) {
            player.setMediaSource(mediaSource, startPositionMs)
        } else {
            // Reset to default position (C.TIME_UNSET) so live DASH/HLS DVR streams start at the live edge
            // instead of 00:00 (which lands hours behind live and triggers ERROR_CODE_BEHIND_LIVE_WINDOW).
            player.setMediaSource(mediaSource, /* resetPosition= */ true)
        }
        player.prepare()
        player.playWhenReady = true
    }

    fun extractTelemetry(player: ExoPlayer, stream: StreamItemEntity?): StreamTelemetry {
        val vFmt = player.videoFormat
        val aFmt = player.audioFormat
        val res = if (vFmt != null && vFmt.width > 0 && vFmt.height > 0) {
            "${vFmt.width}×${vFmt.height}"
        } else {
            "—"
        }
        val fps = if (vFmt != null && vFmt.frameRate > 0f) {
            String.format(Locale.US, "%.2f fps", vFmt.frameRate)
        } else {
            "—"
        }
        val hdrMode = when (vFmt?.colorInfo?.colorTransfer) {
            C.COLOR_TRANSFER_ST2084 -> "HDR10"
            C.COLOR_TRANSFER_HLG -> "HLG HDR"
            else -> if (vFmt?.sampleMimeType?.contains("dolby", ignoreCase = true) == true) "Dolby Vision" else "SDR"
        }
        val vCodec = formatCodecLabel(vFmt?.sampleMimeType, vFmt?.codecs)
        val aCodec = formatCodecLabel(aFmt?.sampleMimeType, aFmt?.codecs)
        val channels = when (aFmt?.channelCount) {
            1 -> "1.0 Mono"
            2 -> "2.0 Stereo"
            6 -> "5.1 Surround"
            8 -> "7.1 Surround"
            null, -1 -> "—"
            else -> "${aFmt.channelCount} ch"
        }
        val bitrateKbps = ((vFmt?.bitrate ?: 0).coerceAtLeast(0) + (aFmt?.bitrate ?: 0).coerceAtLeast(0)) / 1000
        val bufferedSec = ((player.bufferedPosition - player.currentPosition).coerceAtLeast(0L) / 1000f)
        val dropped = player.videoDecoderCounters?.droppedBufferCount ?: 0
        val drmText = when (stream?.drmScheme) {
            DrmScheme.WIDEVINE -> "Widevine Active"
            DrmScheme.PLAYREADY -> "PlayReady Active"
            DrmScheme.CLEARKEY -> "ClearKey Active"
            else -> "Clear Stream"
        }
        val health = when (player.playbackState) {
            Player.STATE_READY -> when {
                bufferedSec >= 4f && dropped < 10 -> "Excellent"
                bufferedSec >= 1.5f -> "Good"
                else -> "Low Buffer"
            }
            Player.STATE_BUFFERING -> "Buffering"
            Player.STATE_ENDED -> "Ended"
            else -> "Idle"
        }

        return StreamTelemetry(
            resolution = res,
            fps = fps,
            videoCodec = vCodec,
            audioCodec = aCodec,
            audioChannels = channels,
            videoBitrateKbps = bitrateKbps,
            hdrMode = hdrMode,
            drmStatus = drmText,
            bufferSeconds = bufferedSec,
            droppedFrames = dropped,
            healthLabel = health
        )
    }

    fun extractTracks(player: ExoPlayer, trackType: Int): List<TrackOption> {
        val list = ArrayList<TrackOption>()
        player.currentTracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == trackType) {
                for (i in 0 until group.length) {
                    val fmt = group.getTrackFormat(i)
                    val lang = fmt.language?.uppercase(Locale.US) ?: "UND"
                    val label = buildString {
                        if (!fmt.label.isNullOrBlank()) append(fmt.label)
                        else append(lang)
                        if (trackType == C.TRACK_TYPE_AUDIO && fmt.channelCount > 0) {
                            append(" • ${fmt.channelCount}ch")
                        }
                        if (fmt.bitrate > 0) {
                            append(" (${fmt.bitrate / 1000}k)")
                        }
                    }
                    list.add(
                        TrackOption(
                            id = "${trackType}_${gIdx}_$i",
                            label = label,
                            language = lang,
                            group = group.mediaTrackGroup,
                            trackIndex = i,
                            isSelected = group.isTrackSelected(i),
                            trackType = trackType
                        )
                    )
                }
            }
        }
        return list
    }

    fun selectTrack(player: ExoPlayer, option: TrackOption) {
        val params = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(option.trackType, false)
            .setOverrideForType(TrackSelectionOverride(option.group, option.trackIndex))
            .build()
        player.trackSelectionParameters = params
    }

    fun disableSubtitles(player: ExoPlayer) {
        val params = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        player.trackSelectionParameters = params
    }

    fun extractVideoQualities(player: ExoPlayer): List<VideoQualityOption> {
        val supportedList = ArrayList<VideoQualityOption>()
        val fallbackAll = ArrayList<VideoQualityOption>()
        player.currentTracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_VIDEO) {
                for (i in 0 until group.length) {
                    val fmt = group.getTrackFormat(i)
                    if (fmt.height <= 0 && fmt.bitrate <= 0) continue
                    val supported = group.isTrackSupported(i)
                    val kbps = (fmt.bitrate / 1000).coerceAtLeast(0)
                    val fps = fmt.frameRate.takeIf { it > 0f } ?: 0f
                    val shortCodec = formatShortCodecLabel(fmt.sampleMimeType, fmt.codecs)
                    val shortRes = when {
                        fmt.height >= 2160 -> "4K"
                        fmt.height > 0 -> "${fmt.height}p"
                        kbps > 0 -> "${kbps}k"
                        else -> "Video"
                    }
                    val resLabel = when {
                        fmt.height >= 2160 -> "4K (${fmt.height}p)"
                        fmt.height > 0 -> "${fmt.height}p"
                        else -> "Video"
                    }
                    val detailParts = ArrayList<String>(4)
                    detailParts.add(resLabel)
                    if (fps >= 20f) {
                        val fpsInt = kotlin.math.round(fps).toInt()
                        detailParts.add("${fpsInt}fps")
                    }
                    if (kbps >= 1000) {
                        detailParts.add(String.format(Locale.US, "%.1f Mbps", kbps / 1000.0))
                    } else if (kbps > 0) {
                        detailParts.add("${kbps} kbps")
                    }
                    if (shortCodec.isNotEmpty()) {
                        detailParts.add(shortCodec)
                    }
                    val opt = VideoQualityOption(
                        id = "v_${gIdx}_$i",
                        label = detailParts.joinToString(" • "),
                        height = fmt.height,
                        bitrateKbps = kbps,
                        group = group.mediaTrackGroup,
                        trackIndex = i,
                        isSelected = group.isTrackSelected(i),
                        shortLabel = shortRes,
                        width = fmt.width.coerceAtLeast(0),
                        frameRate = fps,
                        codec = shortCodec,
                        isSupported = supported
                    )
                    fallbackAll.add(opt)
                    if (supported) {
                        supportedList.add(opt)
                    }
                }
            }
        }
        val source = if (supportedList.isNotEmpty()) supportedList else fallbackAll
        return source.sortedWith(
            compareByDescending<VideoQualityOption> { it.height }
                .thenByDescending { it.bitrateKbps }
                .thenByDescending { it.frameRate }
        )
    }

    fun isVideoQualityAuto(player: ExoPlayer): Boolean {
        return player.trackSelectionParameters.overrides.values.none { it.type == C.TRACK_TYPE_VIDEO }
    }

    fun selectVideoQuality(player: ExoPlayer, option: VideoQualityOption) {
        val params = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .setOverrideForType(TrackSelectionOverride(option.group, option.trackIndex))
            .setForceHighestSupportedBitrate(false)
            .setForceLowestBitrate(false)
            .build()
        player.trackSelectionParameters = params
    }

    fun resetVideoQualityToAuto(player: ExoPlayer) {
        val params = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .setForceHighestSupportedBitrate(false)
            .setForceLowestBitrate(false)
            .build()
        player.trackSelectionParameters = params
    }

    fun activeVideoQualityShortLabel(
        player: ExoPlayer,
        qualities: List<VideoQualityOption>,
        isAuto: Boolean
    ): String {
        val activeHeight = player.videoFormat?.height?.takeIf { it > 0 }
            ?: qualities.firstOrNull { it.isSelected }?.height
            ?: 0
        val resTag = when {
            activeHeight >= 2160 -> "4K"
            activeHeight > 0 -> "${activeHeight}p"
            else -> ""
        }
        return if (isAuto) {
            if (resTag.isNotEmpty()) "Auto ($resTag)" else "Auto"
        } else {
            resTag.ifEmpty { qualities.firstOrNull { it.isSelected }?.shortLabel ?: "HD" }
        }
    }

    private fun formatShortCodecLabel(mime: String?, codecs: String?): String {
        val m = (mime.orEmpty() + " " + codecs.orEmpty()).lowercase(Locale.US)
        return when {
            m.contains("hevc") || m.contains("h265") || m.contains("hvc1") || m.contains("hev1") -> "HEVC"
            m.contains("av01") -> "AV1"
            m.contains("vp9") || m.contains("vp09") -> "VP9"
            m.contains("avc") || m.contains("h264") || m.contains("avc1") -> "AVC"
            else -> ""
        }
    }

    private fun formatCodecLabel(mime: String?, codecs: String?): String {
        val m = mime?.lowercase().orEmpty()
        return when {
            m.contains("hevc") || m.contains("h265") -> "HEVC (H.265)"
            m.contains("avc") || m.contains("h264") -> "AVC (H.264)"
            m.contains("av01") -> "AV1"
            m.contains("vp9") -> "VP9"
            m.contains("eac3") || m.contains("ec-3") -> "Dolby Digital+ (E-AC3)"
            m.contains("ac3") || m.contains("ac-3") -> "Dolby Digital (AC3)"
            m.contains("truehd") || m.contains("mlp") -> "Dolby TrueHD"
            m.contains("dts") -> "DTS Surround"
            m.contains("flac") -> "FLAC Lossless"
            m.contains("alac") -> "ALAC Lossless"
            m.contains("mp4a") || m.contains("aac") -> "AAC"
            m.contains("opus") -> "Opus"
            m.contains("mpeg") -> "MP3 / MPEG"
            !codecs.isNullOrBlank() -> codecs.uppercase(Locale.US)
            !mime.isNullOrBlank() -> mime.substringAfter('/').uppercase(Locale.US)
            else -> "—"
        }
    }
}
