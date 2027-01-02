package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ProviderType(val label: String) {
    M3U("M3U / MPEG-DASH"),
    XTREAM("Xtream Codes API"),
    STALKER("Stalker MAG Portal")
}

enum class ContentType(val label: String) {
    LIVE("Live TV"),
    VOD("Movies"),
    SERIES("Series"),
    RADIO("Radio")
}

enum class StbModel(val label: String, val userAgentHeader: String) {
    MAG250("MAG250", "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 250 Safari/533.3"),
    MAG254("MAG254", "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 254 Safari/533.3"),
    MAG322("MAG322", "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 4 rev: 2721 Mobile Safari/533.3")
}

enum class DrmScheme(val badge: String) {
    NONE(""),
    WIDEVINE("Widevine"),
    PLAYREADY("PlayReady"),
    CLEARKEY("ClearKey")
}

enum class AccentTheme(val displayName: String, val primaryHex: Long, val glowHex: Long) {
    CLASSIC_BLUE("Classic Blue", 0xFF3B82F6, 0xFF60A5FA),
    ROYAL_PURPLE("Royal Purple", 0xFF8B5CF6, 0xFFA78BFA),
    CYBER_CYAN("Cyber Cyan", 0xFF06B6D4, 0xFF22D3EE),
    EMERALD_GREEN("Emerald Green", 0xFF10B981, 0xFF34D399),
    CRIMSON_RED("Crimson Red", 0xFFEF4444, 0xFFF87171),
    GOLD_AMBER("Gold Amber", 0xFFF59E0B, 0xFFFBBF24),
    ROSE_QUARTZ("Rose Quartz", 0xFFEC4899, 0xFFF472B6)
}

enum class SurfaceStyle(val displayName: String) {
    LIQUID_GLASS("Liquid Glass"),
    CLASSIC_DARK("Classic Dark"),
    BLACK_OLED("Black OLED")
}

enum class BufferProfile(
    val displayName: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForRebufferMs: Int
) {
    NONE("None (Zero Buffer)", 500, 2000, 250, 500),
    LOW_LATENCY("Small (Fast Zap)", 3000, 12000, 1000, 2000),
    BALANCED("Normal", 8000, 30000, 2000, 4000),
    HIGH_STABILITY("Large", 15000, 60000, 4000, 8000),
    VERY_LARGE("Very Large", 25000, 90000, 5000, 10000)
}

enum class LiveSortMode(val label: String) {
    PLAYLIST_ORDER("Playlist Order"),
    ALPHABETICAL("A–Z"),
    MANUAL("Manual")
}

enum class ExternalPlayerMode(val label: String) {
    OFF("Off (Built-in Player)"),
    ALWAYS("Always"),
    VOD_ONLY("Movies & Series Only"),
    LIVE_ONLY("Live TV Only")
}

enum class StreamOutputFormat(val label: String, val extension: String) {
    HLS("HLS (.m3u8)", "m3u8"),
    MPEG_TS("MPEG-TS (.ts)", "ts")
}

enum class UserAgentPreset(val label: String, val headerValue: String) {
    VORTIX("VortixTV (Default)", "VortixTV-Android/2.0 (ExoPlayer/Media3)"),
    TIVIMATE("TiviMate Compatible", "TiviMate/5.1.0 (Android TV)"),
    VLC("VLC Media Player", "VLC/3.0.20 LibVLC/3.0.20"),
    LAVF("FFmpeg / Lavf", "Lavf/60.16.100"),
    MAG_STB("MAG STB Emulation", "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 254 Safari/533.3")
}

enum class SubtitleEncoding(val label: String, val charsetName: String) {
    UTF_8("UTF-8", "UTF-8"),
    UTF_16LE("UTF-16LE", "UTF-16LE"),
    WINDOWS_1256("Arabic (Win-1256)", "windows-1256"),
    ISO_8859_1("Latin-1 (ISO-8859-1)", "ISO-8859-1")
}

enum class SubtitleFontFamily(val label: String) {
    ROUNDED("Rounded"),
    SANS("Sans-Serif"),
    SERIF("Serif"),
    MONO("Monospace")
}

enum class SubtitleEdgeStyle(val label: String) {
    NONE("None"),
    OUTLINE("Outline"),
    DROP_SHADOW("Drop Shadow"),
    RAISED("Raised"),
    DEPRESSED("Depressed")
}

