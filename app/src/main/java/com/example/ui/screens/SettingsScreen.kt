package com.example.ui.screens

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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.StartupBehavior
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SurfaceStyle
import com.example.data.model.UserAgentPreset
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.AppUpdateState
import com.example.data.remote.LanRemoteSetupServer
import com.example.data.remote.TraktDeviceCode
import com.example.data.remote.UpdateStage
import com.example.player.DeviceDrmCapabilities
import com.example.player.VideoAspectMode
import com.example.player.VortixPlayerFactory
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.components.VortixTvStepperRow
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ErrorRedBright = Color(0xFFFF5252)

private enum class SettingsSection(val label: String, val icon: ImageVector) {
    SOURCES("Playlists & Profiles", Icons.Default.Person),
    STARTUP("Startup & Sync", Icons.Default.PowerSettingsNew),
    APPEARANCE("Appearance & UI", Icons.Default.Palette),
    PLAYBACK("Playback & DRM", Icons.Default.Security),
    EPG("TV Guide (EPG)", Icons.Default.LiveTv),
    REMOTE("Remote & OSD", Icons.Default.Gamepad),
    SUBTITLES("Subtitles", Icons.Default.ClosedCaption),
    PARENTAL("Parental & Groups", Icons.Default.Lock),
    BACKUP("Backup & Restore", Icons.Default.Storage),
    UPDATES("Updates", Icons.Default.SystemUpdate),
    ABOUT("About", Icons.Default.Info)
}

