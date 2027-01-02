package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EpgSourceEntity
import com.example.data.model.VortixSettings
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.epgSection(
    settings: VortixSettings,
    epgSources: List<EpgSourceEntity>,
    onSetEpgUpdateHours: (Int) -> Unit,
    onSetUpdateEpgOnPlaylistChange: (Boolean) -> Unit,
    onSetEpgOffsetMinutes: (Int) -> Unit,
    onSetAutoTuneReminders: (Boolean) -> Unit,
    onRefreshAllEpg: () -> Unit,
    onClearEpgCache: () -> Unit,
    onAddEpgSource: (String, String) -> Unit,
    onMoveEpgSourcePriority: (EpgSourceEntity, Boolean) -> Unit,
    onToggleEpgSourceEnabled: (EpgSourceEntity) -> Unit,
    onRefreshEpgSource: (EpgSourceEntity) -> Unit,
    onDeleteEpgSource: (EpgSourceEntity) -> Unit,
    onSetRecentChannelsCount: (Int) -> Unit,
    onSetHistoryRetentionDays: (Int) -> Unit,
    onSetHistoryMinWatchSeconds: (Int) -> Unit
) {
    item(key = "epg_refresh_offset") {
        val offsetHrs = settings.epgOffsetMinutes / 60f
        val offsetText = if (settings.epgOffsetMinutes == 0) tr("and_epg_provider_time")
        else String.format(Locale.US, "%+.1f hrs", offsetHrs)

        SettingsGroupHeader(title = "Guide timing", isFirst = true)
        SettingsSurfaceGroup {
            SettingsChoiceRow(
                title = tr("and_auto_update_interval"),
                options = listOf(0, 1, 4, 6, 8, 12, 24),
                selected = settings.epgUpdateHours,
                labelOf = { hrs -> if (hrs == 0) tr("and_manual") else "${hrs}h" },
                tagOf = { hrs -> "epg_update_hours_$hrs" },
                onSelect = onSetEpgUpdateHours
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Refresh guide when playlists change",
                subtitle = "Include guide data when you edit or sync a playlist",
                checked = settings.updateEpgOnPlaylistChange,
                onCheckedChange = onSetUpdateEpgOnPlaylistChange,
                testTag = "settings_epg_on_playlist_change_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_auto_tune_reminders_title"),
                subtitle = tr("and_auto_tune_reminders_desc"),
                checked = settings.autoTuneReminders,
                onCheckedChange = onSetAutoTuneReminders,
                testTag = "settings_auto_tune_reminders_switch"
            )
            SettingsRowDivider()
            SettingsStepperRow(
                label = tr("and_epg_offset"),
                valueText = offsetText,
                onDecrement = { onSetEpgOffsetMinutes((settings.epgOffsetMinutes - 30).coerceAtLeast(-720)) },
                onIncrement = { onSetEpgOffsetMinutes((settings.epgOffsetMinutes + 30).coerceAtMost(720)) },
                sliderValue = settings.epgOffsetMinutes.toFloat(),
                sliderRange = -720f..720f,
                onSliderChange = { onSetEpgOffsetMinutes((it / 30f).toInt() * 30) },
                sliderTestTag = "settings_epg_offset_slider"
            )
            SettingsRowDivider()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                VortixTvButton(
                    label = tr("and_update_epg_now"),
                    leadingIcon = Icons.Default.Refresh,
                    primary = true,
                    compact = true,
                    onClick = onRefreshAllEpg,
                    modifier = Modifier.testTag("settings_refresh_epg_button")
                )
                VortixTvButton(
                    label = tr("and_clear_epg_cache"),
                    leadingIcon = Icons.Default.DeleteSweep,
                    compact = true,
                    onClick = onClearEpgCache,
                    modifier = Modifier.testTag("settings_clear_epg_button")
                )
            }
        }
    }

    item(key = "epg_external_xmltv") {
        var epgNameDraft by remember { mutableStateOf("") }
        var epgUrlDraft by remember { mutableStateOf("") }
        val orderedSources = remember(epgSources) {
            epgSources.sortedWith(compareBy<EpgSourceEntity> { it.priority }.thenBy { it.id })
        }

        SettingsGroupHeader(
            title = tr("and_ext_epg_sources_n", "n" to orderedSources.size),
            subtitle = tr("and_ext_epg_desc")
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_epg_sources_panel")) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactRow = maxWidth < 460.dp
                Column {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SettingsTextField(
                                value = epgNameDraft,
                                onValueChange = { epgNameDraft = it },
                                label = tr("and_source_name_lbl"),
                                placeholder = "XMLTV",
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("settings_epg_source_name_input")
                            )
                            SettingsTextField(
                                value = epgUrlDraft,
                                onValueChange = { epgUrlDraft = it },
                                label = tr("and_xmltv_url_lbl"),
                                placeholder = "https://.../epg.xml.gz",
                                modifier = Modifier
                                    .weight(1.45f)
                                    .testTag("settings_epg_source_url_input")
                            )
                        }
                        VortixTvButton(
                            label = tr("and_add_epg_source"),
                            leadingIcon = Icons.Default.Add,
                            primary = true,
                            compact = true,
                            enabled = epgUrlDraft.isNotBlank(),
                            onClick = {
                                val cleanUrl = epgUrlDraft.trim()
                                if (cleanUrl.isNotEmpty()) {
                                    val cleanName = epgNameDraft.trim().ifBlank { "External EPG #${orderedSources.size + 1}" }
                                    onAddEpgSource(cleanName, cleanUrl)
                                    epgNameDraft = ""
                                    epgUrlDraft = ""
                                }
                            },
                            modifier = Modifier.testTag("settings_add_epg_source_button")
                        )
                    }

                    if (orderedSources.isEmpty()) {
                        SettingsRowDivider()
                        Text(
                            text = tr("and_no_ext_epg"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = SettingsEyebrowColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else {
                        orderedSources.forEachIndexed { index, src ->
                            SettingsRowDivider()
                            EpgSourceRow(
                                index = index,
                                totalCount = orderedSources.size,
                                source = src,
                                compactRow = compactRow,
                                onMoveUp = { onMoveEpgSourcePriority(src, true) },
                                onMoveDown = { onMoveEpgSourcePriority(src, false) },
                                onToggleEnabled = { onToggleEpgSourceEnabled(src) },
                                onRefresh = { onRefreshEpgSource(src) },
                                onDelete = { onDeleteEpgSource(src) }
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "epg_recent_history") {
        SettingsGroupHeader(title = "Recent channels and catch-up")
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_recent_history_panel")) {
            SettingsChoiceRow(
                title = "Recent channels",
                options = listOf(5, 10, 15, 20),
                selected = settings.recentChannelsCount,
                labelOf = { "$it" },
                tagOf = { "recent_channels_count_$it" },
                onSelect = onSetRecentChannelsCount
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Keep catch-up history for",
                options = listOf(1, 3, 7, 14, 30),
                selected = settings.historyRetentionDays,
                labelOf = { "${it}d" },
                tagOf = { "history_retention_days_$it" },
                onSelect = onSetHistoryRetentionDays
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Minimum time before saving history",
                options = listOf(5, 10, 30, 60),
                selected = settings.historyMinWatchSeconds,
                labelOf = { "${it}s" },
                tagOf = { "history_min_watch_$it" },
                onSelect = onSetHistoryMinWatchSeconds
            )
        }
    }
}

@Composable
private fun EpgSourceRow(
    index: Int,
    totalCount: Int,
    source: EpgSourceEntity,
    compactRow: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleEnabled: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalVortixColors.current
    val infoContent: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "#${index + 1}",
                    style = VortixMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = colors.accentGlow
                )
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                SettingsStatusPill(
                    text = if (source.isEnabled) tr("and_enabled_badge") else tr("and_paused_badge"),
                    tint = if (source.isEnabled) DrmEmerald else RatingGold,
                    showDot = true
                )
                Text(
                    text = tr("and_n_shows", "n" to source.programCount),
                    style = VortixMonoStyle.copy(fontSize = 11.sp),
                    color = SettingsEyebrowColor
                )
            }
            Text(
                text = source.url,
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = SettingsEyebrowColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (source.lastStatus.isNotBlank()) {
                Text(
                    text = source.lastStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val actionsContent: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            VortixTvIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = "Move EPG source up",
                tint = if (index > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveUp,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_up_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = "Move EPG source down",
                tint = if (index < totalCount - 1) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveDown,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_down_${source.id}")
            )
            VortixTvIconButton(
                icon = if (source.isEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = if (source.isEnabled) "Pause EPG source" else "Enable EPG source",
                tint = if (source.isEnabled) DrmEmerald else RatingGold,
                selected = source.isEnabled,
                onClick = onToggleEnabled,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_toggle_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Refresh EPG source",
                tint = colors.accentGlow,
                onClick = onRefresh,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_refresh_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.Delete,
                contentDescription = "Delete EPG source",
                tint = ErrorRedBright.copy(alpha = 0.90f),
                onClick = onDelete,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_delete_${source.id}")
            )
        }
    }

    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 11.dp)
        .testTag("epg_source_row_${source.id}")

    if (compactRow) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = rowModifier) {
            infoContent(Modifier.fillMaxWidth())
            actionsContent()
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = rowModifier
        ) {
            infoContent(Modifier.weight(1f).padding(end = 10.dp))
            actionsContent()
        }
    }
}
