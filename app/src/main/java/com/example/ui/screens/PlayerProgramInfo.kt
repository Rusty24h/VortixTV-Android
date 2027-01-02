package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.model.ContentType
import com.example.data.model.EpgProgramEntity
import com.example.data.model.ProgramWatchHistoryEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.ChannelLogoResolver
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun CornerProgramInfoOverlayCard(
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
internal fun ProgramWatchHistoryOverlayPanel(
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
