package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.ChannelLogoResolver
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private data class PreviewDaySlot(
    val offset: Int,
    val label: String,
    val startMs: Long,
    val endMs: Long
)

@Composable
internal fun ChannelsPreviewOverlayPanel(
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
