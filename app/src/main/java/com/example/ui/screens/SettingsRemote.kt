package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.TvGuideActionTarget
import com.example.data.model.TvGuideButtonKey
import com.example.data.model.TvGuideKeyBindings
import com.example.data.model.VortixSettings
import com.example.i18n.localizedLabel
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors

internal fun LazyListScope.remoteSection(
    settings: VortixSettings,
    onSetZapDebounce: (Int) -> Unit,
    onSetOsdTimeoutSeconds: (Int) -> Unit,
    onSetShowPlayerClock: (Boolean) -> Unit,
    onSetConfirmBackToExit: (Boolean) -> Unit,
    onSetMinimizeToMiniPlayerOnBack: (Boolean) -> Unit,
    onPickRemoteKey: (RemoteButtonKey) -> Unit,
    onResetRemoteKeyBindings: () -> Unit,
    onPickTvGuideKey: (TvGuideButtonKey) -> Unit,
    onResetTvGuideKeyBindings: () -> Unit
) {
    item(key = "remote_osd_zap") {
        SettingsGroupHeader(title = "Channel changes and controls", isFirst = true)
        SettingsSurfaceGroup {
            SettingsStepperRow(
                label = tr("and_channel_zap_delay"),
                valueText = "${settings.zapDebounceMs} ms",
                onDecrement = { onSetZapDebounce((settings.zapDebounceMs - 50).coerceAtLeast(150)) },
                onIncrement = { onSetZapDebounce((settings.zapDebounceMs + 50).coerceAtMost(800)) },
                sliderValue = settings.zapDebounceMs.toFloat(),
                sliderRange = 150f..800f,
                onSliderChange = { onSetZapDebounce((it / 50f).toInt() * 50) }
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_osd_autohide"),
                options = listOf(3, 5, 8, 12),
                selected = settings.osdTimeoutSeconds,
                labelOf = { sec -> tr("and_n_seconds", "n" to sec) },
                onSelect = onSetOsdTimeoutSeconds
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_show_clock_player"),
                checked = settings.showPlayerClock,
                onCheckedChange = onSetShowPlayerClock,
                testTag = "settings_player_clock_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_confirm_back_exit"),
                checked = settings.confirmBackToExit,
                onCheckedChange = onSetConfirmBackToExit,
                testTag = "settings_confirm_exit_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_minimize_back"),
                subtitle = tr("and_minimize_back_desc"),
                checked = settings.minimizeToMiniPlayerOnBack,
                onCheckedChange = onSetMinimizeToMiniPlayerOnBack,
                testTag = "settings_miniplayer_back_switch"
            )
        }
    }

    item(key = "remote_hardware_remapping") {
        var remoteTab by remember { mutableStateOf(0) }
        val playerBindings = remember(settings.remoteKeyBindingsJson) {
            RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
        }
        val guideBindings = remember(settings.tvGuideKeyBindingsJson) {
            TvGuideKeyBindings.parse(settings.tvGuideKeyBindingsJson)
        }

        SettingsGroupHeader(
            title = "Button assignments",
            trailing = {
                VortixTvButton(
                    label = tr("km_btn_reset"),
                    compact = true,
                    onClick = {
                        if (remoteTab == 0) onResetRemoteKeyBindings()
                        else onResetTvGuideKeyBindings()
                    },
                    modifier = Modifier.testTag("settings_reset_remote_bindings_button")
                )
            }
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_remote_remapping_panel")) {
            // Segmented Pill Switcher: Player Remote (16) / TV Guide Remote (9)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                SettingsSegmentChip(
                    label = "Player Remote",
                    countBadge = "${RemoteButtonKey.entries.size}",
                    selected = remoteTab == 0,
                    onClick = { remoteTab = 0 },
                    modifier = Modifier.testTag("remote_tab_player")
                )
                SettingsSegmentChip(
                    label = "TV Guide Remote",
                    countBadge = "${TvGuideButtonKey.entries.size}",
                    selected = remoteTab == 1,
                    onClick = { remoteTab = 1 },
                    modifier = Modifier.testTag("remote_tab_tv_guide")
                )
            }

            if (remoteTab == 0) {
                RemoteButtonKey.entries.forEach { key ->
                    SettingsRowDivider()
                    val target = RemoteKeyBindings.resolve(key, playerBindings)
                    val isCustomized = target != RemoteActionTarget.DEFAULT
                    SettingsActionRow(
                        title = key.localizedLabel(),
                        value = target.localizedLabel(),
                        valueAccent = isCustomized,
                        onClick = { onPickRemoteKey(key) },
                        testTag = "remote_bind_${key.name}"
                    )
                }
            } else {
                TvGuideButtonKey.entries.forEach { key ->
                    SettingsRowDivider()
                    val target = TvGuideKeyBindings.resolve(key, guideBindings)
                    val isCustomized = target != TvGuideActionTarget.DEFAULT
                    SettingsActionRow(
                        title = key.label,
                        value = target.label,
                        valueAccent = isCustomized,
                        onClick = { onPickTvGuideKey(key) },
                        testTag = "tvguide_bind_${key.name}"
                    )
                }
            }
        }
    }

    item(key = "remote_shortcuts_reference") {
        SettingsGroupHeader(title = tr("and_tv_shortcuts_title"))
        SettingsSurfaceGroup {
            SettingsKeyValueRow("DPAD Up / Down • CH+/−", "${tr("and_act_next_ch")} / ${tr("and_act_prev_ch")}")
            SettingsRowDivider()
            SettingsKeyValueRow("DPAD Left (${tr("mode_live")})", tr("and_act_groups_ov"))
            SettingsRowDivider()
            SettingsKeyValueRow("DPAD Left / Right (VOD)", "−10s / +10s")
            SettingsRowDivider()
            SettingsKeyValueRow("0–9", tr("channels"))
            SettingsRowDivider()
            SettingsKeyValueRow("OK / Center", tr("and_act_show_osd"))
            SettingsRowDivider()
            SettingsKeyValueRow("INFO / I", tr("and_act_telemetry"))
        }
    }
}

