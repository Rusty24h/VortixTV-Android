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
import android.os.Build
import android.os.SystemClock
import android.view.Display
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarToday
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
import androidx.compose.material.icons.filled.LiveTv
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.data.model.EpisodeEntity
import com.example.data.model.ProgramWatchHistoryEntity
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamTelemetry
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SubtitleFontFamily
import com.example.data.model.SubtitlePosition
import com.example.data.model.VortixSettings
import com.example.data.model.effectiveTitle
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.ChannelLogoResolver
import com.example.data.remote.OnlineSubtitleResult
import com.example.data.remote.StalkerPortalClient
import com.example.data.util.ChannelNameCleaner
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
import com.example.ui.components.VortixChannelLogoBox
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
import com.example.ui.theme.LiveRed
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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun computeAdaptiveSeekStepMs(streakCount: Int): Long = when {
    streakCount <= 3 -> 10_000L
    streakCount <= 7 -> 30_000L
    streakCount <= 12 -> 120_000L
    else -> 300_000L
}

internal fun selectBestDisplayRefreshRate(videoFps: Float, availableRates: List<Float>): Float? {
    if (!videoFps.isFinite() || videoFps <= 1f || availableRates.isEmpty()) return null
    val toleranceHz = 0.15f
    var bestRate: Float? = null
    var bestNormalizedDiff = Float.MAX_VALUE
    var bestMultiplier = Int.MAX_VALUE

    for (rate in availableRates) {
        if (!rate.isFinite() || rate <= 1f) continue
        for (mult in 1..2) {
            val target = videoFps * mult
            val diff = abs(rate - target)
            if (diff <= toleranceHz) {
                val normalizedDiff = diff / mult
                val isBetter = normalizedDiff + 0.0005f < bestNormalizedDiff ||
                    (abs(normalizedDiff - bestNormalizedDiff) <= 0.0005f && mult < bestMultiplier)
                if (isBetter) {
                    bestNormalizedDiff = normalizedDiff
                    bestMultiplier = mult
                    bestRate = rate
                }
            }
        }
    }
    return bestRate
}

private fun formatAdaptiveSeekStep(stepMs: Long): String {
    val sec = (stepMs / 1000L).coerceAtLeast(1L)
    return if (sec >= 60L && sec % 60L == 0L) "${sec / 60L}m" else "${sec}s"
}

private fun formatSeekClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}

