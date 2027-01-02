package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StbModel
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.TraktDeviceCode
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import java.text.NumberFormat

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.sourcesSection(
    activeProfile: UserProfileEntity,
    providers: List<ProviderEntity>,
    onOpenProfileSwitcher: () -> Unit,
    onAddSource: () -> Unit,
    onOpenQrSetup: () -> Unit,
    onEditProvider: (ProviderEntity) -> Unit,
    onResyncProvider: (ProviderEntity) -> Unit,
    onDeleteProvider: (ProviderEntity) -> Unit
) {
    item(key = "active_profile") {
        SettingsSurfaceGroup {
            SettingsActionRow(
                title = tr("active_profile"),
                value = activeProfile.name,
                subtitle = if (activeProfile.isKidsMode) tr("and_kids_badge") else "",
                leadingIcon = Icons.Default.Person,
                onClick = onOpenProfileSwitcher,
                testTag = "settings_switch_profile"
            )
        }
    }
    item(key = "playlist_actions") {
        SettingsGroupHeader(title = tr("and_connected_playlists_n", "n" to providers.size))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VortixTvButton(
                label = tr("and_add_playlist"),
                leadingIcon = Icons.Default.Add,
                primary = true,
                compact = true,
                onClick = onAddSource,
                modifier = Modifier.testTag("settings_add_source")
            )
            VortixTvButton(
                label = tr("and_phone_qr_short"),
                leadingIcon = Icons.Default.QrCode2,
                compact = true,
                onClick = onOpenQrSetup,
                modifier = Modifier.testTag("settings_qr_setup")
            )
        }
        if (providers.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("and_no_playlists_connected"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("M3U, Xtream, Stalker", style = MaterialTheme.typography.bodyLarge, color = SettingsEyebrowColor)
            }
        }
    }
    items(providers, key = { it.id }) { provider ->
        PlaylistSummary(
            provider = provider,
            onEdit = { onEditProvider(provider) },
            onSync = { onResyncProvider(provider) },
            onDelete = { onDeleteProvider(provider) }
        )
    }
}

