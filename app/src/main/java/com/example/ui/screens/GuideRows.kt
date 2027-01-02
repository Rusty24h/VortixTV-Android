package com.example.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.remote.ChannelLogoResolver
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date

@Composable
internal fun GroupSidebarRow(
    selectedFocus: FocusRequester? = null,
    label: String,
    count: Int?,
    selected: Boolean,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onOpenOptions: (() -> Unit)? = null,
    isReorderMode: Boolean = false,
    canMoveUp: Boolean = true,
    canMoveDown: Boolean = true,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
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
    val shape = RoundedCornerShape(8.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .weight(1f)
                .clip(shape)
                .background(bg)
                .border(
                    width = if (isFocused) 2.dp else if (selected) 1.dp else 0.dp,
                    color = if (isFocused) Color.White else if (selected) colors.accent else Color.Transparent,
                    shape = shape
                )
                .then(if (selected && selectedFocus != null) Modifier.focusRequester(selectedFocus) else Modifier)
                .onFocusChanged { isFocused = it.isFocused }
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                    } else {
                        Modifier.clickable(onClick = onClick)
                    }
                )
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isFocused) Color.Black else (iconTint ?: fg),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (count != null && count > 0) {
                Text(
                    text = count.toString(),
                    style = VortixMonoStyle,
                    color = if (isFocused) Color.Black.copy(alpha = 0.72f) else colors.textMuted
                )
            }
        }

        if (isReorderMode && (onMoveUp != null || onMoveDown != null)) {
            VortixTvIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = tr("and_move_up"),
                tint = if (canMoveUp) Color.White else colors.textMuted.copy(alpha = 0.35f),
                onClick = { if (canMoveUp) onMoveUp?.invoke() },
                size = 26.dp,
                iconSize = 14.dp,
                modifier = Modifier.alpha(if (canMoveUp) 1f else 0.45f)
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = tr("and_move_down"),
                tint = if (canMoveDown) Color.White else colors.textMuted.copy(alpha = 0.35f),
                onClick = { if (canMoveDown) onMoveDown?.invoke() },
                size = 26.dp,
                iconSize = 14.dp,
                modifier = Modifier.alpha(if (canMoveDown) 1f else 0.45f)
            )
        } else if (onOpenOptions != null) {
            VortixTvIconButton(
                icon = Icons.Default.MoreVert,
                contentDescription = "Group options",
                tint = colors.textMuted,
                onClick = onOpenOptions,
                size = 26.dp,
                iconSize = 14.dp
            )
        }
    }
}

