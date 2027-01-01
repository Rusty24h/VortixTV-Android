package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.BufferProfile
import com.example.data.model.ContentType
import com.example.data.model.ProgramReminderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.model.effectiveTitle
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.player.RefreshedStreamCredentials
import com.example.player.VortixPlayerFactory
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.PlaybackSession
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
@Composable
fun PersistentMiniPlayerOverlay(
    session: PlaybackSession,
    settings: VortixSettings,
    okHttpClient: OkHttpClient,
    effectiveUserAgentFor: (StreamItemEntity) -> String = { settings.userAgentPreset.headerValue },
    onExpandFullscreen: (positionMs: Long) -> Unit,
    onClose: (positionMs: Long, durationMs: Long) -> Unit,
    modifier: Modifier = Modifier,
    onRefreshCredentials: ((StreamItemEntity) -> RefreshedStreamCredentials?)? = null
) {
    val context = LocalContext.current
    val colors = LocalVortixColors.current
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp >= 620
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnRefreshCredentials by rememberUpdatedState(onRefreshCredentials)
    val hasCredentialRefresher = onRefreshCredentials != null
    val displayTitle = remember(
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

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isCardFocused by remember { mutableStateOf(false) }
    var wasPlayingBeforeBackground by remember { mutableStateOf(false) }
    var urlOverride by remember(session.stream.id, session.resolvedUrl) { mutableStateOf<String?>(null) }
    var autoTsToHlsTried by remember(session.stream.id, session.resolvedUrl) { mutableStateOf(false) }
    val effectiveUrl = urlOverride ?: session.resolvedUrl

    val hoverInteractionSource = remember { MutableInteractionSource() }
    val isHovered by hoverInteractionSource.collectIsHoveredAsState()
    val isHighlighted = isCardFocused || isHovered

    val exoPlayer = remember(settings.preferHardwareDecoding, settings.audioPassthroughEnabled) {
        VortixPlayerFactory.createPlayer(
            context = context,
            bufferProfile = BufferProfile.LOW_LATENCY,
            preferHardwareDecoding = settings.preferHardwareDecoding,
            autoFrameRateEnabled = false,
            handleAudioFocus = true,
            audioPassthroughEnabled = settings.audioPassthroughEnabled
        )
    }

    DisposableEffect(exoPlayer, effectiveUrl) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val hlsUrl = if (!autoTsToHlsTried) {
                    VortixPlayerFactory.buildTsToHlsFallbackUrl(effectiveUrl)
                } else null
                if (hlsUrl != null && hlsUrl != effectiveUrl) {
                    autoTsToHlsTried = true
                    urlOverride = hlsUrl
                    isBuffering = true
                } else {
                    isBuffering = false
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    wasPlayingBeforeBackground = exoPlayer.playWhenReady
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_START -> {
                    if (wasPlayingBeforeBackground && !exoPlayer.isPlaying) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(
        exoPlayer,
        session.stream.id,
        effectiveUrl,
        session.startPositionMs,
        settings.userAgentPreset,
        hasCredentialRefresher
    ) {
        isBuffering = true
        VortixPlayerFactory.prepareStream(
            player = exoPlayer,
            context = context,
            okHttpClient = okHttpClient,
            stream = session.stream,
            resolvedUrl = effectiveUrl,
            startPositionMs = session.startPositionMs,
            localSubtitleUri = session.localSubtitleUri,
            defaultUserAgent = effectiveUserAgentFor(session.stream),
            credentialRefresher = if (hasCredentialRefresher) {
                { _ -> currentOnRefreshCredentials?.invoke(session.stream) }
            } else {
                null
            }
        )
    }

    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (isHighlighted) colors.focusedBorder else colors.accentGlow.copy(alpha = 0.65f)
    val btnSize = if (isWide) 34.dp else 30.dp
    val btnIconSize = if (isWide) 18.dp else 16.dp

    Box(
        modifier = modifier
            .width(if (isWide) 320.dp else 236.dp)
            .aspectRatio(16f / 9f)
            .shadow(16.dp, shape)
            .clip(shape)
            .background(Color(0xFF06080D))
            .border(BorderStroke(if (isHighlighted) 2.dp else 1.5.dp, borderColor), shape)
            .hoverable(hoverInteractionSource)
            .onFocusChanged { isCardFocused = it.hasFocus }
            .testTag("persistent_mini_player")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            update = { pv ->
                pv.player = exoPlayer
            },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize()
        )

        // Clickable surface overlay above PlayerView so tapping or clicking the video expands fullscreen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    onClickLabel = tr("and_mv_fullscreen"),
                    onClick = { onExpandFullscreen(exoPlayer.currentPosition.coerceAtLeast(0L)) }
                )
                .testTag("mini_player_video_surface")
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = colors.accentGlow,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.Center)
            )
        }

        // Top header bar: LIVE / Catch-Up badge + live stream title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isHighlighted) 0.88f else 0.76f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            if (session.isCatchUp) {
                VortixStatusBadge(text = tr("and_catchup_badge"), tint = CatchUpSky)
            } else if (session.stream.contentType == ContentType.LIVE) {
                VortixLiveDotBadge()
            }
            Text(
                text = displayTitle,
                style = (if (isWide) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium)
                    .copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Bottom controls bar: Mute/Unmute, Play/Pause, Expand Fullscreen, Close
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = if (isHighlighted) 0.92f else 0.82f)
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VortixTvIconButton(
                    icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) tr("remote_unmuted") else tr("remote_muted"),
                    tint = if (isMuted) RecordingRose else Color.White,
                    selected = isMuted,
                    size = btnSize,
                    iconSize = btnIconSize,
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier.testTag("mini_player_mute_button")
                )
                VortixTvIconButton(
                    icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) tr("and_paused") else tr("help_play"),
                    tint = Color.White,
                    size = btnSize,
                    iconSize = btnIconSize,
                    onClick = {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    },
                    modifier = Modifier.testTag("mini_player_play_pause_button")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VortixTvIconButton(
                    icon = Icons.Default.Fullscreen,
                    contentDescription = tr("and_mv_fullscreen"),
                    tint = colors.accentGlow,
                    size = btnSize,
                    iconSize = btnIconSize,
                    onClick = { onExpandFullscreen(exoPlayer.currentPosition.coerceAtLeast(0L)) },
                    modifier = Modifier.testTag("mini_player_expand_button")
                )
                VortixTvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = tr("btn_close"),
                    tint = Color.White,
                    size = btnSize,
                    iconSize = btnIconSize,
                    onClick = {
                        onClose(
                            exoPlayer.currentPosition.coerceAtLeast(0L),
                            exoPlayer.duration.coerceAtLeast(0L)
                        )
                    },
                    modifier = Modifier.testTag("mini_player_close_button")
                )
            }
        }
    }
}

