package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VortixSettings
import com.example.data.remote.LanRemoteSetupServer
import com.example.data.remote.TraktDeviceCode
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TraktIntegrationCard(
    settings: VortixSettings,
    traktDeviceCode: TraktDeviceCode?,
    isTraktSyncing: Boolean,
    traktStatusText: String,
    onSetTraktAutoScrobble: (Boolean) -> Unit,
    onStartTraktLogin: (String, String) -> Unit,
    onCancelTraktLogin: () -> Unit,
    onSyncTraktNow: () -> Unit,
    onDisconnectTrakt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val isTraktConnected = settings.traktAccessToken.isNotBlank()
    var clientIdDraft by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
    var clientSecretDraft by remember(settings.traktClientSecret) { mutableStateOf(settings.traktClientSecret) }
    var isEditingCredentials by remember { mutableStateOf(false) }

    SettingsSurfaceGroup(
        modifier = modifier.testTag("settings_trakt_panel")
    ) {
        // Card Header
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = tr("and_trakt_sync"),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            when {
                isTraktConnected -> SettingsStatusPill(
                    text = "Connected • @${settings.traktUsername.ifBlank { "Trakt" }}",
                    tint = DrmEmerald
                )
                clientIdDraft.isNotBlank() -> SettingsStatusPill(
                    text = "Key saved",
                    tint = DrmEmerald
                )
                else -> SettingsStatusPill(
                    text = "Optional",
                    tint = SettingsEyebrowColor,
                    showDot = false
                )
            }
        }

        SettingsRowDivider()

        if (isTraktConnected) {
            SettingsSwitchRow(
                title = tr("and_trakt_scrobble"),
                subtitle = tr("and_trakt_scrobble_desc"),
                checked = settings.traktAutoScrobble,
                onCheckedChange = onSetTraktAutoScrobble,
                testTag = "settings_trakt_scrobble_switch"
            )
            SettingsRowDivider()
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = if (isTraktSyncing) tr("and_syncing") else tr("and_sync_now"),
                        leadingIcon = Icons.Default.Sync,
                        primary = true,
                        compact = true,
                        enabled = !isTraktSyncing,
                        onClick = onSyncTraktNow,
                        modifier = Modifier.testTag("settings_trakt_sync_button")
                    )
                    VortixTvButton(
                        label = tr("and_disconnect"),
                        compact = true,
                        onClick = onDisconnectTrakt,
                        modifier = Modifier.testTag("settings_trakt_disconnect_button")
                    )
                    VortixTvButton(
                        label = if (isEditingCredentials) "Done" else "Edit key",
                        leadingIcon = Icons.Default.Edit,
                        compact = true,
                        onClick = { isEditingCredentials = !isEditingCredentials },
                        modifier = Modifier.testTag("settings_trakt_edit_key_button")
                    )
                }
                if (isEditingCredentials) {
                    SettingsTextField(
                        value = clientIdDraft,
                        onValueChange = { clientIdDraft = it },
                        label = tr("trakt_client_id_label"),
                        placeholder = "Required — Trakt app Client ID",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_id_input")
                    )
                    SettingsTextField(
                        value = clientSecretDraft,
                        onValueChange = { clientSecretDraft = it },
                        label = tr("and_trakt_client_secret"),
                        placeholder = "Optional — leave blank for PKCE apps",
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_secret_input")
                    )
                }
            }
        } else if (traktDeviceCode != null) {
            val traktQr = remember(traktDeviceCode.verificationUrl) {
                runCatching { LanRemoteSetupServer.encodeQrMatrix(traktDeviceCode.verificationUrl, 33) }.getOrNull()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                QrCodeBox(qrMatrix = traktQr, sizeDp = 112)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tr("and_activate_on", "url" to traktDeviceCode.verificationUrl),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = traktDeviceCode.userCode,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        ),
                        color = colors.accentGlow,
                        modifier = Modifier.testTag("settings_trakt_user_code")
                    )
                    VortixTvButton(
                        label = tr("btn_cancel"),
                        compact = true,
                        onClick = onCancelTraktLogin,
                        modifier = Modifier.testTag("settings_trakt_cancel_button")
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = tr("and_trakt_desc"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = SettingsEyebrowColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Always immediately clickable on Android TV (Secret optional for PKCE)
                    VortixTvButton(
                        label = tr("and_connect_trakt"),
                        leadingIcon = Icons.Default.Sync,
                        primary = true,
                        compact = true,
                        onClick = { onStartTraktLogin(clientIdDraft.trim(), clientSecretDraft.trim()) },
                        modifier = Modifier.testTag("settings_trakt_connect_button")
                    )
                    VortixTvButton(
                        label = if (isEditingCredentials) "Close editor" else "Edit key",
                        leadingIcon = Icons.Default.Edit,
                        compact = true,
                        onClick = { isEditingCredentials = !isEditingCredentials },
                        modifier = Modifier.testTag("settings_trakt_edit_key_button")
                    )
                }
                if (isEditingCredentials) {
                    SettingsTextField(
                        value = clientIdDraft,
                        onValueChange = { clientIdDraft = it },
                        label = tr("trakt_client_id_label"),
                        placeholder = "Required — Trakt app Client ID",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_id_input")
                    )
                    SettingsTextField(
                        value = clientSecretDraft,
                        onValueChange = { clientSecretDraft = it },
                        label = tr("and_trakt_client_secret"),
                        placeholder = "Optional — leave blank for PKCE apps",
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_secret_input")
                    )
                }
            }
        }

        if (traktStatusText.isNotBlank()) {
            Text(
                text = traktStatusText,
                style = VortixMonoStyle.copy(fontSize = 13.sp),
                color = colors.accentGlow,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .testTag("settings_trakt_status_text")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TmdbIntegrationCard(
    settings: VortixSettings,
    onSetTmdbApiKey: (String) -> Unit,
    onTestTmdbConnection: (String) -> Unit,
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var tmdbKeyDraft by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var isEditingKey by remember { mutableStateOf(false) }
    val hasKey = settings.tmdbApiKey.isNotBlank()

    SettingsSurfaceGroup(
        modifier = modifier.testTag("settings_tmdb_panel")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "TMDB",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            if (hasKey) {
                SettingsStatusPill(text = "Key saved", tint = DrmEmerald)
            } else {
                SettingsStatusPill(text = "Using Cinemeta", tint = SettingsEyebrowColor, showDot = false)
            }
        }

        SettingsRowDivider()

        SettingsSwitchRow(
            title = tr("and_auto_enrich_artwork"),
            subtitle = tr("and_auto_enrich_desc"),
            checked = settings.tmdbEnrichmentEnabled,
            onCheckedChange = onSetTmdbEnrichmentEnabled,
            testTag = "settings_tmdb_toggle"
        )

        SettingsRowDivider()

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VortixTvButton(
                    label = "Test TMDB",
                    leadingIcon = Icons.Default.Sync,
                    compact = true,
                    onClick = { onTestTmdbConnection(tmdbKeyDraft.trim()) },
                    modifier = Modifier.testTag("settings_tmdb_test_button")
                )
                VortixTvButton(
                    label = if (isEditingKey) "Close editor" else "Edit key",
                    leadingIcon = Icons.Default.Edit,
                    compact = true,
                    onClick = { isEditingKey = !isEditingKey },
                    modifier = Modifier.testTag("settings_tmdb_edit_key_button")
                )
            }

            if (isEditingKey) {
                SettingsTextField(
                    value = tmdbKeyDraft,
                    onValueChange = { tmdbKeyDraft = it },
                    label = tr("and_tmdb_key_ph"),
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = "TMDB v3 API key or v4 Read Token",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_tmdb_key_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = tr("and_save_key"),
                        primary = true,
                        compact = true,
                        onClick = {
                            onSetTmdbApiKey(tmdbKeyDraft.trim())
                            isEditingKey = false
                        },
                        modifier = Modifier.testTag("settings_tmdb_save_button")
                    )
                    if (tmdbKeyDraft.isNotBlank()) {
                        VortixTvButton(
                            label = "Clear",
                            compact = true,
                            onClick = {
                                tmdbKeyDraft = ""
                                onSetTmdbApiKey("")
                                isEditingKey = false
                            },
                            modifier = Modifier.testTag("settings_tmdb_clear_button")
                        )
                    }
                    VortixTvButton(
                        label = tr("btn_cancel"),
                        compact = true,
                        onClick = {
                            tmdbKeyDraft = settings.tmdbApiKey
                            isEditingKey = false
                        }
                    )
                }
            }
        }
    }
}
