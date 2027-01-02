package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VortixSettings
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.AppUpdateState
import com.example.data.remote.UpdateStage
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.updatesSection(
    settings: VortixSettings,
    appUpdateState: AppUpdateState,
    onCheckForUpdates: () -> Unit,
    onInstallDownloadedUpdate: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit
) {
    item(key = "updates_status") {
        val colors = LocalVortixColors.current
        val statusTint = when (appUpdateState.stage) {
            UpdateStage.UPDATE_AVAILABLE, UpdateStage.READY_TO_INSTALL -> DrmEmerald
            UpdateStage.DOWNLOADING, UpdateStage.CHECKING -> colors.accentGlow
            UpdateStage.PERMISSION_REQUIRED -> RatingGold
            UpdateStage.ERROR -> ErrorRedBright
            else -> SettingsEyebrowColor
        }
        val statusLabel = when (appUpdateState.stage) {
            UpdateStage.IDLE -> tr("and_status_ready")
            UpdateStage.CHECKING -> tr("and_status_checking")
            UpdateStage.UP_TO_DATE -> tr("and_status_up_to_date")
            UpdateStage.UPDATE_AVAILABLE -> tr("and_status_update_avail")
            UpdateStage.DOWNLOADING -> tr("and_status_downloading")
            UpdateStage.READY_TO_INSTALL -> tr("and_status_ready_install")
            UpdateStage.PERMISSION_REQUIRED -> tr("and_status_perm_needed")
            UpdateStage.ERROR -> tr("and_status_error")
        }

        SettingsGroupHeader(title = tr("and_app_updates"), isFirst = true)
        SettingsSurfaceGroup {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "VortixTV v${appUpdateState.currentVersion}",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                        SettingsStatusPill(text = statusLabel, tint = statusTint)
                    }
                    Text(
                        text = tr(
                            "and_installed_ver",
                            "ver" to appUpdateState.currentVersion,
                            "build" to appUpdateState.currentVersionCode,
                            "type" to if (appUpdateState.isDebugBuild) "Debug" else "Release"
                        ),
                        style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                        color = SettingsEyebrowColor
                    )
                }
                VortixTvButton(
                    label = if (appUpdateState.stage == UpdateStage.CHECKING) tr("and_checking") else tr("and_check_for_updates"),
                    leadingIcon = Icons.Default.Refresh,
                    primary = appUpdateState.stage != UpdateStage.UPDATE_AVAILABLE && appUpdateState.stage != UpdateStage.READY_TO_INSTALL,
                    compact = true,
                    enabled = appUpdateState.stage != UpdateStage.CHECKING && appUpdateState.stage != UpdateStage.DOWNLOADING,
                    onClick = onCheckForUpdates,
                    modifier = Modifier.testTag("settings_check_updates_button")
                )
            }

            SettingsRowDivider()

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (appUpdateState.stage == UpdateStage.CHECKING) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.accentGlow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("and_contacting_github"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = SettingsEyebrowColor
                        )
                    }
                } else {
                    Text(
                        text = appUpdateState.message.ifBlank { tr("and_tap_check_releases") },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = if (appUpdateState.stage == UpdateStage.ERROR) ErrorRedBright else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("settings_update_status_text")
                    )
                }

                if (appUpdateState.stage == UpdateStage.DOWNLOADING) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { appUpdateState.downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        val pct = (appUpdateState.downloadProgress * 100f).toInt()
                        val progressLabel = if (appUpdateState.totalBytes > 0L) {
                            "${AppUpdateManager.formatSizeMb(appUpdateState.downloadedBytes)} / ${AppUpdateManager.formatSizeMb(appUpdateState.totalBytes)} ($pct%)"
                        } else {
                            AppUpdateManager.formatSizeMb(appUpdateState.downloadedBytes)
                        }
                        Text(progressLabel, style = VortixMonoStyle, color = colors.accentGlow)
                    }
                }
            }
        }
    }

    val release = appUpdateState.latestRelease
    if (release != null) {
        item(key = "updates_latest_release") {
            val colors = LocalVortixColors.current
            SettingsGroupHeader(title = "Available update")
            SettingsSurfaceGroup {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                        SettingsStatusPill(release.tagName, DrmEmerald, showDot = false)
                        if (release.publishedAt.isNotBlank()) {
                            Text(release.publishedAt, style = VortixMonoStyle.copy(fontSize = 11.sp), color = SettingsEyebrowColor)
                        }
                    }
                    if (release.apkName.isNotBlank()) {
                        Text(
                            text = "APK: ${release.apkName} (${AppUpdateManager.formatSizeMb(release.apkSizeBytes)})",
                            style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                            color = colors.accentGlow
                        )
                    }
                    if (release.releaseNotes.isNotBlank()) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                            color = SettingsEyebrowColor,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (appUpdateState.stage == UpdateStage.READY_TO_INSTALL || appUpdateState.stage == UpdateStage.PERMISSION_REQUIRED) {
                            VortixTvButton(
                                label = tr("and_install_downloaded_apk"),
                                leadingIcon = Icons.Default.InstallMobile,
                                primary = true,
                                compact = true,
                                onClick = onInstallDownloadedUpdate,
                                modifier = Modifier.testTag("settings_install_update_button")
                            )
                            if (appUpdateState.stage == UpdateStage.PERMISSION_REQUIRED) {
                                VortixTvButton(
                                    label = tr("and_allow_unknown_sources"),
                                    leadingIcon = Icons.Default.Security,
                                    compact = true,
                                    onClick = onOpenUnknownSourcesSettings,
                                    modifier = Modifier.testTag("settings_unknown_sources_button")
                                )
                            }
                        } else if (release.apkDownloadUrl.isNotBlank()) {
                            val isNewer = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE
                            VortixTvButton(
                                label = if (isNewer) tr("and_download_install_update") else tr("and_reinstall_latest"),
                                leadingIcon = Icons.Default.Download,
                                primary = isNewer,
                                compact = true,
                                enabled = appUpdateState.stage != UpdateStage.DOWNLOADING,
                                onClick = onDownloadAndInstallUpdate,
                                modifier = Modifier.testTag("settings_download_update_button")
                            )
                        }
                        VortixTvButton(
                            label = tr("and_open_release_page"),
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            compact = true,
                            onClick = { onOpenExternalUrl(release.htmlUrl) }
                        )
                    }
                }
            }
        }
    }

    item(key = "updates_channel") {
        SettingsGroupHeader(title = tr("and_release_channel_auto"))
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_auto_check_24h"),
                checked = settings.autoCheckUpdates,
                onCheckedChange = onSetAutoCheckUpdates,
                testTag = "settings_auto_updates_switch"
            )
            SettingsRowDivider()
            SettingsKeyValueRow("GitHub", "Rusty24h/VortixTV-Android", monoValue = true)
            SettingsRowDivider()
            SettingsKeyValueRow("URL", AppUpdateManager.GITHUB_RELEASES_URL, monoValue = true)
        }
    }
}