@Composable
fun ProgramReminderAlertBanner(
    reminder: ProgramReminderEntity,
    onSwitchNow: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoTuneEnabled: Boolean = false
) {
    val shape = RoundedCornerShape(16.dp)
    val isAutoTuneActive = reminder.autoTune || autoTuneEnabled
    var countdownSec by remember(reminder.id, reminder.startTimeMs, isAutoTuneActive) {
        mutableIntStateOf(10)
    }
    var autoTuneHandled by remember(reminder.id, reminder.startTimeMs, isAutoTuneActive) {
        mutableStateOf(false)
    }
    val currentOnSwitchNow by rememberUpdatedState(onSwitchNow)

    LaunchedEffect(reminder.id, reminder.startTimeMs, isAutoTuneActive, autoTuneHandled) {
        if (!isAutoTuneActive || autoTuneHandled) return@LaunchedEffect
        while (countdownSec > 0 && !autoTuneHandled) {
            delay(1000L)
            if (!autoTuneHandled) {
                countdownSec = (countdownSec - 1).coerceAtLeast(0)
            }
        }
        if (!autoTuneHandled && countdownSec == 0) {
            autoTuneHandled = true
            currentOnSwitchNow()
        }
    }

    val bannerSemanticsText = if (isAutoTuneActive) {
        "Program reminder: ${reminder.programTitle} on ${reminder.channelTitle}. Auto-tuning in $countdownSec seconds."
    } else {
        "Program reminder: ${reminder.programTitle} starting now on ${reminder.channelTitle}."
    }

    VortixGlassPanel(
        shape = shape,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth(0.92f)
            .shadow(16.dp, shape)
            .semantics { contentDescription = bannerSemanticsText }
            .testTag("program_reminder_alert_banner")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RatingGold.copy(alpha = 0.18f))
                        .border(1.dp, RatingGold.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = tr("and_reminder_badge"),
                        tint = RatingGold,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tr("and_starting_now", "channel" to reminder.channelTitle),
                        style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
                        color = RatingGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = reminder.programTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isAutoTuneActive) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_auto_tune_countdown")
                ) {
                    Text(
                        text = "Auto-tuning in ${countdownSec}s",
                        style = VortixMonoStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = RatingGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { (countdownSec / 10f).coerceIn(0f, 1f) },
                        color = RatingGold,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .testTag("reminder_auto_tune_progress")
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VortixTvButton(
                    label = if (isAutoTuneActive) "Tune Now" else tr("and_switch_now"),
                    leadingIcon = Icons.Default.PlayArrow,
                    primary = true,
                    compact = true,
                    onClick = {
                        autoTuneHandled = true
                        onSwitchNow()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reminder_switch_now_button")
                )
                VortixTvButton(
                    label = if (isAutoTuneActive) "Cancel" else tr("and_dismiss"),
                    leadingIcon = Icons.Default.Close,
                    compact = true,
                    onClick = {
                        autoTuneHandled = true
                        onDismiss()
                    },
                    modifier = Modifier.testTag("reminder_dismiss_button")
                )
            }
        }
    }
}
