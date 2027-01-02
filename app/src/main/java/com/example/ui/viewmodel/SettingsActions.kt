package com.example.ui.viewmodel

import com.example.data.local.PreferencesRepository
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.ExternalPlayerMode
import com.example.data.model.LiveSortMode
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SurfaceStyle
import com.example.data.model.UserAgentPreset
import com.example.data.model.VortixSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class SettingsActions(
    private val scope: CoroutineScope,
    private val preferencesRepository: PreferencesRepository
) {
    private fun update(transform: (VortixSettings) -> VortixSettings) = scope.launch {
        preferencesRepository.update(transform)
    }

    fun setMinimizeToMiniPlayerOnBack(enabled: Boolean) = update {
        it.copy(minimizeToMiniPlayerOnBack = enabled)
    }

    fun setAccentTheme(theme: AccentTheme) = update { it.copy(accentTheme = theme) }

    fun setSurfaceStyle(style: SurfaceStyle) = update { it.copy(surfaceStyle = style) }

    fun setBufferProfile(profile: BufferProfile) = update { it.copy(bufferProfile = profile) }

    fun setZapDebounceMs(ms: Int) = update { it.copy(zapDebounceMs = ms) }

    fun setAutoFrameRate(enabled: Boolean) = update { it.copy(autoFrameRateEnabled = enabled) }

    fun setNonSeamlessAutoFrameRate(enabled: Boolean) = update {
        it.copy(nonSeamlessAutoFrameRate = enabled)
    }

    fun setAutoTuneReminders(enabled: Boolean) = update { it.copy(autoTuneReminders = enabled) }

    fun setPreferHardwareDecoding(enabled: Boolean) = update { it.copy(preferHardwareDecoding = enabled) }

    fun setSkipIntroSeconds(seconds: Int) = update { it.copy(skipIntroSeconds = seconds.coerceIn(15, 180)) }

    fun setOledIdleMinutes(minutes: Int) = update { it.copy(oledIdleMinutes = minutes.coerceIn(0, 30)) }

    fun setAutoPlayNext(enabled: Boolean) = update { it.copy(autoPlayNextEpisode = enabled) }

    fun setPreferredStreamFormat(format: StreamOutputFormat) = update {
        it.copy(preferredStreamFormat = format)
    }

    fun setUserAgentPreset(preset: UserAgentPreset) = update { it.copy(userAgentPreset = preset) }

    fun setDefaultAspectMode(modeName: String) = update { it.copy(defaultAspectModeName = modeName) }

    fun setEpgOffsetMinutes(minutes: Int) = update {
        it.copy(epgOffsetMinutes = minutes.coerceIn(-720, 720))
    }

    fun setAutoStartOnBoot(enabled: Boolean) = update { it.copy(autoStartOnBoot = enabled) }

    fun setSyncPlaylistsOnStartup(enabled: Boolean) = update { it.copy(syncPlaylistsOnStartup = enabled) }

    fun setPreferredAudioLanguage(langCode: String) = update {
        it.copy(preferredAudioLanguage = langCode.trim().lowercase())
    }

    fun setPreferredSubtitleLanguage(langCode: String) = update {
        it.copy(preferredSubtitleLanguage = langCode.trim().lowercase())
    }

    fun setAutoCheckUpdates(enabled: Boolean) = update { it.copy(autoCheckUpdates = enabled) }

    fun setAutoRotatePlayerLandscape(enabled: Boolean) = update {
        it.copy(autoRotatePlayerLandscape = enabled)
    }

    fun setAudioSyncOffsetMs(offsetMs: Long) = update {
        it.copy(audioSyncOffsetMs = offsetMs.coerceIn(-500L, 500L))
    }

    fun setTmdbApiKey(apiKey: String) = update { it.copy(tmdbApiKey = apiKey.trim()) }

    fun setTmdbEnrichmentEnabled(enabled: Boolean) = update { it.copy(tmdbEnrichmentEnabled = enabled) }

    fun setOsdTimeoutSeconds(seconds: Int) = update { it.copy(osdTimeoutSeconds = seconds.coerceIn(3, 15)) }

    fun setShowChannelNumbers(enabled: Boolean) = update { it.copy(showChannelNumbers = enabled) }

    fun setShowEpgPreview(enabled: Boolean) = update { it.copy(showEpgPreview = enabled) }

    fun setHideSeparatorChannels(enabled: Boolean) = update { it.copy(hideSeparatorChannels = enabled) }

    fun setUse24HourClock(enabled: Boolean) = update { it.copy(use24HourClock = enabled) }

    fun setShowPlayerClock(enabled: Boolean) = update { it.copy(showPlayerClock = enabled) }

    fun setAutoReconnectStream(enabled: Boolean) = update { it.copy(autoReconnectStream = enabled) }

    fun setConfirmBackToExit(enabled: Boolean) = update { it.copy(confirmBackToExit = enabled) }

    fun setShowAllPlaylistsCategory(enabled: Boolean) = update {
        it.copy(showAllPlaylistsCategory = enabled)
    }

    fun setShowFavoritesCategory(enabled: Boolean) = update { it.copy(showFavoritesCategory = enabled) }

    fun setShowAllChannelsCategory(enabled: Boolean) = update { it.copy(showAllChannelsCategory = enabled) }

    fun setGroupsSortMode(mode: LiveSortMode) = update { it.copy(groupsSortMode = mode) }

    fun setChannelsSortMode(mode: LiveSortMode) = update { it.copy(channelsSortMode = mode) }

    fun setChannelNameEditorEnabled(enabled: Boolean) = update {
        it.copy(channelNameEditorEnabled = enabled)
    }

    fun setChannelPrefixesToRemove(csv: String) = update { it.copy(channelPrefixesToRemove = csv) }

    fun setChannelSuffixesToRemove(csv: String) = update { it.copy(channelSuffixesToRemove = csv) }

    fun setHistoryRetentionDays(days: Int) = update { it.copy(historyRetentionDays = days.coerceIn(1, 90)) }

    fun setHistoryMinWatchSeconds(seconds: Int) = update {
        it.copy(historyMinWatchSeconds = seconds.coerceIn(1, 300))
    }

    fun setRequirePinForSettings(enabled: Boolean) = update { it.copy(requirePinForSettings = enabled) }

    fun setRequirePinForChannelOptions(enabled: Boolean) = update {
        it.copy(requirePinForChannelOptions = enabled)
    }

    fun setFocusHighlightColorHex(colorHex: Long) = update { it.copy(focusHighlightColorHex = colorHex) }

    fun setUiFontScale(scale: Float) = update { it.copy(uiFontScale = scale.coerceIn(0.85f, 1.35f)) }

    fun setOverlayTransparency(alpha: Float) = update {
        it.copy(overlayTransparency = alpha.coerceIn(0.35f, 1.0f))
    }

    fun setSidebarOrderCsv(csv: String) = update { it.copy(sidebarOrderCsv = csv.trim()) }

    fun setUpdateEpgOnPlaylistChange(enabled: Boolean) = update {
        it.copy(updateEpgOnPlaylistChange = enabled)
    }

    fun setAudioPassthroughEnabled(enabled: Boolean) = update { it.copy(audioPassthroughEnabled = enabled) }

    fun setExternalPlayerMode(mode: ExternalPlayerMode) = update { it.copy(externalPlayerMode = mode) }

    fun setDvrFolderTreeUri(uriString: String) = update { it.copy(dvrFolderTreeUri = uriString.trim()) }

    fun setDvrStartPaddingMinutes(minutes: Int) = update {
        it.copy(dvrStartPaddingMinutes = minutes.coerceIn(0, 30))
    }

    fun setDvrEndPaddingMinutes(minutes: Int) = update {
        it.copy(dvrEndPaddingMinutes = minutes.coerceIn(0, 60))
    }
}