enum class SubtitlePosition(val label: String) {
    BOTTOM("Bottom"),
    MIDDLE("Middle"),
    TOP("Top")
}

enum class StartupBehavior(val label: String, val description: String) {
    HOME("Home Screen", "Open the VortixTV Home dashboard"),
    LIVE_GUIDE("Live TV Guide", "Jump straight into the 2D TV Guide"),
    LAST_CHANNEL("Last Played Channel", "Auto-tune the last watched Live channel"),
    MOVIES("Movies", "Open the Movies catalog"),
    SERIES("Series", "Open the Series catalog"),
    MULTIVIEW("Multi-View", "Open the Multi-View split-screen deck"),
    GLOBAL_SEARCH("Global Search", "Open unified Global Search")
}

enum class DvrStatus(val label: String) {
    SCHEDULED("Scheduled"),
    RECORDING("Recording"),
    COMPLETED("Recorded"),
    FAILED("Failed")
}

enum class CinemaSortMode(val label: String) {
    DEFAULT("Default"),
    RATING_DESC("Top Rated"),
    YEAR_DESC("Newest"),
    TITLE_ASC("A–Z")
}

enum class DownloadStatus(val label: String) {
    QUEUED("Queued"),
    DOWNLOADING("Downloading"),
    PAUSED("Paused"),
    COMPLETED("Downloaded"),
    FAILED("Failed")
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarColorHex: Long = 0xFF3B82F6,
    val pin: String = "",
    val isKidsMode: Boolean = false,
    val isDefault: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "profile_stream_state",
    primaryKeys = ["profileId", "streamId"],
    indices = [
        Index(value = ["profileId", "isFavorite"]),
        Index(value = ["profileId", "lastWatchedAt"])
    ]
)
data class ProfileStreamStateEntity(
    val profileId: Long,
    val streamId: Long,
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Entity(
    tableName = "offline_downloads",
    indices = [Index(value = ["streamId", "episodeId"])]
)
data class OfflineDownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val streamId: Long,
    val episodeId: Long = 0L,
    val title: String,
    val subtitle: String = "",
    val posterUrl: String = "",
    val sourceUrl: String,
    val filePath: String,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "providers")
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: ProviderType,
    val url: String,
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val stbModel: StbModel = StbModel.MAG254,
    val epgUrl: String = "",
    val customUserAgent: String = "",
    val stalkerToken: String = "",
    val portalEndpoint: String = "",
    val accountStatus: String = "",
    val expiryDate: String = "",
    val maxConnections: String = "",
    val isActive: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val channelCount: Int = 0,
    val vodCount: Int = 0,
    val seriesCount: Int = 0
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["providerId", "contentType"]),
        Index(value = ["externalId", "providerId", "contentType"], unique = true),
        Index(
            name = "idx_categories_contentType_isHidden_isPinned_sortOrder",
            value = ["contentType", "isHidden", "isPinned", "sortOrder"]
        )
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val externalId: String,
    val name: String,
    val contentType: ContentType,
    val sortOrder: Int = 0,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val customName: String = ""
)

fun CategoryEntity.effectiveName(): String = customName.ifBlank { name }

