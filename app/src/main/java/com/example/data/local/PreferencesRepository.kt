package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.ExternalPlayerMode
import com.example.data.model.LiveSortMode
import com.example.data.model.StartupBehavior
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SubtitleFontFamily
import com.example.data.model.SubtitlePosition
import com.example.data.model.SurfaceStyle
import com.example.data.model.UserAgentPreset
import com.example.data.model.VortixSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vortixDataStore: DataStore<Preferences> by preferencesDataStore(name = "vortix_settings")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val PARENTAL_PIN = stringPreferencesKey("parental_pin")
        val PARENTAL_LOCK_ENABLED = booleanPreferencesKey("parental_lock_enabled")
        val ZAP_DEBOUNCE_MS = intPreferencesKey("zap_debounce_ms")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val SUBTITLE_ENCODING = stringPreferencesKey("subtitle_encoding")
        val SUBTITLE_FONT_SIZE = intPreferencesKey("subtitle_font_size")
        val SUBTITLE_OFFSET_MS = longPreferencesKey("subtitle_offset_ms")
        val SUBTITLE_BG_OPACITY = floatPreferencesKey("subtitle_bg_opacity")
        val OLED_IDLE_MINUTES = intPreferencesKey("oled_idle_minutes")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val SKIP_INTRO_SEC = intPreferencesKey("skip_intro_sec")
        val PREFER_HW_DECODING = booleanPreferencesKey("prefer_hw_decoding")
        val AUTO_FRAME_RATE = booleanPreferencesKey("auto_frame_rate")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val STREAM_FORMAT = stringPreferencesKey("stream_format")
        val USER_AGENT_PRESET = stringPreferencesKey("user_agent_preset")
        val DEFAULT_ASPECT_MODE = stringPreferencesKey("default_aspect_mode")
        val EPG_OFFSET_MIN = intPreferencesKey("epg_offset_min")
        val EPG_UPDATE_HOURS = intPreferencesKey("epg_update_hours")
        val OSD_TIMEOUT_SEC = intPreferencesKey("osd_timeout_sec")
        val SHOW_CHANNEL_NUMBERS = booleanPreferencesKey("show_channel_numbers")
        val SHOW_EPG_PREVIEW = booleanPreferencesKey("show_epg_preview")
        val HIDE_SEPARATORS = booleanPreferencesKey("hide_separators")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val SHOW_PLAYER_CLOCK = booleanPreferencesKey("show_player_clock")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val CONFIRM_BACK_EXIT = booleanPreferencesKey("confirm_back_exit")
        val STARTUP_BEHAVIOR = stringPreferencesKey("startup_behavior")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val SYNC_ON_STARTUP = booleanPreferencesKey("sync_on_startup")
        val LAST_PLAYED_CHANNEL_ID = longPreferencesKey("last_played_channel_id")
        val PREFERRED_AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val PREFERRED_SUBTITLE_LANG = stringPreferencesKey("preferred_subtitle_lang")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val AUTO_ROTATE_LANDSCAPE = booleanPreferencesKey("auto_rotate_landscape")
        val AUDIO_SYNC_OFFSET_MS = longPreferencesKey("audio_sync_offset_ms")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
        val TMDB_ENRICHMENT_ENABLED = booleanPreferencesKey("tmdb_enrichment_enabled")
        val TIMESHIFT_BUFFER_MINUTES = intPreferencesKey("timeshift_buffer_minutes")
        val TRAKT_CLIENT_ID = stringPreferencesKey("trakt_client_id")
        val TRAKT_CLIENT_SECRET = stringPreferencesKey("trakt_client_secret")
        val TRAKT_ACCESS_TOKEN = stringPreferencesKey("trakt_access_token")
        val TRAKT_REFRESH_TOKEN = stringPreferencesKey("trakt_refresh_token")
        val TRAKT_USERNAME = stringPreferencesKey("trakt_username")
        val TRAKT_AUTO_SCROBBLE = booleanPreferencesKey("trakt_auto_scrobble")
        val MINIMIZE_MINI_PLAYER = booleanPreferencesKey("minimize_mini_player")
        val REMOTE_KEY_BINDINGS = stringPreferencesKey("remote_key_bindings")
        val WEBDAV_URL = stringPreferencesKey("webdav_url")
        val WEBDAV_USERNAME = stringPreferencesKey("webdav_username")
        val WEBDAV_PASSWORD = stringPreferencesKey("webdav_password")
        val WEBDAV_AUTO_SYNC = booleanPreferencesKey("webdav_auto_sync")
        val WEBDAV_LAST_SYNC_MS = longPreferencesKey("webdav_last_sync_ms")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SHOW_ALL_PLAYLISTS_CAT = booleanPreferencesKey("show_all_playlists_cat")
        val SHOW_FAVORITES_CAT = booleanPreferencesKey("show_favorites_cat")
        val SHOW_ALL_CHANNELS_CAT = booleanPreferencesKey("show_all_channels_cat")
        val GROUPS_SORT_MODE = stringPreferencesKey("groups_sort_mode")
        val CHANNELS_SORT_MODE = stringPreferencesKey("channels_sort_mode")
        val CHANNEL_NAME_EDITOR_ENABLED = booleanPreferencesKey("channel_name_editor_enabled")
        val CHANNEL_PREFIXES_REMOVE = stringPreferencesKey("channel_prefixes_remove")
        val CHANNEL_SUFFIXES_REMOVE = stringPreferencesKey("channel_suffixes_remove")
        val RECENT_CHANNELS_COUNT = intPreferencesKey("recent_channels_count")
        val HISTORY_RETENTION_DAYS = intPreferencesKey("history_retention_days")
        val HISTORY_MIN_WATCH_SEC = intPreferencesKey("history_min_watch_sec")
        val REQUIRE_PIN_SETTINGS = booleanPreferencesKey("require_pin_settings")
        val REQUIRE_PIN_CHANNEL_OPTIONS = booleanPreferencesKey("require_pin_channel_options")
        val FOCUS_HIGHLIGHT_COLOR_HEX = longPreferencesKey("focus_highlight_color_hex")
        val UI_FONT_SCALE = floatPreferencesKey("ui_font_scale")
        val OVERLAY_TRANSPARENCY = floatPreferencesKey("overlay_transparency")
        val HOME_LAYOUT = stringPreferencesKey("home_layout")
        val SIDEBAR_ORDER_CSV = stringPreferencesKey("sidebar_order_csv")
        val UPDATE_EPG_ON_PLAYLIST_CHANGE = booleanPreferencesKey("update_epg_on_playlist_change")
        val AUDIO_PASSTHROUGH_ENABLED = booleanPreferencesKey("audio_passthrough_enabled")
        val EXTERNAL_PLAYER_MODE = stringPreferencesKey("external_player_mode")
        val DVR_FOLDER_TREE_URI = stringPreferencesKey("dvr_folder_tree_uri")
        val DVR_START_PADDING_MIN = intPreferencesKey("dvr_start_padding_min")
        val DVR_END_PADDING_MIN = intPreferencesKey("dvr_end_padding_min")
        val TV_GUIDE_KEY_BINDINGS = stringPreferencesKey("tv_guide_key_bindings")
        val SUBTITLE_FONT_FAMILY = stringPreferencesKey("subtitle_font_family")
        val SUBTITLE_TEXT_COLOR_HEX = longPreferencesKey("subtitle_text_color_hex")
        val SUBTITLE_EDGE_STYLE = stringPreferencesKey("subtitle_edge_style")
        val SUBTITLE_POSITION = stringPreferencesKey("subtitle_position")
        val DUAL_SUBTITLES_ENABLED = booleanPreferencesKey("dual_subtitles_enabled")
        val ONLINE_SUBTITLES_FREE_ENABLED = booleanPreferencesKey("online_subtitles_free_enabled")
        val ONLINE_SUBTITLES_AUTO_FETCH = booleanPreferencesKey("online_subtitles_auto_fetch")
        val OPENSUBTITLES_API_KEY = stringPreferencesKey("opensubtitles_api_key")
        val NON_SEAMLESS_AFR = booleanPreferencesKey("non_seamless_afr")
        val AUTO_TUNE_REMINDERS = booleanPreferencesKey("auto_tune_reminders")
        val LOW_RAM_MODE = booleanPreferencesKey("low_ram_mode")
        val NAS_SHARE_URL = stringPreferencesKey("nas_share_url")
        val NAS_SHARE_USERNAME = stringPreferencesKey("nas_share_username")
        val NAS_SHARE_PASSWORD = stringPreferencesKey("nas_share_password")
        val NAS_AUTO_UPLOAD_DVR = booleanPreferencesKey("nas_auto_upload_dvr")
        val NAS_AUTO_UPLOAD_BACKUP = booleanPreferencesKey("nas_auto_upload_backup")
    }

    val settingsFlow: Flow<VortixSettings> = context.vortixDataStore.data.map { prefs ->
        VortixSettings(
            accentTheme = prefs[Keys.ACCENT_THEME]?.let { runCatching { AccentTheme.valueOf(it) }.getOrNull() }
                ?: AccentTheme.CLASSIC_BLUE,
            surfaceStyle = prefs[Keys.SURFACE_STYLE]?.let { runCatching { SurfaceStyle.valueOf(it) }.getOrNull() }
                ?: SurfaceStyle.LIQUID_GLASS,
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "",
            parentalLockEnabled = prefs[Keys.PARENTAL_LOCK_ENABLED] ?: false,
            zapDebounceMs = prefs[Keys.ZAP_DEBOUNCE_MS] ?: 150,
            bufferProfile = prefs[Keys.BUFFER_PROFILE]?.let { runCatching { BufferProfile.valueOf(it) }.getOrNull() }
                ?: BufferProfile.BALANCED,
            subtitleEncoding = prefs[Keys.SUBTITLE_ENCODING]?.let { runCatching { SubtitleEncoding.valueOf(it) }.getOrNull() }
                ?: SubtitleEncoding.UTF_8,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18,
            subtitleOffsetMs = prefs[Keys.SUBTITLE_OFFSET_MS] ?: 0L,
            subtitleBgOpacity = prefs[Keys.SUBTITLE_BG_OPACITY] ?: 0.0f,
            subtitleFontFamily = prefs[Keys.SUBTITLE_FONT_FAMILY]?.let { runCatching { SubtitleFontFamily.valueOf(it) }.getOrNull() }
                ?: SubtitleFontFamily.ROUNDED,
            subtitleTextColorHex = prefs[Keys.SUBTITLE_TEXT_COLOR_HEX] ?: 0xFFFFFFFFL,
            subtitleEdgeStyle = prefs[Keys.SUBTITLE_EDGE_STYLE]?.let { runCatching { SubtitleEdgeStyle.valueOf(it) }.getOrNull() }
                ?: SubtitleEdgeStyle.RAISED,
            subtitlePosition = prefs[Keys.SUBTITLE_POSITION]?.let { runCatching { SubtitlePosition.valueOf(it) }.getOrNull() }
                ?: SubtitlePosition.BOTTOM,
            dualSubtitlesEnabled = prefs[Keys.DUAL_SUBTITLES_ENABLED] ?: false,
            onlineSubtitlesFreeEnabled = prefs[Keys.ONLINE_SUBTITLES_FREE_ENABLED] ?: true,
            onlineSubtitlesAutoFetch = prefs[Keys.ONLINE_SUBTITLES_AUTO_FETCH] ?: false,
            openSubtitlesApiKey = prefs[Keys.OPENSUBTITLES_API_KEY]?.takeIf { it.isNotBlank() } ?: BuildConfig.OPENSUBTITLES_API_KEY,
            oledIdleMinutes = prefs[Keys.OLED_IDLE_MINUTES] ?: 5,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            skipIntroSeconds = prefs[Keys.SKIP_INTRO_SEC] ?: 85,
            preferHardwareDecoding = prefs[Keys.PREFER_HW_DECODING] ?: true,
            autoFrameRateEnabled = prefs[Keys.AUTO_FRAME_RATE] ?: true,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: 1L,
            preferredStreamFormat = prefs[Keys.STREAM_FORMAT]?.let { runCatching { StreamOutputFormat.valueOf(it) }.getOrNull() }
                ?: StreamOutputFormat.HLS,
            userAgentPreset = prefs[Keys.USER_AGENT_PRESET]?.let { runCatching { UserAgentPreset.valueOf(it) }.getOrNull() }
                ?: UserAgentPreset.VORTIX,
            defaultAspectModeName = prefs[Keys.DEFAULT_ASPECT_MODE] ?: "FIT",
            epgOffsetMinutes = prefs[Keys.EPG_OFFSET_MIN] ?: 0,
            epgUpdateHours = prefs[Keys.EPG_UPDATE_HOURS] ?: 12,
            osdTimeoutSeconds = prefs[Keys.OSD_TIMEOUT_SEC] ?: 5,
            showChannelNumbers = prefs[Keys.SHOW_CHANNEL_NUMBERS] ?: true,
            showEpgPreview = prefs[Keys.SHOW_EPG_PREVIEW] ?: true,
            hideSeparatorChannels = prefs[Keys.HIDE_SEPARATORS] ?: true,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: true,
            showPlayerClock = prefs[Keys.SHOW_PLAYER_CLOCK] ?: true,
            autoReconnectStream = prefs[Keys.AUTO_RECONNECT] ?: true,
            confirmBackToExit = prefs[Keys.CONFIRM_BACK_EXIT] ?: false,
            startupBehavior = prefs[Keys.STARTUP_BEHAVIOR]?.let { runCatching { StartupBehavior.valueOf(it) }.getOrNull() }
                ?: StartupBehavior.HOME,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            syncPlaylistsOnStartup = prefs[Keys.SYNC_ON_STARTUP] ?: false,
            lastPlayedChannelId = prefs[Keys.LAST_PLAYED_CHANNEL_ID] ?: 0L,
            preferredAudioLanguage = prefs[Keys.PREFERRED_AUDIO_LANG] ?: "",
            preferredSubtitleLanguage = prefs[Keys.PREFERRED_SUBTITLE_LANG] ?: "",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            autoRotatePlayerLandscape = prefs[Keys.AUTO_ROTATE_LANDSCAPE] ?: true,
            audioSyncOffsetMs = prefs[Keys.AUDIO_SYNC_OFFSET_MS] ?: 0L,
            tmdbApiKey = prefs[Keys.TMDB_API_KEY]?.takeIf { it.isNotBlank() } ?: BuildConfig.TMDB_API_KEY,
            tmdbEnrichmentEnabled = prefs[Keys.TMDB_ENRICHMENT_ENABLED] ?: true,
            timeshiftBufferMinutes = prefs[Keys.TIMESHIFT_BUFFER_MINUTES] ?: 15,
            traktClientId = prefs[Keys.TRAKT_CLIENT_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.TRAKT_CLIENT_ID,
            traktClientSecret = prefs[Keys.TRAKT_CLIENT_SECRET]?.takeIf { it.isNotBlank() } ?: BuildConfig.TRAKT_CLIENT_SECRET,
            traktAccessToken = prefs[Keys.TRAKT_ACCESS_TOKEN] ?: "",
            traktRefreshToken = prefs[Keys.TRAKT_REFRESH_TOKEN] ?: "",
            traktUsername = prefs[Keys.TRAKT_USERNAME] ?: "",
            traktAutoScrobble = prefs[Keys.TRAKT_AUTO_SCROBBLE] ?: true,
            minimizeToMiniPlayerOnBack = prefs[Keys.MINIMIZE_MINI_PLAYER] ?: false,
            remoteKeyBindingsJson = prefs[Keys.REMOTE_KEY_BINDINGS] ?: "",
            webdavUrl = prefs[Keys.WEBDAV_URL] ?: "",
            webdavUsername = prefs[Keys.WEBDAV_USERNAME] ?: "",
            webdavPassword = prefs[Keys.WEBDAV_PASSWORD] ?: "",
            webdavAutoSyncEnabled = prefs[Keys.WEBDAV_AUTO_SYNC] ?: false,
            webdavLastSyncMs = prefs[Keys.WEBDAV_LAST_SYNC_MS] ?: 0L,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "system",
            showAllPlaylistsCategory = prefs[Keys.SHOW_ALL_PLAYLISTS_CAT] ?: true,
            showFavoritesCategory = prefs[Keys.SHOW_FAVORITES_CAT] ?: true,
            showAllChannelsCategory = prefs[Keys.SHOW_ALL_CHANNELS_CAT] ?: true,
            groupsSortMode = prefs[Keys.GROUPS_SORT_MODE]?.let { runCatching { LiveSortMode.valueOf(it) }.getOrNull() }
                ?: LiveSortMode.PLAYLIST_ORDER,
            channelsSortMode = prefs[Keys.CHANNELS_SORT_MODE]?.let { runCatching { LiveSortMode.valueOf(it) }.getOrNull() }
                ?: LiveSortMode.PLAYLIST_ORDER,
            channelNameEditorEnabled = prefs[Keys.CHANNEL_NAME_EDITOR_ENABLED] ?: false,
            channelPrefixesToRemove = prefs[Keys.CHANNEL_PREFIXES_REMOVE] ?: "",
            channelSuffixesToRemove = prefs[Keys.CHANNEL_SUFFIXES_REMOVE] ?: "",
            recentChannelsCount = prefs[Keys.RECENT_CHANNELS_COUNT] ?: 10,
            historyRetentionDays = prefs[Keys.HISTORY_RETENTION_DAYS] ?: 7,
            historyMinWatchSeconds = prefs[Keys.HISTORY_MIN_WATCH_SEC] ?: 10,
            requirePinForSettings = prefs[Keys.REQUIRE_PIN_SETTINGS] ?: false,
            requirePinForChannelOptions = prefs[Keys.REQUIRE_PIN_CHANNEL_OPTIONS] ?: false,
            focusHighlightColorHex = prefs[Keys.FOCUS_HIGHLIGHT_COLOR_HEX] ?: 0xFFFFFFFFL,
            uiFontScale = prefs[Keys.UI_FONT_SCALE] ?: 1.0f,
            overlayTransparency = prefs[Keys.OVERLAY_TRANSPARENCY] ?: 0.85f,
            homeLayoutCsv = prefs[Keys.HOME_LAYOUT] ?: "",
            sidebarOrderCsv = prefs[Keys.SIDEBAR_ORDER_CSV] ?: "",
            updateEpgOnPlaylistChange = prefs[Keys.UPDATE_EPG_ON_PLAYLIST_CHANGE] ?: true,
            audioPassthroughEnabled = prefs[Keys.AUDIO_PASSTHROUGH_ENABLED] ?: false,
            externalPlayerMode = prefs[Keys.EXTERNAL_PLAYER_MODE]?.let { runCatching { ExternalPlayerMode.valueOf(it) }.getOrNull() }
                ?: ExternalPlayerMode.OFF,
            dvrFolderTreeUri = prefs[Keys.DVR_FOLDER_TREE_URI] ?: "",
            dvrStartPaddingMinutes = prefs[Keys.DVR_START_PADDING_MIN] ?: 2,
            dvrEndPaddingMinutes = prefs[Keys.DVR_END_PADDING_MIN] ?: 5,
            tvGuideKeyBindingsJson = prefs[Keys.TV_GUIDE_KEY_BINDINGS] ?: "",
            nonSeamlessAutoFrameRate = prefs[Keys.NON_SEAMLESS_AFR] ?: false,
            autoTuneReminders = prefs[Keys.AUTO_TUNE_REMINDERS] ?: false,
            lowRamMode = prefs[Keys.LOW_RAM_MODE] ?: false,
            nasShareUrl = prefs[Keys.NAS_SHARE_URL] ?: "",
            nasShareUsername = prefs[Keys.NAS_SHARE_USERNAME] ?: "",
            nasSharePassword = prefs[Keys.NAS_SHARE_PASSWORD] ?: "",
            nasAutoUploadDvr = prefs[Keys.NAS_AUTO_UPLOAD_DVR] ?: false,
            nasAutoUploadBackup = prefs[Keys.NAS_AUTO_UPLOAD_BACKUP] ?: false
        )
    }

    suspend fun getCurrent(): VortixSettings = settingsFlow.first()

    suspend fun update(transform: (VortixSettings) -> VortixSettings) {
        val updated = transform(getCurrent())
        saveAll(updated)
    }

    suspend fun saveAll(settings: VortixSettings) {
        context.vortixDataStore.edit { prefs ->
            prefs[Keys.ACCENT_THEME] = settings.accentTheme.name
            prefs[Keys.SURFACE_STYLE] = settings.surfaceStyle.name
            prefs[Keys.PARENTAL_PIN] = settings.parentalPin
            prefs[Keys.PARENTAL_LOCK_ENABLED] = settings.parentalLockEnabled
            prefs[Keys.ZAP_DEBOUNCE_MS] = settings.zapDebounceMs
            prefs[Keys.BUFFER_PROFILE] = settings.bufferProfile.name
            prefs[Keys.SUBTITLE_ENCODING] = settings.subtitleEncoding.name
            prefs[Keys.SUBTITLE_FONT_SIZE] = settings.subtitleFontSizeSp
            prefs[Keys.SUBTITLE_OFFSET_MS] = settings.subtitleOffsetMs
            prefs[Keys.SUBTITLE_BG_OPACITY] = settings.subtitleBgOpacity
            prefs[Keys.OLED_IDLE_MINUTES] = settings.oledIdleMinutes
            prefs[Keys.AUTO_PLAY_NEXT] = settings.autoPlayNextEpisode
            prefs[Keys.SKIP_INTRO_SEC] = settings.skipIntroSeconds
            prefs[Keys.PREFER_HW_DECODING] = settings.preferHardwareDecoding
            prefs[Keys.AUTO_FRAME_RATE] = settings.autoFrameRateEnabled
            prefs[Keys.ACTIVE_PROFILE_ID] = settings.activeProfileId
            prefs[Keys.STREAM_FORMAT] = settings.preferredStreamFormat.name
            prefs[Keys.USER_AGENT_PRESET] = settings.userAgentPreset.name
            prefs[Keys.DEFAULT_ASPECT_MODE] = settings.defaultAspectModeName
            prefs[Keys.EPG_OFFSET_MIN] = settings.epgOffsetMinutes
            prefs[Keys.EPG_UPDATE_HOURS] = settings.epgUpdateHours
            prefs[Keys.OSD_TIMEOUT_SEC] = settings.osdTimeoutSeconds
            prefs[Keys.SHOW_CHANNEL_NUMBERS] = settings.showChannelNumbers
            prefs[Keys.SHOW_EPG_PREVIEW] = settings.showEpgPreview
            prefs[Keys.HIDE_SEPARATORS] = settings.hideSeparatorChannels
            prefs[Keys.USE_24H_CLOCK] = settings.use24HourClock
            prefs[Keys.SHOW_PLAYER_CLOCK] = settings.showPlayerClock
            prefs[Keys.AUTO_RECONNECT] = settings.autoReconnectStream
            prefs[Keys.CONFIRM_BACK_EXIT] = settings.confirmBackToExit
            prefs[Keys.STARTUP_BEHAVIOR] = settings.startupBehavior.name
            prefs[Keys.AUTO_START_ON_BOOT] = settings.autoStartOnBoot
            prefs[Keys.SYNC_ON_STARTUP] = settings.syncPlaylistsOnStartup
            prefs[Keys.LAST_PLAYED_CHANNEL_ID] = settings.lastPlayedChannelId
            prefs[Keys.PREFERRED_AUDIO_LANG] = settings.preferredAudioLanguage
            prefs[Keys.PREFERRED_SUBTITLE_LANG] = settings.preferredSubtitleLanguage
            prefs[Keys.AUTO_CHECK_UPDATES] = settings.autoCheckUpdates
            prefs[Keys.LAST_UPDATE_CHECK_MS] = settings.lastUpdateCheckMs
            prefs[Keys.AUTO_ROTATE_LANDSCAPE] = settings.autoRotatePlayerLandscape
            prefs[Keys.AUDIO_SYNC_OFFSET_MS] = settings.audioSyncOffsetMs
            prefs[Keys.TMDB_API_KEY] = settings.tmdbApiKey
            prefs[Keys.TMDB_ENRICHMENT_ENABLED] = settings.tmdbEnrichmentEnabled
            prefs[Keys.TIMESHIFT_BUFFER_MINUTES] = settings.timeshiftBufferMinutes
            prefs[Keys.TRAKT_CLIENT_ID] = settings.traktClientId
            prefs[Keys.TRAKT_CLIENT_SECRET] = settings.traktClientSecret
            prefs[Keys.TRAKT_ACCESS_TOKEN] = settings.traktAccessToken
            prefs[Keys.TRAKT_REFRESH_TOKEN] = settings.traktRefreshToken
            prefs[Keys.TRAKT_USERNAME] = settings.traktUsername
            prefs[Keys.TRAKT_AUTO_SCROBBLE] = settings.traktAutoScrobble
            prefs[Keys.MINIMIZE_MINI_PLAYER] = settings.minimizeToMiniPlayerOnBack
            prefs[Keys.REMOTE_KEY_BINDINGS] = settings.remoteKeyBindingsJson
            prefs[Keys.WEBDAV_URL] = settings.webdavUrl
            prefs[Keys.WEBDAV_USERNAME] = settings.webdavUsername
            prefs[Keys.WEBDAV_PASSWORD] = settings.webdavPassword
            prefs[Keys.WEBDAV_AUTO_SYNC] = settings.webdavAutoSyncEnabled
            prefs[Keys.WEBDAV_LAST_SYNC_MS] = settings.webdavLastSyncMs
            prefs[Keys.APP_LANGUAGE] = settings.appLanguage
            prefs[Keys.SHOW_ALL_PLAYLISTS_CAT] = settings.showAllPlaylistsCategory
            prefs[Keys.SHOW_FAVORITES_CAT] = settings.showFavoritesCategory
            prefs[Keys.SHOW_ALL_CHANNELS_CAT] = settings.showAllChannelsCategory
            prefs[Keys.GROUPS_SORT_MODE] = settings.groupsSortMode.name
            prefs[Keys.CHANNELS_SORT_MODE] = settings.channelsSortMode.name
            prefs[Keys.CHANNEL_NAME_EDITOR_ENABLED] = settings.channelNameEditorEnabled
            prefs[Keys.CHANNEL_PREFIXES_REMOVE] = settings.channelPrefixesToRemove
            prefs[Keys.CHANNEL_SUFFIXES_REMOVE] = settings.channelSuffixesToRemove
            prefs[Keys.RECENT_CHANNELS_COUNT] = settings.recentChannelsCount
            prefs[Keys.HISTORY_RETENTION_DAYS] = settings.historyRetentionDays
            prefs[Keys.HISTORY_MIN_WATCH_SEC] = settings.historyMinWatchSeconds
            prefs[Keys.REQUIRE_PIN_SETTINGS] = settings.requirePinForSettings
            prefs[Keys.REQUIRE_PIN_CHANNEL_OPTIONS] = settings.requirePinForChannelOptions
            prefs[Keys.FOCUS_HIGHLIGHT_COLOR_HEX] = settings.focusHighlightColorHex
            prefs[Keys.UI_FONT_SCALE] = settings.uiFontScale
            prefs[Keys.OVERLAY_TRANSPARENCY] = settings.overlayTransparency
            prefs[Keys.HOME_LAYOUT] = settings.homeLayoutCsv
            prefs[Keys.SIDEBAR_ORDER_CSV] = settings.sidebarOrderCsv
            prefs[Keys.UPDATE_EPG_ON_PLAYLIST_CHANGE] = settings.updateEpgOnPlaylistChange
            prefs[Keys.AUDIO_PASSTHROUGH_ENABLED] = settings.audioPassthroughEnabled
            prefs[Keys.EXTERNAL_PLAYER_MODE] = settings.externalPlayerMode.name
            prefs[Keys.DVR_FOLDER_TREE_URI] = settings.dvrFolderTreeUri
            prefs[Keys.DVR_START_PADDING_MIN] = settings.dvrStartPaddingMinutes
            prefs[Keys.DVR_END_PADDING_MIN] = settings.dvrEndPaddingMinutes
            prefs[Keys.TV_GUIDE_KEY_BINDINGS] = settings.tvGuideKeyBindingsJson
            prefs[Keys.SUBTITLE_FONT_FAMILY] = settings.subtitleFontFamily.name
            prefs[Keys.SUBTITLE_TEXT_COLOR_HEX] = settings.subtitleTextColorHex
            prefs[Keys.SUBTITLE_EDGE_STYLE] = settings.subtitleEdgeStyle.name
            prefs[Keys.SUBTITLE_POSITION] = settings.subtitlePosition.name
            prefs[Keys.DUAL_SUBTITLES_ENABLED] = settings.dualSubtitlesEnabled
            prefs[Keys.ONLINE_SUBTITLES_FREE_ENABLED] = settings.onlineSubtitlesFreeEnabled
            prefs[Keys.ONLINE_SUBTITLES_AUTO_FETCH] = settings.onlineSubtitlesAutoFetch
            prefs[Keys.OPENSUBTITLES_API_KEY] = settings.openSubtitlesApiKey
            prefs[Keys.NON_SEAMLESS_AFR] = settings.nonSeamlessAutoFrameRate
            prefs[Keys.AUTO_TUNE_REMINDERS] = settings.autoTuneReminders
            prefs[Keys.LOW_RAM_MODE] = settings.lowRamMode
            prefs[Keys.NAS_SHARE_URL] = settings.nasShareUrl
            prefs[Keys.NAS_SHARE_USERNAME] = settings.nasShareUsername
            prefs[Keys.NAS_SHARE_PASSWORD] = settings.nasSharePassword
            prefs[Keys.NAS_AUTO_UPLOAD_DVR] = settings.nasAutoUploadDvr
            prefs[Keys.NAS_AUTO_UPLOAD_BACKUP] = settings.nasAutoUploadBackup
        }
    }
}
