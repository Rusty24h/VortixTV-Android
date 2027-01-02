package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.remote.ChannelLogoResolver
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date

// The ruler, each program and the playhead use the same absolute time coordinates.
// Keep the full repository window available, including earlier catch-up programs.
internal class GuideWindow(now: Long) {
    companion object {
        const val HALF_HOUR = 1_800_000L
        const val SLOT_DP = 120
        const val SLOTS = 23
    }

    val start = now / HALF_HOUR * HALF_HOUR - 6 * HALF_HOUR
    val end = start + SLOTS * HALF_HOUR
    // Start at the top of the current hour. Left from the current show reveals catch-up.
    val initialScrollDp = (6 - (now / HALF_HOUR % 2).toInt()) * SLOT_DP
    fun x(time: Long) = (time - start).toFloat() / HALF_HOUR * SLOT_DP

    data class Cell(val program: EpgProgramEntity, val start: Long, val end: Long)

    fun cells(programs: List<EpgProgramEntity>, offset: Long): List<Cell> {
        var cursor = start
        return programs.asSequence()
            .filter { it.endTimeMs + offset > start && it.startTimeMs + offset < end }
            .sortedBy { it.startTimeMs }
            .mapNotNull { program ->
                val left = maxOf(cursor, program.startTimeMs + offset)
                val right = minOf(end, program.endTimeMs + offset)
                if (left >= right) return@mapNotNull null
                cursor = right
                Cell(program, left, right)
            }.toList()
    }
}

private val channelWidth = 278.dp
private val gutter = 4.dp
private val trackWidth = (GuideWindow.SLOTS * GuideWindow.SLOT_DP).dp

internal fun Modifier.guidePlayhead(window: GuideWindow, now: Long, scroll: ScrollState) =
    drawWithContent {
        drawContent()
        val edge = (channelWidth + gutter).toPx()
        val x = edge + window.x(now).dp.toPx() - scroll.value
        if (x in edge..size.width) {
            val px = if (layoutDirection == LayoutDirection.Rtl) size.width - x else x
            drawLine(RecordingRose.copy(alpha = 0.45f), Offset(px, 0f), Offset(px, size.height), 1.dp.toPx())
        }
    }

