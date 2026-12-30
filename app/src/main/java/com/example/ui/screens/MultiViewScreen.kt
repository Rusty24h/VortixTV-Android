package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.StreamItemEntity
import com.example.i18n.tr
import com.example.player.VortixDrmEngine
import com.example.player.VortixPlayerFactory
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import okhttp3.OkHttpClient

@Composable
fun MultiViewScreen(
    layoutCount: Int,
    slots: List<StreamItemEntity?>,
    activeSlotIndex: Int,
    availableChannels: List<StreamItemEntity>,
    okHttpClient: OkHttpClient,
    resolvePlayableUrl: suspend (StreamItemEntity) -> String,
    effectiveUserAgentFor: (StreamItemEntity) -> String = { com.example.data.model.UserAgentPreset.VORTIX.headerValue },
    preferHardwareDecoding: Boolean = true,
    onSetLayoutCount: (Int) -> Unit,
    onAssignSlot: (Int, StreamItemEntity?) -> Unit,
    onFocusSlot: (Int) -> Unit,
    onExpandFullscreen: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    var pickerSlotIndex by remember { mutableIntStateOf(-1) }

    val currentSlots by rememberUpdatedState(slots)
    val currentActiveSlot by rememberUpdatedState(activeSlotIndex)
    val currentOkHttp by rememberUpdatedState(okHttpClient)
    val currentResolveUrl by rememberUpdatedState(resolvePlayableUrl)
    val currentEffectiveUa by rememberUpdatedState(effectiveUserAgentFor)
    val currentPreferHw by rememberUpdatedState(preferHardwareDecoding)
    val currentOnFocusSlot by rememberUpdatedState(onFocusSlot)
    val currentOnAssignSlot by rememberUpdatedState(onAssignSlot)
    val currentOnExpandFullscreen by rememberUpdatedState(onExpandFullscreen)

    // Keep each slot's ExoPlayer alive across 2 / 3 / 4 tile layout switches
    val slotTiles = remember {
        List(4) { idx ->
            movableContentOf { tileModifier: Modifier ->
                val ch = currentSlots.getOrNull(idx)
                MultiViewTile(
                    slotIndex = idx,
                    channel = ch,
                    isAudioActive = currentActiveSlot == idx,
                    okHttpClient = currentOkHttp,
                    resolvePlayableUrl = { currentResolveUrl(it) },
                    effectiveUserAgentFor = { currentEffectiveUa(it) },
                    preferHardwareDecoding = currentPreferHw,
                    onFocus = { currentOnFocusSlot(idx) },
                    onPickChannel = { pickerSlotIndex = idx },
                    onClear = { currentOnAssignSlot(idx, null) },
                    onExpand = { ch?.let(currentOnExpandFullscreen) },
                    modifier = tileModifier
                )
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                tr("qa_multiview"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(2 to tr("and_mv_2up"), 3 to "1+2", 4 to "2×2").forEach { (count, label) ->
                    VortixPillChip(
                        label = label,
                        selected = layoutCount == count,
                        compact = true,
                        onClick = { onSetLayoutCount(count) },
                        leadingIcon = Icons.Default.GridView,
                        modifier = Modifier.testTag("mv_layout_$count")
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (layoutCount) {
                2 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                    slotTiles[0](Modifier.weight(1f).fillMaxHeight())
                    slotTiles[1](Modifier.weight(1f).fillMaxHeight())
                }

                3 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                    slotTiles[0](Modifier.weight(1.45f).fillMaxHeight())
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).fillMaxHeight()) {
                        slotTiles[1](Modifier.weight(1f).fillMaxWidth())
                        slotTiles[2](Modifier.weight(1f).fillMaxWidth())
                    }
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        slotTiles[0](Modifier.weight(1f).fillMaxHeight())
                        slotTiles[1](Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        slotTiles[2](Modifier.weight(1f).fillMaxHeight())
                        slotTiles[3](Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }

    if (pickerSlotIndex >= 0) {
        var pickerSearch by remember(pickerSlotIndex) { mutableStateOf("") }
        val filteredChannels = remember(availableChannels, pickerSearch) {
            val q = pickerSearch.trim().lowercase()
            if (q.isEmpty()) availableChannels
            else availableChannels.filter {
                it.title.lowercase().contains(q) || it.categoryName.lowercase().contains(q)
            }
        }

        AlertDialog(
            onDismissRequest = { pickerSlotIndex = -1 },
            containerColor = colors.glassSurfaceElevated,
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text(tr("and_mv_select_channel"), style = MaterialTheme.typography.titleLarge, color = Color.White) },
            text = {
                if (availableChannels.isEmpty()) {
                    Text(tr("and_no_live_channels"), color = colors.textMuted)
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = pickerSearch,
                            onValueChange = { pickerSearch = it },
                            placeholder = { Text(tr("and_search_channels_ph")) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (pickerSearch.isNotEmpty()) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.Close,
                                        contentDescription = tr("btn_clear"),
                                        onClick = { pickerSearch = "" },
                                        size = 30.dp,
                                        iconSize = 15.dp
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("multiview_picker_search")
                        )
                        if (filteredChannels.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.height(260.dp).fillMaxWidth()
                            ) {
                                Text(tr("and_no_matching_channels"), color = colors.textMuted)
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                modifier = Modifier.height(300.dp).fillMaxWidth()
                            ) {
                                items(filteredChannels, key = { it.id }) { ch ->
                                    VortixGlassCard(
                                        onClick = {
                                            onAssignSlot(pickerSlotIndex, ch)
                                            onFocusSlot(pickerSlotIndex)
                                            pickerSlotIndex = -1
                                        },
                                        contentPadding = PaddingValues(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ch.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (ch.categoryName.isNotBlank()) {
                                                    Text(ch.categoryName, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            },
            confirmButton = {
                VortixTvButton(label = tr("btn_close"), compact = true, onClick = { pickerSlotIndex = -1 })
            }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MultiViewTile(
    slotIndex: Int,
    channel: StreamItemEntity?,
    isAudioActive: Boolean,
    okHttpClient: OkHttpClient,
    resolvePlayableUrl: suspend (StreamItemEntity) -> String,
    effectiveUserAgentFor: (StreamItemEntity) -> String,
    preferHardwareDecoding: Boolean,
    onFocus: () -> Unit,
    onPickChannel: () -> Unit,
    onClear: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val context = LocalContext.current
    var isDpadFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        isDpadFocused -> colors.focusedBorder
        isAudioActive -> colors.accent
        else -> colors.glassBorder
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF06080D))
            .border(BorderStroke(if (isAudioActive || isDpadFocused) 2.dp else 1.dp, borderColor), shape)
            .onFocusChanged {
                isDpadFocused = it.hasFocus
                if (it.hasFocus) onFocus()
            }
            .clickable {
                if (channel == null) onPickChannel() else onFocus()
            }
            .testTag("multiview_tile_$slotIndex")
    ) {
        if (channel == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize().padding(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = tr("and_mv_add_channel"), tint = colors.textMuted, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(6.dp))
                Text(tr("and_mv_add_channel"), style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
            }
        } else {
            var candidateIndex by remember(channel.id) { mutableIntStateOf(0) }
            var retryNonce by remember(channel.id) { mutableIntStateOf(0) }
            var playbackError by remember(channel.id) { mutableStateOf<String?>(null) }
            val currentStreamFailedLabel by rememberUpdatedState(tr("and_mv_stream_failed"))
            val candidates = remember(channel.id, channel.backupLinksJson) {
                VortixDrmEngine.extractFailoverCandidates(channel)
            }

            // Reuse one ExoPlayer per tile slot instead of tearing down hardware codecs on every channel swap
            val player = remember(slotIndex, preferHardwareDecoding) {
                VortixPlayerFactory.createPlayer(
                    context = context,
                    bufferProfile = BufferProfile.LOW_LATENCY,
                    preferHardwareDecoding = preferHardwareDecoding,
                    handleAudioFocus = false
                )
            }
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(player) {
                onDispose { player.release() }
            }

            DisposableEffect(lifecycleOwner, player) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> player.pause()
                        Lifecycle.Event.ON_START -> player.play()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            DisposableEffect(player, channel.id, candidates.size) {
                val listener = object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            playbackError = null
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        if (candidateIndex + 1 < candidates.size) {
                            candidateIndex += 1
                        } else {
                            playbackError = error.errorCodeName.ifBlank { currentStreamFailedLabel }
                        }
                    }
                }
                player.addListener(listener)
                onDispose {
                    player.removeListener(listener)
                }
            }

            LaunchedEffect(player, channel.id, candidateIndex, retryNonce) {
                playbackError = null
                val activeCandidate = candidates.getOrNull(candidateIndex) ?: channel
                val resolved = if (candidateIndex == 0) {
                    runCatching { resolvePlayableUrl(activeCandidate) }.getOrDefault(activeCandidate.streamUrl)
                } else {
                    activeCandidate.streamUrl
                }
                VortixPlayerFactory.prepareStream(
                    player = player,
                    context = context,
                    okHttpClient = okHttpClient,
                    stream = activeCandidate,
                    resolvedUrl = resolved,
                    defaultUserAgent = effectiveUserAgentFor(activeCandidate)
                )
            }

            LaunchedEffect(player, isAudioActive) {
                player.volume = if (isAudioActive) 1f else 0f
            }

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

            if (playbackError != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.80f))
                        .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = tr("and_mv_playback_error"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFF5252)
                    )
                    VortixTvButton(
                        label = tr("and_retry"),
                        leadingIcon = Icons.Default.Refresh,
                        compact = true,
                        primary = true,
                        onClick = {
                            playbackError = null
                            candidateIndex = 0
                            retryNonce += 1
                        }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isAudioActive) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (isAudioActive) tr("and_mv_audio_active") else tr("remote_muted"),
                        tint = if (isAudioActive) Color.White else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = channel.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VortixDrmBadge(channel.drmScheme)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    VortixTvIconButton(
                        icon = Icons.Default.SwapHoriz,
                        contentDescription = tr("mv_btn_pick"),
                        onClick = onPickChannel,
                        size = 34.dp,
                        iconSize = 17.dp
                    )
                    VortixTvIconButton(
                        icon = Icons.Default.Fullscreen,
                        contentDescription = tr("and_mv_fullscreen"),
                        onClick = onExpand,
                        size = 34.dp,
                        iconSize = 17.dp
                    )
                    VortixTvIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = tr("btn_close"),
                        onClick = onClear,
                        size = 34.dp,
                        iconSize = 17.dp
                    )
                }
            }

            Text(
                text = "T${slotIndex + 1}",
                style = VortixMonoStyle,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
