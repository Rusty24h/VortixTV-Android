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
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.StartupBehavior
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEncoding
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
    }

    val settingsFlow: Flow<VortixSettings> = context.vortixDataStore.data.map { prefs ->
        VortixSettings(
            accentTheme = prefs[Keys.ACCENT_THEME]?.let { runCatching { AccentTheme.valueOf(it) }.getOrNull() }
                ?: AccentTheme.CLASSIC_BLUE,
            surfaceStyle = prefs[Keys.SURFACE_STYLE]?.let { runCatching { SurfaceStyle.valueOf(it) }.getOrNull() }
                ?: SurfaceStyle.LIQUID_GLASS,
            parentalPin = prefs[Keys.PARENTAL_PIN] ?: "",
            parentalLockEnabled = prefs[Keys.PARENTAL_LOCK_ENABLED] ?: false,
            zapDebounceMs = prefs[Keys.ZAP_DEBOUNCE_MS] ?: 350,
            bufferProfile = prefs[Keys.BUFFER_PROFILE]?.let { runCatching { BufferProfile.valueOf(it) }.getOrNull() }
                ?: BufferProfile.BALANCED,
            subtitleEncoding = prefs[Keys.SUBTITLE_ENCODING]?.let { runCatching { SubtitleEncoding.valueOf(it) }.getOrNull() }
                ?: SubtitleEncoding.UTF_8,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18,
            subtitleOffsetMs = prefs[Keys.SUBTITLE_OFFSET_MS] ?: 0L,
            subtitleBgOpacity = prefs[Keys.SUBTITLE_BG_OPACITY] ?: 0.65f,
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
            tmdbApiKey = prefs[Keys.TMDB_API_KEY] ?: "",
            tmdbEnrichmentEnabled = prefs[Keys.TMDB_ENRICHMENT_ENABLED] ?: true,
            timeshiftBufferMinutes = prefs[Keys.TIMESHIFT_BUFFER_MINUTES] ?: 15,
            traktClientId = prefs[Keys.TRAKT_CLIENT_ID] ?: "",
            traktClientSecret = prefs[Keys.TRAKT_CLIENT_SECRET] ?: "",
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
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "system"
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
        }
    }
}
