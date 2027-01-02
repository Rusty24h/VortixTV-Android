package com.example

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserProfileEntity
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.VortixViewModel

@Composable
internal fun VortixSettingsRoute(
    viewModel: VortixViewModel,
    settings: com.example.data.model.VortixSettings,
    activeProfile: UserProfileEntity,
    i18nState: com.example.i18n.VortixI18nState
) {
    val context = LocalContext.current
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val allCustomGroups by viewModel.allCustomGroups.collectAsStateWithLifecycle()
    val hiddenChannels by viewModel.hiddenChannels.collectAsStateWithLifecycle()
    val offlineDownloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val dvrRecordings by viewModel.dvrRecordings.collectAsStateWithLifecycle()
    val drmCapabilities by viewModel.deviceDrmCapabilities.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val traktDeviceCode by viewModel.traktDeviceCode.collectAsStateWithLifecycle()
    val isTraktSyncing by viewModel.isTraktSyncing.collectAsStateWithLifecycle()
    val traktStatusText by viewModel.traktStatusText.collectAsStateWithLifecycle()
    val epgSources by viewModel.epgSources.collectAsStateWithLifecycle()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val cloudSyncStatusText by viewModel.cloudSyncStatusText.collectAsStateWithLifecycle()
    val speedDiagnosticReport by viewModel.speedDiagnosticReport.collectAsStateWithLifecycle()
    val isRunningSpeedTest by viewModel.isRunningSpeedTest.collectAsStateWithLifecycle()
    val vtx1GeneratedCode by viewModel.vtx1GeneratedCode.collectAsStateWithLifecycle()
    val nasStatusText by viewModel.nasStatusText.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        activeProfile = activeProfile,
        providers = providers,
        categories = allCategories,
        hiddenChannels = hiddenChannels,
        offlineStorageMb = offlineDownloads.sumOf { it.bytesDownloaded } / 1_048_576f,
        dvrStorageMb = dvrRecordings.sumOf { it.fileSizeBytes } / 1_048_576f,
        drmCapabilities = drmCapabilities,
        appUpdateState = appUpdateState,
        traktDeviceCode = traktDeviceCode,
        isTraktSyncing = isTraktSyncing,
        traktStatusText = traktStatusText,
        onAddSource = { viewModel.openAddSourceSheet(true) },
        onOpenQrSetup = { viewModel.openQrRemoteSetup(true) },
        onOpenProfileSwitcher = { viewModel.openProfileSwitcher(true) },
        onUpdateProvider = viewModel::updateProvider,
        onResyncProvider = viewModel::resyncProvider,
        onDeleteProvider = viewModel::deleteProvider,
        onSetStartupBehavior = viewModel::setStartupBehavior,
        onSetAutoStartOnBoot = viewModel.settingsActions::setAutoStartOnBoot,
        onSetSyncPlaylistsOnStartup = viewModel.settingsActions::setSyncPlaylistsOnStartup,
        onSetPreferredAudioLanguage = viewModel.settingsActions::setPreferredAudioLanguage,
        onSetPreferredSubtitleLanguage = viewModel.settingsActions::setPreferredSubtitleLanguage,
        onSetAutoCheckUpdates = viewModel.settingsActions::setAutoCheckUpdates,
        onSetAutoRotatePlayerLandscape = viewModel.settingsActions::setAutoRotatePlayerLandscape,
        onSetAudioSyncOffsetMs = viewModel.settingsActions::setAudioSyncOffsetMs,
        onSetTimeshiftBufferMinutes = viewModel::setTimeshiftBufferMinutes,
        onSetTraktAutoScrobble = viewModel::setTraktAutoScrobble,
        onStartTraktLogin = viewModel::startTraktDeviceLogin,
        onCancelTraktLogin = viewModel::cancelTraktDeviceLogin,
        onSyncTraktNow = viewModel::syncTraktNow,
        onDisconnectTrakt = viewModel::disconnectTrakt,
        onSetTmdbApiKey = {
            viewModel.settingsActions.setTmdbApiKey(it)
            viewModel.showStatus(
                if (it.isBlank()) "TMDB key cleared (using Cinemeta fallback)"
                else "TMDB API key saved"
            )
        },
        onTestTmdbConnection = viewModel::testTmdbConnection,
        onTestOnlineSubtitles = viewModel::testOnlineSubtitleSearch,
        onSetTmdbEnrichmentEnabled = viewModel.settingsActions::setTmdbEnrichmentEnabled,
        onSyncTvHomeChannels = { viewModel.syncAndroidTvHomeChannels(showFeedback = true) },
        onUnhideChannel = viewModel::unhideChannel,
        onUnhideAllChannels = viewModel::unhideAllChannels,
        onSetAccentTheme = viewModel.settingsActions::setAccentTheme,
        onSetSurfaceStyle = viewModel.settingsActions::setSurfaceStyle,
        onSetBufferProfile = viewModel.settingsActions::setBufferProfile,
        onSetPreferredStreamFormat = viewModel.settingsActions::setPreferredStreamFormat,
        onSetUserAgentPreset = viewModel.settingsActions::setUserAgentPreset,
        onSetDefaultAspectMode = viewModel.settingsActions::setDefaultAspectMode,
        onSetAutoReconnect = viewModel.settingsActions::setAutoReconnectStream,
        onSetZapDebounce = viewModel.settingsActions::setZapDebounceMs,
        onSetOsdTimeoutSeconds = viewModel.settingsActions::setOsdTimeoutSeconds,
        onSetShowChannelNumbers = viewModel.settingsActions::setShowChannelNumbers,
        onSetShowEpgPreview = viewModel.settingsActions::setShowEpgPreview,
        onSetHideSeparatorChannels = viewModel.settingsActions::setHideSeparatorChannels,
        onSetUse24HourClock = viewModel.settingsActions::setUse24HourClock,
        onSetShowPlayerClock = viewModel.settingsActions::setShowPlayerClock,
        onSetConfirmBackToExit = viewModel.settingsActions::setConfirmBackToExit,
        onSetEpgOffsetMinutes = viewModel.settingsActions::setEpgOffsetMinutes,
        onSetEpgUpdateHours = viewModel::setEpgUpdateHours,
        onRefreshAllEpg = viewModel::refreshAllEpg,
        onClearEpgCache = viewModel::clearEpgCache,
        onSetPreferHardwareDecoding = viewModel.settingsActions::setPreferHardwareDecoding,
        onSetAutoFrameRate = viewModel.settingsActions::setAutoFrameRate,
        onSetAutoPlayNext = viewModel.settingsActions::setAutoPlayNext,
        onSetSkipIntroSeconds = viewModel.settingsActions::setSkipIntroSeconds,
        onSetOledIdleMinutes = viewModel.settingsActions::setOledIdleMinutes,
        onSetSubtitleEncoding = viewModel::setSubtitleEncoding,
        onSetSubtitleFontSize = viewModel::setSubtitleFontSize,
        onSetSubtitleOffsetMs = viewModel::setSubtitleOffsetMs,
        onSetSubtitleBgOpacity = viewModel::setSubtitleBgOpacity,
        onSetParentalPin = viewModel::setParentalPin,
        onToggleCatPin = viewModel::toggleCategoryPin,
        onToggleCatHide = viewModel::toggleCategoryHidden,
        onToggleCatLock = viewModel::toggleCategoryLocked,
        onExportBackup = viewModel::exportBackup,
        onImportBackup = viewModel::importBackup,
        onLaunchOledScreensaver = { viewModel.setOledScreensaver(true) },
        onProbeHardwareDrm = viewModel::runHardwareDrmProbe,
        onCheckForUpdates = viewModel::checkForAppUpdates,
        onDownloadAndInstallUpdate = viewModel::downloadAndInstallAppUpdate,
        onInstallDownloadedUpdate = viewModel::installDownloadedAppUpdate,
        onOpenUnknownSourcesSettings = viewModel::openUnknownSourcesSettings,
        onOpenExternalUrl = { url ->
            val opened = runCatching {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(url)
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (!opened) {
                viewModel.showStatus("Scan the QR code on your phone to open: $url")
            }
        },
        epgSources = epgSources,
        isCloudSyncing = isCloudSyncing,
        cloudSyncStatusText = cloudSyncStatusText,
        onSetMinimizeToMiniPlayerOnBack = viewModel.settingsActions::setMinimizeToMiniPlayerOnBack,
        onSetRemoteKeyBinding = viewModel::setRemoteKeyBinding,
        onResetRemoteKeyBindings = viewModel::resetRemoteKeyBindings,
        onAddEpgSource = viewModel::addEpgSource,
        onToggleEpgSourceEnabled = viewModel::toggleEpgSourceEnabled,
        onMoveEpgSourcePriority = viewModel::moveEpgSourcePriority,
        onRefreshEpgSource = viewModel::refreshEpgSource,
        onDeleteEpgSource = viewModel::deleteEpgSource,
        onSetWebDavAutoSync = viewModel::setWebDavAutoSyncEnabled,
        onTestWebDavConnection = viewModel::testWebDavConnection,
        onPushCloudSync = viewModel::pushCloudSyncNow,
        onPullCloudSync = viewModel::pullCloudSyncNow,
        i18nState = i18nState,
        onSetAppLanguage = viewModel::setAppLanguage,
        customGroups = allCustomGroups,
        onSetFocusHighlightColorHex = viewModel.settingsActions::setFocusHighlightColorHex,
        onSetUiFontScale = viewModel.settingsActions::setUiFontScale,
        onSetOverlayTransparency = viewModel.settingsActions::setOverlayTransparency,
        onSetSidebarOrderCsv = viewModel.settingsActions::setSidebarOrderCsv,
        onSetShowAllPlaylistsCategory = viewModel.settingsActions::setShowAllPlaylistsCategory,
        onSetShowFavoritesCategory = viewModel.settingsActions::setShowFavoritesCategory,
        onSetShowAllChannelsCategory = viewModel.settingsActions::setShowAllChannelsCategory,
        onSetGroupsSortMode = viewModel.settingsActions::setGroupsSortMode,
        onSetChannelsSortMode = viewModel.settingsActions::setChannelsSortMode,
        onSetChannelNameEditorEnabled = viewModel.settingsActions::setChannelNameEditorEnabled,
        onSetChannelPrefixesToRemove = viewModel.settingsActions::setChannelPrefixesToRemove,
        onSetChannelSuffixesToRemove = viewModel.settingsActions::setChannelSuffixesToRemove,
        onSetUpdateEpgOnPlaylistChange = viewModel.settingsActions::setUpdateEpgOnPlaylistChange,
        onSetRecentChannelsCount = viewModel::setRecentChannelsCount,
        onSetHistoryRetentionDays = viewModel.settingsActions::setHistoryRetentionDays,
        onSetHistoryMinWatchSeconds = viewModel.settingsActions::setHistoryMinWatchSeconds,
        onSetAudioPassthroughEnabled = viewModel.settingsActions::setAudioPassthroughEnabled,
        onSetExternalPlayerMode = viewModel.settingsActions::setExternalPlayerMode,
        onSetDvrFolderTreeUri = viewModel.settingsActions::setDvrFolderTreeUri,
        onSetDvrStartPaddingMinutes = viewModel.settingsActions::setDvrStartPaddingMinutes,
        onSetDvrEndPaddingMinutes = viewModel.settingsActions::setDvrEndPaddingMinutes,
        onSetRequirePinForSettings = viewModel.settingsActions::setRequirePinForSettings,
        onSetRequirePinForChannelOptions = viewModel.settingsActions::setRequirePinForChannelOptions,
        onToggleCustomGroupHidden = viewModel::toggleCustomGroupHidden,
        onToggleCustomGroupLocked = viewModel::toggleCustomGroupLocked,
        onDeleteCustomGroup = viewModel::deleteCustomGroup,
        onReorderCategory = viewModel::reorderCategory,
        onReorderCustomGroup = viewModel::reorderCustomGroup,
        onSetTvGuideKeyBinding = viewModel::setTvGuideKeyBinding,
        onResetTvGuideKeyBindings = viewModel::resetTvGuideKeyBindings,
        speedDiagnosticReport = speedDiagnosticReport,
        isRunningSpeedTest = isRunningSpeedTest,
        onRunSpeedDiagnostics = viewModel::runSpeedDiagnostics,
        onApplyRecommendedBuffer = viewModel::applyRecommendedBuffer,
        onBulkSetCategoriesHidden = viewModel::bulkSetCategoriesHidden,
        vtx1GeneratedCode = vtx1GeneratedCode,
        onGenerateVtx1SyncCode = { viewModel.generateVtx1SyncCode() },
        onImportVtx1SyncCode = viewModel::importVtx1SyncCode,
        onSetNonSeamlessAutoFrameRate = viewModel.settingsActions::setNonSeamlessAutoFrameRate,
        onSetAutoTuneReminders = viewModel.settingsActions::setAutoTuneReminders,
        onSetLowRamMode = viewModel::setLowRamMode,
        onSaveNasShareConfig = viewModel::saveNasShareConfig,
        onTestNasShareConnection = viewModel::testNasShareConnection,
        onUploadBackupToNasNow = viewModel::uploadBackupToNasNow,
        nasStatusText = nasStatusText,
        onExportDebugReport = viewModel::exportDebugReport,
        onShowStatus = viewModel::showStatus
    )
}