@Composable
internal fun EpgChannelRow(
    channelModifier: Modifier,
    channel: StreamItemEntity,
    cleanedTitle: String,
    hasCatchUp: Boolean,
    programs: List<EpgProgramEntity>,
    isSelected: Boolean,
    isRecording: Boolean,
    isWideViewport: Boolean,
    showChannelNumbers: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    sharedScrollState: ScrollState,
    isBulkFavoritesMode: Boolean = false,
    isBulkCopyMoveMode: Boolean = false,
    isBulkSelected: Boolean = false,
    isReorderChannelsMode: Boolean = false,
    canMoveUp: Boolean = true,
    canMoveDown: Boolean = true,
    onHighlight: () -> Unit,
    onPlay: () -> Unit,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onScheduleProgram: (EpgProgramEntity) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onToggleBulkSelect: () -> Unit = {},
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val shiftedNow = nowMs - epgOffsetMs
    val visiblePrograms = remember(programs, shiftedNow / 3_600_000L, epgOffsetMs) {
        val minEnd = shiftedNow - 3L * 3_600_000L
        val maxStart = shiftedNow + 8L * 3_600_000L
        programs.asSequence()
            .filter { it.endTimeMs >= minEnd && it.startTimeMs <= maxStart }
            .take(12)
            .toList()
    }
    val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
        ChannelLogoResolver.resolveLogoUrl(channel)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // Optional Interactive Mode Controls beside Channel Tile
        if (isBulkFavoritesMode) {
            VortixTvIconButton(
                icon = if (channel.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                contentDescription = tr("help_favorite"),
                tint = if (channel.isFavorite) RatingGold else Color.White,
                selected = channel.isFavorite,
                onClick = onToggleFavorite,
                size = 36.dp,
                iconSize = 19.dp,
                modifier = Modifier.testTag("epg_bulk_fav_toggle_${channel.id}")
            )
        } else if (isReorderChannelsMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                VortixTvIconButton(
                    icon = Icons.Default.ArrowUpward,
                    contentDescription = tr("and_move_up"),
                    tint = if (canMoveUp) Color.White else colors.textMuted.copy(alpha = 0.35f),
                    onClick = { if (canMoveUp) onMoveUp() },
                    size = 30.dp,
                    iconSize = 16.dp,
                    modifier = Modifier
                        .alpha(if (canMoveUp) 1f else 0.45f)
                        .testTag("epg_reorder_up_${channel.id}")
                )
                VortixTvIconButton(
                    icon = Icons.Default.ArrowDownward,
                    contentDescription = tr("and_move_down"),
                    tint = if (canMoveDown) Color.White else colors.textMuted.copy(alpha = 0.35f),
                    onClick = { if (canMoveDown) onMoveDown() },
                    size = 30.dp,
                    iconSize = 16.dp,
                    modifier = Modifier
                        .alpha(if (canMoveDown) 1f else 0.45f)
                        .testTag("epg_reorder_down_${channel.id}")
                )
            }
        }

        // Channel Tile with Logo + Optional Checkbox / #Num / Catch-Up Clock Icon + Cleaned Title
        VortixGlassCard(
            onClick = {
                when {
                    isBulkFavoritesMode -> onToggleFavorite()
                    isBulkCopyMoveMode -> onToggleBulkSelect()
                    isReorderChannelsMode -> onHighlight()
                    isSelected -> onPlay()
                    else -> onHighlight()
                }
            },
            onFocused = onHighlight,
            selected = isSelected || (isBulkCopyMoveMode && isBulkSelected) || (isBulkFavoritesMode && channel.isFavorite),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = channelModifier
                .width(214.dp)
                .testTag("epg_channel_${channel.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBulkCopyMoveMode) {
                    Icon(
                        imageVector = if (isBulkSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = if (isBulkSelected) "Selected" else "Not selected",
                        tint = if (isBulkSelected) colors.accentGlow else colors.textMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .testTag("epg_bulk_select_${channel.id}")
                    )
                }
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = cleanedTitle,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 34.dp, height = 24.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showChannelNumbers && channel.channelNumber > 0) {
                            Text(
                                text = "#${channel.channelNumber}",
                                style = VortixMonoStyle,
                                color = colors.textMuted
                            )
                        }
                        VortixDrmBadge(channel.drmScheme)
                        if (isRecording) VortixLiveDotBadge(isRecording = true)
                        if (channel.isFavorite) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(12.dp))
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = cleanedTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasCatchUp) {
                            var clockFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (clockFocused) Color.White else CatchUpSky.copy(alpha = 0.14f))
                                    .onFocusChanged { clockFocused = it.isFocused }
                                    .clickable(onClick = onOpenCatchUpDays)
                                    .testTag("epg_catchup_icon_${channel.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Catch-Up Days",
                                    tint = if (clockFocused) Color.Black else CatchUpSky,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2D EPG Program Cells synchronized with Timeline Ruler
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(sharedScrollState)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            if (visiblePrograms.isEmpty()) {
                VortixGlassCard(
                    onClick = {
                        when {
                            isBulkFavoritesMode -> onToggleFavorite()
                            isBulkCopyMoveMode -> onToggleBulkSelect()
                            else -> onPlay()
                        }
                    },
                    onFocused = onHighlight,
                    selected = isSelected,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier.width(if (isWideViewport) 380.dp else 230.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VortixLiveDotBadge(isRecording = isRecording)
                            Text(
                                text = cleanedTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (channel.categoryName.isNotBlank()) {
                            Text(
                                text = channel.categoryName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                visiblePrograms.forEach { prog ->
                    val adjStart = prog.startTimeMs + epgOffsetMs
                    val adjEnd = prog.endTimeMs + epgOffsetMs
                    val isLive = nowMs in adjStart..adjEnd
                    val isUpcoming = adjStart > nowMs
                    val isPastArchive = adjEnd < nowMs && (prog.hasArchive || hasCatchUp)
                    val pct = if (isLive && adjEnd > adjStart) {
                        ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    VortixGlassCard(
                        onClick = {
                            when {
                                isBulkFavoritesMode -> onToggleFavorite()
                                isBulkCopyMoveMode -> onToggleBulkSelect()
                                isPastArchive -> onPlayCatchUp(prog)
                                isUpcoming -> onScheduleProgram(prog)
                                else -> onPlay()
                            }
                        },
                        onFocused = onHighlight,
                        selected = isLive && isSelected,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier
                            .width(196.dp)
                            .testTag("epg_prog_${prog.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))}",
                                    style = VortixMonoStyle,
                                    color = if (isLive) Color.White else colors.textMuted
                                )
                                when {
                                    isPastArchive -> VortixStatusBadge(text = tr("and_catchup_badge"), tint = CatchUpSky)
                                    isUpcoming -> Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = tr("and_schedule_dvr"),
                                        tint = RatingGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = prog.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isLive) {
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
