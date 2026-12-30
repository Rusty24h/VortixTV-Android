package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadStatus
import com.example.data.model.DvrRecordingEntity
import com.example.data.model.DvrStatus
import com.example.data.model.EpgProgramEntity
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.ProgramReminderEntity
import com.example.data.model.ScheduledDvrEntity
import com.example.data.model.StreamItemEntity
import com.example.i18n.localizedLabel
import com.example.i18n.tr
import com.example.player.ActiveRecordingState
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun DvrAndCatchUpScreen(
    activeRecordings: Map<Long, ActiveRecordingState>,
    recordings: List<DvrRecordingEntity>,
    scheduledRecordings: List<ScheduledDvrEntity> = emptyList(),
    reminders: List<ProgramReminderEntity> = emptyList(),
    offlineDownloads: List<OfflineDownloadEntity>,
    catchUpPrograms: List<EpgProgramEntity>,
    liveChannels: List<StreamItemEntity>,
    onStopRecording: (Long) -> Unit,
    onPlayRecording: (DvrRecordingEntity) -> Unit,
    onDeleteRecording: (DvrRecordingEntity) -> Unit,
    onCancelScheduledDvr: (ScheduledDvrEntity) -> Unit = {},
    onCancelReminder: (ProgramReminderEntity) -> Unit = {},
    onPauseDownload: (Long) -> Unit,
    onResumeDownload: (Long) -> Unit,
    onPlayOfflineDownload: (OfflineDownloadEntity) -> Unit,
    onDeleteOfflineDownload: (OfflineDownloadEntity) -> Unit,
    onPlayCatchUp: (StreamItemEntity, EpgProgramEntity) -> Unit,
    onPlayCatchUpProgram: ((EpgProgramEntity) -> Unit)? = null
) {
    val colors = LocalVortixColors.current
    val dateFmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }
    val endTimeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val channelsByEpg = remember(liveChannels) { liveChannels.associateBy { it.epgChannelId } }
    val totalOfflineMb = remember(offlineDownloads) {
        offlineDownloads.sumOf { it.bytesDownloaded } / 1_048_576f
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 28.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(tr("and_dvr_downloads"), style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
        }

        // Offline VOD & Episode Downloads
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = DrmEmerald, modifier = Modifier.size(20.dp))
                    Text(tr("and_offline_downloads"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                if (offlineDownloads.isNotEmpty()) {
                    Text(String.format(Locale.US, "%.1f MB", totalOfflineMb), style = VortixMonoStyle, color = colors.textMuted)
                }
            }
        }
        if (offlineDownloads.isEmpty()) {
            item {
                Text(tr("and_no_offline_downloads"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
        } else {
            items(offlineDownloads, key = { "dl_${it.id}" }) { dl ->
                val pct = if (dl.totalBytes > 0L) (dl.bytesDownloaded.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                VortixGlassCard(
                    onClick = { if (dl.status == DownloadStatus.COMPLETED) onPlayOfflineDownload(dl) },
                    modifier = Modifier.fillMaxWidth().testTag("offline_dl_${dl.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (dl.status == DownloadStatus.COMPLETED) {
                                        VortixStatusBadge(tr("and_offline_badge"), DrmEmerald)
                                    }
                                    Text(dl.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%s • %.1f MB%s",
                                        dl.status.localizedLabel(),
                                        dl.bytesDownloaded / 1_048_576f,
                                        if (dl.totalBytes > 0L) String.format(Locale.US, " / %.1f MB", dl.totalBytes / 1_048_576f) else ""
                                    ),
                                    style = VortixMonoStyle,
                                    color = colors.textMuted
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                when (dl.status) {
                                    DownloadStatus.DOWNLOADING -> {
                                        VortixTvIconButton(
                                            icon = Icons.Default.Pause,
                                            contentDescription = tr("and_dl_paused"),
                                            tint = Color.White,
                                            onClick = { onPauseDownload(dl.id) },
                                            size = 38.dp
                                        )
                                    }
                                    DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                        VortixTvIconButton(
                                            icon = Icons.Default.Download,
                                            contentDescription = tr("and_resume_download"),
                                            tint = colors.accentGlow,
                                            onClick = { onResumeDownload(dl.id) },
                                            size = 38.dp
                                        )
                                    }
                                    DownloadStatus.COMPLETED -> {
                                        VortixTvIconButton(
                                            icon = Icons.Default.PlayArrow,
                                            contentDescription = tr("and_play_offline"),
                                            tint = DrmEmerald,
                                            onClick = { onPlayOfflineDownload(dl) },
                                            size = 38.dp
                                        )
                                    }
                                    else -> Unit
                                }
                                VortixTvIconButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = tr("and_delete"),
                                    tint = colors.textMuted,
                                    onClick = { onDeleteOfflineDownload(dl) },
                                    size = 38.dp
                                )
                            }
                        }
                        if (dl.status == DownloadStatus.DOWNLOADING || dl.status == DownloadStatus.PAUSED) {
                            LinearProgressIndicator(
                                progress = { pct.coerceAtLeast(0.03f) },
                                modifier = Modifier.fillMaxWidth().height(4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (activeRecordings.isNotEmpty()) {
            item { Text(tr("and_recording"), style = MaterialTheme.typography.titleLarge, color = RecordingRose) }
            items(activeRecordings.values.toList(), key = { "act_${it.recordingId}" }) { rec ->
                VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VortixLiveDotBadge(isRecording = true)
                                Text(rec.channelTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${tr("and_n_seconds", "n" to rec.elapsedSeconds)} • ${String.format(Locale.US, "%.2f MB", rec.bytesWritten / 1_048_576f)}",
                                style = VortixMonoStyle,
                                color = colors.textMuted
                            )
                        }
                        VortixTvButton(
                            label = tr("and_stop"),
                            leadingIcon = Icons.Default.Stop,
                            primary = true,
                            compact = true,
                            onClick = { onStopRecording(rec.recordingId) },
                            modifier = Modifier.testTag("stop_dvr_${rec.recordingId}")
                        )
                    }
                }
            }
        }

        if (scheduledRecordings.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                    Text(tr("and_scheduled_dvr_n", "n" to scheduledRecordings.size), style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }
            items(scheduledRecordings, key = { "sched_${it.id}" }) { sched ->
                VortixGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scheduled_dvr_${sched.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VortixStatusBadge(
                                    text = sched.status.localizedLabel().uppercase(),
                                    tint = when (sched.status) {
                                        DvrStatus.RECORDING -> RecordingRose
                                        DvrStatus.COMPLETED -> DrmEmerald
                                        else -> CatchUpSky
                                    }
                                )
                                Text(sched.programTitle, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = "${sched.channelTitle} • ${dateFmt.format(Date(sched.startTimeMs))} → ${endTimeFmt.format(Date(sched.endTimeMs))}",
                                style = VortixMonoStyle,
                                color = colors.textMuted
                            )
                        }
                        VortixTvIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = tr("btn_cancel"),
                            tint = colors.textMuted,
                            onClick = { onCancelScheduledDvr(sched) },
                            size = 38.dp
                        )
                    }
                }
            }
        }

        if (reminders.isNotEmpty()) {
            item(key = "dvr_reminders_section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dvr_reminders_section")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RatingGold, modifier = Modifier.size(20.dp))
                        Text(tr("and_upcoming_reminders_n", "n" to reminders.size), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    reminders.forEach { reminder ->
                        val timeRangeText = if (reminder.endTimeMs > reminder.startTimeMs) {
                            "${dateFmt.format(Date(reminder.startTimeMs))} → ${endTimeFmt.format(Date(reminder.endTimeMs))}"
                        } else {
                            dateFmt.format(Date(reminder.startTimeMs))
                        }
                        VortixGlassPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("program_reminder_${reminder.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VortixStatusBadge(text = tr("and_reminder_badge"), tint = RatingGold)
                                        Text(
                                            text = reminder.programTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${reminder.channelTitle} • $timeRangeText",
                                        style = VortixMonoStyle,
                                        color = colors.textMuted
                                    )
                                }
                                VortixTvIconButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = tr("btn_cancel"),
                                    tint = colors.textMuted,
                                    onClick = { onCancelReminder(reminder) },
                                    size = 38.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Text(tr("dvr_tab_clips"), style = MaterialTheme.typography.titleLarge) }
        if (recordings.isEmpty()) {
            item {
                Text(tr("and_no_recordings"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
        } else {
            items(recordings, key = { it.id }) { rec ->
                VortixGlassCard(
                    onClick = { if (rec.status == DvrStatus.COMPLETED) onPlayRecording(rec) },
                    modifier = Modifier.fillMaxWidth().testTag("dvr_item_${rec.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (rec.status == DvrStatus.RECORDING) VortixLiveDotBadge(isRecording = true)
                                Text(rec.programTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = "${rec.channelTitle} • ${dateFmt.format(Date(rec.startedAtMs))} • ${String.format(Locale.US, "%.2f MB", rec.fileSizeBytes / 1_048_576f)}",
                                style = VortixMonoStyle,
                                color = colors.textMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (rec.status == DvrStatus.COMPLETED) {
                                VortixTvIconButton(
                                    icon = Icons.Default.PlayArrow,
                                    contentDescription = tr("help_play"),
                                    tint = Color.White,
                                    onClick = { onPlayRecording(rec) },
                                    size = 38.dp
                                )
                            }
                            VortixTvIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = tr("and_delete"),
                                tint = colors.textMuted,
                                onClick = { onDeleteRecording(rec) },
                                size = 38.dp
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                Text(tr("and_catchup_archive"), style = MaterialTheme.typography.titleLarge)
            }
        }

        if (catchUpPrograms.isEmpty()) {
            item {
                Text(tr("and_no_archive_items"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
            }
        } else {
            items(catchUpPrograms.take(30), key = { "cu_${it.id}" }) { prog ->
                val ch = channelsByEpg[prog.epgChannelId]
                VortixGlassCard(
                    onClick = {
                        if (onPlayCatchUpProgram != null) {
                            onPlayCatchUpProgram(prog)
                        } else if (ch != null) {
                            onPlayCatchUp(ch, prog)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("catchup_item_${prog.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                                Text(prog.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = "${ch?.title ?: prog.epgChannelId} • ${dateFmt.format(Date(prog.startTimeMs))}",
                                style = VortixMonoStyle,
                                color = colors.textMuted
                            )
                        }
                        Icon(Icons.Default.PlayArrow, contentDescription = tr("help_play"), tint = CatchUpSky)
                    }
                }
            }
        }
    }
}

@Composable
fun RadioVisualizerScreen(
    stations: List<StreamItemEntity>,
    onPlayStation: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "radio_viz")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radio_phase"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Text(tr("and_nav_radio"), style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold))

        VortixGlassPanel(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(132.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barCount = 32
                val spacing = 6.dp.toPx()
                val barWidth = ((size.width - spacing * (barCount - 1)) / barCount).coerceAtLeast(4f)
                for (i in 0 until barCount) {
                    val norm = abs(sin(phase + i * 0.42f)) * 0.72f + 0.14f
                    val barH = size.height * norm
                    drawRoundRect(
                        color = if (i % 2 == 0) colors.accent else colors.accentGlow,
                        topLeft = Offset(i * (barWidth + spacing), size.height - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(6f, 6f),
                        alpha = 0.78f
                    )
                }
            }
        }

        if (stations.isEmpty()) {
            Text(tr("and_no_radio_stations"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(stations, key = { it.id }) { station ->
                    VortixGlassCard(
                        onClick = { onPlayStation(station) },
                        modifier = Modifier.fillMaxWidth().testTag("radio_station_${station.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Radio, contentDescription = null, tint = colors.accentGlow)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = station.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (station.categoryName.isNotBlank()) {
                                        Text(
                                            text = station.categoryName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = tr("help_play"), tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OledAmbientScreensaver(
    onExit: () -> Unit
) {
    BackHandler(onBack = onExit)
    val focusRequester = remember { FocusRequester() }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val clockFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val step = ((nowMs / 5000L) % 10_000L).toInt()
    val shiftX = ((step * 37) % 140) - 70
    val shiftY = ((step * 23) % 90) - 45

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                when (keyEvent.nativeKeyEvent.action) {
                    KeyEvent.ACTION_DOWN -> true
                    KeyEvent.ACTION_UP -> {
                        onExit()
                        true
                    }
                    else -> false
                }
            }
            .clickable(onClick = onExit)
            .testTag("oled_screensaver_overlay")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.offset { IntOffset(shiftX, shiftY) }
        ) {
            Text(
                text = clockFmt.format(Date(nowMs)),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White.copy(alpha = 0.82f)
            )
            Text(
                text = dateFmt.format(Date(nowMs)),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.42f)
            )
        }
    }
}
