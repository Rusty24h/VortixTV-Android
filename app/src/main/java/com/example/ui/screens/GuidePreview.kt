package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.example.data.model.BufferProfile
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.ChannelLogoResolver
import com.example.i18n.tr
import com.example.player.RefreshedStreamCredentials
import com.example.player.VortixDrmEngine
import com.example.player.VortixPlayerFactory
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

@OptIn(UnstableApi::class)
@Composable
internal fun LiveEpgPreviewDeck(
    compact: Boolean,
    channel: StreamItemEntity,
    cleanedTitle: String,
    currentProgram: EpgProgramEntity?,
    nextProgram: EpgProgramEntity?,
    isRecording: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    settings: VortixSettings,
    showPreview: Boolean = settings.showEpgPreview,
    okHttpClient: OkHttpClient,
    resolvePlayableUrl: suspend (StreamItemEntity) -> String,
    effectiveUserAgentFor: (StreamItemEntity) -> String,
    onRefreshCredentials: ((StreamItemEntity) -> RefreshedStreamCredentials?)? = null,
    onWatchFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToMultiView: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onManageChannel: () -> Unit = {}
) {
    val context = LocalContext.current

    var isMuted by remember { mutableStateOf(false) }
    var isBuffering by remember(channel.id) { mutableStateOf(true) }
    var candidateIndex by remember(channel.id) { mutableIntStateOf(0) }
    var previewUrlOverride by remember(channel.id, candidateIndex) { mutableStateOf<String?>(null) }
    var lastPreparedPreviewUrl by remember(channel.id, candidateIndex) { mutableStateOf("") }
    var autoTsToHlsTried by remember(channel.id, candidateIndex) { mutableStateOf(false) }
    val candidates = remember(channel.id, channel.backupLinksJson) {
        VortixDrmEngine.extractFailoverCandidates(channel)
    }

    val previewPlayer = remember(showPreview, settings.preferHardwareDecoding, settings.audioPassthroughEnabled) {
        if (showPreview) {
            VortixPlayerFactory.createPlayer(
                context = context,
                bufferProfile = BufferProfile.LOW_LATENCY,
                preferHardwareDecoding = settings.preferHardwareDecoding,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
                handleAudioFocus = false,
                audioPassthroughEnabled = settings.audioPassthroughEnabled
            )
        } else null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(previewPlayer) {
        onDispose { previewPlayer?.release() }
    }

    DisposableEffect(lifecycleOwner, previewPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> previewPlayer?.pause()
                Lifecycle.Event.ON_START -> previewPlayer?.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(previewPlayer, channel.id, candidates.size, lastPreparedPreviewUrl) {
        val p = previewPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                val hlsUrl = if (!autoTsToHlsTried && lastPreparedPreviewUrl.isNotBlank()) {
                    VortixPlayerFactory.buildTsToHlsFallbackUrl(lastPreparedPreviewUrl)
                } else null
                if (hlsUrl != null && hlsUrl != lastPreparedPreviewUrl) {
                    autoTsToHlsTried = true
                    previewUrlOverride = hlsUrl
                    isBuffering = true
                } else if (candidateIndex + 1 < candidates.size) {
                    candidateIndex += 1
                } else {
                    isBuffering = false
                }
            }
        }
        p.addListener(listener)
        onDispose { p.removeListener(listener) }
    }

    LaunchedEffect(previewPlayer, isMuted) {
        previewPlayer?.volume = if (isMuted) 0f else 1f
    }

    // Debounced live tuning (450ms) so fast D-pad scrolling never spams Stalker/DRM requests
    LaunchedEffect(previewPlayer, channel.id, candidateIndex, previewUrlOverride, settings.userAgentPreset) {
        val p = previewPlayer ?: return@LaunchedEffect
        isBuffering = true
        if (candidateIndex == 0 && previewUrlOverride == null) delay(450L)
        val activeCandidate = candidates.getOrNull(candidateIndex) ?: channel
        val resolved = previewUrlOverride ?: if (candidateIndex == 0) {
            runCatching { resolvePlayableUrl(activeCandidate) }.getOrDefault(activeCandidate.streamUrl)
        } else {
            activeCandidate.streamUrl
        }
        lastPreparedPreviewUrl = resolved
        VortixPlayerFactory.prepareStream(
            player = p,
            context = context,
            okHttpClient = okHttpClient,
            stream = activeCandidate,
            resolvedUrl = resolved,
            defaultUserAgent = effectiveUserAgentFor(activeCandidate),
            credentialRefresher = onRefreshCredentials?.let { fn -> { _ -> fn(activeCandidate) } }
        )
    }

    VortixGlassPanel(
        shape = RoundedCornerShape(8.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 12.dp, vertical = 8.dp) else PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("epg_live_preview_deck")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = compact || maxWidth >= 480.dp

            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(if (compact) (120 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp else if (previewPlayer != null) 126.dp else 108.dp)
                ) {
                    PreviewInfoColumn(
                        compact = compact,
                        channel = channel,
                        cleanedTitle = cleanedTitle,
                        currentProgram = currentProgram,
                        nextProgram = nextProgram,
                        isRecording = isRecording,
                        showChannelNumbers = settings.showChannelNumbers,
                        nowMs = nowMs,
                        epgOffsetMs = epgOffsetMs,
                        timeFmt = timeFmt,
                        onWatchFullscreen = onWatchFullscreen,
                        onToggleFavorite = onToggleFavorite,
                        onAddToMultiView = onAddToMultiView,
                        onToggleRecord = onToggleRecord,
                        onOpenCatchUpDays = onOpenCatchUpDays,
                        onManageChannel = onManageChannel,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    if (previewPlayer != null) {
                        PreviewVideoSurface(
                            player = previewPlayer,
                            isBuffering = isBuffering,
                            isMuted = isMuted,
                            onToggleMute = { isMuted = !isMuted },
                            onExpand = onWatchFullscreen,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(16f / 9f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (previewPlayer != null) {
                        PreviewVideoSurface(
                            player = previewPlayer,
                            isBuffering = isBuffering,
                            isMuted = isMuted,
                            onToggleMute = { isMuted = !isMuted },
                            onExpand = onWatchFullscreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                    }
                    PreviewInfoColumn(
                        channel = channel,
                        cleanedTitle = cleanedTitle,
                        currentProgram = currentProgram,
                        nextProgram = nextProgram,
                        isRecording = isRecording,
                        showChannelNumbers = settings.showChannelNumbers,
                        nowMs = nowMs,
                        epgOffsetMs = epgOffsetMs,
                        timeFmt = timeFmt,
                        onWatchFullscreen = onWatchFullscreen,
                        onToggleFavorite = onToggleFavorite,
                        onAddToMultiView = onAddToMultiView,
                        onToggleRecord = onToggleRecord,
                        onOpenCatchUpDays = onOpenCatchUpDays,
                        onManageChannel = onManageChannel,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PreviewVideoSurface(
    player: androidx.media3.exoplayer.ExoPlayer,
    isBuffering: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(BorderStroke(1.dp, colors.glassBorder), shape)
            .clickable(onClick = onExpand)
            .testTag("epg_preview_video_surface")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    keepScreenOn = true
                }
            },
            update = { it.player = player },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize()
        )
        if (isBuffering) {
            CircularProgressIndicator(
                color = colors.accentGlow,
                strokeWidth = 2.dp,
                modifier = Modifier.size(26.dp).align(Alignment.Center)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
        ) {
            VortixTvIconButton(
                icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isMuted) tr("remote_unmuted") else tr("remote_muted"),
                onClick = onToggleMute,
                size = 32.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("epg_preview_mute_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.Fullscreen,
                contentDescription = tr("and_mv_fullscreen"),
                onClick = onExpand,
                size = 32.dp,
                iconSize = 16.dp,
                modifier = Modifier.testTag("epg_preview_fullscreen_button")
            )
        }
    }
}

@Composable
private fun PreviewInfoColumn(
    compact: Boolean = false,
    channel: StreamItemEntity,
    cleanedTitle: String,
    currentProgram: EpgProgramEntity?,
    nextProgram: EpgProgramEntity?,
    isRecording: Boolean,
    showChannelNumbers: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onWatchFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToMultiView: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onManageChannel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val hasCatchUp = channel.hasCatchUpSupport()
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
    ) {
        if (compact) {
            val number = channel.channelNumber.takeIf { showChannelNumbers && it > 0 }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VortixLiveDotBadge(isRecording = isRecording)
                    if (number != null) Text(number.toString(), color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
                    Text(if (currentProgram == null) channel.categoryName else cleanedTitle, color = Color.White,
                        style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    VortixDrmBadge(channel.drmScheme)
                }
                Text(currentProgram?.title?.ifBlank { cleanedTitle } ?: cleanedTitle,
                    style = MaterialTheme.typography.headlineMedium, maxLines = 1, color = Color.White,
                    overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (currentProgram != null) {
                        ProgramTiming(currentProgram, nowMs, epgOffsetMs, timeFmt, Modifier.width(224.dp))
                    }
                    if (nextProgram != null) {
                        Text(tr("and_next_program", "time" to timeFmt.format(Date(nextProgram.startTimeMs + epgOffsetMs)),
                            "title" to nextProgram.title), style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f))
                    }
                }
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
                    ChannelLogoResolver.resolveLogoUrl(channel)
                }
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = cleanedTitle,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 42.dp, height = 28.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VortixLiveDotBadge(isRecording = isRecording)
                        VortixDrmBadge(channel.drmScheme)
                        if (hasCatchUp) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = tr("title_catchup_avail"),
                                tint = CatchUpSky,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (showChannelNumbers && channel.channelNumber > 0) {
                            Text("#${channel.channelNumber}", style = VortixMonoStyle, color = colors.textMuted)
                        }
                        if (channel.categoryName.isNotBlank()) {
                            Text(
                                text = channel.categoryName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = cleanedTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (currentProgram != null) {
                val adjStart = currentProgram.startTimeMs + epgOffsetMs
                val adjEnd = currentProgram.endTimeMs + epgOffsetMs
                val pct = if (adjEnd > adjStart) {
                    ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                } else 0f
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentProgram.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))}",
                        style = VortixMonoStyle,
                        color = colors.accentGlow
                    )
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(RoundedCornerShape(2.dp))
                )
                if (nextProgram != null) {
                    Text(
                        text = tr(
                            "and_next_program",
                            "time" to timeFmt.format(Date(nextProgram.startTimeMs + epgOffsetMs)),
                            "title" to nextProgram.title
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VortixTvButton(
                label = tr("help_watch"),
                leadingIcon = Icons.Default.PlayArrow,
                primary = true,
                compact = true,
                onClick = onWatchFullscreen,
                modifier = Modifier.testTag("epg_preview_watch_button")
            )
            VortixTvIconButton(
                icon = if (channel.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                contentDescription = tr("help_favorite"),
                tint = if (channel.isFavorite) RatingGold else Color.White,
                selected = channel.isFavorite,
                onClick = onToggleFavorite,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("epg_preview_fav_button")
            )
            if (hasCatchUp) {
                VortixTvIconButton(
                    icon = Icons.Rounded.History,
                    contentDescription = tr("title_catchup_avail"),
                    tint = CatchUpSky,
                    onClick = onOpenCatchUpDays,
                    size = 36.dp,
                    iconSize = 18.dp,
                    modifier = Modifier.testTag("epg_preview_catchup_button")
                )
            }
            VortixTvIconButton(
                icon = Icons.Default.GridView,
                contentDescription = tr("qa_multiview"),
                tint = CatchUpSky,
                onClick = onAddToMultiView,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("epg_preview_mv_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.FiberManualRecord,
                contentDescription = if (isRecording) tr("dvr_btn_stop") else tr("and_record"),
                tint = if (isRecording) RecordingRose else Color.White,
                selected = isRecording,
                onClick = onToggleRecord,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("epg_preview_rec_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.Tune,
                contentDescription = tr("and_manage_channel"),
                tint = Color.White,
                onClick = onManageChannel,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("epg_manage_channel_button")
            )
        }
    }
}