private fun formatSleepCountdown(remainingSec: Int): String {
    val safe = remainingSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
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
    onMinimizeToMiniPlayer: ((positionMs: Long, durationMs: Long) -> Unit)? = null,
    programWatchHistory: List<ProgramWatchHistoryEntity> = emptyList(),
    onSwitchToPreviousChannel: () -> Unit = {},
    onReturnToLiveFromCatchUp: () -> Unit = {},
    onRecordProgramWatch: (StreamItemEntity, EpgProgramEntity, Int) -> Unit = { _, _, _ -> },
    onPlayHistoryItem: (ProgramWatchHistoryEntity) -> Unit = {},
    onLoadChannelCatchUpDays: suspend (StreamItemEntity) -> List<EpgProgramEntity> = { emptyList() },
    onPlayCatchUpProgram: (StreamItemEntity, EpgProgramEntity) -> Unit = { _, _ -> },
    onOpenGlobalSearch: () -> Unit = {},
    onOpenLiveEpg: () -> Unit = {},
    onPlayEpisode: (EpisodeEntity) -> Unit = {},
    onSaveChannelTrackPrefs: (streamId: Long, audioLang: String, subtitleLang: String, aspectMode: String) -> Unit = { _, _, _, _ -> }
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
    val overlayAlpha = settings.overlayTransparency.coerceIn(0.45f, 0.98f)
    val cleanedStreamTitle = remember(
        session.stream.title,
        session.stream.customTitle,
        settings.channelNameEditorEnabled,
        settings.channelPrefixesToRemove,
        settings.channelSuffixesToRemove
    ) {
        if (session.stream.customTitle.isNotBlank()) {
            session.stream.effectiveTitle()
        } else {
            ChannelNameCleaner.clean(session.stream.effectiveTitle(), settings)
        }
    }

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
    var autoTsToHlsTried by remember(session.stream.id, session.resolvedUrl, candidateIndex) { mutableStateOf(false) }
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
    var aspectMode by remember(session.stream.id, session.stream.preferredAspectMode, settings.defaultAspectModeName) {
        val channelAspect = session.stream.preferredAspectMode.trim()
        val resolvedAspect = if (channelAspect.isNotEmpty()) {
            runCatching { VideoAspectMode.valueOf(channelAspect) }.getOrNull()
        } else {
            null
        } ?: runCatching { VideoAspectMode.valueOf(settings.defaultAspectModeName) }.getOrDefault(VideoAspectMode.FIT)
        mutableStateOf(resolvedAspect)
    }
    var savedChannelAudioLang by remember(session.stream.id, session.stream.preferredAudioLang) {
        mutableStateOf(session.stream.preferredAudioLang)
    }
    var savedChannelSubtitleLang by remember(session.stream.id, session.stream.preferredSubtitleLang) {
        mutableStateOf(session.stream.preferredSubtitleLang)
    }
    val playbackSpeedSteps = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    val supportsPlaybackSpeed = session.stream.contentType != ContentType.LIVE || session.isCatchUp
    var playbackSpeed by remember(session.stream.id, session.activeEpisode?.id, session.isCatchUp) {
        mutableFloatStateOf(1.0f)
    }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var selectedSleepPreset by remember { mutableIntStateOf(0) }
    var sleepPromptDismissedForCycle by remember { mutableStateOf(false) }
    val sleepTimerMinutesLeft = if (sleepRemainingSec > 0) (sleepRemainingSec + 59) / 60 else 0
    var detectedVideoFrameRate by remember(session.stream.id, session.resolvedUrl) { mutableFloatStateOf(0f) }
    var seekStreakDirection by remember(session.stream.id, session.resolvedUrl) { mutableIntStateOf(0) }
    var seekStreakCount by remember(session.stream.id, session.resolvedUrl) { mutableIntStateOf(0) }
    var lastSeekEventMs by remember(session.stream.id, session.resolvedUrl) { mutableLongStateOf(0L) }
    var typedChannelDigits by remember { mutableStateOf("") }

    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var showTelemetry by remember { mutableStateOf(false) }
    var showCornerProgramInfo by remember { mutableStateOf(false) }
    var showMiniZap by remember { mutableStateOf(false) }
    var showTrackPanel by remember { mutableStateOf(false) }
    var showQualityPanel by remember { mutableStateOf(false) }
    var showHistoryOverlay by remember { mutableStateOf(false) }
    var showChannelsPreviewOverlay by remember { mutableStateOf(false) }
    var showEpisodesDrawer by remember(session.stream.id) { mutableStateOf(false) }

    // Per-key press tracking so short-press vs long-press (repeatCount >= 1) never flashes OSD or misfires
    var okPressActive by remember { mutableStateOf(false) }
    var okLongPressHandled by remember { mutableStateOf(false) }
    var upPressActive by remember { mutableStateOf(false) }
    var upLongPressHandled by remember { mutableStateOf(false) }
    var downPressActive by remember { mutableStateOf(false) }
    var downLongPressHandled by remember { mutableStateOf(false) }
    var leftPressActive by remember { mutableStateOf(false) }
    var leftLongPressHandled by remember { mutableStateOf(false) }
    var rightPressActive by remember { mutableStateOf(false) }
    var rightLongPressHandled by remember { mutableStateOf(false) }
    var backPressActive by remember { mutableStateOf(false) }
    var backLongPressHandled by remember { mutableStateOf(false) }

    LaunchedEffect(effectiveInPip) {
        if (effectiveInPip) {
            showControls = false
            showTelemetry = false
            showCornerProgramInfo = false
            showMiniZap = false
            showTrackPanel = false
            showQualityPanel = false
            showHistoryOverlay = false
            showChannelsPreviewOverlay = false
            showEpisodesDrawer = false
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
    val historyOverlayFocusRequester = remember { FocusRequester() }
    val channelsPreviewFocusRequester = remember { FocusRequester() }
    val episodesDrawerFocusRequester = remember { FocusRequester() }
    val sleepStayAwakeFocusRequester = remember { FocusRequester() }
    val showSleepStayAwakePrompt = !effectiveInPip &&
        !isScreenLocked &&
        playbackErrorTitle == null &&
        sleepRemainingSec in 1..60 &&
        !sleepPromptDismissedForCycle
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

    val activeWatchProgram = remember(session.isCatchUp, session.subtitleTitle, streamEpgPrograms, currentStreamEpg) {
        if (session.isCatchUp) {
            val targetTitle = session.subtitleTitle.removePrefix("Catch-Up:").trim()
            streamEpgPrograms.firstOrNull {
                targetTitle.isNotBlank() && it.title.equals(targetTitle, ignoreCase = true)
            } ?: currentStreamEpg
        } else {
            currentStreamEpg
        }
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
        timeshiftMinutes,
        settings.audioPassthroughEnabled
    ) {
        AudioSyncOffsetProcessor(settings.audioSyncOffsetMs)
    }

    val exoPlayer = remember(
        settings.bufferProfile,
        settings.preferHardwareDecoding,
        softwareDecoderFallback,
        settings.autoFrameRateEnabled,
        timeshiftMinutes,
        settings.audioPassthroughEnabled
    ) {
        VortixPlayerFactory.createPlayer(
            context = context,
            bufferProfile = settings.bufferProfile,
            preferHardwareDecoding = settings.preferHardwareDecoding && !softwareDecoderFallback,
            autoFrameRateEnabled = settings.autoFrameRateEnabled,
            preferredAudioLanguage = settings.preferredAudioLanguage,
            preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
            audioSyncProcessor = audioSyncProcessor,
            timeshiftBackBufferMinutes = timeshiftMinutes,
            audioPassthroughEnabled = settings.audioPassthroughEnabled
        )
    }

    LaunchedEffect(audioSyncProcessor, settings.audioSyncOffsetMs) {
        audioSyncProcessor.setOffsetMs(settings.audioSyncOffsetMs)
    }

    LaunchedEffect(exoPlayer, playbackSpeed, supportsPlaybackSpeed) {
        val effectiveSpeed = if (supportsPlaybackSpeed) playbackSpeed else 1.0f
        if (!supportsPlaybackSpeed && playbackSpeed != 1.0f) {
            playbackSpeed = 1.0f
        }
        exoPlayer.setPlaybackSpeed(effectiveSpeed)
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

    LaunchedEffect(
        exoPlayer,
        session.stream.id,
        settings.preferredAudioLanguage,
        settings.preferredSubtitleLanguage
    ) {
        val targetAudioLang = session.stream.preferredAudioLang.ifBlank { settings.preferredAudioLanguage }
        val targetSubLang = session.stream.preferredSubtitleLang.ifBlank { settings.preferredSubtitleLanguage }
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        if (session.localSubtitleUri != null &&
            targetSubLang.isBlank()
        ) {
            val builder = exoPlayer.trackSelectionParameters.buildUpon()
            val audioCode = targetAudioLang.trim().lowercase(Locale.US)
            if (audioCode.isNotEmpty() && audioCode != "auto") {
                builder.setPreferredAudioLanguages(audioCode)
            } else {
                builder.setPreferredAudioLanguages()
            }
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            exoPlayer.trackSelectionParameters = builder.build()
        } else {
            VortixPlayerFactory.applyPreferredLanguages(
                player = exoPlayer,
                preferredAudioLanguage = targetAudioLang,
                preferredSubtitleLanguage = targetSubLang
            )
        }
    }

    // Non-Seamless HDMI Auto Frame Rate: match Activity display mode to active video fps and restore on exit
    LaunchedEffect(detectedVideoFrameRate, settings.autoFrameRateEnabled, settings.nonSeamlessAutoFrameRate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return@LaunchedEffect
        val act = context.findActivity() ?: return@LaunchedEffect
        if (!settings.autoFrameRateEnabled || !settings.nonSeamlessAutoFrameRate) {
            runCatching {
                val lp = act.window.attributes
                if (lp.preferredDisplayModeId != 0) {
                    act.window.attributes = lp.apply { preferredDisplayModeId = 0 }
                }
            }
            return@LaunchedEffect
        }
        if (detectedVideoFrameRate <= 1f) return@LaunchedEffect
        runCatching {
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                act.display
            } else {
                @Suppress("DEPRECATION")
                act.windowManager.defaultDisplay
            }
            val currentMode = display?.mode ?: return@runCatching
            val sameResModes = display.supportedModes.filter { mode ->
                mode.physicalWidth == currentMode.physicalWidth &&
                    mode.physicalHeight == currentMode.physicalHeight
            }
            val bestRate = selectBestDisplayRefreshRate(
                videoFps = detectedVideoFrameRate,
                availableRates = sameResModes.map { it.refreshRate }
            ) ?: return@runCatching
            val bestMode = sameResModes.minByOrNull { abs(it.refreshRate - bestRate) } ?: return@runCatching
            if (act.window.attributes.preferredDisplayModeId != bestMode.modeId) {
                act.window.attributes = act.window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    DisposableEffect(context) {
        val act = context.findActivity()
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && act != null) {
                runCatching {
                    val lp = act.window.attributes
                    if (lp.preferredDisplayModeId != 0) {
                        act.window.attributes = lp.apply { preferredDisplayModeId = 0 }
                    }
                }
            }
        }
    }

    // Automatic Program Watch History Recording: fires once per program after min watch duration
    val currentIsPlayingState by rememberUpdatedState(isPlaying)
    val currentOnRecordProgramWatch by rememberUpdatedState(onRecordProgramWatch)
    val currentHistoryMinWatchSec by rememberUpdatedState(settings.historyMinWatchSeconds.coerceAtLeast(1))
    LaunchedEffect(session.stream.id, activeWatchProgram?.id, activeWatchProgram?.startTimeMs, session.isCatchUp) {
        val activeProg = activeWatchProgram ?: return@LaunchedEffect
        if (session.stream.contentType != ContentType.LIVE) return@LaunchedEffect
        var elapsedSeconds = 0
        var recorded = false
        while (!recorded) {
            delay(1000L)
            if (currentIsPlayingState) {
                elapsedSeconds += 1
                if (elapsedSeconds >= currentHistoryMinWatchSec) {
                    recorded = true
                    currentOnRecordProgramWatch(session.stream, activeProg, elapsedSeconds)
                }
            }
        }
    }

    // Sleep timer countdown (second-accurate for MM:SS pill & 60s Stay Awake prompt)
    LaunchedEffect(sleepRemainingSec > 0) {
        while (sleepRemainingSec > 0) {
            delay(1000L)
            val cur = sleepRemainingSec
            if (cur <= 0) break
            if (cur == 1) {
                sleepRemainingSec = 0
                selectedSleepPreset = 0
                sleepPromptDismissedForCycle = false
                onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            } else {
                sleepRemainingSec = cur - 1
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

    LaunchedEffect(
        showControls,
        showMiniZap,
        showTrackPanel,
        showQualityPanel,
        showHistoryOverlay,
        showChannelsPreviewOverlay,
        showEpisodesDrawer,
        showSleepStayAwakePrompt,
        playbackErrorTitle
    ) {
        delay(80L)
        when {
            playbackErrorTitle != null -> runCatching { errorRetryFocusRequester.requestFocus() }
            showEpisodesDrawer -> runCatching { episodesDrawerFocusRequester.requestFocus() }
            showQualityPanel -> runCatching { qualityPanelFocusRequester.requestFocus() }
            showChannelsPreviewOverlay -> runCatching { channelsPreviewFocusRequester.requestFocus() }
            showHistoryOverlay -> runCatching { historyOverlayFocusRequester.requestFocus() }
            showMiniZap -> runCatching { miniZapFocusRequester.requestFocus() }
            showTrackPanel -> runCatching { trackPanelFocusRequester.requestFocus() }
            showSleepStayAwakePrompt -> runCatching { sleepStayAwakeFocusRequester.requestFocus() }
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
        exoPlayer.setPlaybackSpeed(if (supportsPlaybackSpeed) playbackSpeed else 1.0f)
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
            val activityInPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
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
    LaunchedEffect(
        showControls,
        isPlaying,
        showMiniZap,
        showTrackPanel,
        showQualityPanel,
        showHistoryOverlay,
        showChannelsPreviewOverlay,
        showEpisodesDrawer,
        playbackErrorTitle,
        interactionNonce,
        settings.osdTimeoutSeconds
    ) {
        if (showControls &&
            isPlaying &&
            !showMiniZap &&
            !showTrackPanel &&
            !showQualityPanel &&
            !showHistoryOverlay &&
            !showChannelsPreviewOverlay &&
            !showEpisodesDrawer &&
            playbackErrorTitle == null
        ) {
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
                    exoPlayer.videoFormat?.frameRate?.takeIf { it > 1f }?.let { fps ->
                        detectedVideoFrameRate = fps
                    }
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
                exoPlayer.videoFormat?.frameRate?.takeIf { it > 1f }?.let { fps ->
                    detectedVideoFrameRate = fps
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    activeQualityLabel = VortixPlayerFactory.activeVideoQualityShortLabel(exoPlayer, videoQualities, isAutoQuality)
                }
                exoPlayer.videoFormat?.frameRate?.takeIf { it > 1f }?.let { fps ->
                    detectedVideoFrameRate = fps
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
                val tsToHlsUrl = if (!autoTsToHlsTried) {
                    VortixPlayerFactory.buildTsToHlsFallbackUrl(activeUrl)
                } else null
                if (tsToHlsUrl != null && tsToHlsUrl != activeUrl) {
                    autoTsToHlsTried = true
                    manualUrlOverride = tsToHlsUrl
                    failoverNotice = "TS stream failed — switching automatically to HLS (.m3u8)…"
                    isBuffering = true
                    playbackErrorTitle = null
                    playbackErrorDetail = null
                    return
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
            val liveVideoFps = exoPlayer.videoFormat?.frameRate ?: 0f
            if (liveVideoFps > 1f && abs(liveVideoFps - detectedVideoFrameRate) > 0.01f) {
                detectedVideoFrameRate = liveVideoFps
            }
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

    fun performAdaptiveSeek(direction: Int) {
        val dur = exoPlayer.duration.coerceAtLeast(durationMs)
        if (dur <= 0L) return
        val now = SystemClock.uptimeMillis()
        if (direction == seekStreakDirection && (now - lastSeekEventMs) <= 650L) {
            seekStreakCount += 1
        } else {
            seekStreakDirection = direction
            seekStreakCount = 1
        }
        lastSeekEventMs = now
        val stepMs = computeAdaptiveSeekStepMs(seekStreakCount)
        val signedDeltaMs = if (direction >= 0) stepMs else -stepMs
        val target = (exoPlayer.currentPosition + signedDeltaMs).coerceIn(0L, dur)
        exoPlayer.seekTo(target)
        currentPosMs = target
        val stepLabel = formatAdaptiveSeekStep(stepMs)
        quickToast = if (direction >= 0) {
            "⏩ +$stepLabel • ${formatSeekClock(target)}"
        } else {
            "⏪ −$stepLabel • ${formatSeekClock(target)}"
        }
        interactionNonce++
    }

    fun cycleAspectMode() {
        val nextAspect = aspectMode.next()
        aspectMode = nextAspect
        onSaveChannelTrackPrefs(
            session.stream.id,
            savedChannelAudioLang,
            savedChannelSubtitleLang,
            nextAspect.name
        )
        quickToast = "${VortixI18n.t("osd_qa_aspect")}: ${nextAspect.localizedLabelNonComposable()}"
        interactionNonce++
    }

    val remoteBindings = remember(settings.remoteKeyBindingsJson) {
        RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
    }

    val hasEpisodes = session.episodeList.isNotEmpty()
    val canRestartLiveProgram = session.stream.contentType == ContentType.LIVE &&
        !session.isCatchUp &&
        (session.stream.catchupDays > 0 || session.stream.catchupType.isNotBlank() || session.stream.catchupSource.isNotBlank()) &&
        currentStreamEpg != null

    fun cyclePlaybackSpeed() {
        if (!supportsPlaybackSpeed) return
        val currentIdx = playbackSpeedSteps.indexOfFirst { abs(it - playbackSpeed) < 0.01f }
        val nextSpeed = playbackSpeedSteps[(currentIdx + 1) % playbackSpeedSteps.size]
        playbackSpeed = nextSpeed
        exoPlayer.setPlaybackSpeed(nextSpeed)
        quickToast = "Playback speed ${formatPlaybackSpeed(nextSpeed)}"
        interactionNonce++
    }

    fun restartCurrentLiveProgram() {
        val prog = currentStreamEpg ?: return
        if (!canRestartLiveProgram) return
        showTrackPanel = false
        showMiniZap = false
        showQualityPanel = false
        showHistoryOverlay = false
        showChannelsPreviewOverlay = false
        showEpisodesDrawer = false
        quickToast = "Restarting ${prog.title}…"
        interactionNonce++
        onPlayCatchUpProgram(session.stream, prog)
    }

    fun launchExternalPlayer() {
        exoPlayer.pause()
        val headers = VortixDrmEngine.parseJsonMap(activeCandidate.httpHeadersJson)
        val opened = ExternalPlayerLauncher.openInExternalPlayer(
            context = context,
            streamUrl = activeUrl,
            title = cleanedStreamTitle,
            headers = headers,
            positionMs = currentPosMs
        )
        if (!opened) quickToast = VortixI18n.t("and_no_external_player")
    }

    fun dismissTopOverlay(): Boolean = when {
        showSleepStayAwakePrompt -> {
            sleepPromptDismissedForCycle = true
            true
        }
        showCornerProgramInfo -> {
            showCornerProgramInfo = false
            true
        }
        showEpisodesDrawer -> {
            showEpisodesDrawer = false
            true
        }
        showChannelsPreviewOverlay -> {
            showChannelsPreviewOverlay = false
            true
        }
        showHistoryOverlay -> {
            showHistoryOverlay = false
            true
        }
        showQualityPanel -> {
            showQualityPanel = false
            true
        }
        showMiniZap -> {
            showMiniZap = false
            true
        }
        showTrackPanel -> {
            showTrackPanel = false
            true
        }
        else -> false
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
                showHistoryOverlay = false
                showChannelsPreviewOverlay = false
                showEpisodesDrawer = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.TRACKS_PANEL -> {
            showTrackPanel = !showTrackPanel
            if (showTrackPanel) {
                showMiniZap = false
                showQualityPanel = false
                showHistoryOverlay = false
                showChannelsPreviewOverlay = false
                showEpisodesDrawer = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.TELEMETRY -> {
            val next = !showTelemetry
            showTelemetry = next
            if (next) showCornerProgramInfo = false
            true
        }
        RemoteActionTarget.TOGGLE_FAVORITE -> {
            onToggleFavorite(session.stream)
            quickToast = if (isFavorite) VortixI18n.t("and_removed_favorite") else VortixI18n.t("and_added_favorite")
            true
        }
        RemoteActionTarget.ASPECT_MODE -> {
            cycleAspectMode()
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
        RemoteActionTarget.PREVIOUS_CHANNEL -> {
            onSwitchToPreviousChannel()
            true
        }
        RemoteActionTarget.OPEN_SEARCH -> {
            onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            onOpenGlobalSearch()
            true
        }
        RemoteActionTarget.CORNER_PROGRAM_INFO -> {
            val next = !showCornerProgramInfo
            showCornerProgramInfo = next
            if (next) showTelemetry = false
            true
        }
        RemoteActionTarget.CHANNELS_PREVIEW_LIST -> {
            val next = !showChannelsPreviewOverlay
            showChannelsPreviewOverlay = next
            if (next) {
                showMiniZap = false
                showTrackPanel = false
                showQualityPanel = false
                showHistoryOverlay = false
                showEpisodesDrawer = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.CATCHUP_HISTORY -> {
            val next = !showHistoryOverlay
            showHistoryOverlay = next
            if (next) {
                showMiniZap = false
                showTrackPanel = false
                showQualityPanel = false
                showChannelsPreviewOverlay = false
                showEpisodesDrawer = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.OPEN_EPG -> {
            onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
            onOpenLiveEpg()
            true
        }
        RemoteActionTarget.VIDEO_QUALITY -> {
            val next = !showQualityPanel
            showQualityPanel = next
            if (next) {
                showMiniZap = false
                showTrackPanel = false
                showHistoryOverlay = false
                showChannelsPreviewOverlay = false
                showEpisodesDrawer = false
                showControls = false
            }
            true
        }
        RemoteActionTarget.EXTERNAL_PLAYER -> {
            launchExternalPlayer()
            true
        }
        RemoteActionTarget.PIP_MODE -> {
            if (canEnterPip) onEnterPip()
            true
        }
    }

    fun handleShortBackPress() {
        if (dismissTopOverlay()) return
        if (triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.BACK_KEY, remoteBindings))) return
        if (settings.minimizeToMiniPlayerOnBack && onMinimizeToMiniPlayer != null) {
            onMinimizeToMiniPlayer(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        } else {
            onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        }
    }

    BackHandler {
        handleShortBackPress()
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
                "left" -> if (durationMs > 0L && (session.stream.contentType != ContentType.LIVE || session.isCatchUp)) {
                    seekByDelta(-10_000L)
                } else {
                    showMiniZap = true
                    showTrackPanel = false
                    showQualityPanel = false
                    showHistoryOverlay = false
                    showChannelsPreviewOverlay = false
                    showEpisodesDrawer = false
                    showControls = false
                }
                "right" -> if (durationMs > 0L && (session.stream.contentType != ContentType.LIVE || session.isCatchUp)) {
                    seekByDelta(10_000L)
                } else if (session.stream.contentType == ContentType.LIVE && !session.isCatchUp) {
                    onSwitchToPreviousChannel()
                } else {
                    showControls = true
                }
                "ok" -> showControls = !showControls
                "info" -> {
                    val next = !showTelemetry
                    showTelemetry = next
                    if (next) showCornerProgramInfo = false
                }
                "pip" -> if (canEnterPip) onEnterPip()
                "back" -> handleShortBackPress()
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
                val nativeEvent = keyEvent.nativeKeyEvent
                val action = nativeEvent.action
                val code = nativeEvent.keyCode
                val repeatCount = nativeEvent.repeatCount
                val noModalOverlayOpen = !showMiniZap &&
                    !showTrackPanel &&
                    !showQualityPanel &&
                    !showHistoryOverlay &&
                    !showChannelsPreviewOverlay &&
                    !showEpisodesDrawer &&
                    !showSleepStayAwakePrompt &&
                    playbackErrorTitle == null
                val controlsAndOverlaysHidden = !showControls && noModalOverlayOpen
                val isVodOrCatchUp = session.stream.contentType != ContentType.LIVE || session.isCatchUp

                if (action == KeyEvent.ACTION_DOWN) {
                    interactionNonce++
                    val numericDigit = when (code) {
                        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> code - KeyEvent.KEYCODE_0
                        in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> code - KeyEvent.KEYCODE_NUMPAD_0
                        else -> -1
                    }
                    // Numeric Direct Channel Entry (0–9 on TV remote for Live TV)
                    if (numericDigit in 0..9 &&
                        !showTrackPanel &&
                        !showHistoryOverlay &&
                        !showChannelsPreviewOverlay &&
                        !showEpisodesDrawer &&
                        session.stream.contentType == ContentType.LIVE
                    ) {
                        if (typedChannelDigits.length < 5) {
                            typedChannelDigits += numericDigit.toString()
                        }
                        return@onPreviewKeyEvent true
                    }
                    // 0–9 Percentage Timeline Jump on VOD Movies & Series Episodes (0%, 10%, ..., 90%)
                    if (numericDigit in 0..9 &&
                        !showTrackPanel &&
                        !showQualityPanel &&
                        !showMiniZap &&
                        !showHistoryOverlay &&
                        !showChannelsPreviewOverlay &&
                        !showEpisodesDrawer &&
                        playbackErrorTitle == null &&
                        session.stream.contentType != ContentType.LIVE &&
                        !session.isCatchUp &&
                        durationMs > 10_000L
                    ) {
                        if (repeatCount == 0) {
                            val targetMs = ((durationMs * numericDigit) / 10L).coerceIn(0L, durationMs)
                            exoPlayer.seekTo(targetMs)
                            currentPosMs = targetMs
                            quickToast = "Jumped to ${numericDigit * 10}% (${formatMillis(targetMs)})"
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
                            if (noModalOverlayOpen) {
                                if (isVodOrCatchUp) performAdaptiveSeek(+1) else seekByDelta(10_000L)
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_MEDIA_REWIND -> {
                            if (noModalOverlayOpen) {
                                if (isVodOrCatchUp) performAdaptiveSeek(-1) else seekByDelta(-10_000L)
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_INFO, KeyEvent.KEYCODE_I -> {
                            val next = !showTelemetry
                            showTelemetry = next
                            if (next) showCornerProgramInfo = false
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_BACK -> {
                            if (repeatCount == 0) {
                                backPressActive = true
                                backLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                            if (backPressActive) {
                                if (!backLongPressHandled) {
                                    backLongPressHandled = true
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_BACK, remoteBindings))) {
                                        onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            if (repeatCount == 0) {
                                if (typedChannelDigits.isNotEmpty()) {
                                    val num = typedChannelDigits.toIntOrNull()
                                    typedChannelDigits = ""
                                    okPressActive = false
                                    okLongPressHandled = false
                                    if (num != null && num > 0) onJumpToChannelNumber(num)
                                    return@onPreviewKeyEvent true
                                }
                                if (controlsAndOverlaysHidden) {
                                    okPressActive = true
                                    okLongPressHandled = false
                                    return@onPreviewKeyEvent true
                                }
                            } else if (okPressActive) {
                                if (!okLongPressHandled) {
                                    okLongPressHandled = true
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_OK, remoteBindings))) {
                                        // Default Long-OK opens Quick Menu (Tracks & Tools) without flashing OSD
                                        showTrackPanel = !showTrackPanel
                                        if (showTrackPanel) {
                                            showMiniZap = false
                                            showQualityPanel = false
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            showControls = false
                                        }
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (repeatCount == 0) {
                                if (controlsAndOverlaysHidden) {
                                    upPressActive = true
                                    upLongPressHandled = false
                                    return@onPreviewKeyEvent true
                                }
                            } else if (upPressActive) {
                                if (!upLongPressHandled) {
                                    upLongPressHandled = true
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_UP, remoteBindings))) {
                                        showHistoryOverlay = true
                                        showMiniZap = false
                                        showTrackPanel = false
                                        showQualityPanel = false
                                        showChannelsPreviewOverlay = false
                                        showEpisodesDrawer = false
                                        showControls = false
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (repeatCount == 0) {
                                if (controlsAndOverlaysHidden) {
                                    downPressActive = true
                                    downLongPressHandled = false
                                    return@onPreviewKeyEvent true
                                }
                            } else if (downPressActive) {
                                if (!downLongPressHandled) {
                                    downLongPressHandled = true
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_DOWN, remoteBindings))) {
                                        showControls = true
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (controlsAndOverlaysHidden &&
                                isVodOrCatchUp &&
                                exoPlayer.duration.coerceAtLeast(durationMs) > 0L &&
                                RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_LEFT, remoteBindings) == RemoteActionTarget.DEFAULT
                            ) {
                                leftPressActive = false
                                leftLongPressHandled = false
                                performAdaptiveSeek(-1)
                                return@onPreviewKeyEvent true
                            }
                            if (repeatCount == 0) {
                                if (controlsAndOverlaysHidden) {
                                    leftPressActive = true
                                    leftLongPressHandled = false
                                    return@onPreviewKeyEvent true
                                }
                            } else if (leftPressActive) {
                                if (!leftLongPressHandled) {
                                    leftLongPressHandled = true
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_LEFT, remoteBindings))) {
                                        showChannelsPreviewOverlay = true
                                        showMiniZap = false
                                        showTrackPanel = false
                                        showQualityPanel = false
                                        showHistoryOverlay = false
                                        showEpisodesDrawer = false
                                        showControls = false
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (controlsAndOverlaysHidden &&
                                isVodOrCatchUp &&
                                exoPlayer.duration.coerceAtLeast(durationMs) > 0L &&
                                RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_RIGHT, remoteBindings) == RemoteActionTarget.DEFAULT
                            ) {
                                rightPressActive = false
                                rightLongPressHandled = false
                                performAdaptiveSeek(+1)
                                return@onPreviewKeyEvent true
                            }
                            if (repeatCount == 0) {
                                if (controlsAndOverlaysHidden) {
                                    rightPressActive = true
                                    rightLongPressHandled = false
                                    return@onPreviewKeyEvent true
                                }
                            } else if (rightPressActive) {
                                if (!rightLongPressHandled) {
                                    rightLongPressHandled = true
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.LONG_RIGHT, remoteBindings))) {
                                        val next = !showCornerProgramInfo
                                        showCornerProgramInfo = next
                                        if (next) showTelemetry = false
                                    }
                                }
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                } else if (action == KeyEvent.ACTION_UP) {
                    when (code) {
                        KeyEvent.KEYCODE_BACK -> {
                            if (backPressActive) {
                                backPressActive = false
                                if (!backLongPressHandled) {
                                    handleShortBackPress()
                                }
                                backLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            if (okPressActive) {
                                okPressActive = false
                                if (!okLongPressHandled) {
                                    showControls = true
                                }
                                okLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (upPressActive) {
                                upPressActive = false
                                if (!upLongPressHandled) {
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_UP, remoteBindings))) {
                                        if (session.channelList.isNotEmpty()) zapBy(1) else showControls = true
                                    }
                                }
                                upLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (downPressActive) {
                                downPressActive = false
                                if (!downLongPressHandled) {
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_DOWN, remoteBindings))) {
                                        if (session.channelList.isNotEmpty()) zapBy(-1) else showControls = true
                                    }
                                }
                                downLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (leftPressActive) {
                                leftPressActive = false
                                if (!leftLongPressHandled) {
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_LEFT, remoteBindings))) {
                                        if (durationMs > 0L && (session.stream.contentType != ContentType.LIVE || session.isCatchUp)) {
                                            seekByDelta(-10_000L)
                                        } else if (guideChannels.isNotEmpty()) {
                                            showMiniZap = true
                                            showTrackPanel = false
                                            showQualityPanel = false
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            showControls = false
                                        } else {
                                            showControls = true
                                        }
                                    }
                                }
                                leftLongPressHandled = false
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (rightPressActive) {
                                rightPressActive = false
                                if (!rightLongPressHandled) {
                                    if (!triggerRemoteAction(RemoteKeyBindings.resolve(RemoteButtonKey.DPAD_RIGHT, remoteBindings))) {
                                        if (durationMs > 0L && (session.stream.contentType != ContentType.LIVE || session.isCatchUp)) {
                                            seekByDelta(10_000L)
                                        } else if (session.stream.contentType == ContentType.LIVE && !session.isCatchUp) {
                                            onSwitchToPreviousChannel()
                                        } else if (durationMs > 0L) {
                                            seekByDelta(10_000L)
                                        } else {
                                            showControls = true
                                        }
                                    }
                                }
                                rightLongPressHandled = false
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
                val fgColor = settings.subtitleTextColorHex.toInt()
                val edgeType = when (settings.subtitleEdgeStyle) {
                    SubtitleEdgeStyle.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
                    SubtitleEdgeStyle.OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
                    SubtitleEdgeStyle.DROP_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
                    SubtitleEdgeStyle.RAISED -> CaptionStyleCompat.EDGE_TYPE_RAISED
                    SubtitleEdgeStyle.DEPRESSED -> CaptionStyleCompat.EDGE_TYPE_DEPRESSED
                }
                val typeface = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> android.graphics.Typeface.SANS_SERIF
                    SubtitleFontFamily.SANS -> android.graphics.Typeface.SANS_SERIF
                    SubtitleFontFamily.SERIF -> android.graphics.Typeface.SERIF
                    SubtitleFontFamily.MONO -> android.graphics.Typeface.MONOSPACE
                }
                pv.subtitleView?.setStyle(
                    CaptionStyleCompat(
                        fgColor,
                        AndroidColor.argb(bgAlpha, 7, 11, 20),
                        AndroidColor.TRANSPARENT,
                        edgeType,
                        AndroidColor.BLACK,
                        typeface
                    )
                )
                val bottomPadding = when (settings.subtitlePosition) {
                    SubtitlePosition.BOTTOM -> 0.08f
                    SubtitlePosition.MIDDLE -> 0.42f
                    SubtitlePosition.TOP -> 0.78f
                }
                pv.subtitleView?.setBottomPaddingFraction(bottomPadding)
                pv.subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp.toFloat())
            },
            onRelease = { it.player = null },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(
                    isScreenLocked,
                    effectiveInPip,
                    durationMs,
                    session.channelList.size,
                    showMiniZap,
                    showTrackPanel,
                    showQualityPanel,
                    showHistoryOverlay,
                    showChannelsPreviewOverlay,
                    showEpisodesDrawer,
                    showCornerProgramInfo
                ) {
                    if (effectiveInPip) return@pointerInput
                    detectTapGestures(
                        onTap = {
                            if (isScreenLocked) {
                                showUnlockPill = true
                            } else if (showMiniZap || showTrackPanel || showQualityPanel || showHistoryOverlay || showChannelsPreviewOverlay || showEpisodesDrawer || showCornerProgramInfo) {
                                showMiniZap = false
                                showTrackPanel = false
                                showQualityPanel = false
                                showHistoryOverlay = false
                                showChannelsPreviewOverlay = false
                                showEpisodesDrawer = false
                                showCornerProgramInfo = false
                            } else {
                                showControls = !showControls
                                interactionNonce++
                            }
                        },
                        onDoubleTap = { offset ->
                            if (isScreenLocked || showMiniZap || showTrackPanel || showQualityPanel || showHistoryOverlay || showChannelsPreviewOverlay || showEpisodesDrawer) {
                                return@detectTapGestures
                            }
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
                .pointerInput(
                    isScreenLocked,
                    effectiveInPip,
                    isTelevision,
                    showMiniZap,
                    showTrackPanel,
                    showQualityPanel,
                    showHistoryOverlay,
                    showChannelsPreviewOverlay,
                    showEpisodesDrawer
                ) {
                    if (effectiveInPip || isTelevision || isScreenLocked || showMiniZap || showTrackPanel || showQualityPanel || showHistoryOverlay || showChannelsPreviewOverlay || showEpisodesDrawer) {
                        return@pointerInput
                    }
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

        // Subtle Sleep Timer Countdown Pill when OSD is hidden and <= 5 minutes remain
        if (!effectiveInPip && !isScreenLocked && !showControls && sleepRemainingSec in 1..300) {
            SleepTimerCountdownPill(
                remainingSec = sleepRemainingSec,
                subtle = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(
                        top = if (typedChannelDigits.isNotEmpty()) 84.dp else 18.dp,
                        end = 18.dp
                    )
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
            val cleanedPreviewTitle = remember(
                previewCh.title,
                settings.channelNameEditorEnabled,
                settings.channelPrefixesToRemove,
                settings.channelSuffixesToRemove
            ) {
                ChannelNameCleaner.clean(previewCh.title, settings)
            }
            PlayerOverlayGlassPanel(
                overlayAlpha = overlayAlpha,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("#${previewCh.channelNumber}", style = VortixMonoStyle, color = colors.accentGlow)
                    Text(cleanedPreviewTitle, style = MaterialTheme.typography.titleMedium)
                    VortixDrmBadge(previewCh.drmScheme)
                }
            }
        }

        // Stream Telemetry HUD
        AnimatedVisibility(
            visible = !effectiveInPip && showTelemetry && !showTrackPanel && !showQualityPanel && !showChannelsPreviewOverlay && !showEpisodesDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = if (showControls) 76.dp else 16.dp, end = 16.dp)
        ) {
            PlayerOverlayGlassPanel(
                overlayAlpha = overlayAlpha,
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
        if (!effectiveInPip && playbackErrorTitle != null && !showMiniZap && !showTrackPanel && !showQualityPanel && !showHistoryOverlay && !showChannelsPreviewOverlay && !showEpisodesDrawer) {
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
            !showEpisodesDrawer &&
            !showSleepStayAwakePrompt &&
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

        // 60-Second Sleep Timer Stay Awake Prompt (D-Pad focusable, bottom-right)
        if (showSleepStayAwakePrompt) {
            val stayAwakeShape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .safeDrawingPadding()
                    .padding(
                        start = if (isCompactPhonePlayer) 12.dp else 24.dp,
                        end = if (isCompactPhonePlayer) 12.dp else 24.dp,
                        bottom = if (showControls) 136.dp else 44.dp
                    )
                    .widthIn(max = 420.dp)
                    .then(if (isCompactPhonePlayer) Modifier.fillMaxWidth(0.94f) else Modifier)
                    .clip(stayAwakeShape)
                    .background(Color(0xEE0B0E14))
                    .border(BorderStroke(1.dp, RatingGold.copy(alpha = 0.55f)), stayAwakeShape)
                    .padding(16.dp)
                    .semantics {
                        contentDescription = "Sleep Timer, stopping playback in $sleepRemainingSec seconds"
                    }
                    .testTag("player_sleep_stay_awake_prompt")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = RatingGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sleep Timer • Stopping in ${sleepRemainingSec}s",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (sleepRemainingSec / 60f).coerceIn(0f, 1f) },
                        color = RatingGold,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        VortixTvButton(
                            label = "+15 min",
                            primary = true,
                            compact = true,
                            onClick = {
                                sleepRemainingSec += 15 * 60
                                sleepPromptDismissedForCycle = false
                                quickToast = "Sleep Timer • +15 min (${formatSleepCountdown(sleepRemainingSec)})"
                            },
                            modifier = Modifier
                                .focusRequester(sleepStayAwakeFocusRequester)
                                .testTag("sleep_stay_awake_extend_button")
                        )
                        VortixTvButton(
                            label = "Cancel Timer",
                            compact = true,
                            onClick = {
                                sleepRemainingSec = 0
                                selectedSleepPreset = 0
                                sleepPromptDismissedForCycle = false
                                quickToast = VortixI18n.t("and_sleep_off")
                            },
                            modifier = Modifier.testTag("sleep_stay_awake_cancel_button")
                        )
                        VortixTvButton(
                            label = "Stop Now",
                            compact = true,
                            onClick = {
                                sleepRemainingSec = 0
                                selectedSleepPreset = 0
                                sleepPromptDismissedForCycle = false
                                onClose(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                            },
                            modifier = Modifier.testTag("sleep_stay_awake_stop_button")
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
                                Color.Black.copy(alpha = (0.82f * overlayAlpha).coerceIn(0.32f, 0.94f)),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = (0.94f * overlayAlpha).coerceIn(0.40f, 0.96f))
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
                                text = cleanedStreamTitle,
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

                    if (sleepRemainingSec > 0 && showControls) {
                        SleepTimerCountdownPill(
                            remainingSec = sleepRemainingSec,
                            subtle = false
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
                            onClick = {
                                val next = !showTelemetry
                                showTelemetry = next
                                if (next) showCornerProgramInfo = false
                            },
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
                        !showHistoryOverlay &&
                        !showChannelsPreviewOverlay &&
                        !showEpisodesDrawer &&
                        recentChannels.size > 1
                    ) {
                        val recentLimit = settings.recentChannelsCount.coerceIn(1, 20)
                        val others = remember(recentChannels, session.stream.id, recentLimit) {
                            recentChannels.filter { it.id != session.stream.id }.take(recentLimit)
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
                                            .background(Color.Black.copy(alpha = (0.60f * overlayAlpha).coerceIn(0.30f, 0.85f)), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                items(others, key = { "rec_${it.id}" }) { ch ->
                                    val cleanedRecentTitle = remember(
                                        ch.title,
                                        settings.channelNameEditorEnabled,
                                        settings.channelPrefixesToRemove,
                                        settings.channelSuffixesToRemove
                                    ) {
                                        ChannelNameCleaner.clean(ch.title, settings)
                                    }
                                    VortixPillChip(
                                        label = cleanedRecentTitle,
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
                            if (session.isCatchUp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.Replay10,
                                        contentDescription = "-${tr("and_n_seconds", "n" to 10)}",
                                        onClick = { seekByDelta(-10_000L) },
                                        size = 38.dp,
                                        iconSize = 19.dp,
                                        modifier = Modifier.testTag("player_catchup_rewind_10_button")
                                    )
                                    VortixTvIconButton(
                                        icon = Icons.Default.Forward10,
                                        contentDescription = "+${tr("and_n_seconds", "n" to 10)}",
                                        onClick = { seekByDelta(10_000L) },
                                        size = 38.dp,
                                        iconSize = 19.dp,
                                        modifier = Modifier.testTag("player_catchup_forward_10_button")
                                    )
                                    VortixTvButton(
                                        label = "Return to Live",
                                        leadingIcon = Icons.Default.LiveTv,
                                        primary = true,
                                        compact = true,
                                        onClick = {
                                            onReturnToLiveFromCatchUp()
                                            quickToast = VortixI18n.t("and_jumped_to_live")
                                            interactionNonce++
                                        },
                                        modifier = Modifier.testTag("player_return_to_live_button")
                                    )
                                    if (supportsPlaybackSpeed) {
                                        VortixTvButton(
                                            label = formatPlaybackSpeed(playbackSpeed),
                                            leadingIcon = Icons.Rounded.Speed,
                                            primary = abs(playbackSpeed - 1.0f) > 0.01f,
                                            compact = true,
                                            onClick = { cyclePlaybackSpeed() },
                                            modifier = Modifier.testTag("player_speed_button")
                                        )
                                    }
                                }
                            }
                            if (!session.isCatchUp && (canRestartLiveProgram || hasEpisodes || supportsPlaybackSpeed)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (canRestartLiveProgram) {
                                        VortixTvButton(
                                            label = "Restart",
                                            leadingIcon = Icons.Rounded.Replay,
                                            compact = true,
                                            onClick = { restartCurrentLiveProgram() },
                                            modifier = Modifier.testTag("player_restart_program_button")
                                        )
                                    }
                                    if (hasEpisodes) {
                                        VortixTvButton(
                                            label = "Episodes",
                                            leadingIcon = Icons.Rounded.VideoLibrary,
                                            primary = showEpisodesDrawer,
                                            compact = true,
                                            onClick = {
                                                val next = !showEpisodesDrawer
                                                showEpisodesDrawer = next
                                                showMiniZap = false
                                                showTrackPanel = false
                                                showQualityPanel = false
                                                showHistoryOverlay = false
                                                showChannelsPreviewOverlay = false
                                                if (next) showControls = false
                                            },
                                            modifier = Modifier.testTag("player_episodes_button")
                                        )
                                    }
                                    if (supportsPlaybackSpeed) {
                                        VortixTvButton(
                                            label = formatPlaybackSpeed(playbackSpeed),
                                            leadingIcon = Icons.Rounded.Speed,
                                            primary = abs(playbackSpeed - 1.0f) > 0.01f,
                                            compact = true,
                                            onClick = { cyclePlaybackSpeed() },
                                            modifier = Modifier.testTag("player_speed_button")
                                        )
                                    }
                                }
                            }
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
                                    } else if (!session.isCatchUp && session.channelList.isEmpty()) {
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
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_quality_button")
                                    )
                                }
                                VortixTvButton(
                                    label = aspectMode.localizedLabel(),
                                    leadingIcon = Icons.Default.AspectRatio,
                                    compact = true,
                                    onClick = { cycleAspectMode() },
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
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_minizap_button")
                                    )
                                }
                                VortixTvIconButton(
                                    icon = Icons.Rounded.History,
                                    contentDescription = tr("vcat_history"),
                                    tint = if (showHistoryOverlay) colors.accentGlow else CatchUpSky,
                                    selected = showHistoryOverlay,
                                    onClick = {
                                        val next = !showHistoryOverlay
                                        showHistoryOverlay = next
                                        if (next) {
                                            showMiniZap = false
                                            showTrackPanel = false
                                            showQualityPanel = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            showControls = false
                                        }
                                    },
                                    modifier = Modifier.testTag("player_history_button")
                                )
                                VortixTvIconButton(
                                    icon = Icons.Default.ClosedCaption,
                                    contentDescription = tr("and_tracks_and_tools"),
                                    selected = showTrackPanel,
                                    onClick = {
                                        val next = !showTrackPanel
                                        showTrackPanel = next
                                        showMiniZap = false
                                        showQualityPanel = false
                                        showHistoryOverlay = false
                                        showChannelsPreviewOverlay = false
                                        showEpisodesDrawer = false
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
                                    if (canRestartLiveProgram) {
                                        VortixTvButton(
                                            label = "Restart",
                                            leadingIcon = Icons.Rounded.Replay,
                                            compact = true,
                                            onClick = { restartCurrentLiveProgram() },
                                            modifier = Modifier.testTag("player_restart_program_button")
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
                                } else if (session.isCatchUp) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.Replay10,
                                        contentDescription = "-${tr("and_n_seconds", "n" to 10)}",
                                        onClick = { seekByDelta(-10_000L) },
                                        size = 42.dp,
                                        iconSize = 22.dp,
                                        modifier = Modifier.testTag("player_catchup_rewind_10_button")
                                    )
                                    VortixTvIconButton(
                                        icon = Icons.Default.Forward10,
                                        contentDescription = "+${tr("and_n_seconds", "n" to 10)}",
                                        onClick = { seekByDelta(10_000L) },
                                        size = 42.dp,
                                        iconSize = 22.dp,
                                        modifier = Modifier.testTag("player_catchup_forward_10_button")
                                    )
                                    VortixTvButton(
                                        label = "Return to Live",
                                        leadingIcon = Icons.Default.LiveTv,
                                        primary = true,
                                        compact = true,
                                        onClick = {
                                            onReturnToLiveFromCatchUp()
                                            quickToast = VortixI18n.t("and_jumped_to_live")
                                            interactionNonce++
                                        },
                                        modifier = Modifier.testTag("player_return_to_live_button")
                                    )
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
                                if (hasEpisodes) {
                                    VortixTvButton(
                                        label = "Episodes",
                                        leadingIcon = Icons.Rounded.VideoLibrary,
                                        primary = showEpisodesDrawer,
                                        compact = true,
                                        onClick = {
                                            val next = !showEpisodesDrawer
                                            showEpisodesDrawer = next
                                            showMiniZap = false
                                            showTrackPanel = false
                                            showQualityPanel = false
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_episodes_button")
                                    )
                                }
                                if (supportsPlaybackSpeed) {
                                    VortixTvButton(
                                        label = formatPlaybackSpeed(playbackSpeed),
                                        leadingIcon = Icons.Rounded.Speed,
                                        primary = abs(playbackSpeed - 1.0f) > 0.01f,
                                        compact = true,
                                        onClick = { cyclePlaybackSpeed() },
                                        modifier = Modifier.testTag("player_speed_button")
                                    )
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
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_quality_button")
                                    )
                                }
                                VortixTvButton(
                                    label = aspectMode.localizedLabel(),
                                    leadingIcon = Icons.Default.AspectRatio,
                                    compact = true,
                                    onClick = { cycleAspectMode() },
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
                                            showHistoryOverlay = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            if (next) showControls = false
                                        },
                                        modifier = Modifier.testTag("player_minizap_button")
                                    )
                                }
                                VortixTvIconButton(
                                    icon = Icons.Rounded.History,
                                    contentDescription = tr("vcat_history"),
                                    tint = if (showHistoryOverlay) colors.accentGlow else CatchUpSky,
                                    selected = showHistoryOverlay,
                                    onClick = {
                                        val next = !showHistoryOverlay
                                        showHistoryOverlay = next
                                        if (next) {
                                            showMiniZap = false
                                            showTrackPanel = false
                                            showQualityPanel = false
                                            showChannelsPreviewOverlay = false
                                            showEpisodesDrawer = false
                                            showControls = false
                                        }
                                    },
                                    modifier = Modifier.testTag("player_history_button")
                                )
                                VortixTvIconButton(
                                    icon = Icons.Default.ClosedCaption,
                                    contentDescription = tr("and_tracks_and_tools"),
                                    selected = showTrackPanel,
                                    onClick = {
                                        val next = !showTrackPanel
                                        showTrackPanel = next
                                        showMiniZap = false
                                        showQualityPanel = false
                                        showHistoryOverlay = false
                                        showChannelsPreviewOverlay = false
                                        showEpisodesDrawer = false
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
            PlayerOverlayGlassPanel(
                overlayAlpha = overlayAlpha,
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
                                        val cleanedChTitle = remember(
                                            ch.title,
                                            settings.channelNameEditorEnabled,
                                            settings.channelPrefixesToRemove,
                                            settings.channelSuffixesToRemove
                                        ) {
                                            ChannelNameCleaner.clean(ch.title, settings)
                                        }
                                        val hasCatchUp = ch.catchupDays > 0 || ch.catchupType.isNotBlank() || ch.catchupSource.isNotBlank()
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = if (settings.showChannelNumbers && ch.channelNumber > 0) "#${ch.channelNumber} $cleanedChTitle" else cleanedChTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (hasCatchUp) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.History,
                                                        contentDescription = tr("and_catchup_badge"),
                                                        tint = CatchUpSky,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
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
            PlayerOverlayGlassPanel(
                overlayAlpha = overlayAlpha,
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
                                    selected = if (mins == 0) sleepRemainingSec == 0 else (sleepRemainingSec > 0 && selectedSleepPreset == mins),
                                    compact = true,
                                    onClick = {
                                        selectedSleepPreset = mins
                                        sleepRemainingSec = mins * 60
                                        sleepPromptDismissedForCycle = false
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

                    // One-Click Live Program Restart (Live TV with Catch-Up support)
                    if (canRestartLiveProgram) {
                        item {
                            val activeProgTitle = currentStreamEpg?.title.orEmpty()
                            VortixTvButton(
                                label = if (activeProgTitle.isNotBlank()) "Restart: $activeProgTitle" else "Restart Program",
                                leadingIcon = Icons.Rounded.Replay,
                                primary = true,
                                compact = true,
                                onClick = { restartCurrentLiveProgram() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("player_tracks_restart_program_button")
                            )
                        }
                    }

                    // Playback Speed (VOD / Series / Catch-Up)
                    if (supportsPlaybackSpeed) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(16.dp))
                                    Text(tr("tracks_row_speed"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                                }
                                VortixPillChip(
                                    label = formatPlaybackSpeed(playbackSpeed),
                                    leadingIcon = Icons.Rounded.Speed,
                                    selected = abs(playbackSpeed - 1.0f) > 0.01f,
                                    compact = true,
                                    onClick = { cyclePlaybackSpeed() },
                                    modifier = Modifier.testTag("player_tracks_speed_cycle_button")
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(playbackSpeedSteps) { spd ->
                                    val speedLabel = formatPlaybackSpeed(spd)
                                    VortixPillChip(
                                        label = speedLabel,
                                        selected = abs(playbackSpeed - spd) < 0.01f,
                                        compact = true,
                                        onClick = {
                                            playbackSpeed = spd
                                            exoPlayer.setPlaybackSpeed(spd)
                                            quickToast = "Playback speed $speedLabel"
                                        },
                                        modifier = Modifier.testTag("player_speed_chip_$speedLabel")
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
                                onClick = {
                                    VortixPlayerFactory.selectTrack(exoPlayer, track)
                                    val nextAudioLang = track.language.trim()
                                    savedChannelAudioLang = nextAudioLang
                                    onSaveChannelTrackPrefs(
                                        session.stream.id,
                                        nextAudioLang,
                                        savedChannelSubtitleLang,
                                        aspectMode.name
                                    )
                                },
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
                            onClick = {
                                VortixPlayerFactory.disableSubtitles(exoPlayer)
                                savedChannelSubtitleLang = "OFF"
                                onSaveChannelTrackPrefs(
                                    session.stream.id,
                                    savedChannelAudioLang,
                                    "OFF",
                                    aspectMode.name
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(subtitleTracks, key = { it.id }) { track ->
                        VortixPillChip(
                            label = track.label,
                            selected = track.isSelected,
                            compact = true,
                            onClick = {
                                VortixPlayerFactory.selectTrack(exoPlayer, track)
                                val nextSubLang = track.language.trim()
                                savedChannelSubtitleLang = nextSubLang
                                onSaveChannelTrackPrefs(
                                    session.stream.id,
                                    savedChannelAudioLang,
                                    nextSubLang,
                                    aspectMode.name
                                )
                            },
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
            PlayerOverlayGlassPanel(
                overlayAlpha = overlayAlpha,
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

        // In-Player Episodes Drawer Overlay (for Series binge-watching)
        AnimatedVisibility(
            visible = !effectiveInPip && showEpisodesDrawer && hasEpisodes,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (isCompactPhonePlayer) Alignment.Center else Alignment.CenterEnd)
                .safeDrawingPadding()
                .padding(
                    top = if (isCompactPhonePlayer) 16.dp else 24.dp,
                    bottom = if (isCompactPhonePlayer) 16.dp else 24.dp,
                    start = if (isCompactPhonePlayer) 12.dp else 0.dp,
                    end = if (isCompactPhonePlayer) 12.dp else 16.dp
                )
        ) {
            EpisodesDrawerOverlay(
                episodes = session.episodeList,
                activeEpisode = session.activeEpisode,
                overlayAlpha = overlayAlpha,
                focusRequester = episodesDrawerFocusRequester,
                onSelectEpisode = { episode ->
                    showEpisodesDrawer = false
                    showControls = false
                    val epCode = String.format(Locale.US, "S%02dE%02d", episode.seasonNumber, episode.episodeNumber)
                    quickToast = if (episode.title.isNotBlank()) "$epCode • ${episode.title}" else epCode
                    onPlayEpisode(episode)
                },
                onClose = { showEpisodesDrawer = false },
                isCompactPhone = isCompactPhonePlayer
            )
        }

        // Top-Right Corner Program Info Card (Long-Press Right, dismissible with Back)
        AnimatedVisibility(
            visible = !effectiveInPip && showCornerProgramInfo && !showTrackPanel && !showQualityPanel && !showChannelsPreviewOverlay && !showEpisodesDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = if (showControls) 76.dp else 18.dp, end = 18.dp)
        ) {
            CornerProgramInfoOverlayCard(
                stream = session.stream,
                cleanedChannelTitle = cleanedStreamTitle,
                isCatchUp = session.isCatchUp,
                isRecordingActive = isRecordingActive,
                subtitleTitle = session.subtitleTitle,
                currentProgram = currentStreamEpg,
                nextProgram = nextStreamEpg,
                epgOffsetMs = epgOffsetMs,
                nowMs = nowMs,
                clockText = clockText,
                clockFmt = clockFmt,
                showChannelNumber = settings.showChannelNumbers,
                overlayAlpha = overlayAlpha,
                isCompact = isCompactPhonePlayer
            )
        }

        // Catch-Up & Program Watch History Overlay (Long-Press Up or OSD History button)
        AnimatedVisibility(
            visible = !effectiveInPip && showHistoryOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .safeDrawingPadding()
                .padding(14.dp)
        ) {
            ProgramWatchHistoryOverlayPanel(
                history = programWatchHistory,
                settings = settings,
                epgOffsetMs = epgOffsetMs,
                clockFmt = clockFmt,
                overlayAlpha = overlayAlpha,
                focusRequester = historyOverlayFocusRequester,
                onPlayItem = { item ->
                    showHistoryOverlay = false
                    onPlayHistoryItem(item)
                },
                onClose = { showHistoryOverlay = false }
            )
        }

        // 3-Pane Channels & Schedule Preview Overlay (Long-Press Left)
        AnimatedVisibility(
            visible = !effectiveInPip && showChannelsPreviewOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .safeDrawingPadding()
                .padding(14.dp)
        ) {
            if (showChannelsPreviewOverlay) {
                ChannelsPreviewOverlayPanel(
                    activeChannel = session.stream,
                    channels = guideChannels,
                    settings = settings,
                    epgByChannel = epgByChannel,
                    runtimeEpgAliases = runtimeEpgAliases,
                    epgOffsetMs = epgOffsetMs,
                    nowMs = nowMs,
                    clockFmt = clockFmt,
                    overlayAlpha = overlayAlpha,
                    isTelevision = isTelevision,
                    isCompactPhone = isCompactPhonePlayer,
                    focusRequester = channelsPreviewFocusRequester,
                    onLoadChannelCatchUpDays = onLoadChannelCatchUpDays,
                    onSwitchChannel = { ch ->
                        showChannelsPreviewOverlay = false
                        onSwitchChannel(ch)
                    },
                    onPlayCatchUpProgram = { ch, prog ->
                        showChannelsPreviewOverlay = false
                        onPlayCatchUpProgram(ch, prog)
                    },
                    onQuickToast = { msg -> quickToast = msg },
                    onClose = { showChannelsPreviewOverlay = false }
                )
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

@Composable
private fun SleepTimerCountdownPill(
    remainingSec: Int,
    subtle: Boolean,
    modifier: Modifier = Modifier
) {
    val formatted = formatSleepCountdown(remainingSec)
    val bgAlpha = if (subtle) 0.72f else 0.88f
    val borderAlpha = if (subtle) 0.34f else 0.55f
    val textAlpha = if (subtle) 0.86f else 1.0f
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0B0E14).copy(alpha = bgAlpha))
            .border(1.dp, RatingGold.copy(alpha = borderAlpha), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics {
                contentDescription = "Sleep timer active, $formatted remaining"
            }
            .testTag("player_sleep_timer_pill")
    ) {
        Text(
            text = "⏱ $formatted",
            style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
            color = RatingGold.copy(alpha = textAlpha),
            maxLines = 1
        )
    }
}

@Composable
private fun PlayerOverlayGlassPanel(
    overlayAlpha: Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVortixColors.current
    val resolvedBg = colors.glassSurface.copy(alpha = overlayAlpha.coerceIn(0.45f, 0.98f))
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(resolvedBg)
                .border(BorderStroke(1.dp, colors.glassBorder), shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
private fun CornerProgramInfoOverlayCard(
    stream: StreamItemEntity,
    cleanedChannelTitle: String,
    isCatchUp: Boolean,
    isRecordingActive: Boolean,
    subtitleTitle: String,
    currentProgram: EpgProgramEntity?,
    nextProgram: EpgProgramEntity?,
    epgOffsetMs: Long,
    nowMs: Long,
    clockText: String,
    clockFmt: SimpleDateFormat,
    showChannelNumber: Boolean,
    overlayAlpha: Float,
    isCompact: Boolean
) {
    val colors = LocalVortixColors.current
    val logoUrl = remember(stream.id, stream.customLogoUrl, stream.logoUrl, stream.title) {
        ChannelLogoResolver.resolveLogoUrl(stream)
    }

    PlayerOverlayGlassPanel(
        overlayAlpha = overlayAlpha,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .widthIn(min = 250.dp, max = if (isCompact) 310.dp else 390.dp)
            .testTag("corner_program_info_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header: Logo + Cleaned Channel Name + Status Badge + Clock
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VortixChannelLogoBox(
                    logoUrl = logoUrl,
                    title = cleanedChannelTitle,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 40.dp, height = 28.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showChannelNumber && stream.channelNumber > 0 && stream.contentType == ContentType.LIVE) {
                            Text("#${stream.channelNumber}", style = VortixMonoStyle, color = colors.accentGlow)
                        }
                        Text(
                            text = cleanedChannelTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCatchUp) {
                            VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                        } else if (stream.contentType == ContentType.LIVE) {
                            VortixLiveDotBadge(isRecording = isRecordingActive)
                        }
                        Text(clockText, style = VortixMonoStyle, color = colors.textMuted)
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Current Show Info
            val showTitle = currentProgram?.title?.takeIf { it.isNotBlank() }
                ?: subtitleTitle.ifBlank { "No program information" }
            Text(
                text = showTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (currentProgram != null) {
                val adjStart = currentProgram.startTimeMs + epgOffsetMs
                val adjEnd = currentProgram.endTimeMs + epgOffsetMs
                val pct = if (adjEnd > adjStart) {
                    ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                } else 0f
                val remMin = ((adjEnd - nowMs).coerceAtLeast(0L) / 60_000L).toInt()
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${clockFmt.format(Date(adjStart))} – ${clockFmt.format(Date(adjEnd))}",
                        style = VortixMonoStyle,
                        color = colors.accentGlow
                    )
                    if (remMin > 0) {
                        Text(
                            text = "${remMin}m left",
                            style = VortixMonoStyle,
                            color = colors.textMuted
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { pct },
                    color = colors.accentGlow,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                if (currentProgram.description.isNotBlank()) {
                    Text(
                        text = currentProgram.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (nextProgram != null) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                val nextStart = nextProgram.startTimeMs + epgOffsetMs
                val nextEnd = nextProgram.endTimeMs + epgOffsetMs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VortixStatusBadge(tr("and_up_next"), colors.accentGlow)
                    Text(
                        text = "${clockFmt.format(Date(nextStart))}–${clockFmt.format(Date(nextEnd))}",
                        style = VortixMonoStyle,
                        color = colors.textMuted
                    )
                }
                Text(
                    text = nextProgram.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProgramWatchHistoryOverlayPanel(
    history: List<ProgramWatchHistoryEntity>,
    settings: VortixSettings,
    epgOffsetMs: Long,
    clockFmt: SimpleDateFormat,
    overlayAlpha: Float,
    focusRequester: FocusRequester,
    onPlayItem: (ProgramWatchHistoryEntity) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalVortixColors.current
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    PlayerOverlayGlassPanel(
        overlayAlpha = overlayAlpha,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.84f)
            .testTag("program_history_overlay")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = CatchUpSky,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tr("vcat_history"),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${history.size}",
                        style = VortixMonoStyle,
                        color = colors.textMuted
                    )
                }
                VortixTvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = tr("btn_close"),
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onClose,
                    modifier = Modifier
                        .then(if (history.isEmpty()) Modifier.focusRequester(focusRequester) else Modifier)
                        .testTag("history_overlay_close_button")
                )
            }

            if (history.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = colors.textMuted.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No program watch history yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Watch a show for at least ${settings.historyMinWatchSeconds.coerceAtLeast(1)}s to save it here for instant catch-up replay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(history, key = { idx, item -> "pwh_${item.id}_${item.watchedAtMs}_$idx" }) { idx, item ->
                        val cleanedChannel = remember(
                            item.channelTitle,
                            settings.channelNameEditorEnabled,
                            settings.channelPrefixesToRemove,
                            settings.channelSuffixesToRemove
                        ) {
                            ChannelNameCleaner.clean(item.channelTitle, settings)
                        }
                        val resolvedLogo = remember(item.channelLogo, item.channelTitle) {
                            item.channelLogo.ifBlank { ChannelLogoResolver.buildCommunityLogoUrl(item.channelTitle) }
                        }
                        val timeLine = remember(item.startTimeMs, item.endTimeMs, item.watchedAtMs, epgOffsetMs) {
                            if (item.startTimeMs > 0L && item.endTimeMs > item.startTimeMs) {
                                val adjStart = item.startTimeMs + epgOffsetMs
                                val adjEnd = item.endTimeMs + epgOffsetMs
                                "${dateFmt.format(Date(adjStart))} • ${clockFmt.format(Date(adjStart))}–${clockFmt.format(Date(adjEnd))}"
                            } else {
                                "${dateFmt.format(Date(item.watchedAtMs))} • ${clockFmt.format(Date(item.watchedAtMs))}"
                            }
                        }
                        VortixGlassCard(
                            onClick = { onPlayItem(item) },
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (idx == 0) Modifier.focusRequester(focusRequester) else Modifier)
                                .testTag("history_item_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                VortixChannelLogoBox(
                                    logoUrl = resolvedLogo,
                                    title = cleanedChannel,
                                    fallbackIcon = Icons.Default.LiveTv,
                                    compact = true,
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = cleanedChannel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.accentGlow,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (item.hasCatchUp) {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = tr("and_catchup_badge"),
                                                tint = CatchUpSky,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.programTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = timeLine,
                                        style = VortixMonoStyle,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = tr("help_play"),
                                    tint = if (item.hasCatchUp) CatchUpSky else Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PreviewDaySlot(
    val offset: Int,
    val label: String,
    val startMs: Long,
    val endMs: Long
)

@Composable
private fun ChannelsPreviewOverlayPanel(
    activeChannel: StreamItemEntity,
    channels: List<StreamItemEntity>,
    settings: VortixSettings,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    runtimeEpgAliases: Map<String, String>,
    epgOffsetMs: Long,
    nowMs: Long,
    clockFmt: SimpleDateFormat,
    overlayAlpha: Float,
    isTelevision: Boolean,
    isCompactPhone: Boolean,
    focusRequester: FocusRequester,
    onLoadChannelCatchUpDays: suspend (StreamItemEntity) -> List<EpgProgramEntity>,
    onSwitchChannel: (StreamItemEntity) -> Unit,
    onPlayCatchUpProgram: (StreamItemEntity, EpgProgramEntity) -> Unit,
    onQuickToast: (String) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalVortixColors.current
    val effectiveChannels = remember(channels, activeChannel) {
        if (channels.isNotEmpty()) channels else listOf(activeChannel)
    }
    val initialChannelIndex = remember(effectiveChannels, activeChannel.id) {
        effectiveChannels.indexOfFirst { it.id == activeChannel.id }.coerceAtLeast(0)
    }
    var highlightedChannel by remember {
        mutableStateOf(effectiveChannels.getOrElse(initialChannelIndex) { activeChannel })
    }
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val loadedProgramsCache = remember { mutableStateMapOf<Long, List<EpgProgramEntity>>() }
    var isLoadingPrograms by remember { mutableStateOf(false) }

    val channelListState = rememberLazyListState(initialFirstVisibleItemIndex = initialChannelIndex)
    val scheduleListState = rememberLazyListState()

    val daySlots = remember(nowMs / 60_000L) {
        val dayFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        val slots = ArrayList<PreviewDaySlot>(8)
        for (offset in 0..7) {
            val startCal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val startMs = startCal.timeInMillis
            val endCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val endMs = endCal.timeInMillis
            val label = when (offset) {
                0 -> "Today"
                1 -> "Yesterday"
                else -> dayFmt.format(Date(startMs))
            }
            slots.add(PreviewDaySlot(offset = offset, label = label, startMs = startMs, endMs = endMs))
        }
        slots
    }

    LaunchedEffect(highlightedChannel.id) {
        val ch = highlightedChannel
        if (loadedProgramsCache.containsKey(ch.id)) {
            isLoadingPrograms = false
            return@LaunchedEffect
        }
        isLoadingPrograms = true
        delay(140L)
        val fetched = runCatching { onLoadChannelCatchUpDays(ch) }.getOrDefault(emptyList())
        val fallback = XmltvEpgParser.resolveChannelPrograms(ch, epgByChannel, runtimeEpgAliases)
        val merged = (fetched + fallback)
            .distinctBy { "${it.startTimeMs}_${it.endTimeMs}_${it.title}" }
            .sortedBy { it.startTimeMs }
        loadedProgramsCache[ch.id] = merged
        isLoadingPrograms = false
    }

    val fallbackHighlightedPrograms = remember(highlightedChannel.id, epgByChannel, runtimeEpgAliases) {
        XmltvEpgParser.resolveChannelPrograms(highlightedChannel, epgByChannel, runtimeEpgAliases)
            .sortedBy { it.startTimeMs }
    }
    val allHighlightedPrograms = loadedProgramsCache[highlightedChannel.id] ?: fallbackHighlightedPrograms

    val activeDaySlot = daySlots.getOrElse(selectedDayOffset) { daySlots.first() }
    val dayPrograms = remember(allHighlightedPrograms, activeDaySlot, epgOffsetMs) {
        allHighlightedPrograms.filter { prog ->
            val adjStart = prog.startTimeMs + epgOffsetMs
            val adjEnd = prog.endTimeMs + epgOffsetMs
            adjEnd > activeDaySlot.startMs && adjStart < activeDaySlot.endMs
        }
    }

    val dayProgramCounts = remember(allHighlightedPrograms, daySlots, epgOffsetMs) {
        daySlots.associate { slot ->
            slot.offset to allHighlightedPrograms.count { prog ->
                val adjStart = prog.startTimeMs + epgOffsetMs
                val adjEnd = prog.endTimeMs + epgOffsetMs
                adjEnd > slot.startMs && adjStart < slot.endMs
            }
        }
    }

    // Auto-scroll schedule list to currently airing show on Today
    LaunchedEffect(highlightedChannel.id, selectedDayOffset, dayPrograms.size) {
        if (selectedDayOffset == 0 && dayPrograms.isNotEmpty()) {
            val liveIdx = dayPrograms.indexOfFirst { prog ->
                val adjStart = prog.startTimeMs + epgOffsetMs
                val adjEnd = prog.endTimeMs + epgOffsetMs
                nowMs in adjStart..adjEnd
            }
            if (liveIdx >= 0) {
                runCatching { scheduleListState.scrollToItem((liveIdx - 1).coerceAtLeast(0)) }
            }
        } else if (dayPrograms.isNotEmpty()) {
            runCatching { scheduleListState.scrollToItem(0) }
        }
    }

    val highlightedCleanedTitle = remember(
        highlightedChannel.title,
        settings.channelNameEditorEnabled,
        settings.channelPrefixesToRemove,
        settings.channelSuffixesToRemove
    ) {
        ChannelNameCleaner.clean(highlightedChannel.title, settings)
    }
    val highlightedSupportsCatchUp = highlightedChannel.catchupDays > 0 ||
        highlightedChannel.catchupType.isNotBlank() ||
        highlightedChannel.catchupSource.isNotBlank()

    PlayerOverlayGlassPanel(
        overlayAlpha = overlayAlpha,
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .widthIn(max = 1040.dp)
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.86f)
            .testTag("channels_preview_overlay")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = CatchUpSky,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isCompactPhone) highlightedCleanedTitle else "Channels & Schedule Preview",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompactPhone) {
                        Text(
                            text = "• $highlightedCleanedTitle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.accentGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = "Watch Live",
                        leadingIcon = Icons.Default.LiveTv,
                        primary = true,
                        compact = true,
                        onClick = { onSwitchChannel(highlightedChannel) },
                        modifier = Modifier.testTag("channels_preview_watch_live_button")
                    )
                    VortixTvIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = tr("btn_close"),
                        size = 36.dp,
                        iconSize = 18.dp,
                        onClick = onClose,
                        modifier = Modifier
                            .then(if (effectiveChannels.isEmpty()) Modifier.focusRequester(focusRequester) else Modifier)
                            .testTag("channels_preview_close_button")
                    )
                }
            }

            // Compact Phone: Days Strip across top
            if (isCompactPhone) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(daySlots, key = { "cday_${it.offset}" }) { slot ->
                        val cnt = dayProgramCounts[slot.offset] ?: 0
                        VortixPillChip(
                            label = slot.label,
                            badgeText = if (cnt > 0) "$cnt" else null,
                            selected = selectedDayOffset == slot.offset,
                            compact = true,
                            onClick = { selectedDayOffset = slot.offset }
                        )
                    }
                }
            }

            // Main Split Panes
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // LEFT PANE: Channels List with Clock Catch-Up Icons
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(if (isCompactPhone) 0.44f else 0.34f)
                        .fillMaxHeight()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr("channels"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text("${effectiveChannels.size}", style = VortixMonoStyle, color = colors.textMuted)
                    }
                    LazyColumn(
                        state = channelListState,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(effectiveChannels, key = { _, ch -> "prev_ch_${ch.id}" }) { idx, ch ->
                            val cleanedChName = remember(
                                ch.title,
                                settings.channelNameEditorEnabled,
                                settings.channelPrefixesToRemove,
                                settings.channelSuffixesToRemove
                            ) {
                                ChannelNameCleaner.clean(ch.title, settings)
                            }
                            val logoUrl = remember(ch.id, ch.customLogoUrl, ch.logoUrl, ch.title) {
                                ChannelLogoResolver.resolveLogoUrl(ch)
                            }
                            val hasCatchUp = ch.catchupDays > 0 || ch.catchupType.isNotBlank() || ch.catchupSource.isNotBlank()
                            val isHighlighted = ch.id == highlightedChannel.id
                            val isCurrentlyPlaying = ch.id == activeChannel.id

                            VortixGlassCard(
                                onClick = {
                                    if (isTelevision || isHighlighted) {
                                        onSwitchChannel(ch)
                                    } else {
                                        highlightedChannel = ch
                                    }
                                },
                                selected = isHighlighted,
                                onFocused = { highlightedChannel = ch },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (idx == initialChannelIndex) Modifier.focusRequester(focusRequester) else Modifier)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (!isCompactPhone) {
                                        VortixChannelLogoBox(
                                            logoUrl = logoUrl,
                                            title = cleanedChName,
                                            fallbackIcon = Icons.Default.LiveTv,
                                            compact = true,
                                            modifier = Modifier
                                                .size(width = 34.dp, height = 24.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = if (settings.showChannelNumbers && ch.channelNumber > 0) "#${ch.channelNumber} $cleanedChName" else cleanedChName,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isHighlighted || isCurrentlyPlaying) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isCurrentlyPlaying) colors.accentGlow else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isCurrentlyPlaying) {
                                            Text("PLAYING", style = VortixMonoStyle, color = LiveRed)
                                        }
                                    }
                                    if (hasCatchUp) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = tr("and_catchup_badge"),
                                            tint = CatchUpSky,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // CENTER PANE: Vertical Program Schedule for Highlighted Channel
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(if (isCompactPhone) 0.56f else 0.45f)
                        .fillMaxHeight()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${activeDaySlot.label} • ${dayPrograms.size}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isLoadingPrograms) {
                            CircularProgressIndicator(
                                color = colors.accentGlow,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (dayPrograms.isEmpty() && !isLoadingPrograms) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                        ) {
                            Text(
                                text = "No EPG programs for ${activeDaySlot.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            state = scheduleListState,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(dayPrograms, key = { idx, prog -> "prev_epg_${prog.id}_${prog.startTimeMs}_$idx" }) { _, prog ->
                                val adjStart = prog.startTimeMs + epgOffsetMs
                                val adjEnd = prog.endTimeMs + epgOffsetMs
                                val isLiveNow = nowMs in adjStart..adjEnd
                                val isPast = adjEnd <= nowMs
                                val canPlayCatchUp = isPast && (prog.hasArchive || highlightedSupportsCatchUp)
                                val pct = if (isLiveNow && adjEnd > adjStart) {
                                    ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                                } else 0f

                                VortixGlassCard(
                                    onClick = {
                                        when {
                                            isLiveNow -> onSwitchChannel(highlightedChannel)
                                            canPlayCatchUp -> onPlayCatchUpProgram(highlightedChannel, prog)
                                            isPast -> onQuickToast("Catch-Up not available on this channel")
                                            else -> onQuickToast("Starts at ${clockFmt.format(Date(adjStart))}")
                                        }
                                    },
                                    selected = isLiveNow,
                                    contentPadding = PaddingValues(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "${clockFmt.format(Date(adjStart))} – ${clockFmt.format(Date(adjEnd))}",
                                                style = VortixMonoStyle,
                                                color = when {
                                                    isLiveNow -> colors.accentGlow
                                                    canPlayCatchUp -> CatchUpSky
                                                    else -> colors.textMuted
                                                }
                                            )
                                            when {
                                                isLiveNow -> VortixLiveDotBadge()
                                                canPlayCatchUp -> Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.History,
                                                        contentDescription = null,
                                                        tint = CatchUpSky,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                                                }
                                            }
                                        }
                                        Text(
                                            text = prog.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (prog.description.isNotBlank()) {
                                            Text(
                                                text = prog.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.textMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isLiveNow) {
                                            LinearProgressIndicator(
                                                progress = { pct },
                                                color = colors.accentGlow,
                                                trackColor = Color.White.copy(alpha = 0.14f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.5.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // RIGHT PANE: Days List Selector (Today + up to 7 past days) on TV / Tablet
                if (!isCompactPhone) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(0.21f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = CatchUpSky,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Days",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(daySlots, key = { "pday_${it.offset}" }) { slot ->
                                val cnt = dayProgramCounts[slot.offset] ?: 0
                                val isSelected = selectedDayOffset == slot.offset
                                VortixGlassCard(
                                    onClick = { selectedDayOffset = slot.offset },
                                    selected = isSelected,
                                    onFocused = { selectedDayOffset = slot.offset },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = slot.label,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (cnt > 0) {
                                            Text(
                                                text = "$cnt",
                                                style = VortixMonoStyle,
                                                color = if (slot.offset > 0 && highlightedSupportsCatchUp) CatchUpSky else colors.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatPlaybackSpeed(speed: Float): String = when {
    abs(speed - 0.5f) < 0.01f -> "0.5x"
    abs(speed - 0.75f) < 0.01f -> "0.75x"
    abs(speed - 1.0f) < 0.01f -> "1.0x"
    abs(speed - 1.25f) < 0.01f -> "1.25x"
    abs(speed - 1.5f) < 0.01f -> "1.5x"
    abs(speed - 1.75f) < 0.01f -> "1.75x"
    abs(speed - 2.0f) < 0.01f -> "2.0x"
    else -> String.format(Locale.US, "%.2gx", speed)
}

private fun formatEpisodeDuration(durationSec: Int): String {
    if (durationSec <= 0) return ""
    val hrs = durationSec / 3600
    val mins = (durationSec % 3600) / 60
    return when {
        hrs > 0 -> String.format(Locale.US, "%dh %02dm", hrs, mins)
        mins > 0 -> "${mins}m"
        else -> "${durationSec}s"
    }
}

private fun isSameEpisode(candidate: EpisodeEntity, active: EpisodeEntity?): Boolean {
    if (active == null) return false
    if (candidate.id != 0L && active.id != 0L) return candidate.id == active.id
    if (candidate.externalId.isNotBlank() && active.externalId.isNotBlank()) {
        return candidate.externalId == active.externalId
    }
    return candidate.seasonNumber == active.seasonNumber && candidate.episodeNumber == active.episodeNumber
}

@Composable
private fun EpisodesDrawerOverlay(
    episodes: List<EpisodeEntity>,
    activeEpisode: EpisodeEntity?,
    overlayAlpha: Float,
    focusRequester: FocusRequester,
    onSelectEpisode: (EpisodeEntity) -> Unit,
    onClose: () -> Unit,
    isCompactPhone: Boolean = false
) {
    val colors = LocalVortixColors.current
    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted()
    }
    var selectedSeason by remember(episodes, activeEpisode?.seasonNumber) {
        mutableIntStateOf(
            activeEpisode?.seasonNumber?.takeIf { it in seasons }
                ?: seasons.firstOrNull()
                ?: 1
        )
    }
    val seasonCounts = remember(episodes) {
        episodes.groupingBy { it.seasonNumber }.eachCount()
    }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes
            .filter { it.seasonNumber == selectedSeason }
            .sortedBy { it.episodeNumber }
    }
    val activeIdxInSeason = remember(seasonEpisodes, activeEpisode?.id, activeEpisode?.externalId, activeEpisode?.seasonNumber, activeEpisode?.episodeNumber) {
        seasonEpisodes.indexOfFirst { isSameEpisode(it, activeEpisode) }
    }
    val episodeListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (activeIdxInSeason - 1).coerceAtLeast(0)
    )

    LaunchedEffect(selectedSeason, activeIdxInSeason) {
        if (activeIdxInSeason >= 0) {
            runCatching { episodeListState.scrollToItem((activeIdxInSeason - 1).coerceAtLeast(0)) }
        } else if (seasonEpisodes.isNotEmpty()) {
            runCatching { episodeListState.scrollToItem(0) }
        }
    }

    PlayerOverlayGlassPanel(
        overlayAlpha = overlayAlpha,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(if (isCompactPhone) 12.dp else 14.dp),
        modifier = Modifier
            .then(
                if (isCompactPhone) Modifier.fillMaxWidth(0.92f)
                else Modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
            )
            .fillMaxHeight(0.88f)
            .semantics {
                contentDescription = "Episodes drawer, ${episodes.size} episodes across ${seasons.size.coerceAtLeast(1)} seasons"
            }
            .testTag("episodes_drawer_overlay")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = colors.accentGlow,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Episodes",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${episodes.size}",
                        style = VortixMonoStyle,
                        color = colors.textMuted
                    )
                }
                VortixTvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = tr("btn_close"),
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onClose,
                    modifier = Modifier
                        .then(if (seasonEpisodes.isEmpty()) Modifier.focusRequester(focusRequester) else Modifier)
                        .testTag("episodes_drawer_close_button")
                )
            }

            // Season Filter Chips
            if (seasons.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(seasons, key = { "ep_season_$it" }) { seasonNum ->
                        val count = seasonCounts[seasonNum] ?: 0
                        VortixPillChip(
                            label = "Season $seasonNum",
                            badgeText = if (count > 0) "$count" else null,
                            selected = selectedSeason == seasonNum,
                            compact = true,
                            onClick = { selectedSeason = seasonNum },
                            modifier = Modifier.testTag("episodes_season_chip_$seasonNum")
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Episodes List
            val targetFocusIdx = if (activeIdxInSeason >= 0) activeIdxInSeason else 0
            LazyColumn(
                state = episodeListState,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(
                    seasonEpisodes,
                    key = { idx, ep -> "ep_drawer_${ep.id}_${ep.externalId}_${ep.seasonNumber}_${ep.episodeNumber}_$idx" }
                ) { idx, ep ->
                    val isActive = isSameEpisode(ep, activeEpisode)
                    val epCode = String.format(Locale.US, "S%02dE%02d", ep.seasonNumber, ep.episodeNumber)
                    val epHeading = if (ep.title.isNotBlank()) "$epCode • ${ep.title}" else epCode
                    val durationText = formatEpisodeDuration(ep.durationSec)
                    val progressFraction = if (!ep.isCompleted && ep.resumePositionMs > 0L && ep.durationSec > 0) {
                        (ep.resumePositionMs.toFloat() / (ep.durationSec * 1000L).toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    VortixGlassCard(
                        onClick = { onSelectEpisode(ep) },
                        selected = isActive,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == targetFocusIdx) Modifier.focusRequester(focusRequester) else Modifier)
                            .testTag("episodes_drawer_item_${ep.seasonNumber}_${ep.episodeNumber}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = epHeading,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (isActive) colors.accentGlow else Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isActive) {
                                    VortixStatusBadge("PLAYING", colors.accentGlow)
                                }
                                if (ep.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Watched",
                                        tint = DrmEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (durationText.isNotBlank() || progressFraction > 0f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (durationText.isNotBlank()) {
                                        Text(
                                            text = durationText,
                                            style = VortixMonoStyle,
                                            color = colors.textMuted
                                        )
                                    }
                                    if (progressFraction > 0f) {
                                        Text(
                                            text = "${formatMillis(ep.resumePositionMs)} watched",
                                            style = VortixMonoStyle,
                                            color = colors.accentGlow
                                        )
                                    }
                                }
                            }
                            if (ep.plot.isNotBlank()) {
                                Text(
                                    text = ep.plot,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (progressFraction > 0f) {
                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    color = colors.accentGlow,
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