@Entity(
    tableName = "stream_items",
    indices = [
        Index(value = ["providerId", "contentType", "categoryExternalId"]),
        Index(value = ["contentType", "sortOrder"]),
        Index(value = ["contentType", "categoryExternalId", "sortOrder"]),
        Index(value = ["contentType", "isFavorite"]),
        Index(value = ["contentType", "lastWatchedAt"]),
        Index(value = ["epgChannelId"]),
        Index(value = ["title"]),
        Index(name = "idx_stream_items_isInWatchlist", value = ["isInWatchlist"]),
        Index(name = "idx_stream_items_isWatched", value = ["isWatched"]),
        Index(name = "idx_stream_items_isHidden", value = ["isHidden"]),
        Index(name = "idx_stream_items_customGroupName", value = ["customGroupName"]),
        Index(name = "idx_stream_items_isFavorite_isHidden", value = ["isFavorite", "isHidden"]),
        Index(
            name = "idx_stream_items_isHidden_isWatched_lastWatchedAt",
            value = ["isHidden", "isWatched", "lastWatchedAt"]
        ),
        Index(name = "idx_stream_items_contentType_channelNumber", value = ["contentType", "channelNumber"]),
        Index(
            name = "idx_stream_items_contentType_isHidden_providerId_sortOrder",
            value = ["contentType", "isHidden", "providerId", "sortOrder"]
        ),
        Index(
            name = "idx_stream_items_contentType_isHidden_categoryExternalId_sortOrder",
            value = ["contentType", "isHidden", "categoryExternalId", "sortOrder"]
        )
    ]
)
data class StreamItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val externalId: String,
    val categoryExternalId: String,
    val categoryName: String = "",
    val contentType: ContentType,
    val title: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val backdropUrl: String = "",
    val epgChannelId: String = "",
    val channelNumber: Int = 0,
    val drmScheme: DrmScheme = DrmScheme.NONE,
    val drmLicenseUri: String = "",
    val drmClearKeyJson: String = "",
    val drmHeadersJson: String = "",
    val drmCustomData: String = "",
    val drmServerCert: String = "",
    val drmMultiSession: Boolean = true,
    val httpHeadersJson: String = "",
    val catchupType: String = "",
    val catchupDays: Int = 0,
    val catchupSource: String = "",
    val containerExt: String = "",
    val stalkerCmd: String = "",
    val year: String = "",
    val rating: String = "",
    val plot: String = "",
    val genres: String = "",
    val director: String = "",
    val cast: String = "",
    val trailerUrl: String = "",
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val sortOrder: Int = 0,
    val backupLinksJson: String = "",
    val isHidden: Boolean = false,
    val customEpgChannelId: String = "",
    val favoriteSortOrder: Int = 0,
    val customGroupName: String = "",
    val isInWatchlist: Boolean = false,
    val isWatched: Boolean = false,
    val customLogoUrl: String = "",
    val traktId: String = "",
    val customTitle: String = "",
    val epgOffsetMinutes: Int = 0,
    val preferredAudioLang: String = "",
    val preferredSubtitleLang: String = "",
    val preferredAspectMode: String = ""
)

fun StreamItemEntity.effectiveTitle(): String = customTitle.ifBlank { title }

@Entity(
    tableName = "episodes",
    indices = [Index(value = ["providerId", "seriesExternalId", "seasonNumber", "episodeNumber"])]
)
data class EpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val seriesExternalId: String,
    val externalId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val plot: String = "",
    val durationSec: Int = 0,
    val stillUrl: String = "",
    val streamUrl: String,
    val containerExt: String = "mp4",
    val resumePositionMs: Long = 0L,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "epg_programs",
    indices = [
        Index(value = ["epgChannelId", "startTimeMs"]),
        Index(value = ["endTimeMs"]),
        Index(name = "idx_epg_programs_providerId", value = ["providerId"]),
        Index(name = "idx_epg_programs_startTimeMs_endTimeMs", value = ["startTimeMs", "endTimeMs"]),
        Index(name = "idx_epg_programs_hasArchive_endTimeMs", value = ["hasArchive", "endTimeMs"])
    ]
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val epgChannelId: String,
    val title: String,
    val description: String = "",
    val category: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long,
    val hasArchive: Boolean = false
)

@Entity(
    tableName = "epg_channel_aliases",
    indices = [
        Index(value = ["aliasKey"]),
        Index(value = ["providerId"])
    ]
)
data class EpgChannelAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val aliasKey: String,
    val epgChannelId: String
)

@Entity(tableName = "dvr_recordings")
data class DvrRecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val channelTitle: String,
    val programTitle: String,
    val streamUrl: String,
    val filePath: String,
    val startedAtMs: Long,
    val endedAtMs: Long = 0L,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val status: DvrStatus = DvrStatus.RECORDING
)

@Entity(tableName = "scheduled_dvr")
data class ScheduledDvrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val channelTitle: String,
    val programTitle: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val workRequestId: String = "",
    val status: DvrStatus = DvrStatus.SCHEDULED
)

@Entity(
    tableName = "program_reminders",
    indices = [Index(name = "idx_program_reminders_startTimeMs", value = ["startTimeMs"])]
)
data class ProgramReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val channelTitle: String,
    val programTitle: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val isTriggered: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val autoTune: Boolean = false
)

@Entity(
    tableName = "series_link_rules",
    indices = [Index(name = "idx_series_link_rules_enabled", value = ["isEnabled"])]
)
data class SeriesLinkRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleQuery: String,
    val channelId: Long = 0L,
    val channelTitle: String = "",
    val providerId: Long = 0L,
    val isEnabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "epg_sources",
    indices = [Index(name = "idx_epg_sources_priority", value = ["priority"])]
)
data class EpgSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val priority: Int = 0,
    val isEnabled: Boolean = true,
    val programCount: Int = 0,
    val lastSyncedAt: Long = 0L,
    val lastStatus: String = ""
)

