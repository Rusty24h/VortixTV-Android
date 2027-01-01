package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.example.data.model.ProgramWatchHistoryEntity
import com.example.data.model.ScheduledDvrEntity
import com.example.data.model.SeriesLinkRuleEntity
import com.example.data.model.StreamItemEntity
import com.example.i18n.localizedLabel
import com.example.i18n.tr
import com.example.player.ActiveRecordingState
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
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

private enum class DvrSectionTab {
    ALL,
    RECORDED,
    SCHEDULED,
    SERIES_LINK,
    REMINDERS,
    CATCH_UP,
    WATCH_HISTORY,
    DOWNLOADS
}

private fun decodeSafDisplayName(filePath: String): String {
    if (filePath.isBlank()) return ""
    val decoded = runCatching { Uri.decode(filePath) }.getOrDefault(filePath)
    return decoded.substringAfterLast('/').substringAfterLast(':').trim()
}

private fun formatRecordingDisplayTitle(rec: DvrRecordingEntity): String {
    val rawTitle = rec.programTitle.trim()
    val looksLikeRawUri = rawTitle.startsWith("content://", ignoreCase = true) ||
        rawTitle.startsWith("file://", ignoreCase = true)
    if (rawTitle.isNotEmpty() && !looksLikeRawUri) return rawTitle
    val decodedFile = decodeSafDisplayName(rec.filePath)
    return when {
        rec.channelTitle.isNotBlank() && decodedFile.isNotBlank() -> "${rec.channelTitle} — $decodedFile"
        decodedFile.isNotBlank() -> decodedFile
        rec.channelTitle.isNotBlank() -> rec.channelTitle
        else -> "Recording"
    }
}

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
    onPlayCatchUpProgram: ((EpgProgramEntity) -> Unit)? = null,
    programWatchHistory: List<ProgramWatchHistoryEntity> = emptyList(),
    onPlayHistoryItem: (ProgramWatchHistoryEntity) -> Unit = {},
    onDeleteHistoryItem: (Long) -> Unit = {},
    onClearProgramHistory: () -> Unit = {},
    seriesLinkRules: List<SeriesLinkRuleEntity> = emptyList(),
    onToggleSeriesLinkRule: (Long, Boolean) -> Unit = { _, _ -> },
    onDeleteSeriesLinkRule: (Long) -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val dateFmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }
    val endTimeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val channelsByEpg = remember(liveChannels) { liveChannels.associateBy { it.epgChannelId } }
    val totalOfflineMb = remember(offlineDownloads) {
        offlineDownloads.sumOf { it.bytesDownloaded } / 1_048_576f
    }
    var selectedTab by remember { mutableStateOf(DvrSectionTab.ALL) }

    val showDownloads = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.DOWNLOADS
    val showRecorded = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.RECORDED
    val showScheduled = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.SCHEDULED
    val showSeriesLink = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.SERIES_LINK
    val showReminders = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.REMINDERS
    val showCatchUp = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.CATCH_UP
    val showHistory = selectedTab == DvrSectionTab.ALL || selectedTab == DvrSectionTab.WATCH_HISTORY

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 28.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "dvr_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr("and_dvr_downloads"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.semantics { heading() }
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dvr_section_tabs")
                ) {
                    item(key = "tab_all") {
                        VortixPillChip(
                            label = tr("scope_all"),
                            selected = selectedTab == DvrSectionTab.ALL,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.ALL },
                            modifier = Modifier.testTag("dvr_tab_all")
                        )
                    }
                    item(key = "tab_recorded") {
                        val recTotal = recordings.size + activeRecordings.size
                        VortixPillChip(
                            label = tr("dvr_tab_clips"),
                            selected = selectedTab == DvrSectionTab.RECORDED,
                            leadingIcon = Icons.Default.FiberManualRecord,
                            badgeText = if (recTotal > 0) recTotal.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.RECORDED },
                            modifier = Modifier.testTag("dvr_tab_recorded")
                        )
                    }
                    item(key = "tab_scheduled") {
                        VortixPillChip(
                            label = "Scheduled",
                            selected = selectedTab == DvrSectionTab.SCHEDULED,
                            leadingIcon = Icons.Default.Schedule,
                            badgeText = if (scheduledRecordings.isNotEmpty()) scheduledRecordings.size.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.SCHEDULED },
                            modifier = Modifier.testTag("dvr_tab_scheduled")
                        )
                    }
                    item(key = "tab_series_link") {
                        VortixPillChip(
                            label = "Series-Link",
                            selected = selectedTab == DvrSectionTab.SERIES_LINK,
                            leadingIcon = Icons.Default.Repeat,
                            badgeText = if (seriesLinkRules.isNotEmpty()) seriesLinkRules.size.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.SERIES_LINK },
                            modifier = Modifier.testTag("dvr_tab_series_link")
                        )
                    }
                    item(key = "tab_reminders") {
                        VortixPillChip(
                            label = "Reminders",
                            selected = selectedTab == DvrSectionTab.REMINDERS,
                            leadingIcon = Icons.Default.NotificationsActive,
                            badgeText = if (reminders.isNotEmpty()) reminders.size.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.REMINDERS },
                            modifier = Modifier.testTag("dvr_tab_reminders")
                        )
                    }
                    item(key = "tab_catchup") {
                        VortixPillChip(
                            label = tr("and_catchup_archive"),
                            selected = selectedTab == DvrSectionTab.CATCH_UP,
                            leadingIcon = Icons.Default.History,
                            badgeText = if (catchUpPrograms.isNotEmpty()) catchUpPrograms.size.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.CATCH_UP },
                            modifier = Modifier.testTag("dvr_tab_catchup")
                        )
                    }
                    item(key = "tab_history") {
                        VortixPillChip(
                            label = "Watch History",
                            selected = selectedTab == DvrSectionTab.WATCH_HISTORY,
                            leadingIcon = Icons.Rounded.History,
                            badgeText = if (programWatchHistory.isNotEmpty()) programWatchHistory.size.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.WATCH_HISTORY },
                            modifier = Modifier.testTag("dvr_tab_watch_history")
                        )
                    }
                    item(key = "tab_downloads") {
                        VortixPillChip(
                            label = tr("and_offline_downloads"),
                            selected = selectedTab == DvrSectionTab.DOWNLOADS,
                            leadingIcon = Icons.Default.Download,
                            badgeText = if (offlineDownloads.isNotEmpty()) offlineDownloads.size.toString() else null,
                            compact = true,
                            onClick = { selectedTab = DvrSectionTab.DOWNLOADS },
                            modifier = Modifier.testTag("dvr_tab_downloads")
                        )
                    }
                }
            }
        }

        // Offline VOD & Episode Downloads
        if (showDownloads) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = DrmEmerald, modifier = Modifier.size(20.dp))
                        Text(
                            tr("and_offline_downloads"),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.semantics { heading() }
                        )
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
        }

        if (showRecorded && activeRecordings.isNotEmpty()) {
            item {
                Text(
                    tr("and_recording"),
                    style = MaterialTheme.typography.titleLarge,
                    color = RecordingRose,
                    modifier = Modifier.semantics { heading() }
                )
            }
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

        if (showScheduled && (scheduledRecordings.isNotEmpty() || selectedTab == DvrSectionTab.SCHEDULED)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                    Text(
                        tr("and_scheduled_dvr_n", "n" to scheduledRecordings.size),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
            if (scheduledRecordings.isEmpty()) {
                item {
                    Text("No scheduled recordings yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            } else {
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
        }

        if (showSeriesLink && (seriesLinkRules.isNotEmpty() || selectedTab == DvrSectionTab.SERIES_LINK)) {
            item(key = "dvr_series_link_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dvr_series_link_section")
                ) {
                    Icon(Icons.Default.Repeat, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (seriesLinkRules.isNotEmpty()) "Series-Link Auto-Record (${seriesLinkRules.size})" else "Series-Link Auto-Record",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
            if (seriesLinkRules.isEmpty()) {
                item(key = "dvr_series_link_empty") {
                    VortixGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dvr_series_link_empty")
                    ) {
                        Text(
                            text = "No Series-Link rules yet. Open any upcoming program in the TV Guide and choose Series-Link Auto-Record to automatically record matching future broadcasts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted
                        )
                    }
                }
            } else {
                items(seriesLinkRules, key = { "sl_${it.id}" }) { rule ->
                    val scopeLabel = rule.channelTitle.ifBlank { "All Channels" }
                    VortixGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("series_link_rule_${rule.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VortixStatusBadge(
                                        text = if (rule.isEnabled) "ACTIVE" else "PAUSED",
                                        tint = if (rule.isEnabled) DrmEmerald else colors.textMuted
                                    )
                                    Text(
                                        text = rule.titleQuery,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Scope: $scopeLabel",
                                    style = VortixMonoStyle,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = rule.isEnabled,
                                onCheckedChange = { enabled -> onToggleSeriesLinkRule(rule.id, enabled) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accent
                                ),
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = "Auto-record ${rule.titleQuery}"
                                    }
                                    .testTag("series_link_toggle_${rule.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = tr("and_delete"),
                                tint = colors.textMuted,
                                onClick = { onDeleteSeriesLinkRule(rule.id) },
                                size = 38.dp,
                                modifier = Modifier.testTag("series_link_delete_${rule.id}")
                            )
                        }
                    }
                }
            }
        }

        if (showReminders && (reminders.isNotEmpty() || selectedTab == DvrSectionTab.REMINDERS)) {
            item(key = "dvr_reminders_section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dvr_reminders_section")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RatingGold, modifier = Modifier.size(20.dp))
                        Text(
                            tr("and_upcoming_reminders_n", "n" to reminders.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    if (reminders.isEmpty()) {
                        Text("No upcoming reminders scheduled.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                    } else {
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
        }

        if (showRecorded) {
            item {
                Text(
                    tr("dvr_tab_clips"),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
            }
            if (recordings.isEmpty()) {
                item {
                    Text(tr("and_no_recordings"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            } else {
                items(recordings, key = { it.id }) { rec ->
                    val isSafUri = rec.filePath.startsWith("content://", ignoreCase = true)
                    val displayTitle = remember(rec.id, rec.programTitle, rec.channelTitle, rec.filePath) {
                        formatRecordingDisplayTitle(rec)
                    }
                    val decodedFile = remember(rec.filePath) {
                        if (isSafUri) decodeSafDisplayName(rec.filePath) else ""
                    }
                    val subtitleMeta = buildString {
                        if (rec.channelTitle.isNotBlank() && !displayTitle.startsWith(rec.channelTitle)) {
                            append(rec.channelTitle)
                            append(" • ")
                        }
                        append(dateFmt.format(Date(rec.startedAtMs)))
                        append(" • ")
                        append(String.format(Locale.US, "%.2f MB", rec.fileSizeBytes / 1_048_576f))
                        if (isSafUri && decodedFile.isNotBlank() && !displayTitle.contains(decodedFile)) {
                            append(" • ")
                            append(decodedFile)
                        }
                    }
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
                                    if (isSafUri) VortixStatusBadge("STORAGE", colors.accentGlow)
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = subtitleMeta,
                                    style = VortixMonoStyle,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
        }

        if (showHistory) {
            item(key = "dvr_watch_history_header") {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().testTag("dvr_watch_history_section")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (programWatchHistory.isNotEmpty()) "Watch History (${programWatchHistory.size})" else "Watch History",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    if (programWatchHistory.isNotEmpty()) {
                        VortixTvButton(
                            label = tr("qa_clear_history"),
                            leadingIcon = Icons.Default.DeleteSweep,
                            compact = true,
                            onClick = onClearProgramHistory,
                            modifier = Modifier.testTag("dvr_clear_history_button")
                        )
                    }
                }
            }
            if (programWatchHistory.isEmpty()) {
                item(key = "dvr_watch_history_empty") {
                    Text(tr("empty_no_history"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            } else {
                val visibleHistory = if (selectedTab == DvrSectionTab.WATCH_HISTORY) programWatchHistory else programWatchHistory.take(25)
                items(visibleHistory, key = { "hist_${it.id}" }) { item ->
                    val timeDisplay = remember(item.id, item.startTimeMs, item.endTimeMs, item.watchedAtMs) {
                        when {
                            item.startTimeMs > 0L && item.endTimeMs > item.startTimeMs ->
                                "${dateFmt.format(Date(item.startTimeMs))} → ${endTimeFmt.format(Date(item.endTimeMs))}"
                            item.watchedAtMs > 0L -> dateFmt.format(Date(item.watchedAtMs))
                            else -> ""
                        }
                    }
                    val displayChannel = item.channelTitle.ifBlank { "Live TV" }
                    val displayProgram = item.programTitle.ifBlank { displayChannel }
                    VortixGlassCard(
                        onClick = { onPlayHistoryItem(item) },
                        modifier = Modifier.fillMaxWidth().testTag("history_item_${item.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VortixChannelLogoBox(
                                logoUrl = item.channelLogo,
                                title = displayChannel,
                                fallbackIcon = Icons.Default.LiveTv,
                                compact = true,
                                modifier = Modifier
                                    .size(width = 42.dp, height = 28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (item.hasCatchUp) {
                                        VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                                    }
                                    Text(
                                        text = displayProgram,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (timeDisplay.isNotBlank()) "$displayChannel • $timeDisplay" else displayChannel,
                                    style = VortixMonoStyle,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.programDescription.isNotBlank()) {
                                    Text(
                                        text = item.programDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VortixTvIconButton(
                                    icon = Icons.Default.PlayArrow,
                                    contentDescription = tr("help_play"),
                                    tint = if (item.hasCatchUp) CatchUpSky else Color.White,
                                    onClick = { onPlayHistoryItem(item) },
                                    size = 38.dp,
                                    modifier = Modifier.testTag("history_play_${item.id}")
                                )
                                VortixTvIconButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = tr("and_delete"),
                                    tint = colors.textMuted,
                                    onClick = { onDeleteHistoryItem(item.id) },
                                    size = 38.dp,
                                    modifier = Modifier.testTag("history_delete_${item.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showCatchUp) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.History, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                    Text(
                        tr("and_catchup_archive"),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }

            if (catchUpPrograms.isEmpty()) {
                item {
                    Text(tr("and_no_archive_items"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                }
            } else {
                val visibleCatchUp = if (selectedTab == DvrSectionTab.CATCH_UP) catchUpPrograms else catchUpPrograms.take(30)
                items(visibleCatchUp, key = { "cu_${it.id}" }) { prog ->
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
        Text(
            tr("and_nav_radio"),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.semantics { heading() }
        )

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
