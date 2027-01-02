package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.AppUpdateState
import com.example.data.remote.LanRemoteSetupServer
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixWordmark
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle

internal fun LazyListScope.aboutSection(
    appUpdateState: AppUpdateState,
    onJumpToUpdates: () -> Unit,
    onExportDebugReport: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    item(key = "about_identity") {
        val colors = LocalVortixColors.current
        SettingsSurfaceGroup {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                val wide = maxWidth >= 420.dp
                if (wide) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VortixWordmark(markSize = 26.dp)
                                SettingsStatusPill(
                                    text = "v${appUpdateState.currentVersion} • Build ${appUpdateState.currentVersionCode}",
                                    tint = colors.accentGlow,
                                    showDot = false
                                )
                            }
                            Text(
                                text = "VortixTV for Android by Rusty24h",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = SettingsEyebrowColor
                            )
                        }
                        VortixTvButton(
                            label = tr("and_check_updates_short"),
                            leadingIcon = Icons.Default.SystemUpdate,
                            primary = true,
                            compact = true,
                            onClick = onJumpToUpdates,
                            modifier = Modifier.testTag("about_check_updates_button")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        VortixWordmark(markSize = 24.dp)
                        SettingsStatusPill(
                            text = "v${appUpdateState.currentVersion} • Build ${appUpdateState.currentVersionCode}",
                            tint = colors.accentGlow,
                            showDot = false
                        )
                        Text(
                            text = "VortixTV for Android by Rusty24h",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = SettingsEyebrowColor
                        )
                        VortixTvButton(
                            label = tr("and_check_updates_short"),
                            leadingIcon = Icons.Default.SystemUpdate,
                            primary = true,
                            compact = true,
                            onClick = onJumpToUpdates,
                            modifier = Modifier.testTag("about_check_updates_button")
                        )
                    }
                }
            }
        }
    }

    item(key = "about_diagnostics") {
        SettingsGroupHeader(
            title = tr("and_diagnostics_title"),
            subtitle = "Includes device details, DRM support and recent crashes"
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("about_diagnostics_card")) {
            SettingsActionRow(
                title = tr("and_export_debug_report"),
                subtitle = "Review the text file before sharing it with support",
                trailing = {
                    VortixTvButton(
                        label = tr("and_export_debug_report"),
                        leadingIcon = Icons.Default.Download,
                        compact = true,
                        onClick = onExportDebugReport,
                        modifier = Modifier.testTag("about_export_debug_report_button")
                    )
                }
            )
        }
    }

    item(key = "about_links") {
        val colors = LocalVortixColors.current
        val githubQr = remember {
            runCatching { LanRemoteSetupServer.encodeQrMatrix(AppUpdateManager.GITHUB_REPO_URL, 37) }.getOrNull()
        }
        val kofiQr = remember {
            runCatching { LanRemoteSetupServer.encodeQrMatrix(AppUpdateManager.KOFI_URL, 37) }.getOrNull()
        }

        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 520.dp
            if (sideBySide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AboutQrLinkCard(
                        title = tr("and_github_repo"),
                        subtitle = tr("and_github_repo_desc"),
                        url = AppUpdateManager.GITHUB_REPO_URL,
                        buttonLabel = tr("and_open_github"),
                        icon = Icons.Default.Code,
                        accentColor = colors.accentGlow,
                        qrMatrix = githubQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.GITHUB_REPO_URL) },
                        cardTag = "about_github_card",
                        buttonTag = "about_open_github_button",
                        modifier = Modifier.weight(1f)
                    )
                    AboutQrLinkCard(
                        title = tr("and_support_kofi"),
                        subtitle = tr("and_support_kofi_desc"),
                        url = AppUpdateManager.KOFI_URL,
                        buttonLabel = tr("and_open_kofi"),
                        icon = Icons.Default.Favorite,
                        accentColor = Color(0xFFFF5E5B),
                        qrMatrix = kofiQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.KOFI_URL) },
                        cardTag = "about_kofi_card",
                        buttonTag = "about_open_kofi_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AboutQrLinkCard(
                        title = tr("and_github_repo"),
                        subtitle = tr("and_github_repo_desc"),
                        url = AppUpdateManager.GITHUB_REPO_URL,
                        buttonLabel = tr("and_open_github"),
                        icon = Icons.Default.Code,
                        accentColor = colors.accentGlow,
                        qrMatrix = githubQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.GITHUB_REPO_URL) },
                        cardTag = "about_github_card",
                        buttonTag = "about_open_github_button"
                    )
                    AboutQrLinkCard(
                        title = tr("and_support_kofi"),
                        subtitle = tr("and_support_kofi_desc"),
                        url = AppUpdateManager.KOFI_URL,
                        buttonLabel = tr("and_open_kofi"),
                        icon = Icons.Default.Favorite,
                        accentColor = Color(0xFFFF5E5B),
                        qrMatrix = kofiQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.KOFI_URL) },
                        cardTag = "about_kofi_card",
                        buttonTag = "about_open_kofi_button"
                    )
                }
            }
        }
    }

    item(key = "about_stack") {
        SettingsGroupHeader(title = tr("and_technical_stack"))
        SettingsSurfaceGroup {
            SettingsKeyValueRow(tr("and_protocols"), "M3U / DASH / HLS • Xtream Codes • Stalker MAG")
            SettingsRowDivider()
            SettingsKeyValueRow(tr("and_drm_engine"), "Widevine • PlayReady • ClearKey • HLS AES-128")
            SettingsRowDivider()
            SettingsKeyValueRow(tr("and_media_core"), "AndroidX Media3 + FFmpeg Audio • OkHttp • Room WAL")
        }
    }
}


@Composable
private fun AboutQrLinkCard(
    title: String,
    subtitle: String,
    url: String,
    buttonLabel: String,
    icon: ImageVector,
    accentColor: Color,
    qrMatrix: Array<BooleanArray>?,
    onOpen: () -> Unit,
    cardTag: String,
    buttonTag: String,
    modifier: Modifier = Modifier
) {
    SettingsSurfaceGroup(
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag(cardTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(19.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            QrCodeBox(qrMatrix = qrMatrix, sizeDp = 132)

            Text(
                text = "\u2066$url\u2069",
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            VortixTvButton(
                label = buttonLabel,
                leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                compact = true,
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().testTag(buttonTag)
            )
        }
    }
}
