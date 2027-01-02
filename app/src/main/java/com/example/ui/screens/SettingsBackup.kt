package com.example.ui.screens

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VortixSettings
import com.example.data.remote.LanRemoteSetupServer
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatSafTreeUriDisplay(uriString: String): String {
    if (uriString.isBlank()) return "Internal App Storage"
    return runCatching {
        val uri = Uri.parse(uriString)
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: uri.lastPathSegment
            ?: uriString
        val decoded = Uri.decode(docId)
        when {
            decoded.startsWith("primary:", ignoreCase = true) ->
                "Internal Storage / ${decoded.substringAfter(':').ifBlank { "Root" }}"
            decoded.contains(':') -> {
                val vol = decoded.substringBefore(':')
                val rel = decoded.substringAfter(':').ifBlank { "Root" }
                "$vol / $rel"
            }
            else -> decoded
        }
    }.getOrDefault(uriString)
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.backupSection(
    settings: VortixSettings,
    offlineStorageMb: Float,
    dvrStorageMb: Float,
    isCloudSyncing: Boolean,
    cloudSyncStatusText: String,
    vtx1GeneratedCode: String,
    onGenerateVtx1SyncCode: () -> Unit,
    onImportVtx1SyncCode: (String) -> Unit,
    onScanVtx1QrCamera: () -> Unit,
    onImportVtx1QrImage: () -> Unit,
    onSaveNasShareConfig: (String, String, String, Boolean, Boolean) -> Unit,
    onTestNasShareConnection: (String, String, String) -> Unit,
    onUploadBackupToNasNow: (String, String, String) -> Unit,
    nasStatusText: String,
    onShowStatus: (String) -> Unit,
    onTriggerExport: () -> Unit,
    onTriggerImport: () -> Unit,
    onSetWebDavAutoSync: (Boolean) -> Unit,
    onTestWebDavConnection: (String, String, String) -> Unit,
    onPushCloudSync: (String, String, String) -> Unit,
    onPullCloudSync: (String, String, String) -> Unit
) {
    item(key = "backup_storage") {
        SettingsGroupHeader(title = tr("and_on_device_storage"), isFirst = true)
        SettingsSurfaceGroup {
            SettingsKeyValueRow(
                keyText = tr("and_offline_downloads"),
                valueText = String.format(Locale.US, "%.1f MB", offlineStorageMb),
                monoValue = true
            )
            SettingsRowDivider()
            SettingsKeyValueRow(
                keyText = tr("and_dvr_recordings"),
                valueText = String.format(Locale.US, "%.1f MB", dvrStorageMb),
                monoValue = true
            )
        }
    }

    item(key = "backup_local_json") {
        SettingsGroupHeader(title = tr("and_set_backup_restore"))
        SettingsSurfaceGroup {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = tr("and_backup_desc"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = tr("and_export_json"),
                        leadingIcon = Icons.Default.Backup,
                        primary = true,
                        compact = true,
                        onClick = onTriggerExport,
                        modifier = Modifier.testTag("export_backup_button")
                    )
                    VortixTvButton(
                        label = tr("and_restore_json"),
                        leadingIcon = Icons.Default.Restore,
                        compact = true,
                        onClick = onTriggerImport,
                        modifier = Modifier.testTag("import_backup_button")
                    )
                }
            }
        }
    }

    item(key = "backup_vtx1_sync") {
        val context = LocalContext.current
        val colors = LocalVortixColors.current
        var showImportEditor by remember { mutableStateOf(false) }
        var importCodeDraft by remember { mutableStateOf("") }

        SettingsGroupHeader(
            title = tr("and_vtx1_sync_title"),
            subtitle = tr("and_vtx1_sync_desc")
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_vtx1_sync_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = "Create sync code",
                        leadingIcon = Icons.Default.QrCode2,
                        primary = true,
                        compact = true,
                        onClick = onGenerateVtx1SyncCode,
                        modifier = Modifier.testTag("settings_generate_vtx1_button")
                    )
                    if (vtx1GeneratedCode.isNotBlank()) {
                        VortixTvButton(
                            label = "Copy Code",
                            leadingIcon = Icons.Default.Code,
                            compact = true,
                            onClick = {
                                val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("VortixTV VTX1 Sync Code", vtx1GeneratedCode))
                                onShowStatus("Copied VTX1 sync code to clipboard")
                            },
                            modifier = Modifier.testTag("settings_copy_vtx1_button")
                        )
                    }
                    VortixTvButton(
                        label = if (showImportEditor) "Hide Import" else "Import VTX1 Code",
                        leadingIcon = Icons.Default.Restore,
                        compact = true,
                        onClick = { showImportEditor = !showImportEditor },
                        modifier = Modifier.testTag("settings_toggle_import_vtx1_button")
                    )
                    VortixTvButton(
                        label = "Scan VTX1 QR",
                        leadingIcon = Icons.Default.QrCode2,
                        compact = true,
                        onClick = onScanVtx1QrCamera,
                        modifier = Modifier.testTag("settings_scan_vtx1_qr_button")
                    )
                    VortixTvButton(
                        label = "Import QR Image",
                        leadingIcon = Icons.Default.FolderOpen,
                        compact = true,
                        onClick = onImportVtx1QrImage,
                        modifier = Modifier.testTag("settings_import_vtx1_qr_image_button")
                    )
                }

                if (vtx1GeneratedCode.isNotBlank()) {
                    val vtx1Qr = remember(vtx1GeneratedCode) {
                        if (vtx1GeneratedCode.length <= 2400) {
                            runCatching { LanRemoteSetupServer.encodeQrMatrix(vtx1GeneratedCode, 45) }.getOrNull()
                        } else null
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 420.dp && vtx1Qr != null
                        if (sideBySide) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                QrCodeBox(qrMatrix = vtx1Qr, sizeDp = 136)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Scan from VortixTV on Phone, Windows, or Tizen",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SettingsInputBg)
                                            .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = vtx1GeneratedCode,
                                            style = VortixMonoStyle.copy(fontSize = 11.sp),
                                            color = colors.accentGlow,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("settings_vtx1_code_preview")
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (vtx1Qr != null) {
                                    QrCodeBox(qrMatrix = vtx1Qr, sizeDp = 136)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SettingsInputBg)
                                        .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = vtx1GeneratedCode,
                                        style = VortixMonoStyle.copy(fontSize = 11.sp),
                                        color = colors.accentGlow,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("settings_vtx1_code_preview")
                                    )
                                }
                            }
                        }
                    }
                }

                if (showImportEditor) {
                    SettingsRowDivider()
                    SettingsTextField(
                        value = importCodeDraft,
                        onValueChange = { importCodeDraft = it },
                        label = "Paste sync code",
                        placeholder = "VTX1:eJz...",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_import_vtx1_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VortixTvButton(
                            label = "Import",
                            leadingIcon = Icons.Default.Check,
                            primary = true,
                            compact = true,
                            enabled = importCodeDraft.isNotBlank(),
                            onClick = {
                                onImportVtx1SyncCode(importCodeDraft)
                                importCodeDraft = ""
                                showImportEditor = false
                            },
                            modifier = Modifier.testTag("settings_submit_vtx1_button")
                        )
                    }
                }
            }
        }
    }

    item(key = "backup_nas_share") {
        val colors = LocalVortixColors.current
        var showNasEditor by remember { mutableStateOf(false) }
        var nasUrlDraft by remember(settings.nasShareUrl) { mutableStateOf(settings.nasShareUrl) }
        var nasUserDraft by remember(settings.nasShareUsername) { mutableStateOf(settings.nasShareUsername) }
        var nasPassDraft by remember(settings.nasSharePassword) { mutableStateOf(settings.nasSharePassword) }

        SettingsGroupHeader(
            title = tr("and_nas_share_title"),
            subtitle = "Save recordings and backups on your network drive",
            trailing = if (settings.nasShareUrl.isNotBlank()) {
                { SettingsStatusPill("Configured", DrmEmerald) }
            } else null
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_nas_share_panel")) {
            SettingsSwitchRow(
                title = tr("and_nas_auto_dvr"),
                subtitle = "Copy finished .ts recordings to VortixTV-DVR/ on your NAS share",
                checked = settings.nasAutoUploadDvr,
                onCheckedChange = { enabled ->
                    onSaveNasShareConfig(
                        nasUrlDraft.trim(),
                        nasUserDraft.trim(),
                        nasPassDraft,
                        enabled,
                        settings.nasAutoUploadBackup
                    )
                },
                testTag = "settings_nas_auto_dvr_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_nas_auto_backup"),
                subtitle = "Copy backups to the same network drive",
                checked = settings.nasAutoUploadBackup,
                onCheckedChange = { enabled ->
                    onSaveNasShareConfig(
                        nasUrlDraft.trim(),
                        nasUserDraft.trim(),
                        nasPassDraft,
                        settings.nasAutoUploadDvr,
                        enabled
                    )
                },
                testTag = "settings_nas_auto_backup_switch"
            )
            SettingsRowDivider()
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (settings.nasShareUrl.isNotBlank() && !showNasEditor) {
                    Text(
                        text = settings.nasShareUrl,
                        style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                        color = colors.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = if (showNasEditor) "Done Editing" else if (settings.nasShareUrl.isBlank()) "Configure NAS Share" else "Edit NAS Share",
                        leadingIcon = Icons.Default.Edit,
                        compact = true,
                        onClick = { showNasEditor = !showNasEditor },
                        modifier = Modifier.testTag("settings_nas_edit_button")
                    )
                    VortixTvButton(
                        label = "Test Share",
                        leadingIcon = Icons.Default.Sync,
                        compact = true,
                        enabled = nasUrlDraft.isNotBlank(),
                        onClick = { onTestNasShareConnection(nasUrlDraft.trim(), nasUserDraft.trim(), nasPassDraft) },
                        modifier = Modifier.testTag("settings_nas_test_button")
                    )
                    VortixTvButton(
                        label = "Upload backup",
                        leadingIcon = Icons.Default.CloudUpload,
                        primary = true,
                        compact = true,
                        enabled = nasUrlDraft.isNotBlank(),
                        onClick = { onUploadBackupToNasNow(nasUrlDraft.trim(), nasUserDraft.trim(), nasPassDraft) },
                        modifier = Modifier.testTag("settings_nas_upload_backup_button")
                    )
                }

                if (showNasEditor) {
                    SettingsTextField(
                        value = nasUrlDraft,
                        onValueChange = { nasUrlDraft = it },
                        label = "WebDAV or HTTP address",
                        placeholder = "http://192.168.1.50:5005/VortixTV/",
                        modifier = Modifier.fillMaxWidth().testTag("settings_nas_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        SettingsTextField(
                            value = nasUserDraft,
                            onValueChange = { nasUserDraft = it },
                            label = tr("username"),
                            modifier = Modifier.weight(1f).testTag("settings_nas_user_input")
                        )
                        SettingsTextField(
                            value = nasPassDraft,
                            onValueChange = { nasPassDraft = it },
                            label = tr("password"),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.weight(1f).testTag("settings_nas_pass_input")
                        )
                    }
                    VortixTvButton(
                        label = "Save NAS Share",
                        leadingIcon = Icons.Default.Check,
                        primary = true,
                        compact = true,
                        onClick = {
                            onSaveNasShareConfig(
                                nasUrlDraft.trim(),
                                nasUserDraft.trim(),
                                nasPassDraft,
                                settings.nasAutoUploadDvr,
                                settings.nasAutoUploadBackup
                            )
                            showNasEditor = false
                        },
                        modifier = Modifier.testTag("settings_nas_save_button")
                    )
                }

                if (nasStatusText.isNotBlank()) {
                    Text(
                        text = nasStatusText,
                        style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                        color = colors.accentGlow,
                        modifier = Modifier.testTag("settings_nas_status_text")
                    )
                }
            }
        }
    }

    item(key = "backup_webdav") {
        val colors = LocalVortixColors.current
        var urlDraft by remember(settings.webdavUrl) { mutableStateOf(settings.webdavUrl) }
        var userDraft by remember(settings.webdavUsername) { mutableStateOf(settings.webdavUsername) }
        var passDraft by remember(settings.webdavPassword) { mutableStateOf(settings.webdavPassword) }
        val lastSyncFormatted = remember(settings.webdavLastSyncMs, settings.use24HourClock) {
            if (settings.webdavLastSyncMs > 0L) {
                val pattern = if (settings.use24HourClock) "MMM d, yyyy • HH:mm" else "MMM d, yyyy • h:mm a"
                SimpleDateFormat(pattern, Locale.getDefault()).format(Date(settings.webdavLastSyncMs))
            } else ""
        }

        SettingsGroupHeader(
            title = tr("and_cloud_sync_title"),
            subtitle = tr("and_cloud_sync_desc"),
            trailing = if (settings.webdavUrl.isNotBlank()) {
                { SettingsStatusPill(tr("status_configured"), DrmEmerald) }
            } else null
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_webdav_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SettingsTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = tr("and_webdav_url"),
                    placeholder = "https://cloud.example.com/dav/VortixTV/",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_webdav_url_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsTextField(
                        value = userDraft,
                        onValueChange = { userDraft = it },
                        label = tr("username"),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_webdav_user_input")
                    )
                    SettingsTextField(
                        value = passDraft,
                        onValueChange = { passDraft = it },
                        label = tr("password"),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_webdav_pass_input")
                    )
                }
            }

            SettingsRowDivider()

            SettingsSwitchRow(
                title = tr("and_auto_sync_launch"),
                checked = settings.webdavAutoSyncEnabled,
                onCheckedChange = onSetWebDavAutoSync,
                testTag = "settings_webdav_autosync_switch"
            )

            SettingsRowDivider()

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = tr("btn_test_connection"),
                        leadingIcon = Icons.Default.Sync,
                        compact = true,
                        enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                        onClick = { onTestWebDavConnection(urlDraft.trim(), userDraft.trim(), passDraft) },
                        modifier = Modifier.testTag("settings_webdav_test_button")
                    )
                    VortixTvButton(
                        label = tr("and_push_backup"),
                        leadingIcon = Icons.Default.CloudUpload,
                        primary = true,
                        compact = true,
                        enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                        onClick = { onPushCloudSync(urlDraft.trim(), userDraft.trim(), passDraft) },
                        modifier = Modifier.testTag("settings_webdav_push_button")
                    )
                    VortixTvButton(
                        label = tr("and_pull_restore"),
                        leadingIcon = Icons.Default.CloudDownload,
                        compact = true,
                        enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                        onClick = { onPullCloudSync(urlDraft.trim(), userDraft.trim(), passDraft) },
                        modifier = Modifier.testTag("settings_webdav_pull_button")
                    )
                }

                if (isCloudSyncing || cloudSyncStatusText.isNotBlank() || lastSyncFormatted.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isCloudSyncing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.accentGlow,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = cloudSyncStatusText.ifBlank { tr("and_syncing_webdav") },
                                    style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                                    color = colors.accentGlow,
                                    modifier = Modifier.testTag("settings_webdav_status_text")
                                )
                            }
                        } else if (cloudSyncStatusText.isNotBlank()) {
                            Text(
                                text = cloudSyncStatusText,
                                style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                                color = colors.accentGlow,
                                modifier = Modifier.testTag("settings_webdav_status_text")
                            )
                        }
                        if (lastSyncFormatted.isNotBlank()) {
                            Text(
                                text = tr("and_last_synced", "time" to lastSyncFormatted),
                                style = VortixMonoStyle.copy(fontSize = 11.sp),
                                color = SettingsEyebrowColor,
                                modifier = Modifier.testTag("settings_webdav_last_sync_text")
                            )
                        }
                    }
                }
            }
        }
    }
}
