package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.SettingsRemote
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PreferencesRepository
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.CustomGroupEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.ExternalPlayerMode
import com.example.data.model.LiveSortMode
import com.example.data.model.ProviderEntity
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.StartupBehavior
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SubtitleFontFamily
import com.example.data.model.SubtitlePosition
import com.example.data.model.SurfaceStyle
import com.example.data.model.TvGuideActionTarget
import com.example.data.model.TvGuideButtonKey
import com.example.data.model.TvGuideKeyBindings
import com.example.data.model.UserAgentPreset
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.AppUpdateState
import com.example.data.remote.SpeedDiagnosticReport
import com.example.data.remote.TraktDeviceCode
import com.example.data.remote.UpdateStage
import com.example.data.util.QrBitmapDecoder
import com.example.i18n.VortixI18n
import com.example.i18n.VortixI18nState
import com.example.i18n.tr
import com.example.player.DeviceDrmCapabilities
import com.example.ui.components.ParentalPinDialog
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import kotlinx.coroutines.launch

private enum class PinVerifyAction { CHANGE_PIN, DISABLE_LOCK }

private enum class SettingsSection(val labelKey: String, val icon: ImageVector, val startsGroup: Boolean = false) {
    SOURCES("and_set_playlists_profiles", Icons.AutoMirrored.Outlined.PlaylistPlay),
    PLAYBACK("settings_cat_playback", Icons.Outlined.PlayCircle),
    EPG("and_tv_guide", Icons.Outlined.LiveTv),
    SUBTITLES("settings_cat_subtitles", Icons.Outlined.ClosedCaption),
    REMOTE("and_set_remote_osd", Icons.Outlined.SettingsRemote),
    PARENTAL("and_set_parental_groups", Icons.Outlined.Lock),
    APPEARANCE("settings_cat_appearance", Icons.Outlined.Palette, startsGroup = true),
    LANGUAGE("settings_cat_language", Icons.Outlined.Language),
    STARTUP("and_set_startup_sync", Icons.Outlined.PowerSettingsNew),
    SERVICES("settings_services", Icons.Outlined.Link),
    BACKUP("and_set_backup_restore", Icons.Outlined.Storage, startsGroup = true),
    UPDATES("and_set_updates", Icons.Outlined.SystemUpdate),
    ABOUT("settings_cat_about", Icons.Outlined.Info)
}

