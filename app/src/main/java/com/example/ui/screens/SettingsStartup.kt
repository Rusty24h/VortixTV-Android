package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StartupBehavior
import com.example.data.model.VortixSettings
import com.example.i18n.localizedDescription
import com.example.i18n.localizedLabel
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors

internal fun LazyListScope.startupSection(
    settings: VortixSettings,
    onOpenStartupDrawer: () -> Unit,
    onSetAutoStartOnBoot: (Boolean) -> Unit,
    onSetSyncPlaylistsOnStartup: (Boolean) -> Unit,
    onSetEpgUpdateHours: (Int) -> Unit,
    onRefreshAllEpg: () -> Unit
) {
    item(key = "startup_launch") {
        SettingsGroupHeader(title = tr("and_launch_screen_startup"), isFirst = true)
        SettingsSurfaceGroup {
            SettingsActionRow(
                title = tr("and_open_on_launch"),
                subtitle = settings.startupBehavior.localizedDescription(),
                value = settings.startupBehavior.localizedLabel(),
                valueAccent = true,
                leadingIcon = settings.startupBehavior.icon(),
                onClick = onOpenStartupDrawer,
                testTag = "startup_behavior_drawer_trigger"
            )
        }
    }

    item(key = "startup_power_sync") {
        SettingsGroupHeader(title = tr("and_tv_power_bg_sync"))
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_auto_start_boot"),
                checked = settings.autoStartOnBoot,
                onCheckedChange = onSetAutoStartOnBoot,
                testTag = "settings_autostart_boot_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_refresh_epg_launch"),
                checked = settings.syncPlaylistsOnStartup,
                onCheckedChange = onSetSyncPlaylistsOnStartup,
                testTag = "settings_sync_startup_switch"
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_bg_epg_schedule"),
                options = listOf(0, 1, 4, 6, 8, 12, 24),
                selected = settings.epgUpdateHours,
                labelOf = { hrs -> if (hrs == 0) tr("and_manual") else "${hrs}h" },
                tagOf = { hrs -> "startup_sync_hours_$hrs" },
                onSelect = onSetEpgUpdateHours
            )
            SettingsRowDivider()
            SettingsActionRow(
                title = tr("and_run_bg_epg_now"),
                subtitle = "Update listings for all playlists in the background",
                trailing = {
                    VortixTvButton(
                        label = tr("and_sync_now"),
                        leadingIcon = Icons.Default.Refresh,
                        compact = true,
                        onClick = onRefreshAllEpg,
                        modifier = Modifier.testTag("startup_sync_now_button")
                    )
                }
            )
        }
    }
}

@Composable
internal fun StartupBehaviorDrawer(
    selectedBehavior: StartupBehavior,
    onSelect: (StartupBehavior) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalVortixColors.current
    val focusedFg = settingsFocusedFg(colors.focusedBorder)
    val shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 400.dp)
            .fillMaxWidth(0.88f)
            .clip(shape)
            .background(Color(0xFA0A0E17))
            .border(1.dp, SettingsHairlineBorder, shape)
            .padding(20.dp)
            .testTag("startup_behavior_drawer")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tr("and_startup_destination"),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            VortixTvIconButton(
                icon = Icons.Default.Close,
                contentDescription = tr("btn_close"),
                onClick = onClose,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("startup_behavior_drawer_close")
            )
        }

        HorizontalDivider(color = SettingsRowDividerColor)

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(StartupBehavior.entries) { behavior ->
                val selected = behavior == selectedBehavior
                var isFocused by remember { mutableStateOf(false) }
                val rowShape = RoundedCornerShape(10.dp)
                val rowBg = when {
                    isFocused -> colors.focusedBorder
                    selected -> colors.accent.copy(alpha = 0.20f)
                    else -> Color.White.copy(alpha = 0.035f)
                }
                val fg = if (isFocused) focusedFg else Color.White
                val subFg = if (isFocused) focusedFg.copy(alpha = 0.72f) else SettingsEyebrowColor

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        .clickable { onSelect(behavior) }
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                        .testTag("startup_behavior_${behavior.name}")
                ) {
                    Icon(
                        imageVector = behavior.icon(),
                        contentDescription = null,
                        tint = when {
                            isFocused -> focusedFg
                            selected -> colors.accentGlow
                            else -> SettingsEyebrowColor
                        },
                        modifier = Modifier.size(19.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = behavior.localizedLabel(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg
                        )
                        if (behavior == StartupBehavior.LAST_CHANNEL) {
                            Text(
                                text = behavior.localizedDescription(),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = subFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = tr("and_selected"),
                            tint = if (isFocused) focusedFg else DrmEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun StartupBehavior.icon(): ImageVector = when (this) {
    StartupBehavior.HOME -> Icons.Default.Home
    StartupBehavior.LIVE_GUIDE -> Icons.Default.LiveTv
    StartupBehavior.LAST_CHANNEL -> Icons.Default.PlayArrow
    StartupBehavior.MOVIES -> Icons.Default.Movie
    StartupBehavior.SERIES -> Icons.Default.Tv
    StartupBehavior.MULTIVIEW -> Icons.Default.GridView
    StartupBehavior.GLOBAL_SEARCH -> Icons.Default.Search
}
