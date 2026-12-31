package com.example.ui.screens

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.session.MediaSession
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.DrmScheme
import com.example.data.model.EpgProgramEntity
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamTelemetry
import com.example.data.model.SubtitleEncoding
import com.example.data.model.VortixSettings
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.OnlineSubtitleResult
import com.example.data.remote.StalkerPortalClient
import com.example.i18n.VortixI18n
import com.example.i18n.tr
import com.example.player.AudioSyncOffsetProcessor
import com.example.player.ChapterSkipDetector
import com.example.player.ExternalPlayerLauncher
import com.example.player.MediaChapterMarker
import com.example.player.RefreshedStreamCredentials
import com.example.player.StreamSessionState
import com.example.player.TrackOption
import com.example.player.VideoAspectMode
import com.example.player.VideoQualityOption
import com.example.player.VortixDrmEngine
import com.example.player.VortixPlayerFactory
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.components.VortixTvStepperRow
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.PlaybackSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun VideoAspectMode.localizedLabelNonComposable(): String = when (this) {
    VideoAspectMode.FIT -> VortixI18n.t("osd_aspect_fit")
    VideoAspectMode.FILL -> VortixI18n.t("osd_aspect_fill")
    VideoAspectMode.ZOOM -> label
}

@Composable
private fun VideoAspectMode.localizedLabel(): String = when (this) {
    VideoAspectMode.FIT -> tr("osd_aspect_fit")
    VideoAspectMode.FILL -> tr("osd_aspect_fill")
    VideoAspectMode.ZOOM -> label
}

@OptIn(UnstableApi::class)
private fun extractHttpStatusCode(error: PlaybackException): Int {
    var cause: Throwable? = error.cause
    while (cause != null) {
        if (cause is HttpDataSource.InvalidResponseCodeException) {
            return cause.responseCode
        }
        cause = cause.cause
    }
    return -1
}