@Composable
internal fun RemoteActionPickerDialog(
    key: RemoteButtonKey,
    activeTarget: RemoteActionTarget,
    onDismiss: () -> Unit,
    onSelect: (RemoteActionTarget) -> Unit
) {
    ActionPickerModal(
        title = tr("and_remap_key_title", "key" to key.localizedLabel()),
        subtitle = tr("and_remap_key_desc"),
        listTag = "remote_action_picker_dialog",
        options = RemoteActionTarget.entries,
        activeOption = activeTarget,
        labelOf = { it.localizedLabel() },
        tagOf = { "remote_action_${it.name}" },
        onDismiss = onDismiss,
        onSelect = onSelect
    )
}

@Composable
internal fun TvGuideActionPickerDialog(
    key: TvGuideButtonKey,
    activeTarget: TvGuideActionTarget,
    onDismiss: () -> Unit,
    onSelect: (TvGuideActionTarget) -> Unit
) {
    ActionPickerModal(
        title = "TV Guide: ${key.label}",
        subtitle = "Choose an action for this button in the TV guide",
        listTag = "tvguide_action_picker_dialog",
        options = TvGuideActionTarget.entries,
        activeOption = activeTarget,
        labelOf = { it.label },
        tagOf = { "tvguide_action_${it.name}" },
        onDismiss = onDismiss,
        onSelect = onSelect
    )
}

@Composable
private fun <T> ActionPickerModal(
    title: String,
    subtitle: String,
    listTag: String,
    options: List<T>,
    activeOption: T,
    labelOf: @Composable (T) -> String,
    tagOf: (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    val colors = LocalVortixColors.current
    val focusedFg = settingsFocusedFg(colors.focusedBorder)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SettingsSurfaceBase,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SettingsEyebrowColor)
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .testTag(listTag)
            ) {
                items(options) { option ->
                    val selected = option == activeOption
                    var isFocused by remember { mutableStateOf(false) }
                    val rowShape = RoundedCornerShape(10.dp)
                    val rowBg = when {
                        isFocused -> colors.focusedBorder
                        selected -> colors.accent.copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.035f)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(rowBg)
                            .border(
                                width = if (isFocused) 1.5.dp else 1.dp,
                                color = when {
                                    isFocused -> colors.focusedBorder
                                    selected -> colors.accent.copy(alpha = 0.65f)
                                    else -> SettingsHairlineBorder
                                },
                                shape = rowShape
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .clickable { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag(tagOf(option))
                    ) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isFocused) focusedFg else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = tr("and_selected"),
                                tint = if (isFocused) focusedFg else DrmEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            VortixTvButton(
                label = tr("btn_cancel"),
                compact = true,
                onClick = onDismiss
            )
        }
    )
}