@Composable
internal fun TvGuideRuler(window: GuideWindow, now: Long, timeFmt: SimpleDateFormat, scroll: ScrollState, hasSchedule: Boolean) {
    val colors = LocalVortixColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(28.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.width((if (hasSchedule) channelWidth else 350.dp) + gutter).padding(horizontal = 8.dp)
        ) {
            Text(tr("and_channel_col"), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = colors.textMuted, maxLines = 1,
                modifier = Modifier.weight(1f))
            Text(timeFmt.format(Date(now)), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = RecordingRose)
        }
        if (!hasSchedule) {
            Text(tr("and_group"), color = colors.textMuted, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(start = 12.dp))
            return@Row
        }
        Box(Modifier.weight(1f).horizontalScroll(scroll)) {
            Row(Modifier.width(trackWidth)) {
                repeat(GuideWindow.SLOTS) { index ->
                    val time = window.start + index * GuideWindow.HALF_HOUR
                    Row(Modifier.width(GuideWindow.SLOT_DP.dp), verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.size(1.dp, 10.dp).background(colors.glassBorder))
                        Text(timeFmt.format(Date(time)), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (now in time until time + GuideWindow.HALF_HOUR) Color.White else colors.textMuted,
                            modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            Spacer(Modifier.offset(x = window.x(now).dp - 3.dp).align(Alignment.BottomStart)
                .size(6.dp).background(RecordingRose, RoundedCornerShape(3.dp)))
        }
    }
}

@Composable
private fun GuideTile(
    selected: Boolean,
    onHighlight: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable RowScope.(Color) -> Unit
) {
    val colors = LocalVortixColors.current
    var focused by remember { mutableStateOf(false) }
    val background = when {
        focused -> colors.focusedBorder
        selected -> colors.accent.copy(alpha = 0.26f)
        else -> colors.glassSurface
    }
    val ink = if (focused) settingsFocusedFg(background) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxHeight().clip(RoundedCornerShape(4.dp))
            .background(background)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onHighlight()
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) { content(ink) }
}

@Composable
internal fun TvGuideRow(
    channel: StreamItemEntity,
    title: String,
    programs: List<EpgProgramEntity>,
    window: GuideWindow,
    now: Long,
    offset: Long,
    scroll: ScrollState,
    selected: Boolean,
    recording: Boolean,
    numbers: Boolean,
    catchUp: Boolean,
    hasSchedule: Boolean,
    onHighlight: () -> Unit,
    onPlay: () -> Unit,
    onArchive: (EpgProgramEntity) -> Unit,
    onSchedule: (EpgProgramEntity) -> Unit,
    onGroups: () -> Unit,
    onProgramFocus: (Boolean) -> Unit,
    channelModifier: Modifier
) {
    val cells = remember(programs, window, offset) { window.cells(programs, offset) }
    val current = cells.firstOrNull { now in it.start until it.end }
    val target = current ?: cells.firstOrNull { it.start > now } ?: cells.lastOrNull()
    val currentFocus = remember { FocusRequester() }
    val logo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
        ChannelLogoResolver.resolveLogoUrl(channel)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(gutter),
        modifier = Modifier.fillMaxWidth().height((40 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp)
    ) {
        GuideTile(
            selected, onHighlight, onPlay,
            channelModifier.width(if (hasSchedule) channelWidth else 350.dp).testTag("epg_channel_${channel.id}")
                .onPreviewKeyEvent {
                    val key = it.nativeKeyEvent
                    if (key.action == KeyEvent.ACTION_DOWN && key.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                        onGroups()
                        true
                    } else false
                }
                .focusProperties {
                    if (target != null) right = currentFocus
                    else if (cells.isEmpty()) right = FocusRequester.Cancel
                }
        ) { ink ->
            if (numbers) {
                Text(
                    channel.channelNumber.takeIf { it > 0 }?.toString().orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = ink.copy(alpha = 0.84f), textAlign = TextAlign.End,
                    maxLines = 1, modifier = Modifier.width(40.dp)
                )
            }
            if (logo.isNotBlank()) {
                VortixChannelLogoBox(logoUrl = logo, title = title, fallbackIcon = Icons.Default.LiveTv,
                    compact = true, modifier = Modifier.size(32.dp, 24.dp).clip(RoundedCornerShape(4.dp)))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = ink,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (channel.isFavorite) Icon(Icons.Default.Star, tr("help_favorite"), Modifier.size(14.dp), RatingGold)
            if (catchUp) Icon(Icons.Rounded.History, tr("title_catchup_avail"), Modifier.size(14.dp), ink.copy(alpha = 0.7f))
            if (recording) VortixLiveDotBadge(isRecording = true)
        }
        if (cells.isEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .background(LocalVortixColors.current.glassSurface, RoundedCornerShape(4.dp))
                    .padding(horizontal = 12.dp)
            ) {
                Text(if (hasSchedule) "—" else channel.categoryName.ifBlank { "—" }, color = LocalVortixColors.current.textMuted,
                    style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Box(Modifier.weight(1f).onFocusChanged { onProgramFocus(it.hasFocus) }.horizontalScroll(scroll)) {
                Box(Modifier.width(trackWidth).fillMaxHeight()) {
                    cells.forEach { cell ->
                        val program = cell.program
                        val live = cell == current
                        val future = cell.start > now
                        val archive = cell.end <= now && (program.hasArchive || catchUp)
                        val width = window.x(cell.end) - window.x(cell.start)
                        key(program.id, program.startTimeMs) {
                            GuideTile(
                                selected && live, onHighlight,
                                onClick = {
                                    when {
                                        archive -> onArchive(program)
                                        future -> onSchedule(program)
                                        else -> onPlay()
                                    }
                                },
                                modifier = Modifier.offset(x = window.x(cell.start).dp)
                                    .width((width - 4f).coerceAtLeast(1f).dp)
                                    .then(if (cell == target) Modifier.focusRequester(currentFocus) else Modifier)
                                    .testTag("epg_prog_${program.id}")
                            ) { ink ->
                            if (width >= 105f && archive) {
                                Icon(Icons.Rounded.History, tr("and_catchup_badge"), Modifier.size(16.dp), ink)
                            }
                                // Keep the title of an already-running show readable when its
                                // start lies to the left of the viewport.
                                Text(program.title, modifier = Modifier.layout { measurable, constraints ->
                                    val clipped = (scroll.value - window.x(cell.start).dp.roundToPx())
                                        .coerceIn(0, constraints.maxWidth)
                                    val child = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth - clipped))
                                    layout(child.width + clipped, child.height) { child.placeRelative(clipped, 0) }
                                }, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                    fontWeight = if (live) FontWeight.Bold else FontWeight.Medium,
                                    color = ink.copy(alpha = if (live) 1f else 0.84f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