@OptIn(UnstableApi::class)
private fun formatPlaybackError(error: PlaybackException): Pair<String, String> {
    val httpCode = extractHttpStatusCode(error)
    return when {
        httpCode == 450 || httpCode == 451 ->
            "Geo-Blocked / Region Restricted (HTTP $httpCode)" to
                "This stream CDN restricts playback to a specific country/region or blocks VPN/datacenter IPs (HTTP $httpCode). Connect from an allowed region/ISP, or try another link."
        httpCode == 458 ->
            VortixI18n.t("and_err_458_title") to VortixI18n.t("and_err_458_msg")
        httpCode == 401 || httpCode == 403 ->
            VortixI18n.t("and_err_auth_title", "code" to httpCode) to VortixI18n.t("and_err_auth_msg")
        httpCode == 404 || httpCode == 410 ->
            VortixI18n.t("and_err_offline_title", "code" to httpCode) to VortixI18n.t("and_err_offline_msg")
        httpCode >= 500 ->
            VortixI18n.t("and_err_server_title", "code" to httpCode) to VortixI18n.t("and_err_server_msg", "code" to httpCode)
        error.errorCode in PlaybackException.ERROR_CODE_DRM_UNSPECIFIED..PlaybackException.ERROR_CODE_DRM_LICENSE_EXPIRED -> {
            val fallback = "${VortixI18n.t("and_check_drm")} (${VortixI18n.t("settings_title")} → ${VortixI18n.t("settings_cat_playback")})"
            VortixI18n.t("and_err_drm_title") to
                "${error.errorCodeName}: ${error.cause?.localizedMessage ?: error.localizedMessage ?: fallback}"
        }
        else ->
            VortixI18n.t("and_err_interrupted_title") to
                "${error.errorCodeName}: ${error.cause?.localizedMessage ?: error.localizedMessage ?: VortixI18n.t("and_mv_stream_failed")}"
    }
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenPlayerScreen(
    session: PlaybackSession,
    settings: VortixSettings,
    categories: List<CategoryEntity>,
    selectedCategoryExtId: String,
    liveChannelPool: List<StreamItemEntity>,
    recentChannels: List<StreamItemEntity>,
    epgPrograms: List<EpgProgramEntity>,
    epgAliases: Map<String, String> = emptyMap(),
    okHttpClient: OkHttpClient,
    isFavorite: Boolean,
    isRecordingActive: Boolean,
    resolvePlayableUrl: suspend (StreamItemEntity) -> String,
    onRefreshStream: suspend (StreamItemEntity) -> Pair<StreamItemEntity, String> = { it to resolvePlayableUrl(it) },
    effectiveUserAgentFor: (StreamItemEntity) -> String = { settings.userAgentPreset.headerValue },
    onlineSubtitleResults: List<OnlineSubtitleResult> = emptyList(),
    isSearchingOnlineSubtitles: Boolean = false,
    onlineSubtitleStatus: String = "",
    onSearchOnlineSubtitles: (String) -> Unit = {},
    onSelectOnlineSubtitle: (OnlineSubtitleResult) -> Unit = {},
    isInPipMode: Boolean = false,
    canEnterPip: Boolean = false,
    onEnterPip: () -> Unit = {},
    remoteKeyEvents: SharedFlow<String>? = null,
    onSelectCategory: (CategoryEntity?) -> Unit,
    onJumpToChannelNumber: (Int) -> Unit,
    onClose: (positionMs: Long, durationMs: Long) -> Unit,
    onSwitchChannel: (StreamItemEntity) -> Unit,
    onPlayNextEpisode: () -> Unit,
    onToggleFavorite: (StreamItemEntity) -> Unit,
    onToggleRecord: (StreamItemEntity) -> Unit,
    onAddToMultiView: (StreamItemEntity) -> Unit,
    onHideDeadChannel: (StreamItemEntity) -> Unit = {},
    onUpdateSubtitleEncoding: (SubtitleEncoding) -> Unit,
    onUpdateSubtitleSize: (Int) -> Unit,
    onUpdateSubtitleOffset: (Long) -> Unit,
    onUpdateAudioSyncOffset: (Long) -> Unit = {},
    onAttachLocalSubtitle: (Uri) -> Unit,
    onToggleRecordWithTitle: ((StreamItemEntity, String) -> Unit)? = null,
    onMinimizeToMiniPlayer: ((positionMs: Long, durationMs: Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isTelevision = remember(context) {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
    val effectiveInPip = isInPipMode || configuration.screenHeightDp < 260 || configuration.screenWidthDp < 280
    val isCompactPhonePlayer = configuration.screenWidthDp < 600
    val view = LocalView.current
    val colors = LocalVortixColors.current
    val coroutineScope = rememberCoroutineScope()

    var isScreenLocked by remember { mutableStateOf(false) }
    var showUnlockPill by remember { mutableStateOf(false) }
    var showCastDialog by remember { mutableStateOf(false) }
    var forceLandscapeOverride by remember(settings.autoRotatePlayerLandscape) {
        mutableStateOf(!isTelevision && settings.autoRotatePlayerLandscape)
    }

    // Auto-rotate mobile player to landscape when enabled (and restore sensor/unspecified on exit)
    DisposableEffect(isTelevision, forceLandscapeOverride) {
        val act = context.findActivity()
        if (!isTelevision && act != null) {
            act.requestedOrientation = if (forceLandscapeOverride) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            if (!isTelevision) {
                act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(showUnlockPill) {
        if (showUnlockPill) {
            delay(2500L)
            showUnlockPill = false
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAttachLocalSubtitle(uri)
        }
    }

    // Hide system bars for true immersive fullscreen playback
    DisposableEffect(view) {
        val window = context.findActivity()?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        controller?.let {
            it.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val failoverCandidates = remember(session.stream.id, session.stream.backupLinksJson) {
        VortixDrmEngine.extractFailoverCandidates(session.stream)
    }
    var candidateIndex by remember(session.stream.id, session.resolvedUrl) { mutableIntStateOf(0) }
    var refreshedCandidateOverride by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<StreamItemEntity?>(null) }
    var manualUrlOverride by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<String?>(null) }
    var failoverNotice by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<String?>(null) }
    var quickToast by remember { mutableStateOf<String?>(null) }
    var autoReconnectAttempted by remember(session.stream.id, session.resolvedUrl) { mutableStateOf(false) }
    var authRefreshCount by remember(session.stream.id, session.resolvedUrl) { mutableIntStateOf(0) }
    var lastAuthRefreshWindowMs by remember(session.stream.id, session.resolvedUrl) { mutableLongStateOf(0L) }
    var softwareDecoderFallback by remember(session.stream.id, session.resolvedUrl) { mutableStateOf(false) }
    var reconnectNonce by remember(session.stream.id, session.resolvedUrl) { mutableIntStateOf(0) }
    var activeStreamSession by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<StreamSessionState?>(null) }

    val baseCandidate = failoverCandidates.getOrNull(candidateIndex) ?: session.stream
    val activeCandidate = refreshedCandidateOverride ?: baseCandidate
    val activeUrl = manualUrlOverride ?: if (refreshedCandidateOverride != null) {
        refreshedCandidateOverride!!.streamUrl
    } else if (candidateIndex == 0) {
        session.resolvedUrl
    } else {
        activeCandidate.streamUrl
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackErrorTitle by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<String?>(null) }
    var playbackErrorDetail by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(session.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var aspectMode by remember(settings.defaultAspectModeName) {
        mutableStateOf(
            runCatching { VideoAspectMode.valueOf(settings.defaultAspectModeName) }.getOrDefault(VideoAspectMode.FIT)
        )
    }
    var playbackSpeed by remember(session.stream.id) { mutableFloatStateOf(1.0f) }
    var sleepTimerMinutesLeft by remember { mutableIntStateOf(0) }
    var selectedSleepPreset by remember { mutableIntStateOf(0) }
    var typedChannelDigits by remember { mutableStateOf("") }

    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var showTelemetry by remember { mutableStateOf(false) }
    var showMiniZap by remember { mutableStateOf(false) }
    var showTrackPanel by remember { mutableStateOf(false) }
    var showQualityPanel by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveInPip) {
        if (effectiveInPip) {
            showControls = false
            showTelemetry = false
            showMiniZap = false
            showTrackPanel = false
            showQualityPanel = false
        }
    }

    var telemetry by remember { mutableStateOf(StreamTelemetry()) }
    var videoQualities by remember { mutableStateOf<List<VideoQualityOption>>(emptyList()) }
    var isAutoQuality by remember { mutableStateOf(true) }
    var activeQualityLabel by remember(session.stream.id, session.resolvedUrl) { mutableStateOf("Auto") }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }

    var pendingZapIndex by remember(session.stream.id) { mutableIntStateOf(-1) }
    var upNextCountdownSec by remember(session.stream.id, session.resolvedUrl) { mutableIntStateOf(-1) }
    var skipIntroDismissed by remember(session.stream.id, session.resolvedUrl) { mutableStateOf(false) }
    var upNextDismissed by remember(session.stream.id, session.resolvedUrl) { mutableStateOf(false) }
    var detectedChapters by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<List<MediaChapterMarker>>(emptyList()) }
    var liveBehindMs by remember(session.stream.id, session.resolvedUrl) { mutableLongStateOf(0L) }
    val detectedSkipWindows = remember(detectedChapters, durationMs) {
        ChapterSkipDetector.detectSkipWindows(detectedChapters, durationMs)
    }
    val hasNextUpItem = session.nextEpisode != null || session.nextStream != null
    val nextUpLabel = remember(session.nextEpisode, session.nextStream) {
        when {
            session.nextEpisode != null -> "S${session.nextEpisode.seasonNumber}E${session.nextEpisode.episodeNumber} • ${session.nextEpisode.title}"
            session.nextStream != null -> session.nextStream.title
            else -> ""
        }
    }

    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }
    val errorRetryFocusRequester = remember { FocusRequester() }
    val miniZapFocusRequester = remember { FocusRequester() }
    val trackPanelFocusRequester = remember { FocusRequester() }
    val qualityPanelFocusRequester = remember { FocusRequester() }
    val clockPattern = if (settings.use24HourClock) "HH:mm" else "h:mm a"
    val clockFmt = remember(clockPattern) { SimpleDateFormat(clockPattern, Locale.getDefault()) }
    var clockText by remember { mutableStateOf(clockFmt.format(Date())) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val epgOffsetMs = settings.epgOffsetMinutes * 60_000L
    val epgByChannel = remember(epgPrograms) { epgPrograms.groupBy { it.epgChannelId } }
    val runtimeEpgAliases = remember(epgByChannel, epgAliases) {
        XmltvEpgParser.buildRuntimeAliasMap(epgByChannel, epgAliases)
    }
    val nowBucket30s = nowMs / 30_000L
    val streamEpgPrograms = remember(
        session.stream.id,
        session.stream.epgChannelId,
        session.stream.customEpgChannelId,
        epgByChannel,
        runtimeEpgAliases
    ) {
        XmltvEpgParser.resolveChannelPrograms(session.stream, epgByChannel, runtimeEpgAliases)
    }
    val currentStreamEpg = remember(streamEpgPrograms, nowBucket30s, epgOffsetMs) {
        val shiftedNow = (nowBucket30s * 30_000L) - epgOffsetMs
        streamEpgPrograms.firstOrNull { shiftedNow in it.startTimeMs..it.endTimeMs }
    }
    val nextStreamEpg = remember(streamEpgPrograms, nowBucket30s, epgOffsetMs) {
        val shiftedNow = (nowBucket30s * 30_000L) - epgOffsetMs
        streamEpgPrograms.firstOrNull { it.startTimeMs > shiftedNow }
    }

    // Channel list for Overlay Guide (tracks live group switching dynamically)
    val guideChannels = remember(liveChannelPool, session.channelList) {
        if (liveChannelPool.isNotEmpty()) liveChannelPool else session.channelList
    }

    val timeshiftMinutes = if (session.stream.contentType == ContentType.LIVE && !session.isCatchUp) {
        settings.timeshiftBufferMinutes
    } else 0

    val audioSyncProcessor = remember(
        settings.bufferProfile,
        settings.preferHardwareDecoding,
        softwareDecoderFallback,
        settings.autoFrameRateEnabled,
        timeshiftMinutes
    ) {
        AudioSyncOffsetProcessor(settings.audioSyncOffsetMs)
    }

    val exoPlayer = remember(
        settings.bufferProfile,
        settings.preferHardwareDecoding,
        softwareDecoderFallback,
        settings.autoFrameRateEnabled,
        timeshiftMinutes
    ) {
        VortixPlayerFactory.createPlayer(
            context = context,
            bufferProfile = settings.bufferProfile,
            preferHardwareDecoding = settings.preferHardwareDecoding && !softwareDecoderFallback,
            autoFrameRateEnabled = settings.autoFrameRateEnabled,
            preferredAudioLanguage = settings.preferredAudioLanguage,
            preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
            audioSyncProcessor = audioSyncProcessor,
            timeshiftBackBufferMinutes = timeshiftMinutes
        )
    }

    LaunchedEffect(audioSyncProcessor, settings.audioSyncOffsetMs) {
        audioSyncProcessor.setOffsetMs(settings.audioSyncOffsetMs)
    }

    // Native Android MediaSession for Lock-Screen, Quick-Settings Media Card & Bluetooth/Headset controls
    DisposableEffect(exoPlayer) {
        val mediaSession = runCatching {
            MediaSession.Builder(context.applicationContext, exoPlayer)
                .setId("vortix_player_${System.nanoTime()}")
                .build()
        }.getOrNull()
        onDispose {
            runCatching { mediaSession?.release() }
        }
    }

    LaunchedEffect(exoPlayer, settings.preferredAudioLanguage, settings.preferredSubtitleLanguage) {
        VortixPlayerFactory.applyPreferredLanguages(
            player = exoPlayer,
            preferredAudioLanguage = settings.preferredAudioLanguage,
            preferredSubtitleLanguage = settings.preferredSubtitleLanguage
        )
    }

    BackHandler {
        when {
            showQualityPanel -> showQualityPanel = false
            showMiniZap -> showMiniZap = false
            showTrackPanel -> showTrackPanel = false
            settings.minimizeToMiniPlayerOnBack && onMinimizeToMiniPlayer != null -> {
                onMinimizeToMiniPlayer(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            }
            else -> onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerMinutesLeft) {
        if (sleepTimerMinutesLeft > 0) {
            delay(60_000L)
            if (sleepTimerMinutesLeft == 1) {
                sleepTimerMinutesLeft = 0
                selectedSleepPreset = 0
                onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            } else {
                sleepTimerMinutesLeft -= 1
            }
        }
    }

    // Numeric direct channel entry auto-commit after 1.4s
    LaunchedEffect(typedChannelDigits) {
        if (typedChannelDigits.isNotEmpty()) {
            delay(1400L)
            val num = typedChannelDigits.toIntOrNull()
            typedChannelDigits = ""
            if (num != null && num > 0) {
                onJumpToChannelNumber(num)
            }
        }
    }

    LaunchedEffect(showControls, showMiniZap, showTrackPanel, showQualityPanel, playbackErrorTitle) {
        delay(80L)
        when {
            playbackErrorTitle != null -> runCatching { errorRetryFocusRequester.requestFocus() }
            showQualityPanel -> runCatching { qualityPanelFocusRequester.requestFocus() }
            showMiniZap -> runCatching { miniZapFocusRequester.requestFocus() }
            showTrackPanel -> runCatching { trackPanelFocusRequester.requestFocus() }
            showControls -> runCatching { playPauseFocusRequester.requestFocus() }
            else -> runCatching { rootFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(quickToast) {
        if (quickToast != null) {
            delay(1800L)
            quickToast = null
        }
    }

    // Prepare active stream (or automatic backup candidate / sidecar local subtitle / reconnect / software decoder fallback)
    LaunchedEffect(exoPlayer, session.stream.id, candidateIndex, activeUrl, session.localSubtitleUri, reconnectNonce, settings.userAgentPreset) {
        playbackErrorTitle = null
        playbackErrorDetail = null
        if (activeCandidate.drmScheme == DrmScheme.PLAYREADY &&
            !VortixDrmEngine.isSchemeSupportedOnDevice(DrmScheme.PLAYREADY)
        ) {
            if (candidateIndex + 1 < failoverCandidates.size) {
                candidateIndex += 1
                failoverNotice = "PlayReady — ${VortixI18n.t("and_backup_stream_n", "cur" to (candidateIndex + 1), "total" to failoverCandidates.size)}"
                return@LaunchedEffect
            }
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            isBuffering = false
            showControls = true
            playbackErrorTitle = VortixI18n.t("and_err_playready_title")
            playbackErrorDetail = VortixI18n.t("and_err_playready_msg")
            return@LaunchedEffect
        }
        isBuffering = true
        val resumeAt = when {
            session.localSubtitleUri != null && currentPosMs > 0L -> currentPosMs
            candidateIndex == 0 && reconnectNonce == 0 -> session.startPositionMs
            else -> 0L
        }
        VortixPlayerFactory.prepareStream(
            player = exoPlayer,
            context = context,
            okHttpClient = okHttpClient,
            stream = activeCandidate,
            resolvedUrl = activeUrl,
            startPositionMs = resumeAt,
            localSubtitleUri = session.localSubtitleUri,
            defaultUserAgent = effectiveUserAgentFor(activeCandidate),
            credentialRefresher = { _ ->
                runCatching {
                    runBlocking(Dispatchers.IO) {
                        val (freshEntity, freshUrl) = onRefreshStream(activeCandidate)
                        val freshHeaders = VortixDrmEngine.parseJsonMap(freshEntity.httpHeadersJson)
                        val freshCookie = freshHeaders.entries
                            .firstOrNull { it.key.equals("Cookie", ignoreCase = true) }?.value.orEmpty()
                        val freshAuthQ = VortixDrmEngine.extractAuthQueryFromUrl(freshUrl)
                        val exp = listOf(
                            VortixDrmEngine.parseTokenExpiryEpochSec(freshUrl),
                            VortixDrmEngine.parseTokenExpiryEpochSec(freshCookie)
                        ).filter { it > 0L }.minOrNull() ?: 0L
                        RefreshedStreamCredentials(
                            streamUrl = freshUrl,
                            cookieHeader = freshCookie,
                            authQuery = freshAuthQ,
                            expiryEpochSec = exp
                        )
                    }
                }.getOrNull()
            },
            onSessionCreated = { createdSession ->
                activeStreamSession = createdSession
            }
        )
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    // Proactive background CDN cookie/token refresh before Akamai/JioTV tokens expire mid-stream
    LaunchedEffect(activeStreamSession, settings.autoReconnectStream, session.stream.id, candidateIndex) {
        val streamSess = activeStreamSession ?: return@LaunchedEffect
        if (!settings.autoReconnectStream || session.stream.contentType != ContentType.LIVE) return@LaunchedEffect
        val hasTokenOrCookie = streamSess.earliestExpiryEpochSec.get() > 0L ||
            streamSess.runtimeAuthQuery.get().isNotBlank() ||
            streamSess.carriedCookies.get().isNotBlank() ||
            activeCandidate.httpHeadersJson.contains("cookie", ignoreCase = true) ||
            activeUrl.contains("hdnea", ignoreCase = true) ||
            activeUrl.contains("hdntl", ignoreCase = true) ||
            activeUrl.contains("workers.dev", ignoreCase = true) ||
            activeUrl.contains("slivcdn.com", ignoreCase = true) ||
            activeUrl.contains("cdn.jio.com", ignoreCase = true)
        if (!hasTokenOrCookie) return@LaunchedEffect

        val effectiveUa = effectiveUserAgentFor(activeCandidate)
        while (true) {
            val expSec = streamSess.earliestExpiryEpochSec.get()
            val delayMs = if (expSec > 0L) {
                val remMs = (expSec * 1000L) - System.currentTimeMillis()
                if (remMs > 30_000L) {
                    val leadMs = minOf(90_000L, remMs / 4L)
                    (remMs - leadMs).coerceIn(45_000L, 8 * 60_000L)
                } else {
                    45_000L
                }
            } else {
                8 * 60_000L
            }
            delay(delayMs)
            withContext(Dispatchers.IO) {
                streamSess.coalescedRefresh("scheduled", okHttpClient, effectiveUa)
            }
        }
    }

    // Reset HTTP 401/403 recovery budget after 30s of sustained healthy playback
    LaunchedEffect(isPlaying, playbackErrorTitle, reconnectNonce) {
        if (isPlaying && playbackErrorTitle == null && authRefreshCount > 0) {
            delay(30_000L)
            authRefreshCount = 0
        }
    }

    LaunchedEffect(failoverNotice) {
        if (failoverNotice != null) {
            delay(3500L)
            failoverNotice = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var wasPlayingBeforeBackground by remember { mutableStateOf(false) }
    val currentInPip by rememberUpdatedState(effectiveInPip)

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            val activityInPip = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                context.findActivity()?.isInPictureInPictureMode == true
            } else false
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (!currentInPip && !activityInPip) {
                        wasPlayingBeforeBackground = exoPlayer.playWhenReady
                        exoPlayer.pause()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (wasPlayingBeforeBackground && !exoPlayer.isPlaying) exoPlayer.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Auto-hide OSD controls after configured osdTimeoutSeconds
    LaunchedEffect(showControls, isPlaying, showMiniZap, showTrackPanel, showQualityPanel, playbackErrorTitle, interactionNonce, settings.osdTimeoutSeconds) {
        if (showControls && isPlaying && !showMiniZap && !showTrackPanel && !showQualityPanel && playbackErrorTitle == null) {
            delay(settings.osdTimeoutSeconds * 1000L)
            showControls = false
        }
    }

    DisposableEffect(exoPlayer, failoverCandidates.size, session.nextEpisode?.id, settings.autoPlayNextEpisode, settings.autoReconnectStream) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    playbackErrorTitle = null
                    playbackErrorDetail = null
                    autoReconnectAttempted = false
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
                if (state == Player.STATE_ENDED && hasNextUpItem && settings.autoPlayNextEpisode && !upNextDismissed && upNextCountdownSec < 0) {
                    upNextCountdownSec = 8
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val extracted = VortixPlayerFactory.extractVideoQualities(exoPlayer)
                val autoMode = VortixPlayerFactory.isVideoQualityAuto(exoPlayer)
                videoQualities = extracted
                isAutoQuality = autoMode
                activeQualityLabel = VortixPlayerFactory.activeVideoQualityShortLabel(exoPlayer, extracted, autoMode)
                audioTracks = VortixPlayerFactory.extractTracks(exoPlayer, C.TRACK_TYPE_AUDIO)
                subtitleTracks = VortixPlayerFactory.extractTracks(exoPlayer, C.TRACK_TYPE_TEXT)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    activeQualityLabel = VortixPlayerFactory.activeVideoQualityShortLabel(exoPlayer, videoQualities, isAutoQuality)
                }
            }

            override fun onMetadata(metadata: Metadata) {
                val extracted = ChapterSkipDetector.extractChaptersFromMetadata(metadata)
                if (extracted.isNotEmpty()) {
                    detectedChapters = (detectedChapters + extracted)
                        .distinctBy { "${it.startMs}_${it.title}" }
                        .sortedBy { it.startMs }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    playbackErrorTitle = null
                    playbackErrorDetail = null
                    isBuffering = true
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }
                val httpCode = extractHttpStatusCode(error)
                if (settings.autoReconnectStream && (httpCode == 401 || httpCode == 403)) {
                    val now = System.currentTimeMillis()
                    if (now - lastAuthRefreshWindowMs > 90_000L) {
                        authRefreshCount = 0
                        lastAuthRefreshWindowMs = now
                    }
                    if (authRefreshCount < 2) {
                        authRefreshCount += 1
                        failoverNotice = VortixI18n.t("and_refreshing_token")
                        isBuffering = true
                        playbackErrorTitle = null
                        playbackErrorDetail = null
                        coroutineScope.launch {
                            val (freshEntity, freshUrl) = runCatching { onRefreshStream(activeCandidate) }
                                .getOrDefault(activeCandidate to activeUrl)
                            refreshedCandidateOverride = freshEntity
                            manualUrlOverride = freshUrl
                            delay(500L)
                            reconnectNonce++
                        }
                        return
                    }
                }
                if (candidateIndex + 1 < failoverCandidates.size) {
                    val nextIdx = candidateIndex + 1
                    refreshedCandidateOverride = null
                    manualUrlOverride = null
                    candidateIndex = nextIdx
                    failoverNotice = VortixI18n.t("and_backup_stream_n", "cur" to (nextIdx + 1), "total" to failoverCandidates.size)
                    isBuffering = true
                    playbackErrorTitle = null
                    playbackErrorDetail = null
                    return
                }
                val isCodecFailure = error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED
                if (isCodecFailure && settings.preferHardwareDecoding && !softwareDecoderFallback) {
                    softwareDecoderFallback = true
                    failoverNotice = VortixI18n.t("and_switching_sw_decoder")
                    isBuffering = true
                    playbackErrorTitle = null
                    playbackErrorDetail = null
                    return
                }
                val isTransientIo = error.errorCode in listOf(
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                    PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                )
                if (settings.autoReconnectStream && isTransientIo && !autoReconnectAttempted) {
                    autoReconnectAttempted = true
                    failoverNotice = VortixI18n.t("and_reconnecting_stream")
                    isBuffering = true
                    coroutineScope.launch {
                        delay(1800L)
                        reconnectNonce++
                    }
                    return
                }
                isBuffering = false
                val (errTitle, errDetail) = formatPlaybackError(error)
                playbackErrorTitle = errTitle
                playbackErrorDetail = errDetail
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(exoPlayer, session.stream.id, session.resolvedUrl, candidateIndex, hasNextUpItem, settings.autoPlayNextEpisode, detectedSkipWindows) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            telemetry = VortixPlayerFactory.extractTelemetry(exoPlayer, activeCandidate)
            nowMs = System.currentTimeMillis()
            clockText = clockFmt.format(Date(nowMs))
            liveBehindMs = if (session.stream.contentType == ContentType.LIVE && !session.isCatchUp) {
                val liveOff = if (exoPlayer.isCurrentMediaItemDynamic) exoPlayer.currentLiveOffset else C.TIME_UNSET
                when {
                    liveOff != C.TIME_UNSET && liveOff > 0L -> liveOff
                    durationMs > 0L && currentPosMs < durationMs - 2_000L -> (durationMs - currentPosMs).coerceAtLeast(0L)
                    else -> 0L
                }
            } else 0L
            // Trigger Up Next overlay on exact detected Credits/Outro chapter, or final 45s fallback
            val remainingMs = durationMs - currentPosMs
            val inChapterCredits = detectedSkipWindows.hasCreditsChapter && currentPosMs >= detectedSkipWindows.creditsStartMs
            val inFallbackCredits = durationMs > 120_000L && remainingMs in 1_000L..45_000L
            if (session.stream.contentType != ContentType.LIVE &&
                !session.isCatchUp &&
                hasNextUpItem &&
                settings.autoPlayNextEpisode &&
                !upNextDismissed &&
                upNextCountdownSec < 0 &&
                (inChapterCredits || inFallbackCredits)
            ) {
                upNextCountdownSec = if (remainingMs > 1_000L) (remainingMs / 1000L).toInt().coerceIn(8, 15) else 10
            }
            delay(1000L)
        }
    }

    LaunchedEffect(pendingZapIndex) {
        if (pendingZapIndex >= 0 && pendingZapIndex in session.channelList.indices) {
            delay(settings.zapDebounceMs.toLong())
            val target = session.channelList[pendingZapIndex]
            pendingZapIndex = -1
            onSwitchChannel(target)
        }
    }

    LaunchedEffect(upNextCountdownSec) {
        if (upNextCountdownSec > 0) {
            delay(1000L)
            upNextCountdownSec -= 1
        } else if (upNextCountdownSec == 0) {
            upNextCountdownSec = -1
            onPlayNextEpisode()
        }
    }

    fun zapBy(delta: Int) {
        if (session.channelList.isEmpty()) return
        val baseIdx = if (pendingZapIndex >= 0) pendingZapIndex
        else session.channelList.indexOfFirst { it.id == session.stream.id }.coerceAtLeast(0)
        val nextIdx = (baseIdx + delta + session.channelList.size) % session.channelList.size
        pendingZapIndex = nextIdx
        interactionNonce++
    }

    fun seekByDelta(deltaMs: Long) {
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        if (session.stream.contentType == ContentType.LIVE && !session.isCatchUp) {
            if (!exoPlayer.isCurrentMediaItemSeekable && dur <= 0L) {
                quickToast = VortixI18n.t("and_stream_not_seekable")
                return
            }
            if (timeshiftMinutes <= 0 && !exoPlayer.isCurrentMediaItemSeekable) {
                quickToast = VortixI18n.t("and_stream_not_seekable")
                return
            }
            val cur = exoPlayer.currentPosition.coerceAtLeast(0L)
            val maxPos = if (dur > 0L) dur else Long.MAX_VALUE
            val target = (cur + deltaMs).coerceIn(0L, maxPos)
            exoPlayer.seekTo(target)
            currentPosMs = target
            val secs = deltaMs / 1000L
            val secText = if (secs > 0) "+${VortixI18n.t("and_n_seconds", "n" to secs)}" else VortixI18n.t("and_n_seconds", "n" to secs)
            quickToast = "${VortixI18n.t("osd_timeshift")} $secText"
            interactionNonce++
            return
        }
        if (dur <= 0L) return
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, dur)
        exoPlayer.seekTo(target)
        currentPosMs = target
        val secs = deltaMs / 1000L
        quickToast = if (secs > 0) "+${VortixI18n.t("and_n_seconds", "n" to secs)}" else VortixI18n.t("and_n_seconds", "n" to secs)
        interactionNonce++
    }

    val remoteBindings = remember(settings.remoteKeyBindingsJson) {
        RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
    }

    fun triggerRemoteAction(target: RemoteActionTarget): Boolean = when (target) {
        RemoteActionTarget.DEFAULT -> false
        RemoteActionTarget.SHOW_OSD -> {
            showControls = !showControls
            true
        }
        RemoteActionTarget.CHANNEL_UP -> {
            if (session.channelList.isNotEmpty()) zapBy(1) else showControls = true
            true
        }
        RemoteActionTarget.CHANNEL_DOWN -> {
            if (session.channelList.isNotEmpty()) zapBy(-1) else showControls = true
            true
        }
        RemoteActionTarget.MINI_ZAP -> {
            showMiniZap = !showMiniZap
            if (showMiniZap) {
                showTrackPanel = false
                showQualityPanel = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.TRACKS_PANEL -> {
            showTrackPanel = !showTrackPanel
            if (showTrackPanel) {
                showMiniZap = false
                showQualityPanel = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.TELEMETRY -> {
            showTelemetry = !showTelemetry
            true
        }
        RemoteActionTarget.TOGGLE_FAVORITE -> {
            onToggleFavorite(session.stream)
            quickToast = if (isFavorite) VortixI18n.t("and_removed_favorite") else VortixI18n.t("and_added_favorite")
            true
        }
        RemoteActionTarget.ASPECT_MODE -> {
            aspectMode = aspectMode.next()
            quickToast = "${VortixI18n.t("osd_qa_aspect")}: ${aspectMode.localizedLabelNonComposable()}"
            true
        }
        RemoteActionTarget.TIMESHIFT_REWIND -> {
            seekByDelta(-10_000L)
            true
        }
        RemoteActionTarget.MULTI_VIEW -> {
            onAddToMultiView(session.stream)
            true
        }
        RemoteActionTarget.MINIMIZE_MINI_PLAYER -> {
            onMinimizeToMiniPlayer?.invoke(
                exoPlayer.currentPosition,
                exoPlayer.duration.coerceAtLeast(0L)
            )
            true
        }
        RemoteActionTarget.RECORD_DVR -> {
            if (onToggleRecordWithTitle != null) {
                onToggleRecordWithTitle(session.stream, currentStreamEpg?.title.orEmpty())
            } else {
                onToggleRecord(session.stream)
            }
            true
        }
    }

    // Phone Companion Remote Control events
    LaunchedEffect(remoteKeyEvents, exoPlayer) {
        remoteKeyEvents?.collect { key ->
            interactionNonce++
            when (key) {
                "playpause" -> {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    showControls = true
                }
                "ch_up", "up" -> if (session.channelList.isNotEmpty()) zapBy(1)
                "ch_down", "down" -> if (session.channelList.isNotEmpty()) zapBy(-1)
                "left" -> if (durationMs > 0L) seekByDelta(-10_000L) else {
                    showMiniZap = true
                    showTrackPanel = false
                    showControls = false
                }
                "right" -> if (durationMs > 0L) seekByDelta(10_000L) else showControls = true
                "ok" -> showControls = !showControls
                "info" -> showTelemetry = !showTelemetry
                "pip" -> if (canEnterPip) onEnterPip()
                "back" -> when {
                    showQualityPanel -> showQualityPanel = false
                    showMiniZap -> showMiniZap = false
                    showTrackPanel -> showTrackPanel = false
                    settings.minimizeToMiniPlayerOnBack && onMinimizeToMiniPlayer != null -> {
                        onMinimizeToMiniPlayer(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                    }
                    else -> onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    interactionNonce++
                    val code = keyEvent.nativeKeyEvent.keyCode
                    // Numeric Direct Channel Entry (0–9 on TV remote)
                    if (code in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 && !showTrackPanel && session.stream.contentType == ContentType.LIVE) {
                        val digit = (code - KeyEvent.KEYCODE_0).toString()
                        if (typedChannelDigits.length < 5) {
                            typedChannelDigits += digit
                        }
                        return@onPreviewKeyEvent true
                    }
                    when (code) {
                        KeyEvent.KEYCODE_MENU -> {
                            if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.MENU_KEY, remoteBindings))) {
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_PROG_RED -> {
                            if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.RED_KEY, remoteBindings))) {
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_PROG_GREEN -> {
                            if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.GREEN_KEY, remoteBindings))) {
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_PROG_YELLOW -> {
                            if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.YELLOW_KEY, remoteBindings))) {
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_PROG_BLUE -> {
                            if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.BLUE_KEY, remoteBindings))) {
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_CHANNEL_UP -> {
                            if (session.channelList.isNotEmpty()) {
                                zapBy(1)
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                            if (session.channelList.isNotEmpty()) {
                                zapBy(-1)
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_SPACE -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            showControls = true
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                            seekByDelta(10_000L)
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_MEDIA_REWIND -> {
                            seekByDelta(-10_000L)
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_I -> {
                            showTelemetry = !showTelemetry
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            val repeatCount = keyEvent.nativeKeyEvent.repeatCount
                            if (repeatCount == 1) {
                                if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_OK, remoteBindings))) {
                                    return@onPreviewKeyEvent true
                                }
                                if (!showMiniZap && !showTrackPanel && playbackErrorTitle == null) {
                                    showMiniZap = true
                                    showControls = false
                                    return@onPreviewKeyEvent true
                                }
                                return@onPreviewKeyEvent true
                            }
                            if (repeatCount > 1) {
                                return@onPreviewKeyEvent true
                            }
                            if (typedChannelDigits.isNotEmpty()) {
                                val num = typedChannelDigits.toIntOrNull()
                                typedChannelDigits = ""
                                if (num != null && num > 0) onJumpToChannelNumber(num)
                                return@onPreviewKeyEvent true
                            }
                            if (!showControls && !showMiniZap && !showTrackPanel && !showQualityPanel && playbackErrorTitle == null) {
                                showControls = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (!showControls && !showMiniZap && !showTrackPanel && !showQualityPanel && playbackErrorTitle == null) {
                                if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_UP, remoteBindings))) {
                                    return@onPreviewKeyEvent true
                                }
                                if (session.channelList.isNotEmpty()) zapBy(1) else showControls = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (!showControls && !showMiniZap && !showTrackPanel && !showQualityPanel && playbackErrorTitle == null) {
                                if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_DOWN, remoteBindings))) {
                                    return@onPreviewKeyEvent true
                                }
                                if (session.channelList.isNotEmpty()) zapBy(-1) else showControls = true
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!showControls && !showMiniZap && !showTrackPanel && !showQualityPanel && playbackErrorTitle == null) {
                                if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_LEFT, remoteBindings))) {
                                    return@onPreviewKeyEvent true
                                }
                                if (durationMs > 0L && session.stream.contentType != ContentType.LIVE) {
                                    seekByDelta(-10_000L)
                                } else if (guideChannels.isNotEmpty()) {
                                    showMiniZap = true
                                    showTrackPanel = false
                                    showQualityPanel = false
                                    showControls = false
                                } else {
                                    showControls = true
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!showControls && !showMiniZap && !showTrackPanel && !showQualityPanel && playbackErrorTitle == null) {
                                if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_RIGHT, remoteBindings))) {
                                    return@onPreviewKeyEvent true
                                }
                                if (durationMs > 0L) {
                                    seekByDelta(10_000L)
                                } else {
                                    showControls = true
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }
                false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    resizeMode = aspectMode.resizeMode
                }
            },
            update = { pv ->
                pv.player = exoPlayer
                pv.resizeMode = aspectMode.resizeMode
                val bgAlpha = (settings.subtitleBgOpacity * 255).toInt().coerceIn(0, 255)
                pv.subtitleView?.setStyle(
                    CaptionStyleCompat(
                        AndroidColor.WHITE,
                        AndroidColor.argb(bgAlpha, 7, 11, 20),
                        AndroidColor.TRANSPARENT,
                        CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                        AndroidColor.BLACK,
                        null
                    )
                )
                pv.subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp.toFloat())
            },
            onRelease = { it.player = null },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isScreenLocked, effectiveInPip, durationMs, session.channelList.size, showMiniZap, showTrackPanel, showQualityPanel) {
                    if (effectiveInPip) return@pointerInput
                    detectTapGestures(
                        onTap = {
                            if (isScreenLocked) {
                                showUnlockPill = true
                            } else if (showMiniZap || showTrackPanel || showQualityPanel) {
                                showMiniZap = false
                                showTrackPanel = false
                                showQualityPanel = false
                            } else {
                                showControls = !showControls
                                interactionNonce++
                            }
                        },
                        onDoubleTap = { offset ->
                            if (isScreenLocked || showMiniZap || showTrackPanel || showQualityPanel) return@detectTapGestures
                            val third = size.width / 3f
                            when {
                                offset.x < third -> {
                                    if (durationMs > 0L) seekByDelta(-10_000L)
                                    else if (session.channelList.isNotEmpty()) zapBy(-1)
                                }
                                offset.x > third * 2f -> {
                                    if (durationMs > 0L) seekByDelta(10_000L)
                                    else if (session.channelList.isNotEmpty()) zapBy(1)
                                }
                                else -> {
                                    if (exoPlayer.isPlaying) {
                                        exoPlayer.pause()
                                        quickToast = VortixI18n.t("and_paused")
                                    } else {
                                        exoPlayer.play()
                                        quickToast = VortixI18n.t("and_playing")
                                    }
                                }
                            }
                        }
                    )
                }
                .pointerInput(isScreenLocked, effectiveInPip, isTelevision, showMiniZap, showTrackPanel) {
                    if (effectiveInPip || isTelevision || isScreenLocked || showMiniZap || showTrackPanel) return@pointerInput
                    val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val actWindow = context.findActivity()?.window
                    var dragIsLeft = true
                    var startBrightness = 0.5f
                    var startVolFraction = 0.5f
                    var accumulatedDy = 0f

                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            dragIsLeft = startOffset.x < size.width / 2f
                            accumulatedDy = 0f
                            val lp = actWindow?.attributes
                            startBrightness = (lp?.screenBrightness?.takeIf { it in 0.01f..1f } ?: 0.5f)
                            val maxVol = (audioMgr?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                            val curVol = audioMgr?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)
                            startVolFraction = curVol.toFloat() / maxVol.toFloat()
                        },
                        onVerticalDrag = { _, dragAmount ->
                            accumulatedDy -= dragAmount
                            val deltaFraction = accumulatedDy / (size.height.coerceAtLeast(400) * 0.65f)
                            if (dragIsLeft && actWindow != null) {
                                val nextB = (startBrightness + deltaFraction).coerceIn(0.05f, 1.0f)
                                val lp = actWindow.attributes
                                lp.screenBrightness = nextB
                                actWindow.attributes = lp
                                quickToast = VortixI18n.t("and_brightness_pct", "pct" to (nextB * 100).toInt())
                            } else if (!dragIsLeft && audioMgr != null) {
                                val maxVol = audioMgr.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val nextFrac = (startVolFraction + deltaFraction).coerceIn(0f, 1f)
                                val targetVol = (nextFrac * maxVol).toInt().coerceIn(0, maxVol)
                                audioMgr.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                quickToast = VortixI18n.t("and_volume_pct", "pct" to (nextFrac * 100).toInt())
                            }
                        }
                    )
                }
        )

        // Unlock Pill when Phone Touch Lock is active
        if (!effectiveInPip && isScreenLocked && showUnlockPill) {
            VortixTvButton(
                label = tr("and_unlock_screen"),
                leadingIcon = Icons.Default.LockOpen,
                primary = true,
                compact = true,
                onClick = {
                    isScreenLocked = false
                    showUnlockPill = false
                    showControls = true
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(bottom = 28.dp)
                    .testTag("player_unlock_button")
            )
        }

        if (isBuffering && playbackErrorTitle == null) {
            CircularProgressIndicator(
                color = colors.accentGlow,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Numeric Direct Channel Entry OSD Badge
        if (typedChannelDigits.isNotEmpty()) {
            VortixGlassPanel(
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(top = 24.dp, end = 24.dp)
                    .testTag("player_numeric_entry_pill")
            ) {
                Text(
                    text = "CH $typedChannelDigits",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.accentGlow
                )
            }
        }

        // Quick OSD feedback pill (Seek ±10s / Aspect Mode / Speed / Sleep)
        if (quickToast != null && playbackErrorTitle == null) {
            VortixGlassPanel(
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("player_quick_toast")
            ) {
                Text(
                    text = quickToast!!,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        // Automatic Failover / Reconnect Status Pill
        if (failoverNotice != null) {
            VortixGlassPanel(
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = if (showControls) 76.dp else 18.dp)
                    .testTag("player_failover_pill")
            ) {
                Text(failoverNotice!!, style = VortixMonoStyle, color = colors.accentGlow)
            }
        }

        // Instant Channel-Surfing Preview Pill
        if (pendingZapIndex in session.channelList.indices) {
            val previewCh = session.channelList[pendingZapIndex]
            VortixGlassPanel(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("#${previewCh.channelNumber}", style = VortixMonoStyle, color = colors.accentGlow)
                    Text(previewCh.title, style = MaterialTheme.typography.titleMedium)
                    VortixDrmBadge(previewCh.drmScheme)
                }
            }
        }

        // Stream Telemetry HUD
        AnimatedVisibility(
            visible = !effectiveInPip && showTelemetry && !showTrackPanel && !showQualityPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = if (showControls) 76.dp else 16.dp, end = 16.dp)
        ) {
            VortixGlassPanel(
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.width(280.dp).testTag("telemetry_hud_panel")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("and_telemetry").uppercase(), style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        val healthDisplay = when (telemetry.healthLabel) {
                            "Excellent" -> tr("and_telemetry_excellent")
                            "Good" -> tr("and_telemetry_good")
                            else -> telemetry.healthLabel
                        }
                        VortixStatusBadge(
                            text = healthDisplay.uppercase(),
                            tint = if (telemetry.healthLabel == "Excellent" || telemetry.healthLabel == "Good") DrmEmerald else RatingGold
                        )
                    }
                    TelemetryRow(tr("and_telemetry_video"), "${telemetry.resolution} • ${telemetry.fps}")
                    TelemetryRow(tr("and_telemetry_codec"), "${telemetry.videoCodec} (${telemetry.hdrMode})")
                    TelemetryRow(tr("and_telemetry_audio"), "${telemetry.audioCodec} (${telemetry.audioChannels})")
                    TelemetryRow(tr("and_telemetry_bitrate"), if (telemetry.videoBitrateKbps > 0) "${telemetry.videoBitrateKbps} kbps" else tr("and_telemetry_adaptive"))
                    TelemetryRow(tr("and_telemetry_buffer"), String.format(Locale.US, "%.1fs (Drop %d)", telemetry.bufferSeconds, telemetry.droppedFrames))
                    if (failoverCandidates.size > 1) {
                        TelemetryRow(tr("and_telemetry_source"), "${candidateIndex + 1} / ${failoverCandidates.size}")
                    }
                }
            }
        }

        // Actionable Error Recovery Overlay (decodes HTTP 458 / 401 / 404 / DRM + Refresh Link + HLS↔TS + Hide Dead Channel)
        if (!effectiveInPip && playbackErrorTitle != null && !showMiniZap && !showTrackPanel && !showQualityPanel) {
            VortixGlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(18.dp)
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(0.94f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(playbackErrorTitle!!, style = MaterialTheme.typography.titleLarge, color = Color(0xFFFF5252))
                    Text(playbackErrorDetail.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VortixTvButton(
                            label = tr("and_retry"),
                            leadingIcon = Icons.Default.Refresh,
                            primary = true,
                            compact = true,
                            onClick = {
                                playbackErrorTitle = null
                                playbackErrorDetail = null
                                autoReconnectAttempted = false
                                reconnectNonce++
                            },
                            modifier = Modifier
                                .focusRequester(errorRetryFocusRequester)
                                .testTag("player_retry_button")
                        )
                        VortixTvButton(
                            label = tr("and_refresh_link"),
                            leadingIcon = Icons.Default.Link,
                            compact = true,
                            onClick = {
                                playbackErrorTitle = null
                                playbackErrorDetail = null
                                authRefreshCount = 0
                                isBuffering = true
                                failoverNotice = VortixI18n.t("and_refreshing_token")
                                coroutineScope.launch {
                                    val (freshEntity, freshUrl) = runCatching { onRefreshStream(activeCandidate) }
                                        .getOrDefault(activeCandidate to activeUrl)
                                    refreshedCandidateOverride = freshEntity
                                    manualUrlOverride = freshUrl
                                    reconnectNonce++
                                }
                            },
                            modifier = Modifier.testTag("player_refresh_link_button")
                        )
                        VortixTvButton(
                            label = "HLS ↔ TS",
                            leadingIcon = Icons.Default.SwapHoriz,
                            compact = true,
                            onClick = {
                                playbackErrorTitle = null
                                playbackErrorDetail = null
                                manualUrlOverride = StalkerPortalClient.toggleHlsTsFailover(activeUrl)
                            },
                            modifier = Modifier.testTag("player_failover_button")
                        )
                        if (session.stream.contentType == ContentType.LIVE) {
                            VortixTvButton(
                                label = tr("and_hide_dead_channel"),
                                leadingIcon = Icons.Default.VisibilityOff,
                                compact = true,
                                onClick = {
                                    onHideDeadChannel(session.stream)
                                    val list = session.channelList
                                    val curIdx = list.indexOfFirst { it.id == session.stream.id }
                                    val nextCh = if (list.size > 1 && curIdx >= 0) {
                                        var found: StreamItemEntity? = null
                                        for (offset in 1 until list.size) {
                                            val cand = list[(curIdx + offset) % list.size]
                                            if (cand.id != session.stream.id) {
                                                found = cand
                                                break
                                            }
                                        }
                                        found
                                    } else {
                                        list.firstOrNull { it.id != session.stream.id }
                                    }
                                    if (nextCh != null) {
                                        onSwitchChannel(nextCh)
                                    } else {
                                        onClose(0L, 0L)
                                    }
                                },
                                modifier = Modifier.testTag("player_hide_dead_channel_button")
                            )
                        }
                        VortixTvButton(
                            label = tr("and_external_player"),
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            compact = true,
                            onClick = {
                                exoPlayer.pause()
                                val headers = VortixDrmEngine.parseJsonMap(activeCandidate.httpHeadersJson)
                                val opened = ExternalPlayerLauncher.openInExternalPlayer(
                                    context = context,
                                    streamUrl = activeUrl,
                                    title = session.stream.title,
                                    headers = headers,
                                    positionMs = currentPosMs
                                )
                                if (!opened) quickToast = VortixI18n.t("and_no_external_player")
                            },
                            modifier = Modifier.testTag("player_error_external_button")
                        )
                    }
                }
            }
        }

        // Smart Skip Intro / Recap Overlay (uses exact media Chapter Markers when present, else user skipIntroSeconds)
        val inChapterIntro = detectedSkipWindows.hasIntroChapter &&
            currentPosMs in detectedSkipWindows.introStartMs..detectedSkipWindows.introEndMs
        val inFallbackIntro = !detectedSkipWindows.hasIntroChapter &&
            currentPosMs in 3_000L..180_000L &&
            durationMs > 120_000L
        if (!effectiveInPip &&
            !isScreenLocked &&
            !showTrackPanel &&
            playbackErrorTitle == null &&
            !skipIntroDismissed &&
            upNextCountdownSec <= 0 &&
            session.stream.contentType != ContentType.LIVE &&
            !session.isCatchUp &&
            (inChapterIntro || inFallbackIntro)
        ) {
            val skipBtnLabel = if (inChapterIntro) {
                detectedSkipWindows.introLabel.ifBlank { tr("skip_intro_label") }
            } else {
                tr("and_skip_intro_sec", "sec" to settings.skipIntroSeconds)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .safeDrawingPadding()
                    .padding(end = 24.dp, bottom = if (showControls) 136.dp else 44.dp)
            ) {
                VortixTvButton(
                    label = skipBtnLabel,
                    leadingIcon = Icons.Default.FastForward,
                    primary = true,
                    onClick = {
                        val jumpTarget = if (inChapterIntro) {
                            detectedSkipWindows.introEndMs
                                .coerceAtMost((durationMs - 5_000L).coerceAtLeast(detectedSkipWindows.introEndMs))
                        } else {
                            (currentPosMs + settings.skipIntroSeconds * 1000L)
                                .coerceAtMost((durationMs - 5_000L).coerceAtLeast(0L))
                        }
                        exoPlayer.seekTo(jumpTarget)
                        currentPosMs = jumpTarget
                        skipIntroDismissed = true
                        quickToast = if (inChapterIntro) {
                            "${VortixI18n.t("skip_intro_done")} (${formatMillis(jumpTarget)})"
                        } else {
                            "${VortixI18n.t("skip_intro_done")} (+${VortixI18n.t("and_n_seconds", "n" to settings.skipIntroSeconds)})"
                        }
                    },
                    modifier = Modifier.testTag("skip_intro_button")
                )
                VortixTvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = tr("and_dismiss"),
                    onClick = { skipIntroDismissed = true },
                    size = 40.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.testTag("skip_intro_dismiss_button")
                )
            }
        }

        // Play Next / Up Next End-Credits Countdown Overlay (Series Next Episode or VOD Next Movie)
        if (!effectiveInPip && !isScreenLocked && !upNextDismissed && upNextCountdownSec > 0 && hasNextUpItem) {
            VortixGlassPanel(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .safeDrawingPadding()
                    .padding(end = 24.dp, bottom = if (showControls) 136.dp else 44.dp)
                    .widthIn(max = 420.dp)
                    .testTag("play_next_overlay")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VortixStatusBadge(tr("and_up_next"), colors.accentGlow)
                        Text(tr("and_starting_in_sec", "sec" to upNextCountdownSec), style = VortixMonoStyle, color = colors.textMuted)
                    }
                    Text(
                        text = nextUpLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VortixTvButton(
                            label = tr("and_play_next"),
                            leadingIcon = Icons.Default.SkipNext,
                            primary = true,
                            compact = true,
                            onClick = {
                                upNextCountdownSec = -1
                                onPlayNextEpisode()
                            },
                            modifier = Modifier.testTag("play_next_confirm_button")
                        )
                        VortixTvButton(
                            label = tr("btn_cancel"),
                            compact = true,
                            onClick = {
                                upNextCountdownSec = -1
                                upNextDismissed = true
                            },
                            modifier = Modifier.testTag("play_next_cancel_button")
                        )
                    }
                }
            }
        }

        // Main TiviMate-Style OSD Overlay
        AnimatedVisibility(
            visible = !effectiveInPip && !isScreenLocked && showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.80f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = if (isCompactPhonePlayer) 12.dp else 20.dp, vertical = 14.dp)
            ) {
                val topBtnSize = if (isCompactPhonePlayer) 34.dp else 42.dp
                val topBtnIconSize = if (isCompactPhonePlayer) 17.dp else 20.dp
                // Top OSD Bar: Back + Channel Info + Now/Next EPG + Clock + Sleep + Favorite + Telemetry
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactPhonePlayer) 4.dp else 10.dp),
                    modifier = Modifier.align(Alignment.TopStart).fillMaxWidth()
                ) {
                    VortixTvIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("btn_close"),
                        size = topBtnSize,
                        iconSize = topBtnIconSize,
                        onClick = { onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L)) },
                        modifier = Modifier.testTag("player_back_button")
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (isCompactPhonePlayer) 6.dp else 8.dp)) {
                            if (session.isCatchUp) {
                                VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                            } else if (session.stream.contentType == ContentType.LIVE) {
                                VortixLiveDotBadge(isRecording = isRecordingActive)
                            }
                            if (settings.showChannelNumbers && session.stream.channelNumber > 0 && session.stream.contentType == ContentType.LIVE) {
                                Text("#${session.stream.channelNumber}", style = VortixMonoStyle, color = colors.accentGlow)
                            }
                            VortixDrmBadge(activeCandidate.drmScheme)
                            Text(
                                text = session.stream.title,
                                style = if (isCompactPhonePlayer) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (session.subtitleTitle.isNotBlank()) {
                            Text(
                                text = session.subtitleTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (currentStreamEpg != null) {
                            val adjStart = currentStreamEpg.startTimeMs + epgOffsetMs
                            val adjEnd = currentStreamEpg.endTimeMs + epgOffsetMs
                            val pct = if (adjEnd > adjStart) ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f) else 0f
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${currentStreamEpg.title} (${clockFmt.format(Date(adjStart))}–${clockFmt.format(Date(adjEnd))})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (nextStreamEpg != null && !isCompactPhonePlayer) {
                                    Text(
                                        text = "• ${tr("osd_next")}: ${nextStreamEpg.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier.fillMaxWidth(0.85f).widthIn(max = 240.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp))
                            )
                        }
                    }

                    if (sleepTimerMinutesLeft > 0) {
                        VortixStatusBadge(
                            "${tr("osd_qa_sleep").uppercase()} ${tr("and_n_minutes", "n" to sleepTimerMinutesLeft).uppercase()}",
                            RatingGold
                        )
                    }
                    if (settings.showPlayerClock) {
                        Text(
                            text = clockText,
                            style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    if (!isTelevision) {
                        if (!isCompactPhonePlayer) {
                            VortixTvIconButton(
                                icon = Icons.Default.Cast,
                                contentDescription = tr("and_cast_share"),
                                tint = Color.White,
                                size = topBtnSize,
                                iconSize = topBtnIconSize,
                                onClick = { showCastDialog = true },
                                modifier = Modifier.testTag("player_cast_button")
                            )
                        }
                        VortixTvIconButton(
                            icon = Icons.Default.ScreenRotation,
                            contentDescription = tr("and_auto_rotate"),
                            tint = Color.White,
                            size = topBtnSize,
                            iconSize = topBtnIconSize,
                            onClick = {
                                forceLandscapeOverride = !forceLandscapeOverride
                                quickToast = if (forceLandscapeOverride) VortixI18n.t("and_landscape") else VortixI18n.t("and_auto_rotate")
                            },
                            modifier = Modifier.testTag("player_rotate_button")
                        )
                        VortixTvIconButton(
                            icon = Icons.Default.Lock,
                            contentDescription = tr("and_lock_screen"),
                            tint = Color.White,
                            size = topBtnSize,
                            iconSize = topBtnIconSize,
                            onClick = {
                                isScreenLocked = true
                                showControls = false
                                showUnlockPill = true
                            },
                            modifier = Modifier.testTag("player_lock_button")
                        )
                    }
                    VortixTvIconButton(
                        icon = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = tr("help_favorite"),
                        tint = if (isFavorite) RatingGold else Color.White,
                        selected = isFavorite,
                        size = topBtnSize,
                        iconSize = topBtnIconSize,
                        onClick = { onToggleFavorite(session.stream) },
                        modifier = Modifier.testTag("player_favorite_button")
                    )
                    if (!isCompactPhonePlayer) {
                        VortixTvIconButton(
                            icon = Icons.Default.Info,
                            contentDescription = tr("and_telemetry"),
                            tint = if (showTelemetry) colors.accentGlow else Color.White,
                            selected = showTelemetry,
                            size = topBtnSize,
                            iconSize = topBtnIconSize,
                            onClick = { showTelemetry = !showTelemetry },
                            modifier = Modifier.testTag("player_telemetry_toggle")
                        )
                    }
                }

                // Bottom OSD Bar: Recent Channels Strip + Seekbar + Action Controls
                val isLiveNonCatchUp = session.stream.contentType == ContentType.LIVE && !session.isCatchUp
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                ) {
                    // TiviMate-Style Recent Channels Quick-Switcher Strip (hidden during error card so buttons never overlap)
                    if (session.stream.contentType == ContentType.LIVE &&
                        playbackErrorTitle == null &&
                        !showMiniZap &&
                        !showTrackPanel &&
                        !showQualityPanel &&
                        recentChannels.size > 1
                    ) {
                        val others = remember(recentChannels, session.stream.id) {
                            recentChannels.filter { it.id != session.stream.id }.take(6)
                        }
                        if (others.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item {
                                    Text(
                                        text = tr("and_recent").uppercase(),
                                        style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                items(others, key = { "rec_${it.id}" }) { ch ->
                                    VortixPillChip(
                                        label = ch.title,
                                        selected = false,
                                        compact = true,
                                        onClick = { onSwitchChannel(ch) },
                                        modifier = Modifier.widthIn(max = 210.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (durationMs > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(formatMillis(currentPosMs), style = VortixMonoStyle, color = Color.White)
                            Slider(
                                value = currentPosMs.toFloat(),
                                onValueChange = {
                                    exoPlayer.seekTo(it.toLong())
                                    interactionNonce++
                                },
                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                modifier = Modifier.weight(1f)
                            )
                            Text(formatMillis(durationMs), style = VortixMonoStyle, color = Color.White)
                        }
                    }

                    if (isCompactPhonePlayer) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VortixTvIconButton(
                                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = tr("help_play"),
                                        onClick = {
                                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                            interactionNonce++
                                        },
                                        size = 44.dp,
                                        iconSize = 24.dp,
                                        modifier = Modifier
                                            .focusRequester(playPauseFocusRequester)
                                            .testTag("player_play_pause_button")
                                    )
                                    if (session.channelList.isNotEmpty()) {
                                        VortixTvButton(
                                            label = "CH −",
                                            compact = true,
                                            onClick = { zapBy(-1) },
                                            modifier = Modifier.testTag("player_ch_prev_button")
                                        )
                                        VortixTvButton(
                                            label = "CH +",
                                            compact = true,
                                            onClick = { zapBy(1) },
                                            modifier = Modifier.testTag("player_ch_next_button")
                                        )
                                    }
                                    if (isLiveNonCatchUp) {
                                        if (timeshiftMinutes > 0) {
                                            VortixTvIconButton(
                                                icon = Icons.Default.Replay10,
                                                contentDescription = tr("and_act_rewind10"),
                                                onClick = { seekByDelta(-10_000L) },
                                                size = 40.dp,
                                                iconSize = 20.dp,
                                                modifier = Modifier.testTag("player_timeshift_rewind_button")
                                            )
                                        }
                                        if (liveBehindMs > 8_000L) {
                                            VortixTvButton(
                                                label = "−${formatMillis(liveBehindMs)} • ${tr("and_nav_live_short")}",
                                                primary = true,
                                                compact = true,
                                                onClick = {
                                                    exoPlayer.seekToDefaultPosition()
                                                    exoPlayer.play()
                                                    liveBehindMs = 0L
                                                    quickToast = VortixI18n.t("and_jumped_to_live")
                                                    interactionNonce++
                                                },
                                                modifier = Modifier.testTag("player_jump_to_live_button")
                                            )
                                        }
                                    } else if (session.channelList.isEmpty()) {
                                        VortixTvIconButton(
                                            icon = Icons.Default.Replay10,
                                            contentDescription = "-${tr("and_n_seconds", "n" to 10)}",
                                            onClick = { seekByDelta(-10_000L) },
                                            size = 40.dp,
                                            iconSize = 20.dp,
                                            modifier = Modifier.testTag("player_rewind_10_button")
                                        )
                                        VortixTvIconButton(
                                            icon = Icons.Default.Forward10,
                                            contentDescription = "+${tr("and_n_seconds", "n" to 10)}",
                                            onClick = { seekByDelta(10_000L) },
                                            size = 40.dp,
                                            iconSize = 20.dp,
                                            modifier = Modifier.testTag("player_forward_10_button")
                                        )
                                        if (hasNextUpItem) {
                                            VortixTvButton(
                                                label = tr("and_play_next"),
                                                leadingIcon = Icons.Default.SkipNext,
                                                compact = true,
                                                onClick = { onPlayNextEpisode() },
                                                modifier = Modifier.testTag("player_next_item_button")
                                            )
                                        }
                                    }
                                }
                                if (videoQualities.isNotEmpty()) {
                                    VortixTvButton(
                                        label = activeQualityLabel,
                                        leadingIcon = Icons.Default.HighQuality,
                                        primary = !isAutoQuality,
                                        compact = true,
                                        onClick = {
                                            val next = !showQualityPanel
                                            showQualityPanel = next
                                            showTrackPanel = false
                                            showMiniZap = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_quality_button")
                                    )
                                }
                                VortixTvButton(
                                    label = aspectMode.localizedLabel(),
                                    leadingIcon = Icons.Default.AspectRatio,
                                    compact = true,
                                    onClick = {
                                        aspectMode = aspectMode.next()
                                        quickToast = "${VortixI18n.t("osd_qa_aspect")}: ${aspectMode.localizedLabelNonComposable()}"
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_aspect_button")
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (guideChannels.isNotEmpty()) {
                                    VortixTvIconButton(
                                        icon = Icons.AutoMirrored.Filled.List,
                                        contentDescription = tr("and_act_groups_ov"),
                                        selected = showMiniZap,
                                        onClick = {
                                            val next = !showMiniZap
                                            showMiniZap = next
                                            showTrackPanel = false
                                            showQualityPanel = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_minizap_button")
                                    )
                                }
                                VortixTvIconButton(
                                    icon = Icons.Default.ClosedCaption,
                                    contentDescription = tr("and_tracks_and_tools"),
                                    selected = showTrackPanel,
                                    onClick = {
                                        val next = !showTrackPanel
                                        showTrackPanel = next
                                        showMiniZap = false
                                        showQualityPanel = false
                                        if (next) showControls = false
                                    },
                                    modifier = Modifier.testTag("player_tracks_button")
                                )
                                if (onMinimizeToMiniPlayer != null) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.KeyboardArrowDown,
                                        contentDescription = tr("and_minimize_mini_player"),
                                        tint = Color.White,
                                        onClick = {
                                            onMinimizeToMiniPlayer(
                                                exoPlayer.currentPosition,
                                                exoPlayer.duration.coerceAtLeast(0L)
                                            )
                                        },
                                        modifier = Modifier.testTag("player_miniplayer_button")
                                    )
                                }
                                if (canEnterPip) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.PictureInPictureAlt,
                                        contentDescription = tr("and_pip_mode"),
                                        tint = Color.White,
                                        onClick = onEnterPip,
                                        modifier = Modifier.testTag("player_pip_button")
                                    )
                                }
                                if (session.stream.contentType == ContentType.LIVE) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.FiberManualRecord,
                                        contentDescription = tr("and_record"),
                                        tint = if (isRecordingActive) RecordingRose else Color.White,
                                        selected = isRecordingActive,
                                        onClick = {
                                            if (onToggleRecordWithTitle != null) {
                                                onToggleRecordWithTitle(session.stream, currentStreamEpg?.title.orEmpty())
                                            } else {
                                                onToggleRecord(session.stream)
                                            }
                                        },
                                        modifier = Modifier.testTag("player_dvr_record_button")
                                    )
                                    VortixTvIconButton(
                                        icon = Icons.Default.GridView,
                                        contentDescription = tr("qa_multiview"),
                                        tint = CatchUpSky,
                                        onClick = { onAddToMultiView(session.stream) },
                                        modifier = Modifier.testTag("player_multiview_button")
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VortixTvIconButton(
                                    icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = tr("help_play"),
                                    onClick = {
                                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                        interactionNonce++
                                    },
                                    size = 46.dp,
                                    iconSize = 26.dp,
                                    modifier = Modifier
                                        .focusRequester(playPauseFocusRequester)
                                        .testTag("player_play_pause_button")
                                )
                                if (session.channelList.isNotEmpty()) {
                                    VortixTvButton(
                                        label = "CH −",
                                        compact = true,
                                        onClick = { zapBy(-1) },
                                        modifier = Modifier.testTag("player_ch_prev_button")
                                    )
                                    VortixTvButton(
                                        label = "CH +",
                                        compact = true,
                                        onClick = { zapBy(1) },
                                        modifier = Modifier.testTag("player_ch_next_button")
                                    )
                                }
                                if (isLiveNonCatchUp) {
                                    if (timeshiftMinutes > 0) {
                                        VortixTvIconButton(
                                            icon = Icons.Default.Replay10,
                                            contentDescription = tr("and_act_rewind10"),
                                            onClick = { seekByDelta(-10_000L) },
                                            size = 42.dp,
                                            iconSize = 22.dp,
                                            modifier = Modifier.testTag("player_timeshift_rewind_button")
                                        )
                                    }
                                    if (liveBehindMs > 8_000L) {
                                        VortixTvButton(
                                            label = "−${formatMillis(liveBehindMs)} • ${tr("and_nav_live_short")}",
                                            primary = true,
                                            compact = true,
                                            onClick = {
                                                exoPlayer.seekToDefaultPosition()
                                                exoPlayer.play()
                                                liveBehindMs = 0L
                                                quickToast = VortixI18n.t("and_jumped_to_live")
                                                interactionNonce++
                                            },
                                            modifier = Modifier.testTag("player_jump_to_live_button")
                                        )
                                    }
                                } else if (session.channelList.isEmpty()) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.Replay10,
                                        contentDescription = "-${tr("and_n_seconds", "n" to 10)}",
                                        onClick = { seekByDelta(-10_000L) },
                                        size = 42.dp,
                                        iconSize = 22.dp,
                                        modifier = Modifier.testTag("player_rewind_10_button")
                                    )
                                    VortixTvIconButton(
                                        icon = Icons.Default.Forward10,
                                        contentDescription = "+${tr("and_n_seconds", "n" to 10)}",
                                        onClick = { seekByDelta(10_000L) },
                                        size = 42.dp,
                                        iconSize = 22.dp,
                                        modifier = Modifier.testTag("player_forward_10_button")
                                    )
                                    if (!session.isCatchUp && (inChapterIntro || (durationMs > 120_000L && currentPosMs < 240_000L))) {
                                        VortixTvButton(
                                            label = if (inChapterIntro) detectedSkipWindows.introLabel.ifBlank { tr("skip_intro_label") } else tr("skip_intro_label"),
                                            leadingIcon = Icons.Default.FastForward,
                                            compact = true,
                                            onClick = {
                                                val jumpTarget = if (inChapterIntro) {
                                                    detectedSkipWindows.introEndMs
                                                } else {
                                                    (currentPosMs + settings.skipIntroSeconds * 1000L)
                                                        .coerceAtMost((durationMs - 5_000L).coerceAtLeast(0L))
                                                }
                                                exoPlayer.seekTo(jumpTarget)
                                                currentPosMs = jumpTarget
                                                skipIntroDismissed = true
                                                quickToast = if (inChapterIntro) {
                                                    "${VortixI18n.t("skip_intro_done")} (${formatMillis(jumpTarget)})"
                                                } else {
                                                    "${VortixI18n.t("skip_intro_done")} (+${VortixI18n.t("and_n_seconds", "n" to settings.skipIntroSeconds)})"
                                                }
                                            },
                                            modifier = Modifier.testTag("player_osd_skip_intro_button")
                                        )
                                    }
                                    if (hasNextUpItem) {
                                        VortixTvButton(
                                            label = tr("and_play_next"),
                                            leadingIcon = Icons.Default.SkipNext,
                                            compact = true,
                                            onClick = { onPlayNextEpisode() },
                                            modifier = Modifier.testTag("player_next_item_button")
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (videoQualities.isNotEmpty()) {
                                    VortixTvButton(
                                        label = activeQualityLabel,
                                        leadingIcon = Icons.Default.HighQuality,
                                        primary = !isAutoQuality,
                                        compact = true,
                                        onClick = {
                                            val next = !showQualityPanel
                                            showQualityPanel = next
                                            showTrackPanel = false
                                            showMiniZap = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_quality_button")
                                    )
                                }
                                VortixTvButton(
                                    label = aspectMode.localizedLabel(),
                                    leadingIcon = Icons.Default.AspectRatio,
                                    compact = true,
                                    onClick = {
                                        aspectMode = aspectMode.next()
                                        quickToast = "${VortixI18n.t("osd_qa_aspect")}: ${aspectMode.localizedLabelNonComposable()}"
                                        interactionNonce++
                                    },
                                    modifier = Modifier.testTag("player_aspect_button")
                                )
                                if (guideChannels.isNotEmpty()) {
                                    VortixTvIconButton(
                                        icon = Icons.AutoMirrored.Filled.List,
                                        contentDescription = tr("and_act_groups_ov"),
                                        selected = showMiniZap,
                                        onClick = {
                                            val next = !showMiniZap
                                            showMiniZap = next
                                            showTrackPanel = false
                                            showQualityPanel = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_minizap_button")
                                    )
                                }
                                VortixTvIconButton(
                                    icon = Icons.Default.ClosedCaption,
                                    contentDescription = tr("and_tracks_and_tools"),
                                    selected = showTrackPanel,
                                    onClick = {
                                        val next = !showTrackPanel
                                        showTrackPanel = next
                                        showMiniZap = false
                                        showQualityPanel = false
                                        if (next) showControls = false
                                    },
                                    modifier = Modifier.testTag("player_tracks_button")
                                )
                                if (onMinimizeToMiniPlayer != null) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.KeyboardArrowDown,
                                        contentDescription = tr("and_minimize_mini_player"),
                                        tint = Color.White,
                                        onClick = {
                                            onMinimizeToMiniPlayer(
                                                exoPlayer.currentPosition,
                                                exoPlayer.duration.coerceAtLeast(0L)
                                            )
                                        },
                                        modifier = Modifier.testTag("player_miniplayer_button")
                                    )
                                }
                                if (canEnterPip) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.PictureInPictureAlt,
                                        contentDescription = tr("and_pip_mode"),
                                        tint = Color.White,
                                        onClick = onEnterPip,
                                        modifier = Modifier.testTag("player_pip_button")
                                    )
                                }
                                if (session.stream.contentType == ContentType.LIVE) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.FiberManualRecord,
                                        contentDescription = tr("and_record"),
                                        tint = if (isRecordingActive) RecordingRose else Color.White,
                                        selected = isRecordingActive,
                                        onClick = {
                                            if (onToggleRecordWithTitle != null) {
                                                onToggleRecordWithTitle(session.stream, currentStreamEpg?.title.orEmpty())
                                            } else {
                                                onToggleRecord(session.stream)
                                            }
                                        },
                                        modifier = Modifier.testTag("player_dvr_record_button")
                                    )
                                    VortixTvIconButton(
                                        icon = Icons.Default.GridView,
                                        contentDescription = tr("qa_multiview"),
                                        tint = CatchUpSky,
                                        onClick = { onAddToMultiView(session.stream) },
                                        modifier = Modifier.testTag("player_multiview_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // TiviMate 2-Column Overlay Guide (Groups + Channels right over live video!)
        AnimatedVisibility(
            visible = !effectiveInPip && showMiniZap,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .safeDrawingPadding()
                .padding(14.dp)
        ) {
            VortixGlassPanel(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .widthIn(max = if (categories.isNotEmpty()) 510.dp else 300.dp)
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.88f)
                    .testTag("mini_zap_drawer")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (categories.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.width(if (isCompactPhonePlayer) 120.dp else 184.dp).fillMaxHeight()
                        ) {
                            Text(tr("and_groups"), style = MaterialTheme.typography.titleMedium, color = Color.White)
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                item(key = "ov_all") {
                                    OverlayGroupItem(
                                        label = tr("vcat_all_channels"),
                                        selected = selectedCategoryExtId.isEmpty(),
                                        onClick = { onSelectCategory(null) },
                                        modifier = Modifier.focusRequester(miniZapFocusRequester)
                                    )
                                }
                                items(categories, key = { "ov_cat_${it.id}" }) { cat ->
                                    OverlayGroupItem(
                                        label = cat.name,
                                        selected = selectedCategoryExtId == cat.externalId,
                                        onClick = { onSelectCategory(cat) }
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("channels"), style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${guideChannels.size}", style = VortixMonoStyle, color = colors.textMuted)
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(guideChannels, key = { _, ch -> ch.id }) { idx, ch ->
                                val chPrograms = remember(
                                    ch.id,
                                    ch.epgChannelId,
                                    ch.customEpgChannelId,
                                    epgByChannel,
                                    runtimeEpgAliases
                                ) {
                                    XmltvEpgParser.resolveChannelPrograms(ch, epgByChannel, runtimeEpgAliases)
                                }
                                val chEpg = remember(chPrograms, nowBucket30s, epgOffsetMs) {
                                    val shiftedNow = (nowBucket30s * 30_000L) - epgOffsetMs
                                    chPrograms.firstOrNull { shiftedNow in it.startTimeMs..it.endTimeMs }
                                }
                                VortixGlassCard(
                                    onClick = {
                                        showMiniZap = false
                                        onSwitchChannel(ch)
                                    },
                                    selected = ch.id == session.stream.id,
                                    contentPadding = PaddingValues(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (categories.isEmpty() && idx == 0) Modifier.focusRequester(miniZapFocusRequester)
                                            else Modifier
                                        )
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (settings.showChannelNumbers && ch.channelNumber > 0) "#${ch.channelNumber} ${ch.title}" else ch.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val subLine = chEpg?.title ?: ch.categoryName
                                            if (subLine.isNotBlank()) {
                                                Text(subLine, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        VortixDrmBadge(ch.drmScheme)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tracks, Speed, Sleep Timer & Subtitles Panel
        AnimatedVisibility(
            visible = !effectiveInPip && showTrackPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .safeDrawingPadding()
                .padding(top = 74.dp, bottom = 74.dp, end = 16.dp)
        ) {
            VortixGlassPanel(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight()
                    .testTag("audio_subtitle_panel")
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Text(tr("and_tracks_and_tools"), style = MaterialTheme.typography.titleLarge) }

                    // Compact phone quick actions moved from top OSD bar so title never gets crushed
                    if (isCompactPhonePlayer) {
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!isTelevision) {
                                    VortixTvButton(
                                        label = tr("and_cast_share"),
                                        leadingIcon = Icons.Default.Cast,
                                        compact = true,
                                        onClick = {
                                            showTrackPanel = false
                                            showCastDialog = true
                                        },
                                        modifier = Modifier.weight(1f).testTag("player_cast_button")
                                    )
                                }
                                VortixTvButton(
                                    label = if (showTelemetry) tr("and_hide_info") else tr("and_telemetry"),
                                    leadingIcon = Icons.Default.Info,
                                    primary = showTelemetry,
                                    compact = true,
                                    onClick = {
                                        val next = !showTelemetry
                                        showTelemetry = next
                                        if (next) showTrackPanel = false
                                    },
                                    modifier = Modifier.weight(1f).testTag("player_telemetry_toggle")
                                )
                            }
                        }
                    }

                    // Video Quality placed at top for immediate access on DRM DASH & adaptive HLS streams
                    if (videoQualities.isNotEmpty()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.HighQuality, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(16.dp))
                                Text(tr("and_video_quality"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            }
                        }
                        item {
                            VortixPillChip(
                                label = tr("and_auto_adaptive"),
                                selected = isAutoQuality,
                                compact = true,
                                onClick = {
                                    VortixPlayerFactory.resetVideoQualityToAuto(exoPlayer)
                                    isAutoQuality = true
                                    activeQualityLabel = VortixPlayerFactory.activeVideoQualityShortLabel(exoPlayer, videoQualities, true)
                                    quickToast = "${VortixI18n.t("and_video_quality")}: ${VortixI18n.t("and_auto_adaptive")}"
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(trackPanelFocusRequester)
                                    .testTag("player_quality_auto")
                            )
                        }
                        items(videoQualities, key = { "tp_${it.id}" }) { q ->
                            VortixPillChip(
                                label = q.label,
                                selected = !isAutoQuality && q.isSelected,
                                compact = true,
                                onClick = {
                                    VortixPlayerFactory.selectVideoQuality(exoPlayer, q)
                                    isAutoQuality = false
                                    activeQualityLabel = q.shortLabel
                                    quickToast = "${VortixI18n.t("and_video_quality")}: ${q.label}"
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item { HorizontalDivider(color = Color.White.copy(alpha = 0.08f)) }
                    }

                    // Sleep Timer Section
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = RatingGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (sleepTimerMinutesLeft > 0) tr("and_sleep_left", "n" to sleepTimerMinutesLeft) else tr("qa_sleep_timer"),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(listOf(0, 15, 30, 60, 90, 120)) { mins ->
                                VortixPillChip(
                                    label = if (mins == 0) tr("and_off") else tr("and_n_minutes", "n" to mins),
                                    selected = if (mins == 0) sleepTimerMinutesLeft == 0 else (sleepTimerMinutesLeft > 0 && selectedSleepPreset == mins),
                                    compact = true,
                                    onClick = {
                                        selectedSleepPreset = mins
                                        sleepTimerMinutesLeft = mins
                                        quickToast = if (mins == 0) {
                                            VortixI18n.t("and_sleep_off")
                                        } else {
                                            "${VortixI18n.t("qa_sleep_timer")}: ${VortixI18n.t("and_n_minutes", "n" to mins)}"
                                        }
                                    },
                                    modifier = if (mins == 0 && videoQualities.isEmpty()) Modifier.focusRequester(trackPanelFocusRequester) else Modifier
                                )
                            }
                        }
                    }

                    // Playback Speed (VOD / Catch-Up)
                    if (session.stream.contentType != ContentType.LIVE || session.isCatchUp) {
                        item {
                            Text(tr("tracks_row_speed"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            Spacer(Modifier.height(6.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                                    VortixPillChip(
                                        label = "${spd}×",
                                        selected = playbackSpeed == spd,
                                        compact = true,
                                        onClick = {
                                            playbackSpeed = spd
                                            exoPlayer.setPlaybackSpeed(spd)
                                            quickToast = "${VortixI18n.t("osd_qa_speed")}: ${spd}×"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        VortixTvStepperRow(
                            label = tr("and_audio_sync"),
                            valueText = "${if (settings.audioSyncOffsetMs > 0) "+" else ""}${settings.audioSyncOffsetMs} ms",
                            onDecrement = { onUpdateAudioSyncOffset((settings.audioSyncOffsetMs - 25L).coerceAtLeast(-500L)) },
                            onIncrement = { onUpdateAudioSyncOffset((settings.audioSyncOffsetMs + 25L).coerceAtMost(500L)) },
                            sliderValue = settings.audioSyncOffsetMs.toFloat(),
                            sliderRange = -500f..500f,
                            onSliderChange = { onUpdateAudioSyncOffset((it / 25f).toLong() * 25L) },
                            sliderTestTag = "player_audio_sync_slider"
                        )
                    }

                    item {
                        VortixTvButton(
                            label = tr("and_open_external_player"),
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            compact = true,
                            onClick = {
                                exoPlayer.pause()
                                val headers = VortixDrmEngine.parseJsonMap(activeCandidate.httpHeadersJson)
                                val opened = ExternalPlayerLauncher.openInExternalPlayer(
                                    context = context,
                                    streamUrl = activeUrl,
                                    title = session.stream.title,
                                    headers = headers,
                                    positionMs = currentPosMs
                                )
                                if (!opened) quickToast = VortixI18n.t("and_no_external_player")
                            },
                            modifier = Modifier.fillMaxWidth().testTag("player_external_player_button")
                        )
                    }

                    item { HorizontalDivider(color = Color.White.copy(alpha = 0.08f)) }

                    item { Text(tr("tracks_tab_audio"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted) }
                    if (audioTracks.isEmpty()) {
                        item { Text(tr("and_sort_default"), style = MaterialTheme.typography.bodySmall, color = colors.textMuted) }
                    } else {
                        items(audioTracks, key = { it.id }) { track ->
                            VortixPillChip(
                                label = track.label,
                                selected = track.isSelected,
                                compact = true,
                                onClick = { VortixPlayerFactory.selectTrack(exoPlayer, track) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item { Text(tr("tracks_tab_sub"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted) }
                    item {
                        VortixTvButton(
                            label = if (session.localSubtitleUri != null) {
                                "${tr("and_file_picked")}: ${session.localSubtitleLabel.ifBlank { tr("and_local_file") }}"
                            } else {
                                tr("and_load_local_sub")
                            },
                            leadingIcon = Icons.Default.FolderOpen,
                            compact = true,
                            onClick = { subtitlePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth().testTag("player_load_local_subtitle")
                        )
                    }
                    item {
                        VortixTvButton(
                            label = if (isSearchingOnlineSubtitles) tr("and_searching_online_subs") else tr("and_search_online_subs"),
                            leadingIcon = Icons.Default.CloudDownload,
                            compact = true,
                            enabled = !isSearchingOnlineSubtitles,
                            onClick = { onSearchOnlineSubtitles(session.stream.title) },
                            modifier = Modifier.fillMaxWidth().testTag("player_search_online_subtitles_button")
                        )
                    }
                    if (onlineSubtitleStatus.isNotBlank()) {
                        item {
                            Text(
                                text = onlineSubtitleStatus,
                                style = VortixMonoStyle,
                                color = colors.accentGlow,
                                modifier = Modifier.testTag("player_online_subtitles_status")
                            )
                        }
                    }
                    if (onlineSubtitleResults.isNotEmpty()) {
                        items(onlineSubtitleResults.take(8), key = { "osub_${it.id}_${it.downloadUrl.hashCode()}" }) { res ->
                            VortixPillChip(
                                label = "${res.languageName} (${res.format.uppercase()}) • ${res.title.take(26)}",
                                selected = false,
                                compact = true,
                                onClick = { onSelectOnlineSubtitle(res) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        VortixPillChip(
                            label = tr("and_off"),
                            selected = subtitleTracks.none { it.isSelected },
                            compact = true,
                            onClick = { VortixPlayerFactory.disableSubtitles(exoPlayer) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(subtitleTracks, key = { it.id }) { track ->
                        VortixPillChip(
                            label = track.label,
                            selected = track.isSelected,
                            compact = true,
                            onClick = { VortixPlayerFactory.selectTrack(exoPlayer, track) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Text(tr("and_encoding"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                        Spacer(Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SubtitleEncoding.entries.forEach { enc ->
                                VortixPillChip(
                                    label = enc.label,
                                    selected = settings.subtitleEncoding == enc,
                                    compact = true,
                                    onClick = { onUpdateSubtitleEncoding(enc) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        VortixTvStepperRow(
                            label = tr("and_subtitle_size"),
                            valueText = "${settings.subtitleFontSizeSp}sp",
                            onDecrement = { onUpdateSubtitleSize((settings.subtitleFontSizeSp - 2).coerceAtLeast(12)) },
                            onIncrement = { onUpdateSubtitleSize((settings.subtitleFontSizeSp + 2).coerceAtMost(32)) },
                            sliderValue = settings.subtitleFontSizeSp.toFloat(),
                            sliderRange = 12f..32f,
                            onSliderChange = { onUpdateSubtitleSize(it.toInt()) }
                        )
                    }

                    item {
                        VortixTvStepperRow(
                            label = tr("and_subtitle_sync"),
                            valueText = String.format(Locale.US, "%+.2fs", settings.subtitleOffsetMs / 1000f),
                            onDecrement = { onUpdateSubtitleOffset((settings.subtitleOffsetMs - 250L).coerceAtLeast(-5000L)) },
                            onIncrement = { onUpdateSubtitleOffset((settings.subtitleOffsetMs + 250L).coerceAtMost(5000L)) },
                            sliderValue = settings.subtitleOffsetMs.toFloat(),
                            sliderRange = -5000f..5000f,
                            onSliderChange = { onUpdateSubtitleOffset((it / 250f).toLong() * 250L) }
                        )
                    }
                }
            }
        }

        // Dedicated Video Quality Picker Overlay (fast 1-tap / 1-click switching for DRM DASH & HLS streams)
        AnimatedVisibility(
            visible = !effectiveInPip && showQualityPanel,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .safeDrawingPadding()
                .padding(top = 74.dp, bottom = 74.dp, end = 16.dp)
        ) {
            VortixGlassPanel(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.88f)
                    .testTag("video_quality_panel")
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.HighQuality, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(20.dp))
                                Text(tr("and_video_quality"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                            }
                            VortixDrmBadge(activeCandidate.drmScheme)
                        }
                    }
                    item {
                        val liveDetail = if (telemetry.resolution != "—") {
                            "${tr("and_auto_adaptive")} • ${telemetry.resolution}"
                        } else {
                            tr("and_auto_adaptive")
                        }
                        VortixPillChip(
                            label = liveDetail,
                            selected = isAutoQuality,
                            compact = true,
                            onClick = {
                                VortixPlayerFactory.resetVideoQualityToAuto(exoPlayer)
                                isAutoQuality = true
                                activeQualityLabel = VortixPlayerFactory.activeVideoQualityShortLabel(exoPlayer, videoQualities, true)
                                quickToast = "${VortixI18n.t("and_video_quality")}: ${VortixI18n.t("and_auto_adaptive")}"
                                showQualityPanel = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(qualityPanelFocusRequester)
                                .testTag("quality_picker_auto")
                        )
                    }
                    items(videoQualities, key = { "qp_${it.id}" }) { q ->
                        VortixPillChip(
                            label = q.label,
                            selected = !isAutoQuality && q.isSelected,
                            compact = true,
                            onClick = {
                                VortixPlayerFactory.selectVideoQuality(exoPlayer, q)
                                isAutoQuality = false
                                activeQualityLabel = q.shortLabel
                                quickToast = "${VortixI18n.t("and_video_quality")}: ${q.label}"
                                showQualityPanel = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quality_picker_${q.shortLabel}")
                        )
                    }
                }
            }
        }

        if (showCastDialog) {
            AlertDialog(
                onDismissRequest = { showCastDialog = false },
                containerColor = colors.glassSurfaceElevated,
                titleContentColor = Color.White,
                textContentColor = Color.White,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Cast, contentDescription = null, tint = colors.accentGlow)
                        Text(tr("and_cast_external_title"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        VortixTvButton(
                            label = tr("and_system_screen_cast"),
                            leadingIcon = Icons.Default.Cast,
                            primary = true,
                            compact = true,
                            onClick = {
                                showCastDialog = false
                                if (!ExternalPlayerLauncher.openSystemCastSettings(context)) {
                                    quickToast = VortixI18n.t("and_cast_unavailable")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("cast_system_button")
                        )
                        VortixTvButton(
                            label = tr("and_open_external_player"),
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            compact = true,
                            onClick = {
                                showCastDialog = false
                                exoPlayer.pause()
                                val headers = VortixDrmEngine.parseJsonMap(activeCandidate.httpHeadersJson)
                                if (!ExternalPlayerLauncher.openInExternalPlayer(context, activeUrl, session.stream.title, headers, currentPosMs)) {
                                    quickToast = VortixI18n.t("and_no_external_player")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("cast_external_button")
                        )
                        VortixTvButton(
                            label = tr("and_copy_stream_url"),
                            leadingIcon = Icons.Default.ContentCopy,
                            compact = true,
                            onClick = {
                                showCastDialog = false
                                ExternalPlayerLauncher.copyStreamUrl(context, session.stream.title, activeUrl)
                                quickToast = VortixI18n.t("and_stream_url_copied")
                            },
                            modifier = Modifier.fillMaxWidth().testTag("cast_copy_url_button")
                        )
                    }
                },
                confirmButton = {
                    VortixTvButton(label = tr("btn_close"), compact = true, onClick = { showCastDialog = false })
                }
            )
        }
    }
}

@Composable
private fun OverlayGroupItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> Color.White
        selected -> colors.accent.copy(alpha = 0.28f)
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> Color.Black
        selected -> Color.White
        else -> colors.textMuted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (isFocused) 2.dp else if (selected) 1.dp else 0.dp,
                color = if (isFocused) Color.White else if (selected) colors.accent else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = LocalVortixColors.current.textMuted)
        Text(value, style = VortixMonoStyle, color = Color.White)
    }
}

private fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    else String.format(Locale.US, "%02d:%02d", mins, secs)
}
