package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.effectiveTitle
import com.example.i18n.tr
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ManageChannelDialog(
    channel: StreamItemEntity,
    cleanedTitle: String,
    existingCustomGroups: List<String>,
    availableEpgIds: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onRenameChannel: (String) -> Unit = {},
    onSetChannelEpgOffset: (Int) -> Unit = {},
    onSaveCustomGroup: (String) -> Unit,
    onSaveCustomEpgId: (String) -> Unit,
    onSaveCustomLogoUrl: (String) -> Unit,
    onMoveFavorite: (Boolean) -> Unit,
    onHideChannel: () -> Unit
) {
    val colors = LocalVortixColors.current
    var customTitleInput by remember(channel.id, channel.customTitle) {
        mutableStateOf(channel.effectiveTitle())
    }
    var channelEpgOffsetMin by remember(channel.id, channel.epgOffsetMinutes) {
        mutableIntStateOf(channel.epgOffsetMinutes)
    }
    var customGroupInput by remember(channel.id) { mutableStateOf(channel.customGroupName) }
    var customEpgInput by remember(channel.id) { mutableStateOf(channel.customEpgChannelId) }
    var customLogoInput by remember(channel.id) { mutableStateOf(channel.customLogoUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth(0.92f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr("and_manage_channel"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(cleanedTitle, style = MaterialTheme.typography.bodySmall, color = colors.accentGlow, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("manage_channel_dialog")
            ) {
                // Quick Catch-Up Days launcher
                VortixTvButton(
                    label = if (channel.hasCatchUpSupport()) "Catch-Up Days (7-Day Archive)" else "Browse 7-Day Program Schedule",
                    leadingIcon = Icons.Rounded.History,
                    compact = true,
                    onClick = onOpenCatchUpDays,
                    modifier = Modifier.fillMaxWidth().testTag("manage_channel_catchup_days")
                )

                // Inline Rename Channel
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rename Channel", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customTitleInput,
                            onValueChange = { customTitleInput = it },
                            placeholder = { Text(channel.title) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_channel_rename_input")
                        )
                        VortixTvButton(
                            label = tr("and_save"),
                            leadingIcon = Icons.Default.Edit,
                            compact = true,
                            primary = true,
                            onClick = { onRenameChannel(customTitleInput.trim()) },
                            modifier = Modifier.testTag("manage_channel_rename_save")
                        )
                    }
                    if (channel.customTitle.isNotBlank()) {
                        VortixTvButton(
                            label = "Reset Name (${channel.title})",
                            compact = true,
                            onClick = {
                                customTitleInput = channel.title
                                onRenameChannel("")
                            },
                            modifier = Modifier.testTag("manage_channel_rename_reset")
                        )
                    }
                }

                // Per-Channel EPG Time Offset (-720..+720m in 30m steps)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Channel EPG Offset", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        VortixStatusBadge(
                            text = formatEpgOffsetMinutes(channelEpgOffsetMin),
                            tint = if (channelEpgOffsetMin == 0) colors.textMuted else colors.accentGlow,
                            modifier = Modifier.testTag("manage_channel_epg_offset_badge")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VortixTvButton(
                            label = "−30m",
                            compact = true,
                            enabled = channelEpgOffsetMin > -720,
                            onClick = {
                                val next = (channelEpgOffsetMin - 30).coerceIn(-720, 720)
                                channelEpgOffsetMin = next
                                onSetChannelEpgOffset(next)
                            },
                            modifier = Modifier.testTag("manage_channel_epg_offset_minus")
                        )
                        VortixTvButton(
                            label = "+30m",
                            compact = true,
                            enabled = channelEpgOffsetMin < 720,
                            onClick = {
                                val next = (channelEpgOffsetMin + 30).coerceIn(-720, 720)
                                channelEpgOffsetMin = next
                                onSetChannelEpgOffset(next)
                            },
                            modifier = Modifier.testTag("manage_channel_epg_offset_plus")
                        )
                        VortixTvButton(
                            label = "Reset 0m",
                            compact = true,
                            enabled = channelEpgOffsetMin != 0,
                            onClick = {
                                channelEpgOffsetMin = 0
                                onSetChannelEpgOffset(0)
                            },
                            modifier = Modifier.testTag("manage_channel_epg_offset_reset")
                        )
                    }
                }

                // Custom Group assignment
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("and_custom_group"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customGroupInput,
                            onValueChange = { customGroupInput = it },
                            placeholder = { Text(tr("and_custom_group_ph")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manage_channel_group_input")
                        )
                        VortixTvButton(
                            label = tr("and_save"),
                            compact = true,
                            primary = true,
                            onClick = { onSaveCustomGroup(customGroupInput) },
                            modifier = Modifier.testTag("manage_channel_group_save")
                        )
                    }
                    if (existingCustomGroups.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingCustomGroups.forEach { cg ->
                                VortixPillChip(
                                    label = cg,
                                    selected = customGroupInput == cg,
                                    compact = true,
                                    onClick = {
                                        customGroupInput = cg
                                        onSaveCustomGroup(cg)
                                    }
                                )
                            }
                        }
                    }
                }

                // Custom EPG Channel ID Override
                val matchingEpgIds = remember(customEpgInput, availableEpgIds, cleanedTitle) {
                    val query = customEpgInput.trim()
                    when {
                        query.length >= 2 -> availableEpgIds
                            .filter { it.contains(query, ignoreCase = true) }
                            .take(6)
                        query.isEmpty() -> {
                            val titleToken = cleanedTitle
                                .replace(Regex("[^A-Za-z0-9 ]"), " ")
                                .split(Regex("\\s+"))
                                .firstOrNull { it.length >= 3 }
                            if (!titleToken.isNullOrBlank()) {
                                availableEpgIds
                                    .filter { it.contains(titleToken, ignoreCase = true) }
                                    .take(6)
                            } else {
                                emptyList()
                            }
                        }
                        else -> emptyList()
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("and_custom_epg_id"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customEpgInput,
                            onValueChange = { customEpgInput = it },
                            placeholder = {
                                Text(
                                    if (channel.epgChannelId.isNotBlank()) channel.epgChannelId else tr("and_xmltv_channel_id")
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manage_channel_epg_input")
                        )
                        VortixTvButton(
                            label = tr("and_apply"),
                            compact = true,
                            onClick = { onSaveCustomEpgId(customEpgInput) },
                            modifier = Modifier.testTag("manage_channel_epg_save")
                        )
                    }
                    if (matchingEpgIds.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("manage_channel_epg_suggestions")
                        ) {
                            matchingEpgIds.forEach { epgId ->
                                VortixPillChip(
                                    label = epgId,
                                    selected = customEpgInput.equals(epgId, ignoreCase = true),
                                    compact = true,
                                    onClick = {
                                        customEpgInput = epgId
                                        onSaveCustomEpgId(epgId)
                                    }
                                )
                            }
                        }
                    }
                }

                // Custom Logo URL Override
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("and_custom_logo_url"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customLogoInput,
                            onValueChange = { customLogoInput = it },
                            placeholder = { Text(tr("and_custom_logo_ph")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manage_channel_logo_input")
                        )
                        VortixTvButton(
                            label = tr("and_apply"),
                            compact = true,
                            onClick = { onSaveCustomLogoUrl(customLogoInput) },
                            modifier = Modifier.testTag("manage_channel_logo_save")
                        )
                    }
                }

                // Favorite Ordering
                if (channel.isFavorite) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("and_favorite_position"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VortixTvButton(
                                label = tr("and_move_up"),
                                leadingIcon = Icons.Default.ArrowUpward,
                                compact = true,
                                onClick = { onMoveFavorite(true) },
                                modifier = Modifier.testTag("manage_channel_fav_up")
                            )
                            VortixTvButton(
                                label = tr("and_move_down"),
                                leadingIcon = Icons.Default.ArrowDownward,
                                compact = true,
                                onClick = { onMoveFavorite(false) },
                                modifier = Modifier.testTag("manage_channel_fav_down")
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                VortixTvButton(
                    label = tr("and_hide_channel_guide"),
                    leadingIcon = Icons.Default.VisibilityOff,
                    compact = true,
                    onClick = onHideChannel,
                    modifier = Modifier.fillMaxWidth().testTag("manage_channel_hide_button")
                )
            }
        },
        confirmButton = {
            VortixTvButton(label = tr("and_done"), compact = true, primary = true, onClick = onDismiss)
        }
    )
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScheduleDvrDialog(
    channel: StreamItemEntity,
    cleanedChannelTitle: String,
    program: EpgProgramEntity,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onDismiss: () -> Unit,
    onRemindMe: () -> Unit,
    onScheduleDvr: () -> Unit,
    onSeriesLink: () -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val adjStart = program.startTimeMs + epgOffsetMs
    val adjEnd = program.endTimeMs + epgOffsetMs
    val durationMin = ((adjEnd - adjStart) / 60_000L).coerceAtLeast(1L)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 540.dp)
            .fillMaxWidth(0.92f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RatingGold)
                Text(tr("and_upcoming_program"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("schedule_dvr_dialog")
            ) {
                Text(program.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = "$cleanedChannelTitle  •  ${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))} (${tr("and_n_minutes", "n" to durationMin)})",
                    style = VortixMonoStyle,
                    color = colors.accentGlow
                )
                if (program.description.isNotBlank()) {
                    Text(
                        text = program.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = tr("and_upcoming_program_desc"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        },
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VortixTvButton(
                    label = tr("and_schedule_dvr"),
                    leadingIcon = Icons.Default.Schedule,
                    compact = true,
                    onClick = onScheduleDvr,
                    modifier = Modifier.testTag("epg_schedule_dvr_button")
                )
                VortixTvButton(
                    label = "Series-Link Auto-Record",
                    leadingIcon = Icons.Default.Repeat,
                    compact = true,
                    onClick = onSeriesLink,
                    modifier = Modifier.testTag("epg_series_link_button")
                )
                VortixTvButton(
                    label = tr("and_remind_me"),
                    leadingIcon = Icons.Default.NotificationsActive,
                    primary = true,
                    compact = true,
                    onClick = onRemindMe,
                    modifier = Modifier.testTag("epg_remind_me_button")
                )
            }
        },
        dismissButton = {
            VortixTvButton(label = tr("btn_cancel"), compact = true, onClick = onDismiss)
        }
    )
}
