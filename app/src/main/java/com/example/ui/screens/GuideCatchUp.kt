package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.remote.ChannelLogoResolver
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class CatchUpDayBucket(
    val dayKey: Long,
    val label: String,
    val programs: List<EpgProgramEntity>
)

private fun startOfLocalDayMs(epochMs: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = epochMs
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@Composable
internal fun CatchUpDaysDialog(
    channel: StreamItemEntity,
    cleanedTitle: String,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    fallbackPrograms: List<EpgProgramEntity>,
    onLoadPrograms: suspend () -> List<EpgProgramEntity>,
    onDismiss: () -> Unit,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onPlayLive: () -> Unit,
    onScheduleProgram: (EpgProgramEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    val dayFmt = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    var isLoading by remember(channel.id) { mutableStateOf(true) }
    var loadedPrograms by remember(channel.id) { mutableStateOf<List<EpgProgramEntity>>(emptyList()) }

    LaunchedEffect(channel.id) {
        isLoading = true
        val fetched = runCatching { onLoadPrograms() }.getOrDefault(emptyList())
        loadedPrograms = if (fetched.isNotEmpty()) fetched else fallbackPrograms
        isLoading = false
    }

    val dayBuckets = remember(loadedPrograms, nowMs, epgOffsetMs) {
        val todayStart = startOfLocalDayMs(nowMs)
        val dayMs = 24L * 60L * 60L * 1000L
        val byDay = loadedPrograms
            .sortedBy { it.startTimeMs }
            .groupBy { startOfLocalDayMs(it.startTimeMs + epgOffsetMs) }

        val standardDays = (0..6).map { offset -> todayStart - offset * dayMs }
        val extraDays = byDay.keys.filter { it !in standardDays && it <= todayStart + dayMs }
        val orderedDays = (standardDays + extraDays).distinct().sortedDescending()

        orderedDays.map { dayKey ->
            val diffDays = ((todayStart - dayKey) / dayMs).toInt()
            val label = when (diffDays) {
                0 -> "Today"
                1 -> "Yesterday"
                else -> dayFmt.format(Date(dayKey))
            }
            CatchUpDayBucket(
                dayKey = dayKey,
                label = label,
                programs = byDay[dayKey].orEmpty()
            )
        }
    }

    var selectedDayKey by remember(channel.id, dayBuckets.size) {
        val defaultBucket = dayBuckets.firstOrNull { it.programs.isNotEmpty() } ?: dayBuckets.firstOrNull()
        mutableLongStateOf(defaultBucket?.dayKey ?: startOfLocalDayMs(nowMs))
    }

    val activeBucket = remember(dayBuckets, selectedDayKey) {
        dayBuckets.firstOrNull { it.dayKey == selectedDayKey } ?: dayBuckets.firstOrNull()
    }
    val hasCatchUp = channel.hasCatchUpSupport()
    val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
        ChannelLogoResolver.resolveLogoUrl(channel)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 780.dp)
            .fillMaxWidth(0.94f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = cleanedTitle,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 44.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(18.dp))
                        Text("Catch-Up Days & Schedule", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Text(
                        text = buildString {
                            append(cleanedTitle)
                            if (channel.catchupDays > 0) append(" • ${channel.catchupDays}d Archive")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 460.dp)
                    .testTag("catchup_days_dialog")
            ) {
                val wideSheet = maxWidth >= 520.dp
                if (isLoading) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = CatchUpSky, strokeWidth = 2.5.dp)
                            Text("Loading 7-day schedule…", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                } else if (wideSheet) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Left Rail: Days List
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(172.dp)
                                .fillMaxHeight()
                                .testTag("catchup_days_list")
                        ) {
                            items(dayBuckets, key = { it.dayKey }) { bucket ->
                                val archiveCount = bucket.programs.count { prog ->
                                    val adjEnd = prog.endTimeMs + epgOffsetMs
                                    adjEnd <= nowMs && (prog.hasArchive || hasCatchUp)
                                }
                                GroupSidebarRow(
                                    label = bucket.label,
                                    count = if (archiveCount > 0) archiveCount else bucket.programs.size.takeIf { it > 0 },
                                    selected = bucket.dayKey == activeBucket?.dayKey,
                                    icon = Icons.Rounded.History,
                                    iconTint = if (archiveCount > 0) CatchUpSky else colors.textMuted,
                                    onClick = { selectedDayKey = bucket.dayKey },
                                    modifier = Modifier.testTag("catchup_day_${bucket.dayKey}")
                                )
                            }
                        }

                        // Right Pane: Vertical Program Schedule for Selected Day
                        CatchUpDayScheduleList(
                            programs = activeBucket?.programs.orEmpty(),
                            hasCatchUp = hasCatchUp,
                            nowMs = nowMs,
                            epgOffsetMs = epgOffsetMs,
                            timeFmt = timeFmt,
                            onPlayCatchUp = onPlayCatchUp,
                            onPlayLive = onPlayLive,
                            onScheduleProgram = onScheduleProgram,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().testTag("catchup_days_list")
                        ) {
                            items(dayBuckets, key = { it.dayKey }) { bucket ->
                                VortixPillChip(
                                    label = bucket.label,
                                    selected = bucket.dayKey == activeBucket?.dayKey,
                                    badgeText = bucket.programs.size.takeIf { it > 0 }?.toString(),
                                    compact = true,
                                    onClick = { selectedDayKey = bucket.dayKey },
                                    modifier = Modifier.testTag("catchup_day_${bucket.dayKey}")
                                )
                            }
                        }
                        CatchUpDayScheduleList(
                            programs = activeBucket?.programs.orEmpty(),
                            hasCatchUp = hasCatchUp,
                            nowMs = nowMs,
                            epgOffsetMs = epgOffsetMs,
                            timeFmt = timeFmt,
                            onPlayCatchUp = onPlayCatchUp,
                            onPlayLive = onPlayLive,
                            onScheduleProgram = onScheduleProgram,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(label = tr("btn_close"), compact = true, primary = true, onClick = onDismiss)
        }
    )
}