private val TRACK_LANGUAGE_OPTIONS = listOf(
    "" to "Auto / Off",
    "en" to "English",
    "ar" to "Arabic",
    "fr" to "French",
    "es" to "Spanish",
    "de" to "German",
    "tr" to "Turkish",
    "hi" to "Hindi",
    "pt" to "Portuguese",
    "it" to "Italian"
)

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
    onPullCloudSync: (String, String, String) -> Unit = { _, _, _ -> }
) {
    val colors = LocalVortixColors.current
    var activeSection by remember { mutableStateOf(SettingsSection.SOURCES) }
    var showPinSetup by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ProviderEntity?>(null) }
    var pickingRemoteKey by remember { mutableStateOf<RemoteButtonKey?>(null) }
    var showStartupBehaviorDrawer by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    if (showStartupBehaviorDrawer) {
        BackHandler { showStartupBehaviorDrawer = false }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            VortixStatusBadge(activeSection.label.uppercase(), colors.accentGlow)
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isTwoPane = maxWidth >= 680.dp

            if (isTwoPane) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Left Section Navigation Rail (all 11 sections fit simultaneously on 1080p TV)
                    VortixGlassPanel(
                        contentPadding = PaddingValues(6.dp),
                        modifier = Modifier
                            .width(232.dp)
                            .fillMaxHeight()
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(SettingsSection.entries) { section ->
                                val selected = activeSection == section
                                var isFocused by remember { mutableStateOf(false) }
                                val rowBg = when {
                                    isFocused -> Color.White
                                    selected -> colors.accent.copy(alpha = 0.26f)
                                    else -> Color.Transparent
                                }
                                val fg = when {
                                    isFocused -> Color.Black
                                    selected -> Color.White
                                    else -> colors.textMuted
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(rowBg)
                                        .border(
                                            width = if (isFocused) 2.dp else if (selected) 1.dp else 0.dp,
                                            color = if (isFocused) Color.White else if (selected) colors.accent else Color.Transparent,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .clickable { activeSection = section }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("settings_section_${section.name}")
                                ) {
                                    Icon(
                                        imageVector = section.icon,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = section.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (section == SettingsSection.UPDATES && appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(DrmEmerald)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Section Detail Content
                    SettingsSectionContent(
                        section = activeSection,
                        settings = settings,
                        activeProfile = activeProfile,
                        providers = providers,
                        categories = categories,
                        hiddenChannels = hiddenChannels,
                        offlineStorageMb = offlineStorageMb,
                        dvrStorageMb = dvrStorageMb,
                        drmCapabilities = drmCapabilities,
                        appUpdateState = appUpdateState,
                        traktDeviceCode = traktDeviceCode,
                        isTraktSyncing = isTraktSyncing,
                        traktStatusText = traktStatusText,
                        onAddSource = onAddSource,
                        onOpenQrSetup = onOpenQrSetup,
                        onOpenProfileSwitcher = onOpenProfileSwitcher,
                        onEditProvider = { editingProvider = it },
                        onOpenStartupDrawer = { showStartupBehaviorDrawer = true },
                        onResyncProvider = onResyncProvider,
                        onDeleteProvider = onDeleteProvider,
                        onSetStartupBehavior = onSetStartupBehavior,
                        onSetAutoStartOnBoot = onSetAutoStartOnBoot,
                        onSetSyncPlaylistsOnStartup = onSetSyncPlaylistsOnStartup,
                        onSetPreferredAudioLanguage = onSetPreferredAudioLanguage,
                        onSetPreferredSubtitleLanguage = onSetPreferredSubtitleLanguage,
                        onSetAutoCheckUpdates = onSetAutoCheckUpdates,
                        onSetAutoRotatePlayerLandscape = onSetAutoRotatePlayerLandscape,
                        onSetAudioSyncOffsetMs = onSetAudioSyncOffsetMs,
                        onSetTimeshiftBufferMinutes = onSetTimeshiftBufferMinutes,
                        onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                        onStartTraktLogin = onStartTraktLogin,
                        onCancelTraktLogin = onCancelTraktLogin,
                        onSyncTraktNow = onSyncTraktNow,
                        onDisconnectTrakt = onDisconnectTrakt,
                        onSetTmdbApiKey = onSetTmdbApiKey,
                        onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled,
                        onSyncTvHomeChannels = onSyncTvHomeChannels,
                        onUnhideChannel = onUnhideChannel,
                        onUnhideAllChannels = onUnhideAllChannels,
                        onSetAccentTheme = onSetAccentTheme,
                        onSetSurfaceStyle = onSetSurfaceStyle,
                        onSetBufferProfile = onSetBufferProfile,
                        onSetPreferredStreamFormat = onSetPreferredStreamFormat,
                        onSetUserAgentPreset = onSetUserAgentPreset,
                        onSetDefaultAspectMode = onSetDefaultAspectMode,
                        onSetAutoReconnect = onSetAutoReconnect,
                        onSetZapDebounce = onSetZapDebounce,
                        onSetOsdTimeoutSeconds = onSetOsdTimeoutSeconds,
                        onSetShowChannelNumbers = onSetShowChannelNumbers,
                        onSetShowEpgPreview = onSetShowEpgPreview,
                        onSetHideSeparatorChannels = onSetHideSeparatorChannels,
                        onSetUse24HourClock = onSetUse24HourClock,
                        onSetShowPlayerClock = onSetShowPlayerClock,
                        onSetConfirmBackToExit = onSetConfirmBackToExit,
                        onSetEpgOffsetMinutes = onSetEpgOffsetMinutes,
                        onSetEpgUpdateHours = onSetEpgUpdateHours,
                        onRefreshAllEpg = onRefreshAllEpg,
                        onClearEpgCache = onClearEpgCache,
                        onSetPreferHardwareDecoding = onSetPreferHardwareDecoding,
                        onSetAutoFrameRate = onSetAutoFrameRate,
                        onSetAutoPlayNext = onSetAutoPlayNext,
                        onSetSkipIntroSeconds = onSetSkipIntroSeconds,
                        onSetOledIdleMinutes = onSetOledIdleMinutes,
                        onSetSubtitleEncoding = onSetSubtitleEncoding,
                        onSetSubtitleFontSize = onSetSubtitleFontSize,
                        onSetSubtitleOffsetMs = onSetSubtitleOffsetMs,
                        onSetSubtitleBgOpacity = onSetSubtitleBgOpacity,
                        onOpenPinSetup = { showPinSetup = true },
                        onSetParentalPin = onSetParentalPin,
                        onToggleCatPin = onToggleCatPin,
                        onToggleCatHide = onToggleCatHide,
                        onToggleCatLock = onToggleCatLock,
                        onTriggerExport = { exportLauncher.launch("vortixtv-backup.vortix.json") },
                        onTriggerImport = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        onLaunchOledScreensaver = onLaunchOledScreensaver,
                        onProbeHardwareDrm = onProbeHardwareDrm,
                        onCheckForUpdates = onCheckForUpdates,
                        onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                        onInstallDownloadedUpdate = onInstallDownloadedUpdate,
                        onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                        onOpenExternalUrl = onOpenExternalUrl,
                        epgSources = epgSources,
                        isCloudSyncing = isCloudSyncing,
                        cloudSyncStatusText = cloudSyncStatusText,
                        onSetMinimizeToMiniPlayerOnBack = onSetMinimizeToMiniPlayerOnBack,
                        onPickRemoteKey = { pickingRemoteKey = it },
                        onResetRemoteKeyBindings = onResetRemoteKeyBindings,
                        onAddEpgSource = onAddEpgSource,
                        onToggleEpgSourceEnabled = onToggleEpgSourceEnabled,
                        onMoveEpgSourcePriority = onMoveEpgSourcePriority,
                        onRefreshEpgSource = onRefreshEpgSource,
                        onDeleteEpgSource = onDeleteEpgSource,
                        onSetWebDavAutoSync = onSetWebDavAutoSync,
                        onTestWebDavConnection = onTestWebDavConnection,
                        onPushCloudSync = onPushCloudSync,
                        onPullCloudSync = onPullCloudSync,
                        onJumpToUpdates = {
                            activeSection = SettingsSection.UPDATES
                            onCheckForUpdates()
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            } else {
                // Compact Phone Layout: Section Pills + Section Content
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SettingsSection.entries) { section ->
                            VortixPillChip(
                                label = section.label,
                                selected = activeSection == section,
                                onClick = { activeSection = section },
                                leadingIcon = section.icon,
                                modifier = Modifier.testTag("settings_section_${section.name}")
                            )
                        }
                    }

                    SettingsSectionContent(
                        section = activeSection,
                        settings = settings,
                        activeProfile = activeProfile,
                        providers = providers,
                        categories = categories,
                        hiddenChannels = hiddenChannels,
                        offlineStorageMb = offlineStorageMb,
                        dvrStorageMb = dvrStorageMb,
                        drmCapabilities = drmCapabilities,
                        appUpdateState = appUpdateState,
                        traktDeviceCode = traktDeviceCode,
                        isTraktSyncing = isTraktSyncing,
                        traktStatusText = traktStatusText,
                        onAddSource = onAddSource,
                        onOpenQrSetup = onOpenQrSetup,
                        onOpenProfileSwitcher = onOpenProfileSwitcher,
                        onEditProvider = { editingProvider = it },
                        onOpenStartupDrawer = { showStartupBehaviorDrawer = true },
                        onResyncProvider = onResyncProvider,
                        onDeleteProvider = onDeleteProvider,
                        onSetStartupBehavior = onSetStartupBehavior,
                        onSetAutoStartOnBoot = onSetAutoStartOnBoot,
                        onSetSyncPlaylistsOnStartup = onSetSyncPlaylistsOnStartup,
                        onSetPreferredAudioLanguage = onSetPreferredAudioLanguage,
                        onSetPreferredSubtitleLanguage = onSetPreferredSubtitleLanguage,
                        onSetAutoCheckUpdates = onSetAutoCheckUpdates,
                        onSetAutoRotatePlayerLandscape = onSetAutoRotatePlayerLandscape,
                        onSetAudioSyncOffsetMs = onSetAudioSyncOffsetMs,
                        onSetTimeshiftBufferMinutes = onSetTimeshiftBufferMinutes,
                        onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                        onStartTraktLogin = onStartTraktLogin,
                        onCancelTraktLogin = onCancelTraktLogin,
                        onSyncTraktNow = onSyncTraktNow,
                        onDisconnectTrakt = onDisconnectTrakt,
                        onSetTmdbApiKey = onSetTmdbApiKey,
                        onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled,
                        onSyncTvHomeChannels = onSyncTvHomeChannels,
                        onUnhideChannel = onUnhideChannel,
                        onUnhideAllChannels = onUnhideAllChannels,
                        onSetAccentTheme = onSetAccentTheme,
                        onSetSurfaceStyle = onSetSurfaceStyle,
                        onSetBufferProfile = onSetBufferProfile,
                        onSetPreferredStreamFormat = onSetPreferredStreamFormat,
                        onSetUserAgentPreset = onSetUserAgentPreset,
                        onSetDefaultAspectMode = onSetDefaultAspectMode,
                        onSetAutoReconnect = onSetAutoReconnect,
                        onSetZapDebounce = onSetZapDebounce,
                        onSetOsdTimeoutSeconds = onSetOsdTimeoutSeconds,
                        onSetShowChannelNumbers = onSetShowChannelNumbers,
                        onSetShowEpgPreview = onSetShowEpgPreview,
                        onSetHideSeparatorChannels = onSetHideSeparatorChannels,
                        onSetUse24HourClock = onSetUse24HourClock,
                        onSetShowPlayerClock = onSetShowPlayerClock,
                        onSetConfirmBackToExit = onSetConfirmBackToExit,
                        onSetEpgOffsetMinutes = onSetEpgOffsetMinutes,
                        onSetEpgUpdateHours = onSetEpgUpdateHours,
                        onRefreshAllEpg = onRefreshAllEpg,
                        onClearEpgCache = onClearEpgCache,
                        onSetPreferHardwareDecoding = onSetPreferHardwareDecoding,
                        onSetAutoFrameRate = onSetAutoFrameRate,
                        onSetAutoPlayNext = onSetAutoPlayNext,
                        onSetSkipIntroSeconds = onSetSkipIntroSeconds,
                        onSetOledIdleMinutes = onSetOledIdleMinutes,
                        onSetSubtitleEncoding = onSetSubtitleEncoding,
                        onSetSubtitleFontSize = onSetSubtitleFontSize,
                        onSetSubtitleOffsetMs = onSetSubtitleOffsetMs,
                        onSetSubtitleBgOpacity = onSetSubtitleBgOpacity,
                        onOpenPinSetup = { showPinSetup = true },
                        onSetParentalPin = onSetParentalPin,
                        onToggleCatPin = onToggleCatPin,
                        onToggleCatHide = onToggleCatHide,
                        onToggleCatLock = onToggleCatLock,
                        onTriggerExport = { exportLauncher.launch("vortixtv-backup.vortix.json") },
                        onTriggerImport = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        onLaunchOledScreensaver = onLaunchOledScreensaver,
                        onProbeHardwareDrm = onProbeHardwareDrm,
                        onCheckForUpdates = onCheckForUpdates,
                        onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                        onInstallDownloadedUpdate = onInstallDownloadedUpdate,
                        onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                        onOpenExternalUrl = onOpenExternalUrl,
                        epgSources = epgSources,
                        isCloudSyncing = isCloudSyncing,
                        cloudSyncStatusText = cloudSyncStatusText,
                        onSetMinimizeToMiniPlayerOnBack = onSetMinimizeToMiniPlayerOnBack,
                        onPickRemoteKey = { pickingRemoteKey = it },
                        onResetRemoteKeyBindings = onResetRemoteKeyBindings,
                        onAddEpgSource = onAddEpgSource,
                        onToggleEpgSourceEnabled = onToggleEpgSourceEnabled,
                        onMoveEpgSourcePriority = onMoveEpgSourcePriority,
                        onRefreshEpgSource = onRefreshEpgSource,
                        onDeleteEpgSource = onDeleteEpgSource,
                        onSetWebDavAutoSync = onSetWebDavAutoSync,
                        onTestWebDavConnection = onTestWebDavConnection,
                        onPushCloudSync = onPushCloudSync,
                        onPullCloudSync = onPullCloudSync,
                        onJumpToUpdates = {
                            activeSection = SettingsSection.UPDATES
                            onCheckForUpdates()
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }
        }

        // Slide-over Drawer for selecting Launch Screen on Startup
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

    if (showPinSetup) {
        ParentalPinDialog(
            title = "Set 4-Digit PIN",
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsSectionContent(
    section: SettingsSection,
    settings: VortixSettings,
    activeProfile: UserProfileEntity,
    providers: List<ProviderEntity>,
    categories: List<CategoryEntity>,
    hiddenChannels: List<StreamItemEntity>,
    offlineStorageMb: Float,
    dvrStorageMb: Float,
    drmCapabilities: DeviceDrmCapabilities,
    appUpdateState: AppUpdateState,
    traktDeviceCode: TraktDeviceCode?,
    isTraktSyncing: Boolean,
    traktStatusText: String,
    onAddSource: () -> Unit,
    onOpenQrSetup: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onEditProvider: (ProviderEntity) -> Unit,
    onOpenStartupDrawer: () -> Unit,
    onResyncProvider: (ProviderEntity) -> Unit,
    onDeleteProvider: (ProviderEntity) -> Unit,
    onSetStartupBehavior: (StartupBehavior) -> Unit,
    onSetAutoStartOnBoot: (Boolean) -> Unit,
    onSetSyncPlaylistsOnStartup: (Boolean) -> Unit,
    onSetPreferredAudioLanguage: (String) -> Unit,
    onSetPreferredSubtitleLanguage: (String) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onSetAutoRotatePlayerLandscape: (Boolean) -> Unit,
    onSetAudioSyncOffsetMs: (Long) -> Unit,
    onSetTimeshiftBufferMinutes: (Int) -> Unit,
    onSetTraktAutoScrobble: (Boolean) -> Unit,
    onStartTraktLogin: (String, String) -> Unit,
    onCancelTraktLogin: () -> Unit,
    onSyncTraktNow: () -> Unit,
    onDisconnectTrakt: () -> Unit,
    onSetTmdbApiKey: (String) -> Unit,
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit,
    onSyncTvHomeChannels: () -> Unit,
    onUnhideChannel: (StreamItemEntity) -> Unit,
    onUnhideAllChannels: () -> Unit,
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
    onOpenPinSetup: () -> Unit,
    onSetParentalPin: (String, Boolean) -> Unit,
    onToggleCatPin: (CategoryEntity) -> Unit,
    onToggleCatHide: (CategoryEntity) -> Unit,
    onToggleCatLock: (CategoryEntity) -> Unit,
    onTriggerExport: () -> Unit,
    onTriggerImport: () -> Unit,
    onLaunchOledScreensaver: () -> Unit,
    onProbeHardwareDrm: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onInstallDownloadedUpdate: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    epgSources: List<EpgSourceEntity>,
    isCloudSyncing: Boolean,
    cloudSyncStatusText: String,
    onSetMinimizeToMiniPlayerOnBack: (Boolean) -> Unit,
    onPickRemoteKey: (RemoteButtonKey) -> Unit,
    onResetRemoteKeyBindings: () -> Unit,
    onAddEpgSource: (String, String) -> Unit,
    onToggleEpgSourceEnabled: (EpgSourceEntity) -> Unit,
    onMoveEpgSourcePriority: (EpgSourceEntity, Boolean) -> Unit,
    onRefreshEpgSource: (EpgSourceEntity) -> Unit,
    onDeleteEpgSource: (EpgSourceEntity) -> Unit,
    onSetWebDavAutoSync: (Boolean) -> Unit,
    onTestWebDavConnection: (String, String, String) -> Unit,
    onPushCloudSync: (String, String, String) -> Unit,
    onPullCloudSync: (String, String, String) -> Unit,
    onJumpToUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var categorySearch by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 36.dp),
        modifier = modifier
    ) {
        when (section) {
            SettingsSection.SOURCES -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeProfile.avatarColorHex))
                                ) {
                                    Text(
                                        text = activeProfile.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(activeProfile.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                        if (activeProfile.isKidsMode) VortixStatusBadge("KIDS", CatchUpSky)
                                    }
                                    Text("Active Profile", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                                }
                            }
                            VortixTvButton(
                                label = "Switch",
                                leadingIcon = Icons.Default.Person,
                                compact = true,
                                onClick = onOpenProfileSwitcher,
                                modifier = Modifier.testTag("settings_switch_profile")
                            )
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                itemVerticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Connected Playlists (${providers.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VortixTvButton(
                                        label = "Phone QR",
                                        leadingIcon = Icons.Default.QrCode2,
                                        compact = true,
                                        onClick = onOpenQrSetup,
                                        modifier = Modifier.testTag("settings_qr_setup")
                                    )
                                    VortixTvButton(
                                        label = "Add Source",
                                        leadingIcon = Icons.Default.Add,
                                        primary = true,
                                        compact = true,
                                        onClick = onAddSource,
                                        modifier = Modifier.testTag("settings_add_source")
                                    )
                                }
                            }
                            if (providers.isEmpty()) {
                                Text("No playlists connected.", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                            } else {
                                providers.forEach { provider ->
                                    val isAccountActive = provider.accountStatus.equals("Active", ignoreCase = true)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.canvasBackground.copy(alpha = 0.65f))
                                            .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(provider.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                VortixStatusBadge(provider.type.name, colors.accentGlow)
                                                if (provider.accountStatus.isNotBlank()) {
                                                    VortixStatusBadge(
                                                        text = provider.accountStatus.uppercase(),
                                                        tint = if (isAccountActive) DrmEmerald else RatingGold
                                                    )
                                                }
                                            }
                                            Text(
                                                "${provider.channelCount} Live • ${provider.vodCount} VOD • ${provider.seriesCount} Series",
                                                style = VortixMonoStyle,
                                                color = colors.textMuted
                                            )
                                            val metaLine = buildList {
                                                if (provider.expiryDate.isNotBlank()) add("Expires: ${provider.expiryDate}")
                                                if (provider.maxConnections.isNotBlank()) add("Max Conn: ${provider.maxConnections}")
                                                if (provider.macAddress.isNotBlank()) add("MAC: ${provider.macAddress}")
                                                if (provider.customUserAgent.isNotBlank()) add("Custom UA")
                                            }.joinToString("  •  ")
                                            if (metaLine.isNotEmpty()) {
                                                Text(metaLine, style = MaterialTheme.typography.labelSmall, color = colors.accentGlow)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            VortixTvIconButton(
                                                icon = Icons.Default.Edit,
                                                contentDescription = "Edit playlist",
                                                tint = Color.White,
                                                onClick = { onEditProvider(provider) },
                                                size = 38.dp,
                                                modifier = Modifier.testTag("edit_provider_${provider.id}")
                                            )
                                            VortixTvIconButton(
                                                icon = Icons.Default.Refresh,
                                                contentDescription = "Sync playlist",
                                                tint = colors.accentGlow,
                                                onClick = { onResyncProvider(provider) },
                                                size = 38.dp
                                            )
                                            VortixTvIconButton(
                                                icon = Icons.Default.Delete,
                                                contentDescription = "Remove playlist",
                                                tint = ErrorRedBright.copy(alpha = 0.90f),
                                                onClick = { onDeleteProvider(provider) },
                                                size = 38.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val isTraktConnected = settings.traktAccessToken.isNotBlank()
                    var clientIdDraft by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
                    var clientSecretDraft by remember(settings.traktClientSecret) { mutableStateOf(settings.traktClientSecret) }
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth().testTag("settings_trakt_panel")) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Trakt.tv Sync", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    if (isTraktConnected) {
                                        VortixStatusBadge(
                                            text = "CONNECTED • @${settings.traktUsername.ifBlank { "Trakt" }}",
                                            tint = DrmEmerald
                                        )
                                    }
                                }
                                if (isTraktConnected) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VortixTvButton(
                                            label = if (isTraktSyncing) "Syncing…" else "Sync Now",
                                            leadingIcon = Icons.Default.Sync,
                                            primary = true,
                                            compact = true,
                                            enabled = !isTraktSyncing,
                                            onClick = onSyncTraktNow,
                                            modifier = Modifier.testTag("settings_trakt_sync_button")
                                        )
                                        VortixTvButton(
                                            label = "Disconnect",
                                            compact = true,
                                            onClick = onDisconnectTrakt,
                                            modifier = Modifier.testTag("settings_trakt_disconnect_button")
                                        )
                                    }
                                }
                            }

                            if (isTraktConnected) {
                                SettingsToggleRow(
                                    label = "Auto-Scrobble Movies & Series",
                                    subtitle = "Syncs watched history, My List & live progress with Trakt.tv",
                                    checked = settings.traktAutoScrobble,
                                    onCheckedChange = onSetTraktAutoScrobble,
                                    testTag = "settings_trakt_scrobble_switch"
                                )
                            } else if (traktDeviceCode != null) {
                                val traktQr = remember(traktDeviceCode.verificationUrl) {
                                    runCatching { LanRemoteSetupServer.encodeQrMatrix(traktDeviceCode.verificationUrl, 33) }.getOrNull()
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    QrCodeBox(qrMatrix = traktQr, sizeDp = 128)
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "Activate on ${traktDeviceCode.verificationUrl}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White
                                        )
                                        Text(
                                            text = traktDeviceCode.userCode,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 3.sp
                                            ),
                                            color = colors.accentGlow,
                                            modifier = Modifier.testTag("settings_trakt_user_code")
                                        )
                                        VortixTvButton(
                                            label = "Cancel",
                                            compact = true,
                                            onClick = onCancelTraktLogin,
                                            modifier = Modifier.testTag("settings_trakt_cancel_button")
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Sync watched checkmarks, My List & auto-scrobble via Trakt Device OAuth.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = clientIdDraft,
                                        onValueChange = { clientIdDraft = it },
                                        label = { Text("Trakt Client ID") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("settings_trakt_client_id_input")
                                    )
                                    OutlinedTextField(
                                        value = clientSecretDraft,
                                        onValueChange = { clientSecretDraft = it },
                                        label = { Text("Trakt Client Secret") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("settings_trakt_client_secret_input")
                                    )
                                }
                                VortixTvButton(
                                    label = "Connect Trakt.tv",
                                    leadingIcon = Icons.Default.Sync,
                                    primary = true,
                                    compact = true,
                                    onClick = { onStartTraktLogin(clientIdDraft, clientSecretDraft) },
                                    modifier = Modifier.testTag("settings_trakt_connect_button")
                                )
                            }

                            if (traktStatusText.isNotBlank()) {
                                Text(
                                    text = traktStatusText,
                                    style = VortixMonoStyle,
                                    color = colors.accentGlow,
                                    modifier = Modifier.testTag("settings_trakt_status_text")
                                )
                            }
                        }
                    }
                }
            }

            SettingsSection.STARTUP -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Launch Screen on Startup", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            var isTriggerFocused by remember { mutableStateOf(false) }
                            val triggerShape = RoundedCornerShape(12.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(triggerShape)
                                    .background(
                                        if (isTriggerFocused) Color.White
                                        else colors.canvasBackground.copy(alpha = 0.65f)
                                    )
                                    .border(
                                        width = if (isTriggerFocused) 2.dp else 1.dp,
                                        color = if (isTriggerFocused) Color.White else colors.accent.copy(alpha = 0.45f),
                                        shape = triggerShape
                                    )
                                    .onFocusChanged { isTriggerFocused = it.isFocused }
                                    .clickable(onClick = onOpenStartupDrawer)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("startup_behavior_drawer_trigger")
                            ) {
                                Icon(
                                    imageVector = settings.startupBehavior.icon(),
                                    contentDescription = null,
                                    tint = if (isTriggerFocused) Color.Black else colors.accentGlow,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Open on Launch",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isTriggerFocused) Color.Black.copy(alpha = 0.72f) else colors.textMuted
                                    )
                                    Text(
                                        text = settings.startupBehavior.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isTriggerFocused) Color.Black else Color.White
                                    )
                                    Text(
                                        text = settings.startupBehavior.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isTriggerFocused) Color.Black.copy(alpha = 0.70f) else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                VortixStatusBadge(
                                    text = "CHANGE",
                                    tint = if (isTriggerFocused) Color.Black else colors.accentGlow
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Choose startup screen",
                                    tint = if (isTriggerFocused) Color.Black else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("TV Power-On & Background Sync", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            SettingsToggleRow(
                                label = "Auto-Start VortixTV on TV Boot",
                                checked = settings.autoStartOnBoot,
                                onCheckedChange = onSetAutoStartOnBoot,
                                testTag = "settings_autostart_boot_switch"
                            )
                            SettingsToggleRow(
                                label = "Refresh EPG on App Launch",
                                checked = settings.syncPlaylistsOnStartup,
                                onCheckedChange = onSetSyncPlaylistsOnStartup,
                                testTag = "settings_sync_startup_switch"
                            )
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            Text("Background EPG Sync Schedule", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 6, 12, 24).forEach { hrs ->
                                    VortixPillChip(
                                        label = if (hrs == 0) "Manual" else "Every ${hrs}h",
                                        selected = settings.epgUpdateHours == hrs,
                                        compact = true,
                                        onClick = { onSetEpgUpdateHours(hrs) },
                                        modifier = Modifier.testTag("startup_sync_hours_$hrs")
                                    )
                                }
                            }
                            VortixTvButton(
                                label = "Run Background EPG Sync Now",
                                leadingIcon = Icons.Default.Refresh,
                                compact = true,
                                onClick = onRefreshAllEpg,
                                modifier = Modifier.testTag("startup_sync_now_button")
                            )
                        }
                    }
                }
            }

            SettingsSection.APPEARANCE -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Theme & Surface", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SurfaceStyle.entries.forEach { style ->
                                    VortixPillChip(
                                        label = style.displayName,
                                        selected = settings.surfaceStyle == style,
                                        onClick = { onSetSurfaceStyle(style) },
                                        modifier = Modifier.testTag("surface_${style.name}")
                                    )
                                }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(AccentTheme.entries) { theme ->
                                    val selected = settings.accentTheme == theme
                                    VortixGlassCard(
                                        onClick = { onSetAccentTheme(theme) },
                                        selected = selected,
                                        contentPadding = PaddingValues(11.dp),
                                        modifier = Modifier.testTag("accent_${theme.name}")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(theme.primaryHex))
                                                    .border(2.dp, Color(theme.glowHex), CircleShape)
                                            )
                                            Text(theme.displayName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TV Guide & Display", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            SettingsToggleRow(
                                label = "Show Channel Numbers (#)",
                                checked = settings.showChannelNumbers,
                                onCheckedChange = onSetShowChannelNumbers,
                                testTag = "settings_show_chno_switch"
                            )
                            SettingsToggleRow(
                                label = "Show Live Video Preview in TV Guide",
                                checked = settings.showEpgPreview,
                                onCheckedChange = onSetShowEpgPreview,
                                testTag = "settings_show_preview_switch"
                            )
                            SettingsToggleRow(
                                label = "Hide Separator Banners (#####)",
                                subtitle = "Filters dummy headers like ##### SPORTS #####",
                                checked = settings.hideSeparatorChannels,
                                onCheckedChange = onSetHideSeparatorChannels,
                                testTag = "settings_hide_separators_switch"
                            )
                            SettingsToggleRow(
                                label = "Use 24-Hour Clock",
                                checked = settings.use24HourClock,
                                onCheckedChange = onSetUse24HourClock,
                                testTag = "settings_24h_clock_switch"
                            )
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("OLED Burn-In Protection Clock", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                VortixTvButton(
                                    label = "Preview",
                                    leadingIcon = Icons.Default.Tv,
                                    compact = true,
                                    onClick = onLaunchOledScreensaver
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 2, 5, 10, 15).forEach { mins ->
                                    VortixPillChip(
                                        label = if (mins == 0) "Off" else "${mins}m",
                                        selected = settings.oledIdleMinutes == mins,
                                        compact = true,
                                        onClick = { onSetOledIdleMinutes(mins) },
                                        modifier = Modifier.testTag("oled_idle_$mins")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    var tmdbKeyDraft by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Cinema Artwork & Android TV Launcher", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            SettingsToggleRow(
                                label = "Auto-Enrich VOD & Series Artwork",
                                subtitle = "Uses TMDB key if set, otherwise free Cinemeta",
                                checked = settings.tmdbEnrichmentEnabled,
                                onCheckedChange = onSetTmdbEnrichmentEnabled,
                                testTag = "settings_tmdb_toggle"
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = tmdbKeyDraft,
                                    onValueChange = { tmdbKeyDraft = it },
                                    label = { Text("TMDB API Key / Read Token (Optional)") },
                                    placeholder = { Text("Blank = free Cinemeta") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("settings_tmdb_key_input")
                                )
                                VortixTvButton(
                                    label = "Save Key",
                                    compact = true,
                                    primary = true,
                                    onClick = { onSetTmdbApiKey(tmdbKeyDraft) },
                                    modifier = Modifier.testTag("settings_tmdb_save_button")
                                )
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("Android TV Home Channels", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(
                                        "Publishes Favorites & Watch Next to TV launcher",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                }
                                VortixTvButton(
                                    label = "Sync TV Home",
                                    leadingIcon = Icons.Default.Sync,
                                    compact = true,
                                    onClick = onSyncTvHomeChannels,
                                    modifier = Modifier.testTag("settings_sync_tv_channels_button")
                                )
                            }
                        }
                    }
                }
            }

            SettingsSection.PLAYBACK -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Video Decoder & DRM", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                VortixTvButton(
                                    label = if (drmCapabilities.isProbed) "Re-Check DRM" else "Check DRM",
                                    compact = true,
                                    onClick = onProbeHardwareDrm,
                                    modifier = Modifier.testTag("probe_drm_button")
                                )
                            }

                            if (drmCapabilities.isProbed) {
                                Text(
                                    text = "Widevine ${drmCapabilities.widevineSecurityLevel} • PlayReady ${if (drmCapabilities.playReadySupported) "Supported" else "Unavailable"} • ClearKey ${if (drmCapabilities.clearKeySupported) "Supported" else "Off"}",
                                    style = VortixMonoStyle,
                                    color = DrmEmerald
                                )
                            }

                            val ffmpegReady = remember { VortixPlayerFactory.detectFfmpegAudioAvailable() }
                            Text(
                                text = if (ffmpegReady) {
                                    "FFmpeg Audio: Active (AC3 • E-AC3 • DTS • TrueHD • FLAC)"
                                } else {
                                    "FFmpeg Audio: Hardware / Platform Decoders"
                                },
                                style = VortixMonoStyle,
                                color = if (ffmpegReady) DrmEmerald else colors.textMuted,
                                modifier = Modifier.testTag("settings_ffmpeg_status")
                            )

                            SettingsToggleRow(
                                label = "Hardware Video Decoding",
                                checked = settings.preferHardwareDecoding,
                                onCheckedChange = onSetPreferHardwareDecoding,
                                testTag = "settings_hw_decode_switch"
                            )
                            SettingsToggleRow(
                                label = "Auto Frame-Rate Matching (AFR)",
                                subtitle = "Matches TV refresh rate (24p / 50p / 60p)",
                                checked = settings.autoFrameRateEnabled,
                                onCheckedChange = onSetAutoFrameRate,
                                testTag = "settings_afr_switch"
                            )
                            SettingsToggleRow(
                                label = "Auto-Reconnect on Stream Drop",
                                checked = settings.autoReconnectStream,
                                onCheckedChange = onSetAutoReconnect,
                                testTag = "settings_autoreconnect_switch"
                            )
                            SettingsToggleRow(
                                label = "Auto-Play Next Episode / Movie",
                                checked = settings.autoPlayNextEpisode,
                                onCheckedChange = onSetAutoPlayNext,
                                testTag = "settings_autoplay_next_switch"
                            )
                            SettingsToggleRow(
                                label = "Auto-Rotate Player to Landscape (Phone)",
                                checked = settings.autoRotatePlayerLandscape,
                                onCheckedChange = onSetAutoRotatePlayerLandscape,
                                testTag = "settings_auto_rotate_switch"
                            )
                            VortixTvStepperRow(
                                label = "Audio Sync Offset",
                                valueText = if (settings.audioSyncOffsetMs == 0L) "0 ms" else String.format(Locale.US, "%+d ms", settings.audioSyncOffsetMs),
                                onDecrement = { onSetAudioSyncOffsetMs((settings.audioSyncOffsetMs - 25L).coerceAtLeast(-500L)) },
                                onIncrement = { onSetAudioSyncOffsetMs((settings.audioSyncOffsetMs + 25L).coerceAtMost(500L)) },
                                sliderValue = settings.audioSyncOffsetMs.toFloat(),
                                sliderRange = -500f..500f,
                                onSliderChange = { onSetAudioSyncOffsetMs((it / 25f).toLong() * 25L) },
                                sliderTestTag = "settings_audio_sync_slider"
                            )
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Stream Output, Buffer & User-Agent", style = MaterialTheme.typography.titleLarge, color = Color.White)

                            Text("Xtream Live Stream Output Format", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StreamOutputFormat.entries.forEach { fmt ->
                                    VortixPillChip(
                                        label = fmt.label,
                                        selected = settings.preferredStreamFormat == fmt,
                                        compact = true,
                                        onClick = { onSetPreferredStreamFormat(fmt) },
                                        modifier = Modifier.testTag("stream_fmt_${fmt.name}")
                                    )
                                }
                            }

                            Text("Buffer Size", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(BufferProfile.entries) { profile ->
                                    VortixPillChip(
                                        label = profile.displayName,
                                        selected = settings.bufferProfile == profile,
                                        compact = true,
                                        onClick = { onSetBufferProfile(profile) }
                                    )
                                }
                            }

                            Text("Live TV Timeshift Buffer (Pause & Rewind)", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 5, 15, 30).forEach { mins ->
                                    VortixPillChip(
                                        label = if (mins == 0) "Off" else "${mins}m",
                                        selected = settings.timeshiftBufferMinutes == mins,
                                        compact = true,
                                        onClick = { onSetTimeshiftBufferMinutes(mins) },
                                        modifier = Modifier.testTag("timeshift_buf_$mins")
                                    )
                                }
                            }

                            Text("Default Video Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VideoAspectMode.entries.forEach { mode ->
                                    VortixPillChip(
                                        label = mode.label,
                                        selected = settings.defaultAspectModeName == mode.name,
                                        compact = true,
                                        onClick = { onSetDefaultAspectMode(mode.name) }
                                    )
                                }
                            }

                            Text("HTTP User-Agent Preset", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(UserAgentPreset.entries) { ua ->
                                    VortixPillChip(
                                        label = ua.label,
                                        selected = settings.userAgentPreset == ua,
                                        compact = true,
                                        onClick = { onSetUserAgentPreset(ua) },
                                        modifier = Modifier.testTag("ua_${ua.name}")
                                    )
                                }
                            }

                            Text("Preferred Audio Language", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(TRACK_LANGUAGE_OPTIONS) { (code, label) ->
                                    VortixPillChip(
                                        label = if (code.isEmpty()) "Auto (Stream Default)" else label,
                                        selected = settings.preferredAudioLanguage.equals(code, ignoreCase = true),
                                        compact = true,
                                        onClick = { onSetPreferredAudioLanguage(code) },
                                        modifier = Modifier.testTag("pref_audio_${code.ifEmpty { "auto" }}")
                                    )
                                }
                            }

                            VortixTvStepperRow(
                                label = "Skip Intro Jump",
                                valueText = "${settings.skipIntroSeconds} s",
                                onDecrement = { onSetSkipIntroSeconds((settings.skipIntroSeconds - 5).coerceAtLeast(15)) },
                                onIncrement = { onSetSkipIntroSeconds((settings.skipIntroSeconds + 5).coerceAtMost(180)) },
                                sliderValue = settings.skipIntroSeconds.toFloat(),
                                sliderRange = 15f..180f,
                                onSliderChange = { onSetSkipIntroSeconds((it / 5f).toInt() * 5) },
                                sliderTestTag = "settings_skip_intro_slider"
                            )
                        }
                    }
                }
            }

            SettingsSection.EPG -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("TV Guide (EPG) Synchronization", style = MaterialTheme.typography.titleLarge, color = Color.White)

                            val offsetHrs = settings.epgOffsetMinutes / 60f
                            val offsetText = if (settings.epgOffsetMinutes == 0) "0.0 hrs (Provider Time)"
                            else String.format(Locale.US, "%+.1f hrs", offsetHrs)

                            VortixTvStepperRow(
                                label = "EPG Time Shift Offset",
                                valueText = offsetText,
                                onDecrement = { onSetEpgOffsetMinutes((settings.epgOffsetMinutes - 30).coerceAtLeast(-720)) },
                                onIncrement = { onSetEpgOffsetMinutes((settings.epgOffsetMinutes + 30).coerceAtMost(720)) },
                                sliderValue = settings.epgOffsetMinutes.toFloat(),
                                sliderRange = -720f..720f,
                                onSliderChange = { onSetEpgOffsetMinutes((it / 30f).toInt() * 30) },
                                sliderTestTag = "settings_epg_offset_slider"
                            )

                            Text("Auto-Update Interval", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 6, 12, 24).forEach { hrs ->
                                    VortixPillChip(
                                        label = if (hrs == 0) "Manual" else "Every ${hrs}h",
                                        selected = settings.epgUpdateHours == hrs,
                                        compact = true,
                                        onClick = { onSetEpgUpdateHours(hrs) }
                                    )
                                }
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VortixTvButton(
                                    label = "Update EPG Now",
                                    leadingIcon = Icons.Default.Refresh,
                                    primary = true,
                                    compact = true,
                                    onClick = onRefreshAllEpg,
                                    modifier = Modifier.testTag("settings_refresh_epg_button")
                                )
                                VortixTvButton(
                                    label = "Clear EPG Cache",
                                    leadingIcon = Icons.Default.DeleteSweep,
                                    compact = true,
                                    onClick = onClearEpgCache,
                                    modifier = Modifier.testTag("settings_clear_epg_button")
                                )
                            }
                        }
                    }
                }

                item {
                    var epgNameDraft by remember { mutableStateOf("") }
                    var epgUrlDraft by remember { mutableStateOf("") }
                    val orderedSources = remember(epgSources) {
                        epgSources.sortedWith(compareBy<EpgSourceEntity> { it.priority }.thenBy { it.id })
                    }

                    VortixGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_epg_sources_panel")
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val compactRow = maxWidth < 460.dp
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "External EPG Sources (${orderedSources.size})",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Add standalone XMLTV / .xml.gz URLs merged in priority order.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = epgNameDraft,
                                        onValueChange = { epgNameDraft = it },
                                        label = { Text("Source Name") },
                                        placeholder = { Text("e.g., Sports XMLTV") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .testTag("settings_epg_source_name_input")
                                    )
                                    OutlinedTextField(
                                        value = epgUrlDraft,
                                        onValueChange = { epgUrlDraft = it },
                                        label = { Text("XMLTV URL") },
                                        placeholder = { Text("https://.../epg.xml.gz") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("settings_epg_source_url_input")
                                    )
                                }

                                VortixTvButton(
                                    label = "Add EPG Source",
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

                                if (orderedSources.isEmpty()) {
                                    Text(
                                        text = "No external EPG sources added yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted
                                    )
                                } else {
                                    orderedSources.forEachIndexed { index, src ->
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
            }

            SettingsSection.REMOTE -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Remote & Player OSD", style = MaterialTheme.typography.titleLarge, color = Color.White)

                            VortixTvStepperRow(
                                label = "Channel Zap Delay",
                                valueText = "${settings.zapDebounceMs} ms",
                                onDecrement = { onSetZapDebounce((settings.zapDebounceMs - 50).coerceAtLeast(150)) },
                                onIncrement = { onSetZapDebounce((settings.zapDebounceMs + 50).coerceAtMost(800)) },
                                sliderValue = settings.zapDebounceMs.toFloat(),
                                sliderRange = 150f..800f,
                                onSliderChange = { onSetZapDebounce((it / 50f).toInt() * 50) }
                            )

                            Text("OSD Info Panel Auto-Hide Timeout", style = MaterialTheme.typography.labelLarge, color = colors.textMuted)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(3, 5, 8, 12).forEach { sec ->
                                    VortixPillChip(
                                        label = "${sec}s",
                                        selected = settings.osdTimeoutSeconds == sec,
                                        compact = true,
                                        onClick = { onSetOsdTimeoutSeconds(sec) }
                                    )
                                }
                            }

                            SettingsToggleRow(
                                label = "Show Clock in Fullscreen Player",
                                checked = settings.showPlayerClock,
                                onCheckedChange = onSetShowPlayerClock,
                                testTag = "settings_player_clock_switch"
                            )
                            SettingsToggleRow(
                                label = "Confirm Back Twice to Exit App",
                                checked = settings.confirmBackToExit,
                                onCheckedChange = onSetConfirmBackToExit,
                                testTag = "settings_confirm_exit_switch"
                            )
                            SettingsToggleRow(
                                label = "Minimize to Mini-Player on Back",
                                subtitle = "Keeps video playing in a floating corner preview when pressing Back",
                                checked = settings.minimizeToMiniPlayerOnBack,
                                onCheckedChange = onSetMinimizeToMiniPlayerOnBack,
                                testTag = "settings_miniplayer_back_switch"
                            )
                        }
                    }
                }

                item {
                    val bindings = remember(settings.remoteKeyBindingsJson) {
                        RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
                    }
                    VortixGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_remote_remapping_panel")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Remote Button Remapping",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                VortixTvButton(
                                    label = "Reset Defaults",
                                    compact = true,
                                    onClick = onResetRemoteKeyBindings,
                                    modifier = Modifier.testTag("settings_reset_remote_bindings_button")
                                )
                            }

                            RemoteButtonKey.entries.forEach { key ->
                                val target = RemoteKeyBindings.resolve(key, bindings)
                                val isCustomized = target != RemoteActionTarget.DEFAULT
                                var isFocused by remember { mutableStateOf(false) }
                                val rowShape = RoundedCornerShape(10.dp)
                                val rowBg = when {
                                    isFocused -> Color.White
                                    isCustomized -> colors.accent.copy(alpha = 0.16f)
                                    else -> colors.canvasBackground.copy(alpha = 0.60f)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(rowBg)
                                        .border(
                                            width = if (isFocused) 2.dp else 1.dp,
                                            color = when {
                                                isFocused -> Color.White
                                                isCustomized -> colors.accent.copy(alpha = 0.55f)
                                                else -> colors.glassBorder
                                            },
                                            shape = rowShape
                                        )
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .clickable { onPickRemoteKey(key) }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                        .testTag("remote_bind_${key.name}")
                                ) {
                                    Text(
                                        text = key.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (isFocused || isCustomized) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (isFocused) Color.Black else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    VortixStatusBadge(
                                        text = target.label,
                                        tint = when {
                                            isFocused -> Color.Black
                                            isCustomized -> colors.accentGlow
                                            else -> colors.textMuted
                                        }
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Remap ${key.label}",
                                        tint = if (isFocused) Color.Black else colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TV Remote Shortcuts (Player)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            RemoteShortcutRow("DPAD Up / Down • CH+/−", "Surf to Next / Previous Channel")
                            RemoteShortcutRow("DPAD Left (Live TV)", "Open 2-Column Groups & Channels Overlay")
                            RemoteShortcutRow("DPAD Left / Right (VOD)", "Seek −10s / +10s")
                            RemoteShortcutRow("Digits 0–9", "Jump Directly to Channel Number")
                            RemoteShortcutRow("OK / Center", "Show / Hide Player OSD & Recent Bar")
                            RemoteShortcutRow("INFO / I Key", "Toggle Live Video Telemetry HUD")
                        }
                    }
                }
            }

            SettingsSection.SUBTITLES -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Subtitle Appearance", style = MaterialTheme.typography.titleLarge, color = Color.White)

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black)
                                    .padding(vertical = 20.dp, horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Sample Subtitle Preview",
                                    fontSize = settings.subtitleFontSizeSp.sp,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF070B14).copy(alpha = settings.subtitleBgOpacity))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                            Text("Preferred Subtitle Language", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(TRACK_LANGUAGE_OPTIONS) { (code, label) ->
                                    VortixPillChip(
                                        label = if (code.isEmpty()) "Off" else label,
                                        selected = settings.preferredSubtitleLanguage.equals(code, ignoreCase = true),
                                        compact = true,
                                        onClick = { onSetPreferredSubtitleLanguage(code) },
                                        modifier = Modifier.testTag("pref_sub_${code.ifEmpty { "off" }}")
                                    )
                                }
                            }

                            Text("Default Encoding", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(SubtitleEncoding.entries) { enc ->
                                    VortixPillChip(
                                        label = enc.label,
                                        selected = settings.subtitleEncoding == enc,
                                        compact = true,
                                        onClick = { onSetSubtitleEncoding(enc) },
                                        modifier = Modifier.testTag("sub_enc_${enc.name}")
                                    )
                                }
                            }

                            VortixTvStepperRow(
                                label = "Font Size",
                                valueText = "${settings.subtitleFontSizeSp} sp",
                                onDecrement = { onSetSubtitleFontSize((settings.subtitleFontSizeSp - 2).coerceAtLeast(12)) },
                                onIncrement = { onSetSubtitleFontSize((settings.subtitleFontSizeSp + 2).coerceAtMost(32)) },
                                sliderValue = settings.subtitleFontSizeSp.toFloat(),
                                sliderRange = 12f..32f,
                                onSliderChange = { onSetSubtitleFontSize(it.toInt()) },
                                sliderTestTag = "settings_sub_size_slider"
                            )

                            VortixTvStepperRow(
                                label = "Background Opacity",
                                valueText = "${(settings.subtitleBgOpacity * 100).toInt()}%",
                                onDecrement = { onSetSubtitleBgOpacity((settings.subtitleBgOpacity - 0.1f).coerceAtLeast(0f)) },
                                onIncrement = { onSetSubtitleBgOpacity((settings.subtitleBgOpacity + 0.1f).coerceAtMost(1f)) },
                                sliderValue = settings.subtitleBgOpacity,
                                sliderRange = 0f..1f,
                                onSliderChange = onSetSubtitleBgOpacity,
                                sliderTestTag = "settings_sub_opacity_slider"
                            )

                            VortixTvStepperRow(
                                label = "Sync Offset",
                                valueText = String.format(Locale.US, "%+.2fs", settings.subtitleOffsetMs / 1000f),
                                onDecrement = { onSetSubtitleOffsetMs((settings.subtitleOffsetMs - 250L).coerceAtLeast(-5000L)) },
                                onIncrement = { onSetSubtitleOffsetMs((settings.subtitleOffsetMs + 250L).coerceAtMost(5000L)) },
                                sliderValue = settings.subtitleOffsetMs.toFloat(),
                                sliderRange = -5000f..5000f,
                                onSliderChange = { onSetSubtitleOffsetMs((it / 250f).toLong() * 250L) },
                                sliderTestTag = "settings_sub_offset_slider"
                            )
                        }
                    }
                }
            }

            SettingsSection.PARENTAL -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Parental PIN Protection", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                VortixTvButton(
                                    label = if (settings.parentalPin.isEmpty()) "Set PIN" else "Change PIN",
                                    compact = true,
                                    onClick = onOpenPinSetup,
                                    modifier = Modifier.testTag("setup_pin_button")
                                )
                            }

                            SettingsToggleRow(
                                label = "Require PIN for Locked Categories",
                                checked = settings.parentalLockEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && settings.parentalPin.length != 4) {
                                        onOpenPinSetup()
                                    } else {
                                        onSetParentalPin(settings.parentalPin, enabled)
                                    }
                                },
                                testTag = "settings_parental_switch"
                            )
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Hidden Channels (${hiddenChannels.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                if (hiddenChannels.isNotEmpty()) {
                                    VortixTvButton(
                                        label = "Restore All",
                                        leadingIcon = Icons.Default.Visibility,
                                        compact = true,
                                        onClick = onUnhideAllChannels,
                                        modifier = Modifier.testTag("settings_unhide_all_button")
                                    )
                                }
                            }
                            if (hiddenChannels.isEmpty()) {
                                Text(
                                    "No hidden channels — hide from Live TV → Manage Channel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            } else {
                                hiddenChannels.take(40).forEach { ch ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (ch.categoryName.isNotBlank()) {
                                                Text(ch.categoryName, style = VortixMonoStyle, color = colors.textMuted)
                                            }
                                        }
                                        VortixTvButton(
                                            label = "Restore",
                                            leadingIcon = Icons.Default.Visibility,
                                            compact = true,
                                            onClick = { onUnhideChannel(ch) },
                                            modifier = Modifier.testTag("unhide_channel_${ch.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val matchingCats = remember(categories, categorySearch) {
                        val q = categorySearch.trim().lowercase()
                        if (q.isEmpty()) categories else categories.filter { it.name.lowercase().contains(q) }
                    }
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Manage Groups (${matchingCats.size})", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                if (categories.size > 10) {
                                    OutlinedTextField(
                                        value = categorySearch,
                                        onValueChange = { categorySearch = it },
                                        placeholder = { Text("Search groups…") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.width(230.dp)
                                    )
                                }
                            }
                            if (matchingCats.isEmpty()) {
                                Text("No matching groups", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                            } else {
                                matchingCats.take(60).forEach { cat ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cat.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(cat.contentType.label, style = VortixMonoStyle, color = colors.textMuted)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            VortixTvIconButton(
                                                icon = Icons.Default.PushPin,
                                                contentDescription = "Pin",
                                                tint = if (cat.isPinned) colors.accentGlow else colors.textMuted,
                                                selected = cat.isPinned,
                                                onClick = { onToggleCatPin(cat) },
                                                size = 38.dp,
                                                iconSize = 18.dp
                                            )
                                            VortixTvIconButton(
                                                icon = Icons.Default.VisibilityOff,
                                                contentDescription = "Hide",
                                                tint = if (cat.isHidden) RatingGold else colors.textMuted,
                                                selected = cat.isHidden,
                                                onClick = { onToggleCatHide(cat) },
                                                size = 38.dp,
                                                iconSize = 18.dp
                                            )
                                            VortixTvIconButton(
                                                icon = Icons.Default.Lock,
                                                contentDescription = "Lock",
                                                tint = if (cat.isLocked) DrmEmerald else colors.textMuted,
                                                selected = cat.isLocked,
                                                onClick = { onToggleCatLock(cat) },
                                                size = 38.dp,
                                                iconSize = 18.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.BACKUP -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("On-Device Storage", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Offline Downloads", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                Text(String.format(Locale.US, "%.1f MB", offlineStorageMb), style = VortixMonoStyle, color = Color.White)
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("DVR Recordings", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                Text(String.format(Locale.US, "%.1f MB", dvrStorageMb), style = VortixMonoStyle, color = Color.White)
                            }
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Backup & Restore", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text("Includes playlists, profiles, favorites, groups & settings.", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                VortixTvButton(
                                    label = "Export JSON",
                                    leadingIcon = Icons.Default.Backup,
                                    primary = true,
                                    compact = true,
                                    onClick = onTriggerExport,
                                    modifier = Modifier.testTag("export_backup_button")
                                )
                                VortixTvButton(
                                    label = "Restore JSON",
                                    leadingIcon = Icons.Default.Restore,
                                    compact = true,
                                    onClick = onTriggerImport,
                                    modifier = Modifier.testTag("import_backup_button")
                                )
                            }
                        }
                    }
                }

                item {
                    var urlDraft by remember(settings.webdavUrl) { mutableStateOf(settings.webdavUrl) }
                    var userDraft by remember(settings.webdavUsername) { mutableStateOf(settings.webdavUsername) }
                    var passDraft by remember(settings.webdavPassword) { mutableStateOf(settings.webdavPassword) }
                    val lastSyncFormatted = remember(settings.webdavLastSyncMs, settings.use24HourClock) {
                        if (settings.webdavLastSyncMs > 0L) {
                            val pattern = if (settings.use24HourClock) "MMM d, yyyy • HH:mm" else "MMM d, yyyy • h:mm a"
                            SimpleDateFormat(pattern, Locale.getDefault()).format(Date(settings.webdavLastSyncMs))
                        } else {
                            ""
                        }
                    }

                    VortixGlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_webdav_panel")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Cross-Device Cloud Sync (WebDAV)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (settings.webdavUrl.isNotBlank()) {
                                    VortixStatusBadge("CONFIGURED", DrmEmerald)
                                }
                            }

                            Text(
                                text = "Sync playlists, favorites, My List, groups & settings via Nextcloud, NAS, Koofr, or any WebDAV server.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )

                            OutlinedTextField(
                                value = urlDraft,
                                onValueChange = { urlDraft = it },
                                label = { Text("WebDAV Server URL") },
                                placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/VortixTV/") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_webdav_url_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = userDraft,
                                    onValueChange = { userDraft = it },
                                    label = { Text("Username") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_webdav_user_input")
                                )
                                OutlinedTextField(
                                    value = passDraft,
                                    onValueChange = { passDraft = it },
                                    label = { Text("Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_webdav_pass_input")
                                )
                            }

                            SettingsToggleRow(
                                label = "Auto-Sync from Cloud on App Launch",
                                checked = settings.webdavAutoSyncEnabled,
                                onCheckedChange = onSetWebDavAutoSync,
                                testTag = "settings_webdav_autosync_switch"
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VortixTvButton(
                                    label = "Test Connection",
                                    leadingIcon = Icons.Default.Sync,
                                    compact = true,
                                    enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                                    onClick = { onTestWebDavConnection(urlDraft.trim(), userDraft.trim(), passDraft) },
                                    modifier = Modifier.testTag("settings_webdav_test_button")
                                )
                                VortixTvButton(
                                    label = "Push Backup",
                                    leadingIcon = Icons.Default.CloudUpload,
                                    primary = true,
                                    compact = true,
                                    enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                                    onClick = { onPushCloudSync(urlDraft.trim(), userDraft.trim(), passDraft) },
                                    modifier = Modifier.testTag("settings_webdav_push_button")
                                )
                                VortixTvButton(
                                    label = "Pull & Restore",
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
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = cloudSyncStatusText.ifBlank { "Syncing with WebDAV server…" },
                                                style = VortixMonoStyle,
                                                color = colors.accentGlow,
                                                modifier = Modifier.testTag("settings_webdav_status_text")
                                            )
                                        }
                                    } else if (cloudSyncStatusText.isNotBlank()) {
                                        Text(
                                            text = cloudSyncStatusText,
                                            style = VortixMonoStyle,
                                            color = colors.accentGlow,
                                            modifier = Modifier.testTag("settings_webdav_status_text")
                                        )
                                    }
                                    if (lastSyncFormatted.isNotBlank()) {
                                        Text(
                                            text = "Last synced: $lastSyncFormatted",
                                            style = VortixMonoStyle,
                                            color = colors.textMuted,
                                            modifier = Modifier.testTag("settings_webdav_last_sync_text")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.UPDATES -> {
                item {
                    val statusTint = when (appUpdateState.stage) {
                        UpdateStage.UPDATE_AVAILABLE, UpdateStage.READY_TO_INSTALL -> DrmEmerald
                        UpdateStage.DOWNLOADING, UpdateStage.CHECKING -> colors.accentGlow
                        UpdateStage.PERMISSION_REQUIRED -> RatingGold
                        UpdateStage.ERROR -> ErrorRedBright
                        else -> colors.textMuted
                    }
                    val statusLabel = when (appUpdateState.stage) {
                        UpdateStage.IDLE -> "READY"
                        UpdateStage.CHECKING -> "CHECKING"
                        UpdateStage.UP_TO_DATE -> "UP TO DATE"
                        UpdateStage.UPDATE_AVAILABLE -> "UPDATE AVAILABLE"
                        UpdateStage.DOWNLOADING -> "DOWNLOADING"
                        UpdateStage.READY_TO_INSTALL -> "READY TO INSTALL"
                        UpdateStage.PERMISSION_REQUIRED -> "PERMISSION NEEDED"
                        UpdateStage.ERROR -> "ERROR"
                    }

                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("App Updates", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                        VortixStatusBadge(statusLabel, statusTint)
                                    }
                                    Text(
                                        text = "Installed: v${appUpdateState.currentVersion} (Build ${appUpdateState.currentVersionCode}) • ${if (appUpdateState.isDebugBuild) "Debug" else "Release"} APK",
                                        style = VortixMonoStyle,
                                        color = colors.textMuted
                                    )
                                }
                                VortixTvButton(
                                    label = if (appUpdateState.stage == UpdateStage.CHECKING) "Checking…" else "Check for Updates",
                                    leadingIcon = Icons.Default.Refresh,
                                    primary = appUpdateState.stage != UpdateStage.UPDATE_AVAILABLE && appUpdateState.stage != UpdateStage.READY_TO_INSTALL,
                                    compact = true,
                                    enabled = appUpdateState.stage != UpdateStage.CHECKING && appUpdateState.stage != UpdateStage.DOWNLOADING,
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier.testTag("settings_check_updates_button")
                                )
                            }

                            if (appUpdateState.stage == UpdateStage.CHECKING) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = colors.accentGlow,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Contacting GitHub Releases (Rusty24h/VortixTV-Android)…", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                                }
                            } else {
                                Text(
                                    text = appUpdateState.message.ifBlank {
                                        "Tap Check Now to check GitHub Releases."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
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
                    item {
                        VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(release.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    VortixStatusBadge(release.tagName, DrmEmerald)
                                    if (release.publishedAt.isNotBlank()) {
                                        Text(release.publishedAt, style = VortixMonoStyle, color = colors.textMuted)
                                    }
                                }
                                if (release.apkName.isNotBlank()) {
                                    Text(
                                        text = "APK Package: ${release.apkName} (${AppUpdateManager.formatSizeMb(release.apkSizeBytes)})",
                                        style = VortixMonoStyle,
                                        color = colors.accentGlow
                                    )
                                }
                                if (release.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = release.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        maxLines = 8,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (appUpdateState.stage == UpdateStage.READY_TO_INSTALL || appUpdateState.stage == UpdateStage.PERMISSION_REQUIRED) {
                                        VortixTvButton(
                                            label = "Install Downloaded APK",
                                            leadingIcon = Icons.Default.InstallMobile,
                                            primary = true,
                                            compact = true,
                                            onClick = onInstallDownloadedUpdate,
                                            modifier = Modifier.testTag("settings_install_update_button")
                                        )
                                        if (appUpdateState.stage == UpdateStage.PERMISSION_REQUIRED) {
                                            VortixTvButton(
                                                label = "Allow Unknown Sources",
                                                leadingIcon = Icons.Default.Security,
                                                compact = true,
                                                onClick = onOpenUnknownSourcesSettings,
                                                modifier = Modifier.testTag("settings_unknown_sources_button")
                                            )
                                        }
                                    } else if (release.apkDownloadUrl.isNotBlank()) {
                                        val isNewer = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE
                                        VortixTvButton(
                                            label = if (isNewer) "Download & Install Update" else "Reinstall Latest APK",
                                            leadingIcon = Icons.Default.Download,
                                            primary = isNewer,
                                            compact = true,
                                            enabled = appUpdateState.stage != UpdateStage.DOWNLOADING,
                                            onClick = onDownloadAndInstallUpdate,
                                            modifier = Modifier.testTag("settings_download_update_button")
                                        )
                                    }
                                    VortixTvButton(
                                        label = "Open Release Page",
                                        leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                                        compact = true,
                                        onClick = { onOpenExternalUrl(release.htmlUrl) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Release Channel & Automation", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            SettingsToggleRow(
                                label = "Check for Updates Automatically (24h)",
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = onSetAutoCheckUpdates,
                                testTag = "settings_auto_updates_switch"
                            )
                            RemoteShortcutRow("Repository", "Rusty24h/VortixTV-Android")
                            RemoteShortcutRow("Installer", "Native Android FileProvider APK Self-Updater")
                            RemoteShortcutRow("Releases URL", AppUpdateManager.GITHUB_RELEASES_URL)
                        }
                    }
                }
            }

            SettingsSection.ABOUT -> {
                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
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
                                    Text(
                                        text = "VortixTV",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    VortixStatusBadge("v${appUpdateState.currentVersion} • BUILD ${appUpdateState.currentVersionCode}", colors.accentGlow)
                                }
                                Text(
                                    text = "By Rusty24h • Android TV, Tablet & Phone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                            VortixTvButton(
                                label = "Check Updates",
                                leadingIcon = Icons.Default.SystemUpdate,
                                primary = true,
                                compact = true,
                                onClick = onJumpToUpdates,
                                modifier = Modifier.testTag("about_check_updates_button")
                            )
                        }
                    }
                }

                item {
                    val githubQr = remember {
                        runCatching { LanRemoteSetupServer.encodeQrMatrix(AppUpdateManager.GITHUB_REPO_URL, 37) }.getOrNull()
                    }
                    val kofiQr = remember {
                        runCatching { LanRemoteSetupServer.encodeQrMatrix(AppUpdateManager.KOFI_URL, 37) }.getOrNull()
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 560.dp
                        if (sideBySide) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AboutQrLinkCard(
                                    title = "GitHub Repository",
                                    subtitle = "Source code, releases & issue tracker",
                                    url = AppUpdateManager.GITHUB_REPO_URL,
                                    buttonLabel = "Open GitHub",
                                    icon = Icons.Default.Code,
                                    accentColor = colors.accentGlow,
                                    qrMatrix = githubQr,
                                    onOpen = { onOpenExternalUrl(AppUpdateManager.GITHUB_REPO_URL) },
                                    cardTag = "about_github_card",
                                    buttonTag = "about_open_github_button",
                                    modifier = Modifier.weight(1f)
                                )
                                AboutQrLinkCard(
                                    title = "Support on Ko-fi",
                                    subtitle = "Support VortixTV development",
                                    url = AppUpdateManager.KOFI_URL,
                                    buttonLabel = "Open Ko-fi",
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
                                    title = "GitHub Repository",
                                    subtitle = "Source code, releases & issue tracker",
                                    url = AppUpdateManager.GITHUB_REPO_URL,
                                    buttonLabel = "Open GitHub",
                                    icon = Icons.Default.Code,
                                    accentColor = colors.accentGlow,
                                    qrMatrix = githubQr,
                                    onOpen = { onOpenExternalUrl(AppUpdateManager.GITHUB_REPO_URL) },
                                    cardTag = "about_github_card",
                                    buttonTag = "about_open_github_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AboutQrLinkCard(
                                    title = "Support on Ko-fi",
                                    subtitle = "Support VortixTV development",
                                    url = AppUpdateManager.KOFI_URL,
                                    buttonLabel = "Open Ko-fi",
                                    icon = Icons.Default.Favorite,
                                    accentColor = Color(0xFFFF5E5B),
                                    qrMatrix = kofiQr,
                                    onOpen = { onOpenExternalUrl(AppUpdateManager.KOFI_URL) },
                                    cardTag = "about_kofi_card",
                                    buttonTag = "about_open_kofi_button",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item {
                    VortixGlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Technical Stack", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            RemoteShortcutRow("Protocols", "M3U / DASH / HLS • Xtream Codes • Stalker MAG")
                            RemoteShortcutRow("DRM Engine", "Widevine • PlayReady • ClearKey • HLS AES-128")
                            RemoteShortcutRow("Media Core", "AndroidX Media3 + FFmpeg Audio • OkHttp • Room WAL")
                        }
                    }
                }
            }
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
    val colors = LocalVortixColors.current
    VortixGlassPanel(
        modifier = modifier.testTag(cardTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            QrCodeBox(qrMatrix = qrMatrix, sizeDp = 152)

            Text(
                text = url,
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

@Composable
private fun RemoteShortcutRow(keys: String, action: String) {
    val colors = LocalVortixColors.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
    ) {
        Text(keys, style = VortixMonoStyle, color = colors.accentGlow)
        Text(action, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else Color.Transparent,
                shape = shape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = Color.White)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProviderDialog(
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
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Edit Playlist", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                VortixStatusBadge(provider.type.name, colors.accentGlow)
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
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_name")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(if (provider.type == ProviderType.M3U) "Playlist URL" else "Portal / Server URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_url")
                )
                if (provider.type == ProviderType.XTREAM) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_username")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_password")
                    )
                }
                if (provider.type == ProviderType.STALKER) {
                    OutlinedTextField(
                        value = mac,
                        onValueChange = { mac = it },
                        label = { Text("MAC Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_mac")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StbModel.entries.forEach { m ->
                            VortixPillChip(
                                label = m.label,
                                selected = stbModel == m,
                                compact = true,
                                onClick = { stbModel = m }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = { Text("Custom EPG XMLTV URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_epg")
                )
                OutlinedTextField(
                    value = customUa,
                    onValueChange = { customUa = it },
                    label = { Text("Per-Playlist User-Agent (Optional)") },
                    placeholder = { Text("Leave blank to use global preset") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_ua")
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VortixTvButton(
                    label = "Save",
                    compact = true,
                    onClick = { onSave(buildUpdated(), false) },
                    modifier = Modifier.testTag("edit_provider_save_button")
                )
                VortixTvButton(
                    label = "Save & Sync",
                    leadingIcon = Icons.Default.Refresh,
                    primary = true,
                    compact = true,
                    onClick = { onSave(buildUpdated(), true) },
                    modifier = Modifier.testTag("edit_provider_save_sync_button")
                )
            }
        },
        dismissButton = {
            VortixTvButton(label = "Cancel", compact = true, onClick = onDismiss)
        }
    )
}

@Composable
private fun StartupBehaviorDrawer(
    selectedBehavior: StartupBehavior,
    onSelect: (StartupBehavior) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalVortixColors.current
    val shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 400.dp)
            .fillMaxWidth(0.88f)
            .clip(shape)
            .background(Color(0xFA0A0F1A))
            .border(1.dp, colors.accent.copy(alpha = 0.55f), shape)
            .padding(18.dp)
            .testTag("startup_behavior_drawer")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Startup Destination",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            VortixTvIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Close startup drawer",
                onClick = onClose,
                size = 38.dp,
                modifier = Modifier.testTag("startup_behavior_drawer_close")
            )
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(StartupBehavior.entries) { behavior ->
                val selected = behavior == selectedBehavior
                var isFocused by remember { mutableStateOf(false) }
                val rowShape = RoundedCornerShape(11.dp)
                val rowBg = when {
                    isFocused -> Color.White
                    selected -> colors.accent.copy(alpha = 0.24f)
                    else -> colors.canvasBackground.copy(alpha = 0.52f)
                }
                val fg = if (isFocused) Color.Black else Color.White
                val subFg = if (isFocused) Color.Black.copy(alpha = 0.72f) else colors.textMuted

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(rowBg)
                        .border(
                            width = if (isFocused) 2.dp else 1.dp,
                            color = when {
                                isFocused -> Color.White
                                selected -> colors.accentGlow
                                else -> Color.White.copy(alpha = 0.08f)
                            },
                            shape = rowShape
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable { onSelect(behavior) }
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .testTag("startup_behavior_${behavior.name}")
                ) {
                    Icon(
                        imageVector = behavior.icon(),
                        contentDescription = null,
                        tint = when {
                            isFocused -> Color.Black
                            selected -> colors.accentGlow
                            else -> colors.textMuted
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = behavior.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg
                        )
                        if (behavior == StartupBehavior.LAST_CHANNEL) {
                            Text(
                                text = behavior.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = subFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = if (isFocused) Color.Black else DrmEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun StartupBehavior.icon(): ImageVector = when (this) {
    StartupBehavior.HOME -> Icons.Default.Home
    StartupBehavior.LIVE_GUIDE -> Icons.Default.LiveTv
    StartupBehavior.LAST_CHANNEL -> Icons.Default.PlayArrow
    StartupBehavior.MOVIES -> Icons.Default.Movie
    StartupBehavior.SERIES -> Icons.Default.Tv
    StartupBehavior.MULTIVIEW -> Icons.Default.GridView
    StartupBehavior.GLOBAL_SEARCH -> Icons.Default.Search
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
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "#${index + 1}",
                    style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
                    color = colors.accentGlow
                )
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                VortixStatusBadge(
                    text = if (source.isEnabled) "ENABLED" else "PAUSED",
                    tint = if (source.isEnabled) DrmEmerald else RatingGold
                )
                Text(
                    text = "${source.programCount} shows",
                    style = VortixMonoStyle,
                    color = colors.textMuted
                )
            }
            Text(
                text = source.url,
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = colors.textMuted,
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
                tint = if (index > 0) Color.White else colors.textMuted.copy(alpha = 0.45f),
                onClick = onMoveUp,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_up_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = "Move EPG source down",
                tint = if (index < totalCount - 1) Color.White else colors.textMuted.copy(alpha = 0.45f),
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

    val containerModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(colors.canvasBackground.copy(alpha = 0.65f))
        .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag("epg_source_row_${source.id}")

    if (compactRow) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = containerModifier
        ) {
            infoContent(Modifier.fillMaxWidth())
            actionsContent()
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = containerModifier
        ) {
            infoContent(Modifier.weight(1f).padding(end = 10.dp))
            actionsContent()
        }
    }
}

@Composable
private fun RemoteActionPickerDialog(
    key: RemoteButtonKey,
    activeTarget: RemoteActionTarget,
    onDismiss: () -> Unit,
    onSelect: (RemoteActionTarget) -> Unit
) {
    val colors = LocalVortixColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Remap ${key.label}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "Select the player action for this remote button.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .testTag("remote_action_picker_dialog")
            ) {
                items(RemoteActionTarget.entries) { target ->
                    val selected = target == activeTarget
                    var isFocused by remember { mutableStateOf(false) }
                    val rowShape = RoundedCornerShape(10.dp)
                    val rowBg = when {
                        isFocused -> Color.White
                        selected -> colors.accent.copy(alpha = 0.24f)
                        else -> colors.canvasBackground.copy(alpha = 0.55f)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(rowBg)
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = when {
                                    isFocused -> Color.White
                                    selected -> colors.accentGlow
                                    else -> Color.White.copy(alpha = 0.08f)
                                },
                                shape = rowShape
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .clickable { onSelect(target) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("remote_action_${target.name}")
                    ) {
                        Text(
                            text = target.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isFocused) Color.Black else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active action",
                                tint = if (isFocused) Color.Black else DrmEmerald,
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
                label = "Cancel",
                compact = true,
                onClick = onDismiss
            )
        }
    )
}