@Entity(tableName = "custom_groups")
data class CustomGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val providerId: Long = 0L,
    val sortOrder: Int = 0,
    val isHidden: Boolean = false,
    val isLocked: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_group_members",
    primaryKeys = ["customGroupId", "streamId"],
    indices = [
        Index(value = ["streamId"]),
        Index(value = ["customGroupId", "sortOrder"])
    ]
)
data class CustomGroupMemberEntity(
    val customGroupId: Long,
    val streamId: Long,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "program_watch_history",
    indices = [
        Index(value = ["watchedAtMs"]),
        Index(value = ["channelId", "startTimeMs"])
    ]
)
data class ProgramWatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val channelTitle: String,
    val channelLogo: String = "",
    val programTitle: String,
    val programDescription: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long,
    val watchedAtMs: Long = System.currentTimeMillis(),
    val hasCatchUp: Boolean = true,
    val catchUpUrl: String = ""
)

enum class RemoteButtonKey(val label: String) {
    DPAD_UP("D-Pad Up"),
    DPAD_DOWN("D-Pad Down"),
    DPAD_LEFT("D-Pad Left"),
    DPAD_RIGHT("D-Pad Right"),
    LONG_OK("Long-Press OK"),
    MENU_KEY("Menu Button"),
    RED_KEY("Red Key"),
    GREEN_KEY("Green Key"),
    YELLOW_KEY("Yellow Key"),
    BLUE_KEY("Blue Key"),
    LONG_UP("Long-Press Up"),
    LONG_DOWN("Long-Press Down"),
    LONG_LEFT("Long-Press Left"),
    LONG_RIGHT("Long-Press Right"),
    BACK_KEY("Back Button"),
    LONG_BACK("Long-Press Back")
}