@Composable
private fun CatchUpDayScheduleList(
    programs: List<EpgProgramEntity>,
    hasCatchUp: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onPlayLive: () -> Unit,
    onScheduleProgram: (EpgProgramEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    if (programs.isEmpty()) {
        Box(contentAlignment = Alignment.Center, modifier = modifier) {
            Text(tr("and_no_archive_items"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = modifier.testTag("catchup_schedule_list")
    ) {
        items(programs, key = { "cud_${it.id}_${it.startTimeMs}" }) { prog ->
            val adjStart = prog.startTimeMs + epgOffsetMs
            val adjEnd = prog.endTimeMs + epgOffsetMs
            val isLive = nowMs in adjStart..adjEnd
            val isUpcoming = adjStart > nowMs
            val isArchivePlayable = adjEnd <= nowMs && (prog.hasArchive || hasCatchUp)

            VortixGlassCard(
                onClick = {
                    when {
                        isArchivePlayable -> onPlayCatchUp(prog)
                        isLive -> onPlayLive()
                        isUpcoming -> onScheduleProgram(prog)
                        else -> onPlayCatchUp(prog)
                    }
                },
                selected = isArchivePlayable || isLive,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catchup_sched_prog_${prog.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))}",
                                style = VortixMonoStyle,
                                color = when {
                                    isArchivePlayable -> CatchUpSky
                                    isLive -> Color.White
                                    else -> colors.textMuted
                                }
                            )
                            when {
                                isArchivePlayable -> VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                                isLive -> VortixLiveDotBadge(isRecording = false)
                                isUpcoming -> VortixStatusBadge("UPCOMING", RatingGold)
                            }
                        }
                        Text(
                            text = prog.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isArchivePlayable || isLive || isUpcoming) Color.White else colors.textMuted,
                            maxLines = 1,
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
                    }
                    when {
                        isArchivePlayable -> Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = tr("help_play"),
                            tint = CatchUpSky,
                            modifier = Modifier.size(22.dp)
                        )
                        isLive -> Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = tr("help_watch"),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        isUpcoming -> Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = tr("and_schedule_dvr"),
                            tint = RatingGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