@Composable
fun SettingsScreen(
    settings: VortixSettings,
    activeProfile: UserProfileEntity,
    providers: List<ProviderEntity>,
    categories: List<CategoryEntity>,
    hiddenChannels: List<StreamItemEntity> = emptyList(),
    offlineStorageMb: Float,
    dvrStorageMb: Float,
    drmCapabilities: DeviceDrmCapabilities,
    appUpdateState: AppUpdateState = AppUpdateState(),
    traktDeviceCode: TraktDeviceCode? = null,
    isTraktSyncing: Boolean = false,
    traktStatusText: String = "",
    onAddSource: () -> Unit,
    onOpenQrSetup: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onUpdateProvider: (ProviderEntity, Boolean) -> Unit = { _, _ -> },
    onResyncProvider: (ProviderEntity) -> Unit,
    onDeleteProvider: (ProviderEntity) -> Unit,
    onSetStartupBehavior: (StartupBehavior) -> Unit = {},
    onSetAutoStartOnBoot: (Boolean) -> Unit = {},
    onSetSyncPlaylistsOnStartup: (Boolean) -> Unit = {},
    onSetPreferredAudioLanguage: (String) -> Unit = {},
    onSetPreferredSubtitleLanguage: (String) -> Unit = {},
    onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    onSetAutoRotatePlayerLandscape: (Boolean) -> Unit = {},
    onSetAudioSyncOffsetMs: (Long) -> Unit = {},
    onSetTimeshiftBufferMinutes: (Int) -> Unit = {},
    onSetTraktAutoScrobble: (Boolean) -> Unit = {},
    onStartTraktLogin: (String, String) -> Unit = { _, _ -> },
    onCancelTraktLogin: () -> Unit = {},
    onSyncTraktNow: () -> Unit = {},
    onDisconnectTrakt: () -> Unit = {},
    onSetTmdbApiKey: (String) -> Unit = {},
    onTestTmdbConnection: (String) -> Unit = {},
    onTestOnlineSubtitles: (freeEnabled: Boolean, openSubtitlesApiKey: String) -> Unit = { _, _ -> },
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit = {},
    onSyncTvHomeChannels: () -> Unit = {},
    onUnhideChannel: (StreamItemEntity) -> Unit = {},
    onUnhideAllChannels: () -> Unit = {},
    onSetAccentTheme: (AccentTheme) -> Unit,
    onSetSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetBufferProfile: (BufferProfile) -> Unit,
    onSetPreferredStreamFormat: (StreamOutputFormat) -> Unit,
    onSetUserAgentPreset: (UserAgentPreset) -> Unit,
    onSetDefaultAspectMode: (String) -> Unit,
    onSetAutoReconnect: (Boolean) -> Unit,
    onSetZapDebounce: (Int) -> Unit,
    onSetOsdTimeoutSeconds: (Int) -> Unit,
    onSetShowChannelNumbers: (Boolean) -> Unit,
    onSetShowEpgPreview: (Boolean) -> Unit,
    onSetHideSeparatorChannels: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetShowPlayerClock: (Boolean) -> Unit,
    onSetConfirmBackToExit: (Boolean) -> Unit,
    onSetEpgOffsetMinutes: (Int) -> Unit,
    onSetEpgUpdateHours: (Int) -> Unit,
    onRefreshAllEpg: () -> Unit,
    onClearEpgCache: () -> Unit,
    onSetPreferHardwareDecoding: (Boolean) -> Unit,
    onSetAutoFrameRate: (Boolean) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetSkipIntroSeconds: (Int) -> Unit,
    onSetOledIdleMinutes: (Int) -> Unit,
    onSetSubtitleEncoding: (SubtitleEncoding) -> Unit,
    onSetSubtitleFontSize: (Int) -> Unit,
    onSetSubtitleOffsetMs: (Long) -> Unit,
    onSetSubtitleBgOpacity: (Float) -> Unit,
    onSetParentalPin: (String, Boolean) -> Unit,
    onToggleCatPin: (CategoryEntity) -> Unit,
    onToggleCatHide: (CategoryEntity) -> Unit,
    onToggleCatLock: (CategoryEntity) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onLaunchOledScreensaver: () -> Unit,
    onProbeHardwareDrm: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onDownloadAndInstallUpdate: () -> Unit = {},
    onInstallDownloadedUpdate: () -> Unit = {},
    onOpenUnknownSourcesSettings: () -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    epgSources: List<EpgSourceEntity> = emptyList(),
    isCloudSyncing: Boolean = false,
    cloudSyncStatusText: String = "",
    onSetMinimizeToMiniPlayerOnBack: (Boolean) -> Unit = {},
    onSetRemoteKeyBinding: (RemoteButtonKey, RemoteActionTarget) -> Unit = { _, _ -> },
    onResetRemoteKeyBindings: () -> Unit = {},
    onAddEpgSource: (String, String) -> Unit = { _, _ -> },
    onToggleEpgSourceEnabled: (EpgSourceEntity) -> Unit = {},
    onMoveEpgSourcePriority: (EpgSourceEntity, Boolean) -> Unit = { _, _ -> },
    onRefreshEpgSource: (EpgSourceEntity) -> Unit = {},
    onDeleteEpgSource: (EpgSourceEntity) -> Unit = {},
    onSetWebDavAutoSync: (Boolean) -> Unit = {},
    onTestWebDavConnection: (String, String, String) -> Unit = { _, _, _ -> },
    onPushCloudSync: (String, String, String) -> Unit = { _, _, _ -> },
    onPullCloudSync: (String, String, String) -> Unit = { _, _, _ -> },
    i18nState: VortixI18nState = VortixI18n.state.value,
    onSetAppLanguage: (String) -> Unit = {},
    customGroups: List<CustomGroupEntity> = emptyList(),
    onSetFocusHighlightColorHex: (Long) -> Unit = {},
    onSetUiFontScale: (Float) -> Unit = {},
    onSetOverlayTransparency: (Float) -> Unit = {},
    onSetSidebarOrderCsv: (String) -> Unit = {},
    onSetShowAllPlaylistsCategory: (Boolean) -> Unit = {},
    onSetShowFavoritesCategory: (Boolean) -> Unit = {},
    onSetShowAllChannelsCategory: (Boolean) -> Unit = {},
    onSetGroupsSortMode: (LiveSortMode) -> Unit = {},
    onSetChannelsSortMode: (LiveSortMode) -> Unit = {},
    onSetChannelNameEditorEnabled: (Boolean) -> Unit = {},
    onSetChannelPrefixesToRemove: (String) -> Unit = {},
    onSetChannelSuffixesToRemove: (String) -> Unit = {},
    onSetUpdateEpgOnPlaylistChange: (Boolean) -> Unit = {},
    onSetRecentChannelsCount: (Int) -> Unit = {},
    onSetHistoryRetentionDays: (Int) -> Unit = {},
    onSetHistoryMinWatchSeconds: (Int) -> Unit = {},
    onSetAudioPassthroughEnabled: (Boolean) -> Unit = {},
    onSetExternalPlayerMode: (ExternalPlayerMode) -> Unit = {},
    onSetDvrFolderTreeUri: (String) -> Unit = {},
    onSetDvrStartPaddingMinutes: (Int) -> Unit = {},
    onSetDvrEndPaddingMinutes: (Int) -> Unit = {},
    onSetRequirePinForSettings: (Boolean) -> Unit = {},
    onSetRequirePinForChannelOptions: (Boolean) -> Unit = {},
    onToggleCustomGroupHidden: (CustomGroupEntity) -> Unit = {},
    onToggleCustomGroupLocked: (CustomGroupEntity) -> Unit = {},
    onDeleteCustomGroup: (Long) -> Unit = {},
    onReorderCategory: (CategoryEntity, Boolean) -> Unit = { _, _ -> },
    onReorderCustomGroup: (CustomGroupEntity, Boolean) -> Unit = { _, _ -> },
    onSetTvGuideKeyBinding: (TvGuideButtonKey, TvGuideActionTarget) -> Unit = { _, _ -> },
    onResetTvGuideKeyBindings: () -> Unit = {},
    speedDiagnosticReport: SpeedDiagnosticReport? = null,
    isRunningSpeedTest: Boolean = false,
    onRunSpeedDiagnostics: () -> Unit = {},
    onApplyRecommendedBuffer: () -> Unit = {},
    onBulkSetCategoriesHidden: (List<Long>, Boolean, String) -> Unit = { _, _, _ -> },
    vtx1GeneratedCode: String = "",
    onGenerateVtx1SyncCode: () -> Unit = {},
    onImportVtx1SyncCode: (String) -> Unit = {},
    onSetNonSeamlessAutoFrameRate: (Boolean) -> Unit = {},
    onSetAutoTuneReminders: (Boolean) -> Unit = {},
    onSetLowRamMode: (Boolean) -> Unit = {},
    onSaveNasShareConfig: (url: String, user: String, pass: String, autoDvr: Boolean, autoBackup: Boolean) -> Unit = { _, _, _, _, _ -> },
    onTestNasShareConnection: (url: String, user: String, pass: String) -> Unit = { _, _, _ -> },
    onUploadBackupToNasNow: (url: String, user: String, pass: String) -> Unit = { _, _, _ -> },
    nasStatusText: String = "",
    onExportDebugReport: (Uri) -> Unit = {},
    onShowStatus: (String) -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    var activeSection by rememberSaveable { mutableStateOf(SettingsSection.SOURCES) }
    val detailFocus = remember { FocusRequester() }
    val sectionFocus = remember { SettingsSection.entries.associateWith { FocusRequester() } }
    var enterSection by remember { mutableStateOf(false) }
    var inDetails by remember { mutableStateOf(false) }
    var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showPinSetup by remember { mutableStateOf(false) }
    var pendingPinVerifyAction by remember { mutableStateOf<PinVerifyAction?>(null) }
    var editingProvider by remember { mutableStateOf<ProviderEntity?>(null) }
    var pickingRemoteKey by remember { mutableStateOf<RemoteButtonKey?>(null) }
    var pickingTvGuideKey by remember { mutableStateOf<TvGuideButtonKey?>(null) }
    var showStartupBehaviorDrawer by remember { mutableStateOf(false) }

    val handleSetSubtitleFontFamily: (SubtitleFontFamily) -> Unit = { family ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitleFontFamily = family) } } }
    }
    val handleSetSubtitleTextColorHex: (Long) -> Unit = { colorHex ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitleTextColorHex = colorHex) } } }
    }
    val handleSetSubtitleEdgeStyle: (SubtitleEdgeStyle) -> Unit = { style ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitleEdgeStyle = style) } } }
    }
    val handleSetSubtitlePosition: (SubtitlePosition) -> Unit = { position ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitlePosition = position) } } }
    }
    val handleSetDualSubtitlesEnabled: (Boolean) -> Unit = { enabled ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(dualSubtitlesEnabled = enabled) } } }
    }
    val handleSetOnlineSubtitlesFreeEnabled: (Boolean) -> Unit = { enabled ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(onlineSubtitlesFreeEnabled = enabled) } } }
    }
    val handleSetOnlineSubtitlesAutoFetch: (Boolean) -> Unit = { enabled ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(onlineSubtitlesAutoFetch = enabled) } } }
    }
    val handleSetOpenSubtitlesApiKey: (String) -> Unit = { keyInput ->
        val clean = keyInput.trim()
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(openSubtitlesApiKey = clean) } } }
        onShowStatus(
            if (clean.isBlank()) "OpenSubtitles API key cleared"
            else "OpenSubtitles API key saved"
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    val dvrFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            onSetDvrFolderTreeUri(uri.toString())
            onShowStatus("DVR folder: ${formatSafTreeUriDisplay(uri.toString())}")
        }
    }

    val debugReportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> if (uri != null) onExportDebugReport(uri) }

    val qrCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            val decoded = QrBitmapDecoder.decodeFromBitmap(bmp)
            if (decoded != null) {
                onImportVtx1SyncCode(decoded)
            } else {
                onShowStatus("No QR code found in captured photo — hold steady & try again")
            }
        }
    }

    val qrImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val decoded = QrBitmapDecoder.decodeFromUri(context, uri)
            if (decoded != null) {
                onImportVtx1SyncCode(decoded)
            } else {
                onShowStatus("No VTX1 QR code detected in selected image")
            }
        }
    }

    val handleOpenPinSetup: () -> Unit = {
        if (settings.parentalPin.length == 4) {
            pendingPinVerifyAction = PinVerifyAction.CHANGE_PIN
        } else {
            showPinSetup = true
        }
    }

    val handleToggleParentalLock: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            if (settings.parentalPin.length != 4) showPinSetup = true
            else onSetParentalPin(settings.parentalPin, true)
        } else {
            if (settings.parentalPin.length == 4) pendingPinVerifyAction = PinVerifyAction.DISABLE_LOCK
            else onSetParentalPin(settings.parentalPin, false)
        }
    }

    val handlePickDvrFolder: () -> Unit = {
        runCatching { dvrFolderLauncher.launch(null) }
            .onFailure { onShowStatus("Folder picker unavailable on this device") }
    }

    val handleResetDvrFolder: () -> Unit = {
        if (settings.dvrFolderTreeUri.isNotBlank()) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.releasePersistableUriPermission(Uri.parse(settings.dvrFolderTreeUri), flags)
            }
        }
        onSetDvrFolderTreeUri("")
        onShowStatus("DVR folder reset to Internal App Storage")
    }

    if (showStartupBehaviorDrawer) {
        BackHandler { showStartupBehaviorDrawer = false }
    }

    var categorySearch by remember { mutableStateOf("") }

    val renderDetailPane: @Composable (Modifier) -> Unit = { paneModifier ->
        key(activeSection) {
            val detailListState = rememberLazyListState()
            Column(modifier = paneModifier) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp)
                ) {
                    Text(
                        text = tr(activeSection.labelKey),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                }
                LazyColumn(
                    state = detailListState,
                    contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .focusRequester(detailFocus)
                        .onFocusChanged { inDetails = it.hasFocus }
                        .focusGroup()
                ) {
                    when (activeSection) {
                        SettingsSection.SOURCES -> sourcesSection(
                            activeProfile = activeProfile,
                            providers = providers,
                            onOpenProfileSwitcher = onOpenProfileSwitcher,
                            onAddSource = onAddSource,
                            onOpenQrSetup = onOpenQrSetup,
                            onEditProvider = { editingProvider = it },
                            onResyncProvider = onResyncProvider,
                            onDeleteProvider = onDeleteProvider
                        )

                        SettingsSection.SERVICES -> connectedServicesSection(
                            settings = settings,
                            traktDeviceCode = traktDeviceCode,
                            isTraktSyncing = isTraktSyncing,
                            traktStatusText = traktStatusText,
                            onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                            onStartTraktLogin = onStartTraktLogin,
                            onCancelTraktLogin = onCancelTraktLogin,
                            onSyncTraktNow = onSyncTraktNow,
                            onDisconnectTrakt = onDisconnectTrakt,
                            onSetTmdbApiKey = onSetTmdbApiKey,
                            onTestTmdbConnection = onTestTmdbConnection,
                            onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled
                        )

                        SettingsSection.STARTUP -> startupSection(
                            settings = settings,
                            onOpenStartupDrawer = { showStartupBehaviorDrawer = true },
                            onSetAutoStartOnBoot = onSetAutoStartOnBoot,
                            onSetSyncPlaylistsOnStartup = onSetSyncPlaylistsOnStartup,
                            onSetEpgUpdateHours = onSetEpgUpdateHours,
                            onRefreshAllEpg = onRefreshAllEpg
                        )

                        SettingsSection.APPEARANCE -> appearanceSection(
                            settings = settings,
                            onSetSurfaceStyle = onSetSurfaceStyle,
                            onSetAccentTheme = onSetAccentTheme,
                            onSetFocusHighlightColorHex = onSetFocusHighlightColorHex,
                            onSetUiFontScale = onSetUiFontScale,
                            onSetOverlayTransparency = onSetOverlayTransparency,
                            onSetShowChannelNumbers = onSetShowChannelNumbers,
                            onSetShowEpgPreview = onSetShowEpgPreview,
                            onSetHideSeparatorChannels = onSetHideSeparatorChannels,
                            onSetUse24HourClock = onSetUse24HourClock,
                            onSetShowAllPlaylistsCategory = onSetShowAllPlaylistsCategory,
                            onSetShowFavoritesCategory = onSetShowFavoritesCategory,
                            onSetShowAllChannelsCategory = onSetShowAllChannelsCategory,
                            onSetGroupsSortMode = onSetGroupsSortMode,
                            onSetChannelsSortMode = onSetChannelsSortMode,
                            onSetChannelNameEditorEnabled = onSetChannelNameEditorEnabled,
                            onSetChannelPrefixesToRemove = onSetChannelPrefixesToRemove,
                            onSetChannelSuffixesToRemove = onSetChannelSuffixesToRemove,
                            onSetSidebarOrderCsv = onSetSidebarOrderCsv,
                            onSetOledIdleMinutes = onSetOledIdleMinutes,
                            onSetLowRamMode = onSetLowRamMode,
                            onLaunchOledScreensaver = onLaunchOledScreensaver,
                            onSyncTvHomeChannels = onSyncTvHomeChannels
                        )

                        SettingsSection.LANGUAGE -> languageSection(
                            i18nState = i18nState,
                            onSetAppLanguage = onSetAppLanguage
                        )

                        SettingsSection.PLAYBACK -> playbackSection(
                            settings = settings,
                            drmCapabilities = drmCapabilities,
                            speedDiagnosticReport = speedDiagnosticReport,
                            isRunningSpeedTest = isRunningSpeedTest,
                            onRunSpeedDiagnostics = onRunSpeedDiagnostics,
                            onApplyRecommendedBuffer = onApplyRecommendedBuffer,
                            onProbeHardwareDrm = onProbeHardwareDrm,
                            onSetPreferHardwareDecoding = onSetPreferHardwareDecoding,
                            onSetAudioPassthroughEnabled = onSetAudioPassthroughEnabled,
                            onSetAutoFrameRate = onSetAutoFrameRate,
                            onSetNonSeamlessAutoFrameRate = onSetNonSeamlessAutoFrameRate,
                            onSetAutoReconnect = onSetAutoReconnect,
                            onSetAutoPlayNext = onSetAutoPlayNext,
                            onSetAutoRotatePlayerLandscape = onSetAutoRotatePlayerLandscape,
                            onSetPreferredStreamFormat = onSetPreferredStreamFormat,
                            onSetBufferProfile = onSetBufferProfile,
                            onSetExternalPlayerMode = onSetExternalPlayerMode,
                            onSetTimeshiftBufferMinutes = onSetTimeshiftBufferMinutes,
                            onSetDefaultAspectMode = onSetDefaultAspectMode,
                            onSetUserAgentPreset = onSetUserAgentPreset,
                            onSetPreferredAudioLanguage = onSetPreferredAudioLanguage,
                            onSetAudioSyncOffsetMs = onSetAudioSyncOffsetMs,
                            onSetSkipIntroSeconds = onSetSkipIntroSeconds,
                            onPickDvrFolder = handlePickDvrFolder,
                            onResetDvrFolder = handleResetDvrFolder,
                            onSetDvrStartPaddingMinutes = onSetDvrStartPaddingMinutes,
                            onSetDvrEndPaddingMinutes = onSetDvrEndPaddingMinutes
                        )

                        SettingsSection.EPG -> epgSection(
                            settings = settings,
                            epgSources = epgSources,
                            onSetEpgUpdateHours = onSetEpgUpdateHours,
                            onSetUpdateEpgOnPlaylistChange = onSetUpdateEpgOnPlaylistChange,
                            onSetEpgOffsetMinutes = onSetEpgOffsetMinutes,
                            onSetAutoTuneReminders = onSetAutoTuneReminders,
                            onRefreshAllEpg = onRefreshAllEpg,
                            onClearEpgCache = onClearEpgCache,
                            onAddEpgSource = onAddEpgSource,
                            onMoveEpgSourcePriority = onMoveEpgSourcePriority,
                            onToggleEpgSourceEnabled = onToggleEpgSourceEnabled,
                            onRefreshEpgSource = onRefreshEpgSource,
                            onDeleteEpgSource = onDeleteEpgSource,
                            onSetRecentChannelsCount = onSetRecentChannelsCount,
                            onSetHistoryRetentionDays = onSetHistoryRetentionDays,
                            onSetHistoryMinWatchSeconds = onSetHistoryMinWatchSeconds
                        )

                        SettingsSection.REMOTE -> remoteSection(
                            settings = settings,
                            onSetZapDebounce = onSetZapDebounce,
                            onSetOsdTimeoutSeconds = onSetOsdTimeoutSeconds,
                            onSetShowPlayerClock = onSetShowPlayerClock,
                            onSetConfirmBackToExit = onSetConfirmBackToExit,
                            onSetMinimizeToMiniPlayerOnBack = onSetMinimizeToMiniPlayerOnBack,
                            onPickRemoteKey = { pickingRemoteKey = it },
                            onResetRemoteKeyBindings = onResetRemoteKeyBindings,
                            onPickTvGuideKey = { pickingTvGuideKey = it },
                            onResetTvGuideKeyBindings = onResetTvGuideKeyBindings
                        )

                        SettingsSection.SUBTITLES -> subtitlesSection(
                            settings = settings,
                            activeSubTab = activeSubTab,
                            onSelectSubTab = { activeSubTab = it },
                            onSetPreferredSubtitleLanguage = onSetPreferredSubtitleLanguage,
                            onSetSubtitleEncoding = onSetSubtitleEncoding,
                            onSetSubtitleFontSize = onSetSubtitleFontSize,
                            onSetSubtitleBgOpacity = onSetSubtitleBgOpacity,
                            onSetSubtitleOffsetMs = onSetSubtitleOffsetMs,
                            onSetSubtitleFontFamily = handleSetSubtitleFontFamily,
                            onSetSubtitleTextColorHex = handleSetSubtitleTextColorHex,
                            onSetSubtitleEdgeStyle = handleSetSubtitleEdgeStyle,
                            onSetSubtitlePosition = handleSetSubtitlePosition,
                            onSetDualSubtitlesEnabled = handleSetDualSubtitlesEnabled,
                            onSetOnlineSubtitlesFreeEnabled = handleSetOnlineSubtitlesFreeEnabled,
                            onSetOnlineSubtitlesAutoFetch = handleSetOnlineSubtitlesAutoFetch,
                            onSetOpenSubtitlesApiKey = handleSetOpenSubtitlesApiKey,
                            onTestOnlineSubtitles = onTestOnlineSubtitles
                        )

                        SettingsSection.PARENTAL -> parentalSection(
                            settings = settings,
                            categories = categories,
                            customGroups = customGroups,
                            hiddenChannels = hiddenChannels,
                            categorySearch = categorySearch,
                            onCategorySearchChange = { categorySearch = it },
                            onOpenPinSetup = handleOpenPinSetup,
                            onToggleParentalLock = handleToggleParentalLock,
                            onSetRequirePinForSettings = onSetRequirePinForSettings,
                            onSetRequirePinForChannelOptions = onSetRequirePinForChannelOptions,
                            onReorderCustomGroup = onReorderCustomGroup,
                            onToggleCustomGroupHidden = onToggleCustomGroupHidden,
                            onToggleCustomGroupLocked = onToggleCustomGroupLocked,
                            onDeleteCustomGroup = onDeleteCustomGroup,
                            onUnhideChannel = onUnhideChannel,
                            onUnhideAllChannels = onUnhideAllChannels,
                            onBulkSetCategoriesHidden = onBulkSetCategoriesHidden,
                            onReorderCategory = onReorderCategory,
                            onToggleCatPin = onToggleCatPin,
                            onToggleCatHide = onToggleCatHide,
                            onToggleCatLock = onToggleCatLock
                        )

                        SettingsSection.BACKUP -> backupSection(
                            settings = settings,
                            offlineStorageMb = offlineStorageMb,
                            dvrStorageMb = dvrStorageMb,
                            isCloudSyncing = isCloudSyncing,
                            cloudSyncStatusText = cloudSyncStatusText,
                            vtx1GeneratedCode = vtx1GeneratedCode,
                            onGenerateVtx1SyncCode = onGenerateVtx1SyncCode,
                            onImportVtx1SyncCode = onImportVtx1SyncCode,
                            onScanVtx1QrCamera = {
                                runCatching { qrCameraLauncher.launch(null) }.onFailure {
                                    onShowStatus("Camera unavailable on this device — use Import QR Image or Paste Code")
                                }
                            },
                            onImportVtx1QrImage = {
                                runCatching { qrImageLauncher.launch("image/*") }.onFailure {
                                    onShowStatus("Unable to open image picker")
                                }
                            },
                            onSaveNasShareConfig = onSaveNasShareConfig,
                            onTestNasShareConnection = onTestNasShareConnection,
                            onUploadBackupToNasNow = onUploadBackupToNasNow,
                            nasStatusText = nasStatusText,
                            onShowStatus = onShowStatus,
                            onTriggerExport = { exportLauncher.launch("vortixtv-backup.vortix.json") },
                            onTriggerImport = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            onSetWebDavAutoSync = onSetWebDavAutoSync,
                            onTestWebDavConnection = onTestWebDavConnection,
                            onPushCloudSync = onPushCloudSync,
                            onPullCloudSync = onPullCloudSync
                        )

                        SettingsSection.UPDATES -> updatesSection(
                            settings = settings,
                            appUpdateState = appUpdateState,
                            onCheckForUpdates = onCheckForUpdates,
                            onInstallDownloadedUpdate = onInstallDownloadedUpdate,
                            onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                            onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                            onOpenExternalUrl = onOpenExternalUrl,
                            onSetAutoCheckUpdates = onSetAutoCheckUpdates
                        )

                        SettingsSection.ABOUT -> aboutSection(
                            appUpdateState = appUpdateState,
                            onJumpToUpdates = {
                                activeSection = SettingsSection.UPDATES
                                onCheckForUpdates()
                            },
                            onExportDebugReport = {
                                debugReportLauncher.launch("vortixtv-debug-report.txt")
                            },
                            onOpenExternalUrl = onOpenExternalUrl
                        )
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= 704.dp

            if (isTwoPane) {
                val railWidth = if (maxWidth >= 800.dp) 244.dp else 212.dp
                BackHandler(enabled = inDetails && !showStartupBehaviorDrawer) {
                    sectionFocus.getValue(activeSection).requestFocus()
                }
                LaunchedEffect(enterSection, activeSection) {
                    if (enterSection) {
                        detailFocus.requestFocus()
                        enterSection = false
                    }
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    SettingsNavigationRail(
                        activeSection = activeSection,
                        hasUpdateAvailable = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE,
                        focusTargets = sectionFocus,
                        onSelect = { section, enter ->
                            activeSection = section
                            enterSection = enter
                        },
                        modifier = Modifier.width(railWidth).fillMaxHeight()
                    )
                    Box(Modifier.fillMaxHeight().width(1.dp).background(SettingsHairlineBorder))
                    renderDetailPane(
                        Modifier.weight(1f).fillMaxHeight().padding(start = 24.dp, end = 8.dp)
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = tr("settings_title"),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SettingsSection.entries) { section ->
                            val selected = activeSection == section
                            SettingsSegmentChip(
                                label = tr(section.labelKey),
                                selected = selected,
                                onClick = { activeSection = section },
                                modifier = Modifier.testTag("settings_section_${section.name}")
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(10.dp))
                    renderDetailPane(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Slide-over Drawer for Launch Screen on Startup
        AnimatedVisibility(
            visible = showStartupBehaviorDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showStartupBehaviorDrawer = false }
            )
        }

        AnimatedVisibility(
            visible = showStartupBehaviorDrawer,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            StartupBehaviorDrawer(
                selectedBehavior = settings.startupBehavior,
                onSelect = { chosen ->
                    onSetStartupBehavior(chosen)
                    showStartupBehaviorDrawer = false
                },
                onClose = { showStartupBehaviorDrawer = false }
            )
        }
    }

    // Modal Dialogs
    val verifyAction = pendingPinVerifyAction
    if (verifyAction != null) {
        ParentalPinDialog(
            title = "Verify Current PIN",
            subtitle = when (verifyAction) {
                PinVerifyAction.CHANGE_PIN -> "Enter your current 4-digit PIN to set a new PIN"
                PinVerifyAction.DISABLE_LOCK -> "Enter your current 4-digit PIN to disable Parental Lock"
            },
            expectedPin = settings.parentalPin,
            onDismiss = { pendingPinVerifyAction = null },
            onPinConfirmed = {
                pendingPinVerifyAction = null
                when (verifyAction) {
                    PinVerifyAction.CHANGE_PIN -> showPinSetup = true
                    PinVerifyAction.DISABLE_LOCK -> onSetParentalPin(settings.parentalPin, false)
                }
            }
        )
    }

    if (showPinSetup) {
        ParentalPinDialog(
            title = tr("and_set_4_digit_pin"),
            subtitle = "",
            expectedPin = null,
            onDismiss = { showPinSetup = false },
            onPinConfirmed = { pin ->
                onSetParentalPin(pin, true)
                showPinSetup = false
            }
        )
    }

    val provToEdit = editingProvider
    if (provToEdit != null) {
        EditProviderDialog(
            provider = provToEdit,
            onDismiss = { editingProvider = null },
            onSave = { updated, resync ->
                editingProvider = null
                onUpdateProvider(updated, resync)
            }
        )
    }

    val keyToBind = pickingRemoteKey
    if (keyToBind != null) {
        val currentBindings = remember(settings.remoteKeyBindingsJson) {
            RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
        }
        RemoteActionPickerDialog(
            key = keyToBind,
            activeTarget = RemoteKeyBindings.resolve(keyToBind, currentBindings),
            onDismiss = { pickingRemoteKey = null },
            onSelect = { chosen ->
                onSetRemoteKeyBinding(keyToBind, chosen)
                pickingRemoteKey = null
            }
        )
    }

    val guideKeyToBind = pickingTvGuideKey
    if (guideKeyToBind != null) {
        val currentGuideBindings = remember(settings.tvGuideKeyBindingsJson) {
            TvGuideKeyBindings.parse(settings.tvGuideKeyBindingsJson)
        }
        TvGuideActionPickerDialog(
            key = guideKeyToBind,
            activeTarget = TvGuideKeyBindings.resolve(guideKeyToBind, currentGuideBindings),
            onDismiss = { pickingTvGuideKey = null },
            onSelect = { chosen ->
                onSetTvGuideKeyBinding(guideKeyToBind, chosen)
                pickingTvGuideKey = null
            }
        )
    }
}


@Composable
private fun SettingsNavigationRail(
    activeSection: SettingsSection,
    hasUpdateAvailable: Boolean,
    focusTargets: Map<SettingsSection, FocusRequester>,
    onSelect: (SettingsSection, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val forward = if (LocalLayoutDirection.current == LayoutDirection.Rtl) Key.DirectionLeft else Key.DirectionRight
    val input = LocalInputModeManager.current
    BoxWithConstraints(modifier.padding(end = 16.dp)) {
        val rowHeight = if (maxHeight < 580.dp) 32.dp else 40.dp
        Column(modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                    tr("settings_title"),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White,
                    modifier = Modifier.padding(start = 12.dp).semantics { heading() }
                )
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).selectableGroup()) {
                SettingsSection.entries.forEach { section ->
                    if (section.startsGroup) {
                        HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = SettingsHairlineBorder)
                    }
                    val active = section == activeSection
                    var focused by remember { mutableStateOf(false) }
                    val ink = when {
                        focused -> settingsFocusedFg(colors.focusedBorder)
                        active -> Color.White
                        else -> SettingsEyebrowColor
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(when {
                                focused -> colors.focusedBorder
                                active -> Color.White.copy(alpha = 0.09f)
                                else -> Color.Transparent
                            })
                            .focusRequester(focusTargets.getValue(section))
                            .onFocusChanged { focused = it.isFocused }
                            .onPreviewKeyEvent { event ->
                                if (event.key != forward) return@onPreviewKeyEvent false
                                if (event.type == KeyEventType.KeyDown) onSelect(section, true)
                                true
                            }
                            .selectable(selected = active, role = Role.Tab) {
                                onSelect(section, input.inputMode == InputMode.Keyboard)
                            }
                            .defaultMinSize(minHeight = rowHeight)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("settings_section_" + section.name)
                    ) {
                        Icon(
                            section.icon, null,
                            tint = if (active && !focused) colors.accentGlow else ink,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            tr(section.labelKey),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (section == SettingsSection.UPDATES && hasUpdateAvailable) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(DrmEmerald))
                        }
                    }
                }
            }
        }
    }
}
