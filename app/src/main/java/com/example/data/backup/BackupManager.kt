package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.PreferencesRepository
import com.example.data.local.VortixDatabase
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StartupBehavior
import com.example.data.model.StbModel
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SurfaceStyle
import com.example.data.model.UserAgentPreset
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val providersCount: Int,
    val favoritesCount: Int,
    val settingsRestored: Boolean
)

class BackupManager(
    private val context: Context,
    private val database: VortixDatabase,
    private val preferencesRepository: PreferencesRepository
) {
    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 4)
        root.put("app", "VortixTV-Android")
        root.put("exportedAt", System.currentTimeMillis())

        val settings = preferencesRepository.getCurrent()
        val settingsObj = JSONObject().apply {
            put("accentTheme", settings.accentTheme.name)
            put("surfaceStyle", settings.surfaceStyle.name)
            put("parentalLockEnabled", settings.parentalLockEnabled)
            put("parentalPin", settings.parentalPin)
            put("zapDebounceMs", settings.zapDebounceMs)
            put("bufferProfile", settings.bufferProfile.name)
            put("subtitleEncoding", settings.subtitleEncoding.name)
            put("subtitleFontSizeSp", settings.subtitleFontSizeSp)
            put("subtitleOffsetMs", settings.subtitleOffsetMs)
            put("subtitleBgOpacity", settings.subtitleBgOpacity.toDouble())
            put("oledIdleMinutes", settings.oledIdleMinutes)
            put("autoPlayNextEpisode", settings.autoPlayNextEpisode)
            put("skipIntroSeconds", settings.skipIntroSeconds)
            put("preferHardwareDecoding", settings.preferHardwareDecoding)
            put("autoFrameRateEnabled", settings.autoFrameRateEnabled)
            put("activeProfileId", settings.activeProfileId)
            put("preferredStreamFormat", settings.preferredStreamFormat.name)
            put("userAgentPreset", settings.userAgentPreset.name)
            put("defaultAspectModeName", settings.defaultAspectModeName)
            put("epgOffsetMinutes", settings.epgOffsetMinutes)
            put("epgUpdateHours", settings.epgUpdateHours)
            put("osdTimeoutSeconds", settings.osdTimeoutSeconds)
            put("showChannelNumbers", settings.showChannelNumbers)
            put("showEpgPreview", settings.showEpgPreview)
            put("hideSeparatorChannels", settings.hideSeparatorChannels)
            put("use24HourClock", settings.use24HourClock)
            put("showPlayerClock", settings.showPlayerClock)
            put("autoReconnectStream", settings.autoReconnectStream)
            put("confirmBackToExit", settings.confirmBackToExit)
            put("startupBehavior", settings.startupBehavior.name)
            put("autoStartOnBoot", settings.autoStartOnBoot)
            put("syncPlaylistsOnStartup", settings.syncPlaylistsOnStartup)
            put("preferredAudioLanguage", settings.preferredAudioLanguage)
            put("preferredSubtitleLanguage", settings.preferredSubtitleLanguage)
            put("autoCheckUpdates", settings.autoCheckUpdates)
            put("autoRotatePlayerLandscape", settings.autoRotatePlayerLandscape)
            put("audioSyncOffsetMs", settings.audioSyncOffsetMs)
            put("tmdbApiKey", settings.tmdbApiKey)
            put("tmdbEnrichmentEnabled", settings.tmdbEnrichmentEnabled)
        }
        root.put("settings", settingsObj)

        val profilesArray = JSONArray()
        database.userProfileDao().getAll().forEach { profile ->
            profilesArray.put(JSONObject().apply {
                put("name", profile.name)
                put("avatarColorHex", profile.avatarColorHex)
                put("pin", profile.pin)
                put("isKidsMode", profile.isKidsMode)
                put("isDefault", profile.isDefault)
            })
        }
        root.put("profiles", profilesArray)

        val providersArray = JSONArray()
        database.providerDao().getAll().forEach { p ->
            providersArray.put(JSONObject().apply {
                put("name", p.name)
                put("type", p.type.name)
                put("url", p.url)
                put("username", p.username)
                put("password", p.password)
                put("macAddress", p.macAddress)
                put("stbModel", p.stbModel.name)
                put("epgUrl", p.epgUrl)
                put("customUserAgent", p.customUserAgent)
                put("isActive", p.isActive)
            })
        }
        root.put("providers", providersArray)

        val favoritesArray = JSONArray()
        database.streamDao().getFavorites().forEach { item ->
            favoritesArray.put(JSONObject().apply {
                put("title", item.title)
                put("streamUrl", item.streamUrl)
                put("contentType", item.contentType.name)
            })
        }
        root.put("favorites", favoritesArray)

        val categoryRulesArray = JSONArray()
        database.categoryDao().getAll()
            .filter { it.isPinned || it.isHidden || it.isLocked }
            .forEach { cat ->
                categoryRulesArray.put(JSONObject().apply {
                    put("name", cat.name)
                    put("contentType", cat.contentType.name)
                    put("isPinned", cat.isPinned)
                    put("isHidden", cat.isHidden)
                    put("isLocked", cat.isLocked)
                })
            }
        root.put("categoryRules", categoryRulesArray)

        root.toString(2)
    }

    suspend fun exportToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportToJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open destination file")
            BackupSummary(
                providersCount = database.providerDao().getAll().size,
                favoritesCount = database.streamDao().getFavorites().size,
                settingsRestored = true
            )
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read backup file")
            importFromJson(raw)
        }
    }

    suspend fun importFromJson(raw: String): BackupSummary = withContext(Dispatchers.IO) {
        val root = JSONObject(raw)
        var settingsRestored = false
        root.optJSONObject("settings")?.let { s ->
            val current = preferencesRepository.getCurrent()
            val restored = VortixSettings(
                accentTheme = runCatching { AccentTheme.valueOf(s.optString("accentTheme")) }.getOrDefault(current.accentTheme),
                surfaceStyle = runCatching { SurfaceStyle.valueOf(s.optString("surfaceStyle")) }.getOrDefault(current.surfaceStyle),
                parentalPin = s.optString("parentalPin", current.parentalPin),
                parentalLockEnabled = s.optBoolean("parentalLockEnabled", current.parentalLockEnabled),
                zapDebounceMs = s.optInt("zapDebounceMs", current.zapDebounceMs),
                bufferProfile = runCatching { BufferProfile.valueOf(s.optString("bufferProfile")) }.getOrDefault(current.bufferProfile),
                subtitleEncoding = runCatching { SubtitleEncoding.valueOf(s.optString("subtitleEncoding")) }.getOrDefault(current.subtitleEncoding),
                subtitleFontSizeSp = s.optInt("subtitleFontSizeSp", current.subtitleFontSizeSp),
                subtitleOffsetMs = s.optLong("subtitleOffsetMs", current.subtitleOffsetMs),
                subtitleBgOpacity = s.optDouble("subtitleBgOpacity", current.subtitleBgOpacity.toDouble()).toFloat(),
                oledIdleMinutes = s.optInt("oledIdleMinutes", current.oledIdleMinutes),
                autoPlayNextEpisode = s.optBoolean("autoPlayNextEpisode", current.autoPlayNextEpisode),
                skipIntroSeconds = s.optInt("skipIntroSeconds", current.skipIntroSeconds),
                preferHardwareDecoding = s.optBoolean("preferHardwareDecoding", current.preferHardwareDecoding),
                autoFrameRateEnabled = s.optBoolean("autoFrameRateEnabled", current.autoFrameRateEnabled),
                activeProfileId = s.optLong("activeProfileId", current.activeProfileId),
                preferredStreamFormat = runCatching { StreamOutputFormat.valueOf(s.optString("preferredStreamFormat")) }.getOrDefault(current.preferredStreamFormat),
                userAgentPreset = runCatching { UserAgentPreset.valueOf(s.optString("userAgentPreset")) }.getOrDefault(current.userAgentPreset),
                defaultAspectModeName = s.optString("defaultAspectModeName", current.defaultAspectModeName),
                epgOffsetMinutes = s.optInt("epgOffsetMinutes", current.epgOffsetMinutes),
                epgUpdateHours = s.optInt("epgUpdateHours", current.epgUpdateHours),
                osdTimeoutSeconds = s.optInt("osdTimeoutSeconds", current.osdTimeoutSeconds),
                showChannelNumbers = s.optBoolean("showChannelNumbers", current.showChannelNumbers),
                showEpgPreview = s.optBoolean("showEpgPreview", current.showEpgPreview),
                hideSeparatorChannels = s.optBoolean("hideSeparatorChannels", current.hideSeparatorChannels),
                use24HourClock = s.optBoolean("use24HourClock", current.use24HourClock),
                showPlayerClock = s.optBoolean("showPlayerClock", current.showPlayerClock),
                autoReconnectStream = s.optBoolean("autoReconnectStream", current.autoReconnectStream),
                confirmBackToExit = s.optBoolean("confirmBackToExit", current.confirmBackToExit),
                startupBehavior = runCatching { StartupBehavior.valueOf(s.optString("startupBehavior")) }.getOrDefault(current.startupBehavior),
                autoStartOnBoot = s.optBoolean("autoStartOnBoot", current.autoStartOnBoot),
                syncPlaylistsOnStartup = s.optBoolean("syncPlaylistsOnStartup", current.syncPlaylistsOnStartup),
                lastPlayedChannelId = current.lastPlayedChannelId,
                preferredAudioLanguage = s.optString("preferredAudioLanguage", current.preferredAudioLanguage),
                preferredSubtitleLanguage = s.optString("preferredSubtitleLanguage", current.preferredSubtitleLanguage),
                autoCheckUpdates = s.optBoolean("autoCheckUpdates", current.autoCheckUpdates),
                lastUpdateCheckMs = current.lastUpdateCheckMs,
                autoRotatePlayerLandscape = s.optBoolean("autoRotatePlayerLandscape", current.autoRotatePlayerLandscape),
                audioSyncOffsetMs = s.optLong("audioSyncOffsetMs", current.audioSyncOffsetMs),
                tmdbApiKey = s.optString("tmdbApiKey", current.tmdbApiKey),
                tmdbEnrichmentEnabled = s.optBoolean("tmdbEnrichmentEnabled", current.tmdbEnrichmentEnabled)
            )
            preferencesRepository.saveAll(restored)
            settingsRestored = true
        }

        val profilesArray = root.optJSONArray("profiles")
        if (profilesArray != null && profilesArray.length() > 0) {
            val existingNames = database.userProfileDao().getAll().map { it.name.lowercase() }.toMutableSet()
            for (i in 0 until profilesArray.length()) {
                val p = profilesArray.getJSONObject(i)
                val name = p.optString("name", "").trim()
                if (name.isNotBlank() && existingNames.add(name.lowercase())) {
                    database.userProfileDao().insert(
                        UserProfileEntity(
                            name = name,
                            avatarColorHex = p.optLong("avatarColorHex", 0xFF3B82F6L),
                            pin = p.optString("pin", ""),
                            isKidsMode = p.optBoolean("isKidsMode", false),
                            isDefault = p.optBoolean("isDefault", false)
                        )
                    )
                }
            }
        }

        val providersArray = root.optJSONArray("providers") ?: JSONArray()
        var importedProviders = 0
        for (i in 0 until providersArray.length()) {
            val p = providersArray.getJSONObject(i)
            val entity = ProviderEntity(
                name = p.optString("name", "Imported Source ${i + 1}"),
                type = runCatching { ProviderType.valueOf(p.optString("type")) }.getOrDefault(ProviderType.M3U),
                url = p.optString("url", ""),
                username = p.optString("username", ""),
                password = p.optString("password", ""),
                macAddress = p.optString("macAddress", ""),
                stbModel = runCatching { StbModel.valueOf(p.optString("stbModel")) }.getOrDefault(StbModel.MAG254),
                epgUrl = p.optString("epgUrl", ""),
                customUserAgent = p.optString("customUserAgent", ""),
                isActive = p.optBoolean("isActive", true)
            )
            if (entity.url.isNotBlank()) {
                database.providerDao().insert(entity)
                importedProviders++
            }
        }

        val favCount = root.optJSONArray("favorites")?.length() ?: 0
        BackupSummary(
            providersCount = importedProviders,
            favoritesCount = favCount,
            settingsRestored = settingsRestored
        )
    }
}