@Composable
private fun LibraryCount(label: String, count: Int, modifier: Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val number = remember(locale, count) { NumberFormat.getIntegerInstance(locale).format(count) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = number,
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            color = Color.White,
            maxLines = 1
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SettingsEyebrowColor)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistSummary(
    provider: ProviderEntity,
    onEdit: () -> Unit,
    onSync: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmRemoval by remember { mutableStateOf(false) }
    val format = when (provider.type) {
        ProviderType.M3U -> "M3U"
        ProviderType.XTREAM -> "Xtream"
        ProviderType.STALKER -> "Stalker"
    }
    SettingsSurfaceGroup(
        modifier = Modifier.padding(top = 16.dp),
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = provider.name,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(format, style = MaterialTheme.typography.bodyMedium, color = SettingsEyebrowColor)
            if (provider.accountStatus.isNotBlank()) {
                val active = provider.accountStatus.equals("active", ignoreCase = true)
                SettingsStatusPill(
                    text = if (active) tr("and_active") else provider.accountStatus,
                    tint = if (active) DrmEmerald else RatingGold,
                    modifier = Modifier.widthIn(max = 112.dp)
                )
            }
        }
        if (provider.expiryDate.isNotBlank() || provider.maxConnections.isNotBlank()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                if (provider.expiryDate.isNotBlank()) {
                    Text(tr("settings_expires", "date" to provider.expiryDate), color = SettingsEyebrowColor, style = MaterialTheme.typography.bodyMedium)
                }
                if (provider.maxConnections.isNotBlank()) {
                    Text(tr("settings_connections", "n" to provider.maxConnections), color = SettingsEyebrowColor, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryCount(tr("mode_live"), provider.channelCount, Modifier.weight(1f))
            LibraryCount(tr("mode_vod"), provider.vodCount, Modifier.weight(1f))
            LibraryCount(tr("mode_series"), provider.seriesCount, Modifier.weight(1f))
        }
        SettingsRowDivider(insetHorizontal = false)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VortixTvButton(
                label = tr("and_sync_now"), leadingIcon = Icons.Default.Refresh, compact = true,
                onClick = onSync, modifier = Modifier.testTag("sync_provider_" + provider.id)
            )
            VortixTvButton(
                label = tr("and_edit"), leadingIcon = Icons.Default.Edit, compact = true,
                onClick = onEdit, modifier = Modifier.testTag("edit_provider_" + provider.id)
            )
            VortixTvButton(
                label = tr("and_delete"), leadingIcon = Icons.Default.Delete, compact = true,
                onClick = { confirmRemoval = true }, modifier = Modifier.testTag("delete_provider_" + provider.id)
            )
        }
    }
    if (confirmRemoval) {
        val cancel = remember { FocusRequester() }
        AlertDialog(
            onDismissRequest = { confirmRemoval = false },
            containerColor = SettingsSurfaceBase,
            title = { Text(tr("settings_remove_playlist")) },
            text = { Text(provider.name) },
            confirmButton = {
                VortixTvButton(
                    label = tr("and_delete"),
                    onClick = { confirmRemoval = false; onDelete() },
                    modifier = Modifier.testTag("confirm_remove_playlist")
                )
            },
            dismissButton = {
                VortixTvButton(
                    label = tr("btn_cancel"),
                    onClick = { confirmRemoval = false },
                    modifier = Modifier.focusRequester(cancel).testTag("cancel_remove_playlist")
                )
                LaunchedEffect(cancel) { cancel.requestFocus() }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.connectedServicesSection(
    settings: VortixSettings,
    traktDeviceCode: TraktDeviceCode?,
    isTraktSyncing: Boolean,
    traktStatusText: String,
    onSetTraktAutoScrobble: (Boolean) -> Unit,
    onStartTraktLogin: (String, String) -> Unit,
    onCancelTraktLogin: () -> Unit,
    onSyncTraktNow: () -> Unit,
    onDisconnectTrakt: () -> Unit,
    onSetTmdbApiKey: (String) -> Unit,
    onTestTmdbConnection: (String) -> Unit,
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit
) {
    item(key = "sources_integrations") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 640.dp
            if (sideBySide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TraktIntegrationCard(
                        settings = settings,
                        traktDeviceCode = traktDeviceCode,
                        isTraktSyncing = isTraktSyncing,
                        traktStatusText = traktStatusText,
                        onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                        onStartTraktLogin = onStartTraktLogin,
                        onCancelTraktLogin = onCancelTraktLogin,
                        onSyncTraktNow = onSyncTraktNow,
                        onDisconnectTrakt = onDisconnectTrakt,
                        modifier = Modifier.weight(1f)
                    )
                    TmdbIntegrationCard(
                        settings = settings,
                        onSetTmdbApiKey = onSetTmdbApiKey,
                        onTestTmdbConnection = onTestTmdbConnection,
                        onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TraktIntegrationCard(
                        settings = settings,
                        traktDeviceCode = traktDeviceCode,
                        isTraktSyncing = isTraktSyncing,
                        traktStatusText = traktStatusText,
                        onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                        onStartTraktLogin = onStartTraktLogin,
                        onCancelTraktLogin = onCancelTraktLogin,
                        onSyncTraktNow = onSyncTraktNow,
                        onDisconnectTrakt = onDisconnectTrakt
                    )
                    TmdbIntegrationCard(
                        settings = settings,
                        onSetTmdbApiKey = onSetTmdbApiKey,
                        onTestTmdbConnection = onTestTmdbConnection,
                        onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditProviderDialog(
    provider: ProviderEntity,
    onDismiss: () -> Unit,
    onSave: (ProviderEntity, Boolean) -> Unit
) {
    val colors = LocalVortixColors.current
    var name by remember(provider.id) { mutableStateOf(provider.name) }
    var url by remember(provider.id) { mutableStateOf(provider.url) }
    var username by remember(provider.id) { mutableStateOf(provider.username) }
    var password by remember(provider.id) { mutableStateOf(provider.password) }
    var mac by remember(provider.id) { mutableStateOf(provider.macAddress) }
    var stbModel by remember(provider.id) { mutableStateOf(provider.stbModel) }
    var epgUrl by remember(provider.id) { mutableStateOf(provider.epgUrl) }
    var customUa by remember(provider.id) { mutableStateOf(provider.customUserAgent) }

    fun buildUpdated(): ProviderEntity = provider.copy(
        name = name.trim().ifBlank { provider.name },
        url = url.trim().ifBlank { provider.url },
        username = username.trim(),
        password = password.trim(),
        macAddress = mac.trim().uppercase(),
        stbModel = stbModel,
        epgUrl = epgUrl.trim(),
        customUserAgent = customUa.trim()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SettingsSurfaceBase,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("and_edit_playlist"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                SettingsStatusPill(provider.type.name, colors.accentGlow, showDot = false)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("edit_provider_dialog")
            ) {
                SettingsTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = tr("and_playlist_name"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_name")
                )
                SettingsTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = if (provider.type == ProviderType.M3U) tr("and_playlist_url_short") else tr("and_portal_url_short"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_url")
                )
                if (provider.type == ProviderType.XTREAM) {
                    SettingsTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = tr("username"),
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_username")
                    )
                    SettingsTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = tr("password"),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_password")
                    )
                }
                if (provider.type == ProviderType.STALKER) {
                    SettingsTextField(
                        value = mac,
                        onValueChange = { mac = it },
                        label = tr("and_mac_address"),
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_mac")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StbModel.entries.forEach { m ->
                            SettingsSegmentChip(
                                label = m.label,
                                selected = stbModel == m,
                                onClick = { stbModel = m }
                            )
                        }
                    }
                }
                SettingsTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = tr("custom_epg_url"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_epg")
                )
                SettingsTextField(
                    value = customUa,
                    onValueChange = { customUa = it },
                    label = tr("and_per_playlist_ua"),
                    placeholder = tr("ce_ua_ph"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_ua")
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VortixTvButton(
                    label = tr("and_save"),
                    compact = true,
                    onClick = { onSave(buildUpdated(), false) },
                    modifier = Modifier.testTag("edit_provider_save_button")
                )
                VortixTvButton(
                    label = tr("and_save_sync"),
                    leadingIcon = Icons.Default.Refresh,
                    primary = true,
                    compact = true,
                    onClick = { onSave(buildUpdated(), true) },
                    modifier = Modifier.testTag("edit_provider_save_sync_button")
                )
            }
        },
        dismissButton = {
            VortixTvButton(label = tr("btn_cancel"), compact = true, onClick = onDismiss)
        }
    )
}