enum class RemoteActionTarget(val label: String) {
    DEFAULT("Default"),
    SHOW_OSD("Show / Hide OSD"),
    CHANNEL_UP("Next Channel (CH +)"),
    CHANNEL_DOWN("Prev Channel (CH −)"),
    MINI_ZAP("Groups & Channels Overlay"),
    TRACKS_PANEL("Audio / Subtitles / Sleep"),
    TELEMETRY("Toggle Telemetry HUD"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    ASPECT_MODE("Cycle Aspect Ratio"),
    TIMESHIFT_REWIND("Timeshift Rewind −10s"),
    MULTI_VIEW("Add to Multi-View"),
    MINIMIZE_MINI_PLAYER("Minimize to Mini-Player"),
    RECORD_DVR("Start / Stop DVR"),
    PREVIOUS_CHANNEL("Previous Channel (Last 2)"),
    OPEN_SEARCH("Open Global Search"),
    CORNER_PROGRAM_INFO("Corner Program Info"),
    CHANNELS_PREVIEW_LIST("Channels & Schedule Preview"),
    CATCHUP_HISTORY("Catch-Up Watch History"),
    OPEN_EPG("Open TV Guide (EPG)"),
    VIDEO_QUALITY("Video Quality Picker"),
    EXTERNAL_PLAYER("Open External Player"),
    PIP_MODE("Picture-in-Picture")
}

object RemoteKeyBindings {
    fun parse(json: String): Map<RemoteButtonKey, RemoteActionTarget> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(json)
            val map = LinkedHashMap<RemoteButtonKey, RemoteActionTarget>()
            RemoteButtonKey.entries.forEach { key ->
                val raw = obj.optString(key.name, "")
                val target = runCatching { RemoteActionTarget.valueOf(raw) }.getOrNull()
                if (target != null && target != RemoteActionTarget.DEFAULT) {
                    map[key] = target
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun encode(bindings: Map<RemoteButtonKey, RemoteActionTarget>): String {
        val obj = org.json.JSONObject()
        bindings.forEach { (k, v) ->
            if (v != RemoteActionTarget.DEFAULT) obj.put(k.name, v.name)
        }
        return if (obj.length() == 0) "" else obj.toString()
    }

    fun resolve(key: RemoteButtonKey, bindings: Map<RemoteButtonKey, RemoteActionTarget>): RemoteActionTarget {
        return bindings[key] ?: RemoteActionTarget.DEFAULT
    }
}

enum class TvGuideButtonKey(val label: String) {
    LONG_OK("Long-Press OK"),
    LONG_BACK("Long-Press Back"),
    LONG_LEFT("Long-Press Left"),
    LONG_RIGHT("Long-Press Right"),
    MENU_KEY("Menu Button"),
    RED_KEY("Red Key"),
    GREEN_KEY("Green Key"),
    YELLOW_KEY("Yellow Key"),
    BLUE_KEY("Blue Key")
}

enum class TvGuideActionTarget(val label: String) {
    DEFAULT("Default"),
    RETURN_TO_PLAYER("Return to Playing Channel"),
    CHANNEL_OPTIONS("Channel Options"),
    MANAGE_FAVORITES("Bulk Manage Favorites"),
    COPY_MOVE_CHANNELS("Bulk Copy / Move Channels"),
    CATCHUP_DAYS("Open Catch-Up Days"),
    OPEN_SEARCH("Open Global Search"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    JUMP_TOP_GROUPS("Jump to Top of Groups")
}

object TvGuideKeyBindings {
    fun parse(json: String): Map<TvGuideButtonKey, TvGuideActionTarget> {
        if (json.isBlank()) return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(json)
            val map = LinkedHashMap<TvGuideButtonKey, TvGuideActionTarget>()
            TvGuideButtonKey.entries.forEach { key ->
                val raw = obj.optString(key.name, "")
                val target = runCatching { TvGuideActionTarget.valueOf(raw) }.getOrNull()
                if (target != null && target != TvGuideActionTarget.DEFAULT) {
                    map[key] = target
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun encode(bindings: Map<TvGuideButtonKey, TvGuideActionTarget>): String {
        val obj = org.json.JSONObject()
        bindings.forEach { (k, v) ->
            if (v != TvGuideActionTarget.DEFAULT) obj.put(k.name, v.name)
        }
        return if (obj.length() == 0) "" else obj.toString()
    }

    fun resolve(key: TvGuideButtonKey, bindings: Map<TvGuideButtonKey, TvGuideActionTarget>): TvGuideActionTarget {
        return bindings[key] ?: TvGuideActionTarget.DEFAULT
    }
}

data class VortixSettings(
    val accentTheme: AccentTheme = AccentTheme.CLASSIC_BLUE,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.LIQUID_GLASS,
    val parentalPin: String = "",
    val parentalLockEnabled: Boolean = false,
    val zapDebounceMs: Int = 150,
    val bufferProfile: BufferProfile = BufferProfile.BALANCED,
    val subtitleEncoding: SubtitleEncoding = SubtitleEncoding.UTF_8,
    val subtitleFontSizeSp: Int = 18,
    val subtitleOffsetMs: Long = 0L,
    val subtitleBgOpacity: Float = 0.0f,
    val subtitleFontFamily: SubtitleFontFamily = SubtitleFontFamily.ROUNDED,
    val subtitleTextColorHex: Long = 0xFFFFFFFFL,
    val subtitleEdgeStyle: SubtitleEdgeStyle = SubtitleEdgeStyle.RAISED,
    val subtitlePosition: SubtitlePosition = SubtitlePosition.BOTTOM,
    val dualSubtitlesEnabled: Boolean = false,
    val onlineSubtitlesFreeEnabled: Boolean = true,
    val onlineSubtitlesAutoFetch: Boolean = false,
    val openSubtitlesApiKey: String = "",
    val oledIdleMinutes: Int = 5,
    val autoPlayNextEpisode: Boolean = true,
    val skipIntroSeconds: Int = 85,
    val preferHardwareDecoding: Boolean = true,
    val autoFrameRateEnabled: Boolean = true,
    val activeProfileId: Long = 1L,
    // TiviMate-grade TV Guide, Player & Appearance settings
    val preferredStreamFormat: StreamOutputFormat = StreamOutputFormat.HLS,
    val userAgentPreset: UserAgentPreset = UserAgentPreset.VORTIX,
    val defaultAspectModeName: String = "FIT",
    val epgOffsetMinutes: Int = 0,
    val epgUpdateHours: Int = 12,
    val osdTimeoutSeconds: Int = 5,
    val showChannelNumbers: Boolean = true,
    val showEpgPreview: Boolean = true,
    val hideSeparatorChannels: Boolean = true,
    val use24HourClock: Boolean = true,
    val showPlayerClock: Boolean = true,
    val autoReconnectStream: Boolean = true,
    val confirmBackToExit: Boolean = false,
    // Startup, Boot, Preferred Track Languages & Silent Updates
    val startupBehavior: StartupBehavior = StartupBehavior.HOME,
    val autoStartOnBoot: Boolean = false,
    val syncPlaylistsOnStartup: Boolean = false,
    val lastPlayedChannelId: Long = 0L,
    val preferredAudioLanguage: String = "",
    val preferredSubtitleLanguage: String = "",
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckMs: Long = 0L,
    // Mobile Gestures, Audio Sync & TMDB Metadata Enrichment
    val autoRotatePlayerLandscape: Boolean = true,
    val audioSyncOffsetMs: Long = 0L,
    val tmdbApiKey: String = "",
    val tmdbEnrichmentEnabled: Boolean = true,
    // Live TV Timeshift Buffer & Trakt.tv Sync
    val timeshiftBufferMinutes: Int = 15,
    val traktClientId: String = "",
    val traktClientSecret: String = "",
    val traktAccessToken: String = "",
    val traktRefreshToken: String = "",
    val traktUsername: String = "",
    val traktAutoScrobble: Boolean = true,
    // Persistent Mini-Player, Remote Remapping & Cross-Device WebDAV Cloud Sync
    val minimizeToMiniPlayerOnBack: Boolean = false,
    val remoteKeyBindingsJson: String = "",
    val webdavUrl: String = "",
    val webdavUsername: String = "",
    val webdavPassword: String = "",
    val webdavAutoSyncEnabled: Boolean = false,
    val webdavLastSyncMs: Long = 0L,
    // 43-Language App Display Localization ("system" or BCP-47 code e.g. "en", "ar", "pt-BR")
    val appLanguage: String = "system",
    // TV Guide organization, sorting, channel name cleaning & history
    val showAllPlaylistsCategory: Boolean = true,
    val showFavoritesCategory: Boolean = true,
    val showAllChannelsCategory: Boolean = true,
    val groupsSortMode: LiveSortMode = LiveSortMode.PLAYLIST_ORDER,
    val channelsSortMode: LiveSortMode = LiveSortMode.PLAYLIST_ORDER,
    val channelNameEditorEnabled: Boolean = false,
    val channelPrefixesToRemove: String = "",
    val channelSuffixesToRemove: String = "",
    val recentChannelsCount: Int = 10,
    val historyRetentionDays: Int = 7,
    val historyMinWatchSeconds: Int = 10,
    // Granular parental PIN gates & appearance tuning
    val requirePinForSettings: Boolean = false,
    val requirePinForChannelOptions: Boolean = false,
    val focusHighlightColorHex: Long = 0xFFFFFFFFL,
    val uiFontScale: Float = 1.0f,
    val overlayTransparency: Float = 0.85f,
    val homeLayoutCsv: String = "",
    val sidebarOrderCsv: String = "",
    // EPG sync, audio passthrough, external player, DVR storage/padding & TV Guide remote remapping
    val updateEpgOnPlaylistChange: Boolean = true,
    val audioPassthroughEnabled: Boolean = false,
    val externalPlayerMode: ExternalPlayerMode = ExternalPlayerMode.OFF,
    val dvrFolderTreeUri: String = "",
    val dvrStartPaddingMinutes: Int = 2,
    val dvrEndPaddingMinutes: Int = 5,
    val tvGuideKeyBindingsJson: String = "",
    // Non-seamless HDMI AFR, Auto-Tune Reminders, Low-RAM / Firestick mode & NAS Network Share
    val nonSeamlessAutoFrameRate: Boolean = false,
    val autoTuneReminders: Boolean = false,
    val lowRamMode: Boolean = false,
    val nasShareUrl: String = "",
    val nasShareUsername: String = "",
    val nasSharePassword: String = "",
    val nasAutoUploadDvr: Boolean = false,
    val nasAutoUploadBackup: Boolean = false
)

data class StreamTelemetry(
    val resolution: String = "—",
    val fps: String = "—",
    val videoCodec: String = "—",
    val audioCodec: String = "—",
    val audioChannels: String = "—",
    val videoBitrateKbps: Int = 0,
    val hdrMode: String = "SDR",
    val drmStatus: String = "Clear",
    val bufferSeconds: Float = 0f,
    val droppedFrames: Int = 0,
    val healthLabel: String = "Connecting"
)

data class SyncProgress(
    val isSyncing: Boolean = false,
    val stage: String = "",
    val detail: String = "",
    val progress: Float = 0f,
    val error: String? = null
)
