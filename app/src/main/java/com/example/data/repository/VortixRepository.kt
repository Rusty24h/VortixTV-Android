package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CategoryStreamCount
import com.example.data.local.PreferencesRepository
import com.example.data.local.VortixDatabase
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.CustomGroupEntity
import com.example.data.model.CustomGroupMemberEntity
import com.example.data.model.DrmScheme
import com.example.data.model.DvrStatus
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.ProfileStreamStateEntity
import com.example.data.model.ProgramReminderEntity
import com.example.data.model.ProgramWatchHistoryEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.ScheduledDvrEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SyncProgress
import com.example.data.model.UserProfileEntity
import com.example.data.parser.M3uPlaylistParser
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.EnrichedMediaMetadata
import com.example.data.remote.StalkerPortalClient
import com.example.data.remote.XtreamCodesClient
import com.example.data.sync.ScheduledDvrScheduler
import com.example.player.VortixDrmEngine
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class VortixRepository(
    private val context: Context,
    val database: VortixDatabase,
    val okHttpClient: OkHttpClient,
    private val syncOkHttpClient: OkHttpClient = okHttpClient,
    private val preferencesRepository: PreferencesRepository = PreferencesRepository(context)
) {
    private val xtreamClient = XtreamCodesClient(syncOkHttpClient)
    private val stalkerClient = StalkerPortalClient(syncOkHttpClient)

    private data class CachedM3uRefresh(
        val fetchedAtMs: Long,
        val items: List<StreamItemEntity>
    )
    private val m3uRefreshCache = ConcurrentHashMap<Long, CachedM3uRefresh>()
    private val m3uRefreshLocks = ConcurrentHashMap<Long, Mutex>()

    private val _syncProgress = MutableStateFlow(SyncProgress())
    val syncProgress: StateFlow<SyncProgress> = _syncProgress.asStateFlow()

    val providersFlow: Flow<List<ProviderEntity>> = database.providerDao().observeAll()
    val favoritesFlow: Flow<List<StreamItemEntity>> = database.streamDao().observeFavorites()
    val watchlistFlow: Flow<List<StreamItemEntity>> = database.streamDao().observeWatchlist()
    val continueWatchingFlow: Flow<List<StreamItemEntity>> = database.streamDao().observeContinueWatching()
    val drmChannelsFlow: Flow<List<StreamItemEntity>> = database.streamDao().observeDrmChannels()
    val dvrRecordingsFlow = database.dvrDao().observeAll()
    val scheduledDvrFlow: Flow<List<ScheduledDvrEntity>> = database.scheduledDvrDao().observeAll()
    val hiddenChannelsFlow: Flow<List<StreamItemEntity>> = database.streamDao().observeHiddenChannels()
    val customGroupNamesFlow: Flow<List<String>> = database.streamDao().observeCustomGroupNames()
    val profilesFlow: Flow<List<UserProfileEntity>> = database.userProfileDao().observeAll()
    val offlineDownloadsFlow: Flow<List<OfflineDownloadEntity>> = database.offlineDownloadDao().observeAll()

    suspend fun ensureDefaultProfile(): UserProfileEntity = withContext(Dispatchers.IO) {
        val existing = database.userProfileDao().getAll()
        if (existing.isNotEmpty()) return@withContext existing.first()
        val defaultProfile = UserProfileEntity(
            id = 1L,
            name = "Main",
            avatarColorHex = 0xFF3B82F6L,
            pin = "",
            isKidsMode = false
        )
        database.userProfileDao().insert(defaultProfile)
        defaultProfile
    }

    suspend fun createProfile(
        name: String,
        avatarColorHex: Long,
        pin: String,
        isKidsMode: Boolean
    ): UserProfileEntity = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifBlank { if (isKidsMode) "Kids" else "Viewer" }
        val profile = UserProfileEntity(
            name = cleanName,
            avatarColorHex = avatarColorHex,
            pin = pin.filter { it.isDigit() }.take(4),
            isKidsMode = isKidsMode
        )
        val id = database.userProfileDao().insert(profile)
        profile.copy(id = id)
    }

    suspend fun deleteProfile(profileId: Long) = withContext(Dispatchers.IO) {
        if (profileId == 1L) return@withContext
        database.profileStreamStateDao().deleteForProfile(profileId)
        database.userProfileDao().deleteById(profileId)
    }

    fun observeFavoritesForProfile(profileId: Long): Flow<List<StreamItemEntity>> =
        database.profileStreamStateDao().observeFavoritesForProfile(profileId)

    fun observeContinueWatchingForProfile(profileId: Long): Flow<List<StreamItemEntity>> =
        database.profileStreamStateDao().observeContinueWatchingForProfile(profileId)

    fun observeCategories(type: ContentType, includeHidden: Boolean = false): Flow<List<CategoryEntity>> =
        database.categoryDao().observeByType(type, includeHidden)

    fun observeAllCategories(): Flow<List<CategoryEntity>> = database.categoryDao().observeAll()

    fun observeStreams(
        type: ContentType,
        categoryExtId: String = "",
        query: String = "",
        providerId: Long = 0L
    ): Flow<List<StreamItemEntity>> {
        val q = query.trim()
        return when {
            categoryExtId.isEmpty() && q.isEmpty() -> database.streamDao().observeByType(type, providerId)
            categoryExtId.isNotEmpty() && q.isEmpty() -> database.streamDao().observeByTypeAndCategory(type, categoryExtId, providerId)
            categoryExtId.isEmpty() -> database.streamDao().searchByType(type, q, providerId)
            else -> database.streamDao().searchByTypeAndCategory(type, categoryExtId, q, providerId)
        }
    }

    fun observeCategoryCounts(type: ContentType): Flow<List<CategoryStreamCount>> =
        database.streamDao().observeCategoryCounts(type)

    suspend fun findChannelByNumber(channelNumber: Int): StreamItemEntity? = withContext(Dispatchers.IO) {
        database.streamDao().findByChannelNumber(ContentType.LIVE, channelNumber)
    }

    fun observeCount(type: ContentType): Flow<Int> = database.streamDao().observeCount(type)

    fun observeEpgWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>> =
        database.epgDao().observeWindow(windowStartMs, windowEndMs)

    fun observeEpgAliases(): Flow<Map<String, String>> =
        database.epgAliasDao().observeAll().map { rows ->
            val map = HashMap<String, String>(rows.size)
            for (row in rows) {
                map.putIfAbsent(row.aliasKey, row.epgChannelId)
            }
            map
        }.flowOn(Dispatchers.Default)

    suspend fun getStreamById(id: Long): StreamItemEntity? = withContext(Dispatchers.IO) {
        database.streamDao().getById(id)
    }

    suspend fun clearEpgCache() = withContext(Dispatchers.IO) {
        database.epgDao().clearAll()
        database.epgAliasDao().clearAll()
    }

    fun observeCatchUpPrograms(): Flow<List<EpgProgramEntity>> =
        database.epgDao().observeCatchUpPrograms(System.currentTimeMillis())

    fun observeEpisodes(providerId: Long, seriesExternalId: String): Flow<List<EpisodeEntity>> =
        database.episodeDao().observeForSeries(providerId, seriesExternalId)

    suspend fun toggleFavorite(item: StreamItemEntity, profileId: Long = 1L) = withContext(Dispatchers.IO) {
        val existing = database.profileStreamStateDao().getState(profileId, item.id)
        val nextFav = !(existing?.isFavorite ?: item.isFavorite)
        database.profileStreamStateDao().upsert(
            (existing ?: ProfileStreamStateEntity(profileId = profileId, streamId = item.id))
                .copy(isFavorite = nextFav)
        )
        if (profileId == 1L) {
            database.streamDao().setFavorite(item.id, nextFav)
        }
    }

    suspend fun recordWatchProgress(itemId: Long, positionMs: Long, durationMs: Long, profileId: Long = 1L) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = database.profileStreamStateDao().getState(profileId, itemId)
        database.profileStreamStateDao().upsert(
            (existing ?: ProfileStreamStateEntity(profileId = profileId, streamId = itemId)).copy(
                lastWatchedAt = now,
                resumePositionMs = positionMs,
                durationMs = durationMs
            )
        )
        if (profileId == 1L) {
            database.streamDao().updateWatchProgress(
                id = itemId,
                timestamp = now,
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    suspend fun updateEpisodeProgress(episodeId: Long, positionMs: Long, completed: Boolean) {
        database.episodeDao().updateProgress(episodeId, positionMs, completed)
    }

    suspend fun setEpisodeCompleted(episodeId: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        database.episodeDao().setCompleted(episodeId, completed)
    }

    suspend fun setInWatchlist(id: Long, inWatchlist: Boolean) = withContext(Dispatchers.IO) {
        database.streamDao().setInWatchlist(id, inWatchlist)
    }

    suspend fun setWatched(id: Long, watched: Boolean) = withContext(Dispatchers.IO) {
        database.streamDao().setWatched(id, watched)
    }

    suspend fun setCustomLogoUrl(id: Long, logoUrl: String) = withContext(Dispatchers.IO) {
        database.streamDao().setCustomLogoUrl(id, logoUrl.trim())
    }

    suspend fun getWatchlistItems(): List<StreamItemEntity> = withContext(Dispatchers.IO) {
        database.streamDao().getWatchlistItems()
    }

    suspend fun getWatchedCinemaItems(): List<StreamItemEntity> = withContext(Dispatchers.IO) {
        database.streamDao().getWatchedCinemaItems()
    }

    suspend fun applyTraktRemoteStates(
        remoteWatchedTitles: Set<String>,
        remoteWatchlistTitles: Set<String>
    ): Int = withContext(Dispatchers.IO) {
        if (remoteWatchedTitles.isEmpty() && remoteWatchlistTitles.isEmpty()) return@withContext 0
        var updated = 0
        val cinemaPool = database.streamDao().getByType(ContentType.VOD, limit = 1500) +
            database.streamDao().getByType(ContentType.SERIES, limit = 1500)
        for (item in cinemaPool) {
            val norm = com.example.data.remote.OnlineSubtitleClient.cleanMediaTitleForSearch(item.title)
                .ifBlank { item.title }
                .trim()
                .lowercase(Locale.US)
            if (norm in remoteWatchedTitles && !item.isWatched) {
                database.streamDao().setWatched(item.id, true)
                updated++
            }
            if (norm in remoteWatchlistTitles && !item.isInWatchlist) {
                database.streamDao().setInWatchlist(item.id, true)
                updated++
            }
        }
        updated
    }

    suspend fun setCategoryPinned(id: Long, pinned: Boolean) = database.categoryDao().setPinned(id, pinned)
    suspend fun setCategoryHidden(id: Long, hidden: Boolean) = database.categoryDao().setHidden(id, hidden)
    suspend fun setCategoryLocked(id: Long, locked: Boolean) = database.categoryDao().setLocked(id, locked)
    suspend fun renameCategory(id: Long, customName: String) = withContext(Dispatchers.IO) {
        database.categoryDao().setCustomName(id, customName.trim())
    }

    suspend fun renameChannel(id: Long, customTitle: String) = withContext(Dispatchers.IO) {
        database.streamDao().setCustomTitle(id, customTitle.trim())
    }

    suspend fun setChannelEpgOffset(id: Long, offsetMinutes: Int) = withContext(Dispatchers.IO) {
        database.streamDao().setEpgOffsetMinutes(id, offsetMinutes.coerceIn(-720, 720))
    }

    suspend fun saveChannelTrackPreferences(
        id: Long,
        audioLang: String,
        subLang: String,
        aspectMode: String
    ) = withContext(Dispatchers.IO) {
        if (id > 0L) {
            database.streamDao().setTrackPreferences(id, audioLang.trim(), subLang.trim(), aspectMode.trim())
        }
    }

    suspend fun renameCustomGroup(groupId: Long, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isNotBlank()) {
            database.customGroupDao().renameGroup(groupId, clean)
        }
    }

    // Series-Link Auto-Record rules
    fun observeSeriesLinkRules(): Flow<List<com.example.data.model.SeriesLinkRuleEntity>> =
        database.seriesLinkDao().observeAll()

    suspend fun addSeriesLinkRule(
        titleQuery: String,
        channelId: Long = 0L,
        channelTitle: String = "",
        providerId: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val clean = titleQuery.trim()
        if (clean.isBlank()) return@withContext 0L
        val existing = database.seriesLinkDao().getAll()
        existing.firstOrNull {
            it.titleQuery.equals(clean, ignoreCase = true) && it.channelId == channelId
        }?.let { return@withContext it.id }
        database.seriesLinkDao().insert(
            com.example.data.model.SeriesLinkRuleEntity(
                titleQuery = clean,
                channelId = channelId,
                channelTitle = channelTitle.trim(),
                providerId = providerId,
                isEnabled = true
            )
        )
    }

    suspend fun setSeriesLinkEnabled(id: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        database.seriesLinkDao().setEnabled(id, enabled)
    }

    suspend fun deleteSeriesLinkRule(id: Long) = withContext(Dispatchers.IO) {
        database.seriesLinkDao().deleteById(id)
    }

    suspend fun getEnabledSeriesLinkRules(): List<com.example.data.model.SeriesLinkRuleEntity> =
        withContext(Dispatchers.IO) { database.seriesLinkDao().getEnabled() }

    suspend fun findUpcomingSeriesLinkMatches(nowMs: Long = System.currentTimeMillis()): List<Pair<StreamItemEntity, EpgProgramEntity>> =
        withContext(Dispatchers.IO) {
            val rules = database.seriesLinkDao().getEnabled()
            if (rules.isEmpty()) return@withContext emptyList()
            val liveChannels = database.streamDao().getByType(ContentType.LIVE, limit = 5000)
                .filterNot { it.isHidden }
            if (liveChannels.isEmpty()) return@withContext emptyList()
            val channelById = liveChannels.associateBy { it.id }
            val channelByEpg = HashMap<String, StreamItemEntity>(liveChannels.size)
            for (ch in liveChannels) {
                val epgKey = ch.customEpgChannelId.ifBlank { ch.epgChannelId }.trim().lowercase(Locale.US)
                if (epgKey.isNotEmpty()) channelByEpg.putIfAbsent(epgKey, ch)
            }
            val matches = ArrayList<Pair<StreamItemEntity, EpgProgramEntity>>()
            val seen = HashSet<String>()
            for (rule in rules) {
                val q = rule.titleQuery.trim()
                if (q.length < 2) continue
                val programs = database.epgDao().searchPrograms(q, nowMs, limit = 80)
                for (prog in programs) {
                    if (prog.startTimeMs <= nowMs) continue
                    val targetCh = if (rule.channelId > 0L) {
                        channelById[rule.channelId]?.takeIf { ch ->
                            val k = ch.customEpgChannelId.ifBlank { ch.epgChannelId }
                            k.equals(prog.epgChannelId, ignoreCase = true) ||
                                XmltvEpgParser.normalizeXmltvLookupKey(ch.title) == XmltvEpgParser.normalizeXmltvLookupKey(prog.epgChannelId)
                        }
                    } else {
                        channelByEpg[prog.epgChannelId.trim().lowercase(Locale.US)]
                    } ?: continue
                    val dedupKey = "${targetCh.id}|${prog.startTimeMs}|${prog.title.lowercase(Locale.US)}"
                    if (seen.add(dedupKey)) {
                        matches.add(targetCh to prog)
                    }
                }
            }
            matches
        }

    fun observeStreamsByCustomGroup(groupName: String): Flow<List<StreamItemEntity>> =
        database.streamDao().observeByCustomGroup(groupName)

    suspend fun setChannelHidden(id: Long, hidden: Boolean) = withContext(Dispatchers.IO) {
        database.streamDao().setHidden(id, hidden)
    }

    suspend fun unhideAllChannels() = withContext(Dispatchers.IO) {
        database.streamDao().unhideAll()
    }

    suspend fun setCustomEpgChannelId(id: Long, epgId: String) = withContext(Dispatchers.IO) {
        database.streamDao().setCustomEpgChannelId(id, epgId.trim())
    }

    suspend fun setCustomGroupName(id: Long, groupName: String) = withContext(Dispatchers.IO) {
        database.streamDao().setCustomGroupName(id, groupName.trim())
    }

    suspend fun reorderFavorites(orderedIds: List<Long>) = withContext(Dispatchers.IO) {
        orderedIds.forEachIndexed { idx, streamId ->
            database.streamDao().setFavoriteSortOrder(streamId, idx + 1)
        }
    }

    // Custom Groups (v12 many-to-many tables)
    fun observeCustomGroups(): Flow<List<CustomGroupEntity>> =
        database.customGroupDao().observeAll()

    fun observeCustomGroupCounts(): Flow<Map<Long, Int>> =
        database.customGroupDao().observeGroupMemberCounts().map { rows ->
            rows.associate { it.customGroupId to it.count }
        }.flowOn(Dispatchers.Default)

    suspend fun createCustomGroup(name: String, providerId: Long = 0L): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return@withContext 0L
        val existing = database.customGroupDao().getAll()
        existing.firstOrNull {
            it.name.trim().equals(cleanName, ignoreCase = true) && it.providerId == providerId
        }?.let { return@withContext it.id }
        val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        database.customGroupDao().insertGroup(
            CustomGroupEntity(
                name = cleanName,
                providerId = providerId,
                sortOrder = nextOrder
            )
        )
    }

    suspend fun deleteCustomGroup(groupId: Long) = withContext(Dispatchers.IO) {
        database.customGroupDao().deleteMembersForGroup(groupId)
        database.customGroupDao().deleteGroupById(groupId)
    }

    suspend fun setCustomGroupHidden(groupId: Long, hidden: Boolean) = withContext(Dispatchers.IO) {
        database.customGroupDao().setHidden(groupId, hidden)
    }

    suspend fun setCustomGroupLocked(groupId: Long, locked: Boolean) = withContext(Dispatchers.IO) {
        database.customGroupDao().setLocked(groupId, locked)
    }

    suspend fun reorderCustomGroups(orderedIds: List<Long>) = withContext(Dispatchers.IO) {
        orderedIds.forEachIndexed { idx, groupId ->
            database.customGroupDao().setSortOrder(groupId, idx)
        }
    }

    suspend fun bulkCopyOrMoveChannelsToCustomGroup(
        streamIds: List<Long>,
        targetGroupId: Long,
        moveFromSourceGroupId: Long? = null
    ) = withContext(Dispatchers.IO) {
        if (streamIds.isEmpty() || targetGroupId <= 0L) return@withContext
        val existingIds = database.customGroupDao().getMemberIdsForGroup(targetGroupId)
        var nextOrder = existingIds.size
        val toInsert = ArrayList<CustomGroupMemberEntity>(streamIds.size)
        val existingSet = existingIds.toHashSet()
        for (sid in streamIds.distinct()) {
            if (sid <= 0L) continue
            if (sid !in existingSet) {
                toInsert.add(CustomGroupMemberEntity(customGroupId = targetGroupId, streamId = sid, sortOrder = nextOrder++))
            }
            if (moveFromSourceGroupId != null && moveFromSourceGroupId > 0L && moveFromSourceGroupId != targetGroupId) {
                database.customGroupDao().deleteMember(moveFromSourceGroupId, sid)
            }
        }
        if (toInsert.isNotEmpty()) {
            database.customGroupDao().insertMembers(toInsert)
        }
    }

    suspend fun removeChannelFromCustomGroup(groupId: Long, streamId: Long) = withContext(Dispatchers.IO) {
        database.customGroupDao().deleteMember(groupId, streamId)
    }

    fun observeCustomGroupStreams(groupId: Long): Flow<List<StreamItemEntity>> =
        database.customGroupDao().observeMembersForGroup(groupId)

    suspend fun reorderCustomGroupMembers(groupId: Long, orderedStreamIds: List<Long>) = withContext(Dispatchers.IO) {
        orderedStreamIds.forEachIndexed { idx, streamId ->
            database.customGroupDao().setMemberSortOrder(groupId, streamId, idx)
        }
    }

    // Manual Group & Channel Reordering
    suspend fun reorderCategories(orderedCategoryIds: List<Long>) = withContext(Dispatchers.IO) {
        orderedCategoryIds.forEachIndexed { idx, catId ->
            database.categoryDao().setSortOrder(catId, idx)
        }
    }

    suspend fun reorderChannels(orderedStreamIds: List<Long>) = withContext(Dispatchers.IO) {
        orderedStreamIds.forEachIndexed { idx, streamId ->
            database.streamDao().setSortOrder(streamId, idx + 1)
        }
    }

    // Bulk Favorites Management
    suspend fun setFavoritesBulk(streamIds: List<Long>, favorite: Boolean, profileId: Long = 1L) = withContext(Dispatchers.IO) {
        val profileDao = database.profileStreamStateDao()
        val streamDao = database.streamDao()
        for (sid in streamIds.distinct()) {
            if (sid <= 0L) continue
            val existing = profileDao.getState(profileId, sid)
            profileDao.upsert(
                (existing ?: ProfileStreamStateEntity(profileId = profileId, streamId = sid))
                    .copy(isFavorite = favorite)
            )
            if (profileId == 1L) {
                streamDao.setFavorite(sid, favorite)
            }
        }
    }

    fun observeRecentLiveChannels(limit: Int = 25): Flow<List<StreamItemEntity>> =
        database.streamDao().observeRecentLiveChannels(limit)

    // 7-Day Catch-Up Days EPG Query
    suspend fun getChannelEpgForDays(channel: StreamItemEntity, daysBack: Int = 7): List<EpgProgramEntity> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val safeDays = daysBack.coerceIn(1, 30)
            val fromMs = nowMs - safeDays.toLong() * 86_400_000L
            val toMs = nowMs + 86_400_000L

            val candidateIds = LinkedHashSet<String>()
            if (channel.customEpgChannelId.isNotBlank()) candidateIds.add(channel.customEpgChannelId.trim())
            if (channel.epgChannelId.isNotBlank()) candidateIds.add(channel.epgChannelId.trim())
            if (channel.externalId.isNotBlank()) candidateIds.add(channel.externalId.trim())

            val aliases = database.epgAliasDao().getAll()
            if (aliases.isNotEmpty()) {
                val aliasMap = HashMap<String, String>(aliases.size)
                for (a in aliases) aliasMap.putIfAbsent(a.aliasKey, a.epgChannelId)
                val tokens = LinkedHashSet<String>()
                if (channel.customEpgChannelId.isNotBlank()) {
                    tokens.addAll(XmltvEpgParser.buildXmltvLookupTokens(channel.customEpgChannelId, isChannelId = true))
                }
                if (channel.epgChannelId.isNotBlank()) {
                    tokens.addAll(XmltvEpgParser.buildXmltvLookupTokens(channel.epgChannelId, isChannelId = true))
                }
                tokens.addAll(XmltvEpgParser.buildXmltvLookupTokens(channel.title, isChannelId = false))
                for (tok in tokens) {
                    aliasMap[tok]?.let { mapped -> if (mapped.isNotBlank()) candidateIds.add(mapped) }
                }
            }

            if (candidateIds.isEmpty()) return@withContext emptyList()
            val raw = database.epgDao().getProgramsForChannelInRange(candidateIds.toList(), fromMs, toMs)
            val dedup = LinkedHashMap<Pair<Long, String>, EpgProgramEntity>(raw.size)
            for (p in raw) {
                val key = p.startTimeMs to p.title.trim().lowercase(Locale.US)
                val prev = dedup[key]
                if (prev == null || (!prev.hasArchive && p.hasArchive)) {
                    dedup[key] = p
                }
            }
            dedup.values.sortedBy { it.startTimeMs }
        }

    // Program Watch History
    suspend fun recordProgramWatch(
        channel: StreamItemEntity,
        programTitle: String,
        programDescription: String = "",
        startTimeMs: Long,
        endTimeMs: Long,
        hasCatchUp: Boolean = true,
        catchUpUrl: String = "",
        retentionDays: Int = 7
    ) = withContext(Dispatchers.IO) {
        val cleanTitle = programTitle.trim()
        if (cleanTitle.isBlank()) return@withContext
        val nowMs = System.currentTimeMillis()
        database.programWatchHistoryDao().upsertRecent(
            ProgramWatchHistoryEntity(
                channelId = channel.id,
                channelTitle = channel.title,
                channelLogo = channel.customLogoUrl.ifBlank { channel.logoUrl },
                programTitle = cleanTitle,
                programDescription = programDescription.trim(),
                startTimeMs = startTimeMs,
                endTimeMs = endTimeMs,
                watchedAtMs = nowMs,
                hasCatchUp = hasCatchUp,
                catchUpUrl = catchUpUrl
            )
        )
        val cutoff = nowMs - retentionDays.coerceIn(1, 90).toLong() * 86_400_000L
        database.programWatchHistoryDao().deleteOlderThan(cutoff)
    }

    fun observeProgramWatchHistory(retentionDays: Int = 7, limit: Int = 100): Flow<List<ProgramWatchHistoryEntity>> {
        val minWatchedAt = System.currentTimeMillis() - retentionDays.coerceIn(1, 90).toLong() * 86_400_000L
        return database.programWatchHistoryDao().observeRecent(minWatchedAtMs = minWatchedAt, limit = limit)
    }

    suspend fun clearProgramWatchHistory() = withContext(Dispatchers.IO) {
        database.programWatchHistoryDao().clearAll()
    }

    suspend fun deleteProgramWatchHistoryEntry(id: Long) = withContext(Dispatchers.IO) {
        database.programWatchHistoryDao().deleteById(id)
    }

    suspend fun scheduleDvrRecording(channel: StreamItemEntity, program: EpgProgramEntity): ScheduledDvrEntity =
        withContext(Dispatchers.IO) {
            val cfg = runCatching { preferencesRepository.getCurrent() }.getOrNull()
            val startPadMs = (cfg?.dvrStartPaddingMinutes ?: 2).coerceIn(0, 30) * 60_000L
            val endPadMs = (cfg?.dvrEndPaddingMinutes ?: 5).coerceIn(0, 60) * 60_000L
            val paddedStartMs = (program.startTimeMs - startPadMs).coerceAtLeast(System.currentTimeMillis() + 2_000L)
            val paddedEndMs = (program.endTimeMs + endPadMs).coerceAtLeast(paddedStartMs + 60_000L)
            val draft = ScheduledDvrEntity(
                channelId = channel.id,
                channelTitle = channel.title,
                programTitle = program.title,
                startTimeMs = paddedStartMs,
                endTimeMs = paddedEndMs,
                status = DvrStatus.SCHEDULED
            )
            val id = database.scheduledDvrDao().insert(draft)
            val withId = draft.copy(id = id)
            val workId = ScheduledDvrScheduler.schedule(context, withId)
            val finalized = withId.copy(workRequestId = workId)
            database.scheduledDvrDao().insert(finalized)
            finalized
        }

    suspend fun cancelScheduledDvr(scheduled: ScheduledDvrEntity) = withContext(Dispatchers.IO) {
        ScheduledDvrScheduler.cancel(context, scheduled.workRequestId)
        database.scheduledDvrDao().deleteById(scheduled.id)
    }

    // EPG Program Reminders
    fun observeUpcomingReminders(): Flow<List<ProgramReminderEntity>> =
        database.programReminderDao().observeUpcoming(System.currentTimeMillis())

    suspend fun getDueReminders(horizonMs: Long): List<ProgramReminderEntity> = withContext(Dispatchers.IO) {
        database.programReminderDao().getDueReminders(horizonMs, System.currentTimeMillis())
    }

    suspend fun scheduleProgramReminder(
        channel: StreamItemEntity,
        program: EpgProgramEntity
    ): ProgramReminderEntity = withContext(Dispatchers.IO) {
        val existing = database.programReminderDao().getAll().firstOrNull {
            !it.isTriggered && it.channelId == channel.id && it.startTimeMs == program.startTimeMs
        }
        val reminder = ProgramReminderEntity(
            id = existing?.id ?: 0L,
            channelId = channel.id,
            channelTitle = channel.title,
            programTitle = program.title,
            startTimeMs = program.startTimeMs,
            endTimeMs = program.endTimeMs
        )
        val id = database.programReminderDao().insert(reminder)
        reminder.copy(id = id)
    }

    suspend fun markReminderTriggered(id: Long) = withContext(Dispatchers.IO) {
        database.programReminderDao().markTriggered(id)
    }

    suspend fun cancelProgramReminder(id: Long) = withContext(Dispatchers.IO) {
        database.programReminderDao().deleteById(id)
    }

    // Multi-Source XMLTV EPG Manager
    fun observeEpgSources(): Flow<List<EpgSourceEntity>> =
        database.epgSourceDao().observeAll()

    suspend fun addEpgSource(name: String, url: String): EpgSourceEntity = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val cleanName = name.trim().ifBlank {
            runCatching { Uri.parse(cleanUrl).host.orEmpty() }.getOrDefault("").ifBlank { "XMLTV Guide" }
        }
        val nextPriority = (database.epgSourceDao().getAll().maxOfOrNull { it.priority } ?: -1) + 1
        val entity = EpgSourceEntity(
            name = cleanName,
            url = cleanUrl,
            priority = nextPriority,
            isEnabled = true
        )
        val id = database.epgSourceDao().insert(entity)
        entity.copy(id = id)
    }

    suspend fun updateEpgSource(source: EpgSourceEntity) = withContext(Dispatchers.IO) {
        database.epgSourceDao().update(source)
    }

    suspend fun deleteEpgSource(source: EpgSourceEntity) = withContext(Dispatchers.IO) {
        val syntheticProviderId = -1000L - source.id
        database.epgDao().deleteForProvider(syntheticProviderId)
        database.epgAliasDao().deleteForProvider(syntheticProviderId)
        database.epgSourceDao().deleteById(source.id)
    }

    suspend fun syncEpgSource(source: EpgSourceEntity): Int = withContext(Dispatchers.IO) {
        val cleanUrl = source.url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            database.epgSourceDao().updateSyncResult(
                id = source.id,
                count = source.programCount,
                syncedAt = System.currentTimeMillis(),
                status = "Failed: Invalid URL"
            )
            return@withContext 0
        }
        val syntheticProviderId = -1000L - source.id
        runCatching {
            val req = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "VortixTV-Android/2.1")
                .build()
            syncOkHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val stream = resp.body?.byteStream() ?: error("Empty XMLTV response")
                val parsedEpg = XmltvEpgParser.parseWithAliases(stream, syntheticProviderId, maxPrograms = 30_000)
                database.epgDao().deleteForProvider(syntheticProviderId)
                database.epgAliasDao().deleteForProvider(syntheticProviderId)
                if (parsedEpg.programs.isNotEmpty()) {
                    database.epgDao().insertChunked(parsedEpg.programs)
                }
                if (parsedEpg.aliases.isNotEmpty()) {
                    database.epgAliasDao().insertChunked(parsedEpg.aliases)
                }
                val count = parsedEpg.programs.size
                val status = if (count > 0) "Synced $count programs" else "Synced (0 programs)"
                database.epgSourceDao().updateSyncResult(
                    id = source.id,
                    count = count,
                    syncedAt = System.currentTimeMillis(),
                    status = status
                )
                count
            }
        }.getOrElse { err ->
            val msg = err.message?.take(120).orEmpty().ifBlank { "Network error" }
            database.epgSourceDao().updateSyncResult(
                id = source.id,
                count = source.programCount,
                syncedAt = System.currentTimeMillis(),
                status = "Failed: $msg"
            )
            0
        }
    }

    suspend fun enrichStreamMetadata(item: StreamItemEntity, meta: EnrichedMediaMetadata): StreamItemEntity =
        withContext(Dispatchers.IO) {
            val updated = item.copy(
                logoUrl = item.logoUrl.ifBlank { meta.posterUrl },
                backdropUrl = item.backdropUrl.ifBlank { meta.backdropUrl.ifBlank { meta.posterUrl } },
                plot = item.plot.ifBlank { meta.plot },
                rating = item.rating.ifBlank { meta.rating },
                year = item.year.ifBlank { meta.year },
                genres = item.genres.ifBlank { meta.genres },
                director = item.director.ifBlank { meta.director },
                cast = item.cast.ifBlank { meta.cast },
                trailerUrl = item.trailerUrl.ifBlank { meta.trailerUrl }
            )
            if (updated != item && item.id > 0L) {
                database.streamDao().updateMetadata(
                    id = updated.id,
                    logoUrl = updated.logoUrl,
                    backdropUrl = updated.backdropUrl,
                    plot = updated.plot,
                    rating = updated.rating,
                    year = updated.year,
                    genres = updated.genres,
                    director = updated.director,
                    cast = updated.cast,
                    trailerUrl = updated.trailerUrl
                )
            }
            updated
        }

    suspend fun reconcileProviderCounts() = withContext(Dispatchers.IO) {
        val allProviders = database.providerDao().getAll()
        for (p in allProviders) {
            val live = database.streamDao().countByProviderAndType(p.id, ContentType.LIVE) +
                database.streamDao().countByProviderAndType(p.id, ContentType.RADIO)
            val vod = database.streamDao().countByProviderAndType(p.id, ContentType.VOD)
            val series = database.streamDao().countByProviderAndType(p.id, ContentType.SERIES)
            val total = live + vod + series
            if (total > 0 && (p.channelCount != live || p.vodCount != vod || p.seriesCount != series || p.accountStatus.isBlank())) {
                database.providerDao().update(
                    p.copy(
                        channelCount = live,
                        vodCount = vod,
                        seriesCount = series,
                        accountStatus = p.accountStatus.ifBlank { "Active" }
                    )
                )
            }
        }
    }

    suspend fun syncExternalEpgSources(): Int = withContext(Dispatchers.IO) {
        val extraEpgSources = database.epgSourceDao().getEnabled()
        var total = 0
        for (src in extraEpgSources) {
            total += syncEpgSource(src)
        }
        total
    }

    suspend fun deleteProvider(providerId: Long) = withContext(Dispatchers.IO) {
        database.customGroupDao().deleteMembersForProvider(providerId)
        database.profileStreamStateDao().deleteForProvider(providerId)
        database.streamDao().deleteForProvider(providerId)
        database.categoryDao().deleteForProvider(providerId)
        database.episodeDao().deleteForProvider(providerId)
        database.epgDao().deleteForProvider(providerId)
        database.epgAliasDao().deleteForProvider(providerId)
        database.providerDao().deleteById(providerId)
    }

    suspend fun updateProvider(
        provider: ProviderEntity,
        resyncAfterSave: Boolean = false,
        liveFormat: StreamOutputFormat = StreamOutputFormat.HLS
    ): Result<ProviderEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val latest = database.providerDao().getById(provider.id)
            val merged = if (latest != null) {
                latest.copy(
                    name = provider.name,
                    url = provider.url,
                    username = provider.username,
                    password = provider.password,
                    macAddress = provider.macAddress,
                    stbModel = provider.stbModel,
                    epgUrl = provider.epgUrl,
                    customUserAgent = provider.customUserAgent
                )
            } else {
                provider
            }
            database.providerDao().update(merged)
            if (resyncAfterSave) {
                syncProviderInternal(merged, null, liveFormat)
            } else {
                merged
            }
        }.onFailure { err ->
            _syncProgress.value = SyncProgress(false, "Update Failed", err.message ?: "Error", 0f, err.message)
        }
    }

    suspend fun addAndSyncProvider(
        provider: ProviderEntity,
        localM3uUri: Uri? = null,
        liveFormat: StreamOutputFormat = StreamOutputFormat.HLS
    ): Result<ProviderEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                _syncProgress.value = SyncProgress(true, "Connecting", "Saving source configuration…", 0.05f)
                val savedId = database.providerDao().insert(provider)
                val persisted = provider.copy(id = savedId)
                syncProviderInternal(persisted, localM3uUri, liveFormat)
            }.onFailure { err ->
                _syncProgress.value = SyncProgress(
                    isSyncing = false,
                    stage = "Sync Failed",
                    detail = err.message ?: "Unable to sync source",
                    progress = 0f,
                    error = err.message ?: "Unknown error"
                )
            }
        }

    suspend fun addAndSyncRawM3uText(
        name: String,
        rawM3uContent: String,
        epgUrl: String = ""
    ): Result<ProviderEntity> = withContext(Dispatchers.IO) {
        runCatching {
            _syncProgress.value = SyncProgress(true, "Importing M3U", "Parsing uploaded playlist…", 0.25f)
            val provider = ProviderEntity(
                name = name.ifBlank { "Phone Upload M3U" },
                type = ProviderType.M3U,
                url = "local://wifi-upload",
                epgUrl = epgUrl.trim()
            )
            val savedId = database.providerDao().insert(provider)
            val persisted = provider.copy(id = savedId)
            val parsed = M3uPlaylistParser.parse(
                ByteArrayInputStream(rawM3uContent.toByteArray(Charsets.UTF_8)),
                persisted.id
            ) { count ->
                _syncProgress.value = SyncProgress(true, "Parsing M3U", "$count entries parsed…", 0.6f)
            }
            if (parsed.items.isEmpty()) {
                database.providerDao().deleteById(persisted.id)
                error("No valid stream URLs found in uploaded M3U")
            }
            val resolvedEpg = epgUrl.ifBlank { parsed.detectedEpgUrl }
            database.categoryDao().insertAll(parsed.categories)
            database.streamDao().insertChunked(parsed.items)
            val updated = persisted.copy(
                epgUrl = resolvedEpg,
                accountStatus = "Active",
                lastSyncedAt = System.currentTimeMillis(),
                channelCount = parsed.items.count { it.contentType == ContentType.LIVE || it.contentType == ContentType.RADIO },
                vodCount = parsed.items.count { it.contentType == ContentType.VOD },
                seriesCount = parsed.items.count { it.contentType == ContentType.SERIES }
            )
            database.providerDao().update(updated)
            _syncProgress.value = SyncProgress(false, "Ready", "Synced ${parsed.items.size} items", 1f)
            updated
        }.onFailure { err ->
            _syncProgress.value = SyncProgress(false, "Sync Failed", err.message ?: "Error", 0f, err.message)
        }
    }

    suspend fun resyncProvider(
        provider: ProviderEntity,
        liveFormat: StreamOutputFormat = StreamOutputFormat.HLS
    ): Result<ProviderEntity> = withContext(Dispatchers.IO) {
        runCatching {
            syncProviderInternal(provider, null, liveFormat)
        }.onFailure { err ->
            _syncProgress.value = SyncProgress(false, "Sync Failed", err.message ?: "Error", 0f, err.message)
        }
    }

    private data class CategorySnapshot(
        val isPinned: Boolean,
        val isHidden: Boolean,
        val isLocked: Boolean,
        val sortOrder: Int,
        val customName: String
    )

    private data class StreamSnapshot(
        val isFavorite: Boolean,
        val isHidden: Boolean,
        val customGroupName: String,
        val customEpgChannelId: String,
        val customLogoUrl: String,
        val customTitle: String,
        val epgOffsetMinutes: Int,
        val preferredAudioLang: String,
        val preferredSubtitleLang: String,
        val preferredAspectMode: String,
        val favoriteSortOrder: Int,
        val isInWatchlist: Boolean,
        val isWatched: Boolean,
        val resumePositionMs: Long,
        val durationMs: Long,
        val lastWatchedAt: Long,
        val sortOrder: Int,
        val customGroupMemberships: List<Pair<Long, Int>>,
        val profileStates: List<ProfileStreamStateEntity>
    )

    private suspend fun syncProviderInternal(
        provider: ProviderEntity,
        localM3uUri: Uri?,
        liveFormat: StreamOutputFormat
    ): ProviderEntity {
        var updatedProvider = provider
        var epgUrlToLoad = provider.epgUrl
        val shouldUpdateEpg = runCatching { preferencesRepository.getCurrent().updateEpgOnPlaylistChange }
            .getOrDefault(true)

        // Snapshot user customizations across resyncs (categories, stream flags, custom group memberships & profile states)
        val oldCategories = database.categoryDao().getByProvider(provider.id)
        val catSnapByExt = HashMap<Pair<String, ContentType>, CategorySnapshot>(oldCategories.size)
        val catSnapByName = HashMap<Pair<String, ContentType>, CategorySnapshot>(oldCategories.size)
        for (c in oldCategories) {
            val snap = CategorySnapshot(c.isPinned, c.isHidden, c.isLocked, c.sortOrder, c.customName)
            catSnapByExt[c.externalId to c.contentType] = snap
            catSnapByName[c.name.trim().lowercase(Locale.US) to c.contentType] = snap
        }

        val oldStreams = database.streamDao().getByProvider(provider.id)
        val oldMembershipsByStream = database.customGroupDao()
            .getMembershipsForProvider(provider.id)
            .groupBy { it.streamId }
        val oldProfileStatesByStream = database.profileStreamStateDao()
            .getStatesForProvider(provider.id)
            .groupBy { it.streamId }
        val hasRelationalStateToRestore = oldMembershipsByStream.isNotEmpty() || oldProfileStatesByStream.isNotEmpty()

        val streamSnapByExt = HashMap<Pair<String, ContentType>, StreamSnapshot>(oldStreams.size)
        val streamSnapByTitle = HashMap<Pair<String, ContentType>, StreamSnapshot>(oldStreams.size)
        for (s in oldStreams) {
            val snap = StreamSnapshot(
                isFavorite = s.isFavorite,
                isHidden = s.isHidden,
                customGroupName = s.customGroupName,
                customEpgChannelId = s.customEpgChannelId,
                customLogoUrl = s.customLogoUrl,
                customTitle = s.customTitle,
                epgOffsetMinutes = s.epgOffsetMinutes,
                preferredAudioLang = s.preferredAudioLang,
                preferredSubtitleLang = s.preferredSubtitleLang,
                preferredAspectMode = s.preferredAspectMode,
                favoriteSortOrder = s.favoriteSortOrder,
                isInWatchlist = s.isInWatchlist,
                isWatched = s.isWatched,
                resumePositionMs = s.resumePositionMs,
                durationMs = s.durationMs,
                lastWatchedAt = s.lastWatchedAt,
                sortOrder = s.sortOrder,
                customGroupMemberships = oldMembershipsByStream[s.id]?.map { it.customGroupId to it.sortOrder }.orEmpty(),
                profileStates = oldProfileStatesByStream[s.id].orEmpty()
            )
            if (s.externalId.isNotBlank()) {
                streamSnapByExt.putIfAbsent(s.externalId to s.contentType, snap)
            }
            streamSnapByTitle.putIfAbsent(s.title.trim().lowercase(Locale.US) to s.contentType, snap)
        }

        fun applyCategorySnapshots(cats: List<CategoryEntity>): List<CategoryEntity> {
            if (catSnapByExt.isEmpty()) return cats
            return cats.map { cat ->
                val snap = catSnapByExt[cat.externalId to cat.contentType]
                    ?: catSnapByName[cat.name.trim().lowercase(Locale.US) to cat.contentType]
                    ?: return@map cat
                cat.copy(
                    isPinned = snap.isPinned,
                    isHidden = snap.isHidden,
                    isLocked = snap.isLocked,
                    sortOrder = snap.sortOrder,
                    customName = snap.customName
                )
            }
        }

        fun findStreamSnapshot(item: StreamItemEntity): StreamSnapshot? {
            if (streamSnapByExt.isEmpty() && streamSnapByTitle.isEmpty()) return null
            return (if (item.externalId.isNotBlank()) streamSnapByExt[item.externalId to item.contentType] else null)
                ?: streamSnapByTitle[item.title.trim().lowercase(Locale.US) to item.contentType]
        }

        fun applyStreamSnapshots(items: List<StreamItemEntity>): List<StreamItemEntity> {
            if (streamSnapByExt.isEmpty() && streamSnapByTitle.isEmpty()) return items
            return items.map { item ->
                val snap = findStreamSnapshot(item) ?: return@map item
                item.copy(
                    isFavorite = snap.isFavorite,
                    isHidden = snap.isHidden,
                    customGroupName = snap.customGroupName,
                    customEpgChannelId = snap.customEpgChannelId,
                    customLogoUrl = snap.customLogoUrl,
                    customTitle = snap.customTitle,
                    epgOffsetMinutes = snap.epgOffsetMinutes,
                    preferredAudioLang = snap.preferredAudioLang,
                    preferredSubtitleLang = snap.preferredSubtitleLang,
                    preferredAspectMode = snap.preferredAspectMode,
                    favoriteSortOrder = snap.favoriteSortOrder,
                    isInWatchlist = snap.isInWatchlist,
                    isWatched = snap.isWatched,
                    resumePositionMs = snap.resumePositionMs,
                    durationMs = snap.durationMs,
                    lastWatchedAt = snap.lastWatchedAt,
                    sortOrder = snap.sortOrder
                )
            }
        }

        suspend fun restoreRelationalStates() {
            if (!hasRelationalStateToRestore) return
            val newStreams = database.streamDao().getByProvider(provider.id)
            val membersToInsert = ArrayList<CustomGroupMemberEntity>()
            val statesToInsert = ArrayList<ProfileStreamStateEntity>()
            for (s in newStreams) {
                val snap = findStreamSnapshot(s) ?: continue
                for ((groupId, order) in snap.customGroupMemberships) {
                    membersToInsert.add(CustomGroupMemberEntity(customGroupId = groupId, streamId = s.id, sortOrder = order))
                }
                for (st in snap.profileStates) {
                    statesToInsert.add(st.copy(streamId = s.id))
                }
            }
            membersToInsert.chunked(500).forEach { database.customGroupDao().insertMembers(it) }
            statesToInsert.chunked(500).forEach { database.profileStreamStateDao().upsertAll(it) }
        }

        when (provider.type) {
            ProviderType.M3U -> {
                _syncProgress.value = SyncProgress(true, "Downloading M3U", "Streaming playlist entries…", 0.25f)
                val parsed = if (localM3uUri != null) {
                    context.contentResolver.openInputStream(localM3uUri)?.use { stream ->
                        M3uPlaylistParser.parse(stream, provider.id) { count ->
                            _syncProgress.value = SyncProgress(true, "Parsing M3U", "$count entries parsed…", 0.55f)
                        }
                    } ?: error("Cannot open selected M3U file")
                } else {
                    val effectiveUa = provider.customUserAgent.trim().ifBlank { "VortixTV-Android/2.1" }
                    val req = Request.Builder()
                        .url(provider.url)
                        .header("User-Agent", effectiveUa)
                        .build()
                    syncOkHttpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("Playlist HTTP ${resp.code}")
                        val finalUrl = resp.request.url.toString().ifBlank { provider.url }
                        val stream = resp.body?.byteStream() ?: error("Empty playlist response")
                        M3uPlaylistParser.parse(stream, provider.id, sourceUrl = finalUrl) { count ->
                            _syncProgress.value = SyncProgress(true, "Parsing M3U", "$count entries parsed…", 0.55f)
                        }
                    }
                }

                if (epgUrlToLoad.isBlank() && parsed.detectedEpgUrl.isNotBlank()) {
                    epgUrlToLoad = parsed.detectedEpgUrl
                }

                _syncProgress.value = SyncProgress(true, "Indexing Catalog", "Writing ${parsed.items.size} items to Room…", 0.78f)
                database.customGroupDao().deleteMembersForProvider(provider.id)
                database.profileStreamStateDao().deleteForProvider(provider.id)
                database.categoryDao().deleteForProvider(provider.id)
                database.streamDao().deleteForProvider(provider.id)
                database.categoryDao().insertAll(applyCategorySnapshots(parsed.categories))
                database.streamDao().insertChunked(applyStreamSnapshots(parsed.items), chunkSize = 2000)
                restoreRelationalStates()

                updatedProvider = provider.copy(
                    epgUrl = epgUrlToLoad,
                    accountStatus = "Active",
                    lastSyncedAt = System.currentTimeMillis(),
                    channelCount = parsed.items.count { it.contentType == ContentType.LIVE || it.contentType == ContentType.RADIO },
                    vodCount = parsed.items.count { it.contentType == ContentType.VOD },
                    seriesCount = parsed.items.count { it.contentType == ContentType.SERIES }
                )
            }

            ProviderType.XTREAM -> {
                database.customGroupDao().deleteMembersForProvider(provider.id)
                database.profileStreamStateDao().deleteForProvider(provider.id)
                database.categoryDao().deleteForProvider(provider.id)
                database.streamDao().deleteForProvider(provider.id)
                val summary = xtreamClient.syncFullCatalogBatched(
                    provider = provider,
                    batchSize = 2500,
                    liveFormat = liveFormat,
                    onCategoriesBatch = { database.categoryDao().insertAll(applyCategorySnapshots(it)) },
                    onStreamsBatch = { database.streamDao().insertAll(applyStreamSnapshots(it)) },
                    onStage = { stage, pct ->
                        _syncProgress.value = SyncProgress(true, "Xtream Sync", stage, pct)
                    }
                )
                restoreRelationalStates()
                if (epgUrlToLoad.isBlank()) epgUrlToLoad = summary.xmltvUrl

                updatedProvider = provider.copy(
                    epgUrl = epgUrlToLoad,
                    accountStatus = summary.accountStatus,
                    expiryDate = summary.expiryDate,
                    maxConnections = summary.maxConnections,
                    lastSyncedAt = System.currentTimeMillis(),
                    channelCount = summary.liveCount,
                    vodCount = summary.vodCount,
                    seriesCount = summary.seriesCount
                )
            }

            ProviderType.STALKER -> {
                database.customGroupDao().deleteMembersForProvider(provider.id)
                database.profileStreamStateDao().deleteForProvider(provider.id)
                database.categoryDao().deleteForProvider(provider.id)
                database.streamDao().deleteForProvider(provider.id)
                if (shouldUpdateEpg) {
                    database.epgDao().deleteForProvider(provider.id)
                }
                val summary = try {
                    stalkerClient.syncPortalBatched(
                        provider = provider,
                        batchSize = 2500,
                        onCategoriesBatch = { database.categoryDao().insertAll(applyCategorySnapshots(it)) },
                        onStreamsBatch = { database.streamDao().insertAll(applyStreamSnapshots(it)) },
                        onEpgBatch = { if (shouldUpdateEpg) database.epgDao().insertAll(it) },
                        onStage = { stage, pct ->
                            _syncProgress.value = SyncProgress(true, "Stalker MAG", stage, pct)
                        }
                    )
                } finally {
                    restoreRelationalStates()
                    reconcileProviderCounts()
                }

                val liveDb = database.streamDao().countByProviderAndType(provider.id, ContentType.LIVE) +
                    database.streamDao().countByProviderAndType(provider.id, ContentType.RADIO)
                val vodDb = database.streamDao().countByProviderAndType(provider.id, ContentType.VOD)
                val seriesDb = database.streamDao().countByProviderAndType(provider.id, ContentType.SERIES)

                updatedProvider = provider.copy(
                    stalkerToken = summary.token,
                    portalEndpoint = summary.endpoint,
                    accountStatus = summary.accountStatus.ifBlank { if (liveDb + vodDb + seriesDb > 0) "Active" else "" },
                    expiryDate = summary.expiryDate,
                    lastSyncedAt = System.currentTimeMillis(),
                    channelCount = maxOf(summary.channelCount, liveDb),
                    vodCount = maxOf(summary.vodCount, vodDb),
                    seriesCount = maxOf(summary.seriesCount, seriesDb)
                )
            }
        }

        // Optional XMLTV EPG download (parses programs + fuzzy channel aliases) when updateEpgOnPlaylistChange is enabled
        if (shouldUpdateEpg) {
            if (epgUrlToLoad.isNotBlank() && epgUrlToLoad.startsWith("http") && provider.type != ProviderType.STALKER) {
                _syncProgress.value = SyncProgress(true, "Updating EPG Guide", "Fetching XMLTV schedule…", 0.94f)
                runCatching {
                    val effectiveUa = provider.customUserAgent.trim().ifBlank { "VortixTV-Android/2.1" }
                    val req = Request.Builder().url(epgUrlToLoad).header("User-Agent", effectiveUa).build()
                    okHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.byteStream()?.let { stream ->
                                val parsedEpg = XmltvEpgParser.parseWithAliases(stream, provider.id, maxPrograms = 25_000)
                                if (parsedEpg.programs.isNotEmpty()) {
                                    database.epgDao().deleteForProvider(provider.id)
                                    database.epgAliasDao().deleteForProvider(provider.id)
                                    database.epgDao().insertChunked(parsedEpg.programs)
                                    if (parsedEpg.aliases.isNotEmpty()) {
                                        database.epgAliasDao().insertChunked(parsedEpg.aliases)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (database.epgSourceDao().getEnabled().isNotEmpty()) {
                _syncProgress.value = SyncProgress(true, "Updating EPG Guide", "Syncing external EPG sources…", 0.97f)
                runCatching { syncExternalEpgSources() }
            }
        }

        database.providerDao().update(updatedProvider)
        _syncProgress.value = SyncProgress(false, "Ready", "Synced ${updatedProvider.channelCount + updatedProvider.vodCount + updatedProvider.seriesCount} items", 1f)
        return updatedProvider
    }

    /**
     * Instantly hydrates a VOD or Series category on-demand for massive Xtream (400+ categories)
     * or Stalker MAG (200+ categories) catalogs so browsing is instantaneous without waiting for 150MB dumps.
     */
    suspend fun hydrateCategoryIfNeeded(contentType: ContentType, category: CategoryEntity): Boolean =
        withContext(Dispatchers.IO) {
            if (contentType != ContentType.VOD && contentType != ContentType.SERIES) return@withContext false
            val existing = database.streamDao().countInCategory(contentType, category.externalId)
            if (existing > 0) return@withContext false
            val provider = database.providerDao().getById(category.providerId) ?: return@withContext false
            val fetched = when (provider.type) {
                ProviderType.XTREAM -> runCatching {
                    if (contentType == ContentType.VOD) {
                        xtreamClient.fetchVodCategory(provider, category.externalId, category.name)
                    } else {
                        xtreamClient.fetchSeriesCategory(provider, category.externalId, category.name)
                    }
                }.getOrDefault(emptyList())

                ProviderType.STALKER -> runCatching {
                    stalkerClient.fetchCategoryVodOrSeries(
                        provider = provider,
                        contentType = contentType,
                        categoryExternalId = category.externalId,
                        categoryName = category.name
                    ) { ep, tok ->
                        database.providerDao().update(provider.copy(portalEndpoint = ep, stalkerToken = tok))
                    }
                }.getOrDefault(emptyList())

                ProviderType.M3U -> emptyList()
            }
            if (fetched.isNotEmpty()) {
                database.streamDao().insertChunked(fetched, chunkSize = 1500)
                return@withContext true
            }
            false
        }

    suspend fun hydrateChannelShortEpg(channel: StreamItemEntity) = withContext(Dispatchers.IO) {
        val provider = database.providerDao().getById(channel.providerId) ?: return@withContext
        if (provider.type == ProviderType.XTREAM && channel.contentType == ContentType.LIVE) {
            runCatching {
                val items = xtreamClient.fetchShortEpg(provider, channel)
                if (items.isNotEmpty()) {
                    val epgKey = items.first().epgChannelId
                    val minStart = items.minOf { it.startTimeMs }
                    val maxStart = items.maxOf { it.startTimeMs }
                    database.epgDao().deleteForChannelInRange(provider.id, epgKey, minStart, maxStart)
                    database.epgDao().insertAll(items)
                }
            }
        }
    }

    suspend fun refreshAllEpg(): Int = withContext(Dispatchers.IO) {
        val providers = database.providerDao().getAll()
        var totalLoaded = 0
        for (provider in providers) {
            if (provider.epgUrl.isNotBlank() && provider.epgUrl.startsWith("http")) {
                runCatching {
                    val effectiveUa = provider.customUserAgent.trim().ifBlank { "VortixTV-Android/2.1" }
                    val req = Request.Builder().url(provider.epgUrl).header("User-Agent", effectiveUa).build()
                    syncOkHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.byteStream()?.let { stream ->
                                val parsedEpg = XmltvEpgParser.parseWithAliases(stream, provider.id, maxPrograms = 30_000)
                                if (parsedEpg.programs.isNotEmpty()) {
                                    database.epgDao().deleteForProvider(provider.id)
                                    database.epgAliasDao().deleteForProvider(provider.id)
                                    database.epgDao().insertChunked(parsedEpg.programs)
                                    if (parsedEpg.aliases.isNotEmpty()) {
                                        database.epgAliasDao().insertChunked(parsedEpg.aliases)
                                    }
                                    totalLoaded += parsedEpg.programs.size
                                }
                            }
                        }
                    }
                }
            }
        }
        val extraEpgSources = database.epgSourceDao().getEnabled()
        for (src in extraEpgSources) {
            totalLoaded += syncEpgSource(src)
        }
        totalLoaded
    }

    suspend fun searchLocalCatalog(
        rawQuery: String,
        kidsMode: Boolean = false,
        epgOffsetMinutes: Int = 0
    ): GlobalSearchResults = withContext(Dispatchers.IO) {
        val q = rawQuery.trim()
        if (q.length < 2) return@withContext GlobalSearchResults(query = q)

        val nowMs = System.currentTimeMillis() - epgOffsetMinutes * 60_000L
        val rawStreams = database.streamDao().searchAllContent(q, limit = 300)
        val rawCategories = database.categoryDao().searchByName(q, limit = 40)
        val rawPrograms = database.epgDao().searchPrograms(q, nowMs = nowMs, limit = 100)

        fun isBlocked(text: String): Boolean {
            if (!kidsMode) return false
            val low = text.lowercase(Locale.US)
            return low.contains("adult") || low.contains("xxx") || low.contains("18+") || low.contains("porn")
        }

        val scoredStreams = rawStreams
            .filterNot { isBlocked(it.title) || isBlocked(it.categoryName) }
            .map { item ->
                val secondary = "${item.categoryName} ${item.genres} ${item.cast} ${item.director}"
                item to GlobalSearchEngine.scoreMatch(q, item.title, secondary)
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<StreamItemEntity, Int>> { it.second }.thenBy { it.first.title.length })

        val liveHits = scoredStreams.filter { it.first.contentType == ContentType.LIVE || it.first.contentType == ContentType.RADIO }.map { it.first }.take(40)
        val movieHits = scoredStreams.filter { it.first.contentType == ContentType.VOD }.map { it.first }.take(40)
        val seriesHits = scoredStreams.filter { it.first.contentType == ContentType.SERIES }.map { it.first }.take(40)

        val categoryHits = rawCategories
            .filterNot { kidsMode && (it.isLocked || isBlocked(it.name)) }
            .map { it to GlobalSearchEngine.scoreMatch(q, it.name) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(20)

        // Resolve each EPG hit to its Live TV channel via exact epgChannelId OR fuzzy XMLTV alias map
        val epgHits = if (rawPrograms.isNotEmpty()) {
            val epgIds = rawPrograms.map { it.epgChannelId }.distinct()
            val directChannels = database.streamDao().findLiveByEpgChannelIds(epgIds)
            val channelByEpgId = HashMap<String, StreamItemEntity>(directChannels.size)
            for (ch in directChannels) {
                if (ch.epgChannelId.isNotBlank()) channelByEpgId.putIfAbsent(ch.epgChannelId, ch)
            }
            // If some EPG programs did not directly match by raw epgChannelId, check aliases against live channels
            val unresolvedIds = epgIds.filterNot { channelByEpgId.containsKey(it) }.toSet()
            if (unresolvedIds.isNotEmpty()) {
                val aliases = database.epgAliasDao().getAll()
                val aliasMap = HashMap<String, String>(aliases.size)
                for (a in aliases) aliasMap.putIfAbsent(a.aliasKey, a.epgChannelId)
                val liveSample = database.streamDao().getByType(ContentType.LIVE, limit = 1500)
                for (ch in liveSample) {
                    val tokens = XmltvEpgParser.buildXmltvLookupTokens(ch.epgChannelId, true) +
                        XmltvEpgParser.buildXmltvLookupTokens(ch.title, false)
                    for (tok in tokens) {
                        val mapped = aliasMap[tok]
                        if (mapped != null && unresolvedIds.contains(mapped) && !channelByEpgId.containsKey(mapped)) {
                            channelByEpgId[mapped] = ch
                        }
                    }
                }
            }

            rawPrograms.mapNotNull { prog ->
                val ch = channelByEpgId[prog.epgChannelId]
                if (ch != null && (isBlocked(ch.title) || isBlocked(ch.categoryName))) return@mapNotNull null
                val score = GlobalSearchEngine.scoreMatch(q, prog.title, "${prog.description} ${ch?.title.orEmpty()}")
                if (score <= 0) return@mapNotNull null
                val isNow = nowMs in prog.startTimeMs..prog.endTimeMs
                EpgSearchHit(program = prog, channel = ch, isNow = isNow, score = score)
            }.sortedWith(
                compareByDescending<EpgSearchHit> { it.isNow }
                    .thenByDescending { it.score }
                    .thenBy { it.program.startTimeMs }
            ).take(35)
        } else {
            emptyList()
        }

        GlobalSearchResults(
            query = q,
            liveChannels = liveHits,
            epgPrograms = epgHits,
            movies = movieHits,
            series = seriesHits,
            categories = categoryHits
        )
    }

    /**
     * Hydrates top matching unhydrated VOD/Series categories from remote Xtream/Stalker servers
     * when the user triggers "Search Remote Catalog" in Global Search.
     */
    suspend fun hydrateRemoteSearchCandidates(rawQuery: String, maxCategories: Int = 4): Int = withContext(Dispatchers.IO) {
        val q = rawQuery.trim()
        if (q.length < 2) return@withContext 0
        val allCats = database.categoryDao().getAll()
            .filter { !it.isHidden && (it.contentType == ContentType.VOD || it.contentType == ContentType.SERIES) }

        val rankedCats = allCats
            .map { it to GlobalSearchEngine.scoreMatch(q, it.name) }
            .sortedByDescending { it.second }
            .let { list ->
                val matching = list.filter { it.second > 0 }.map { it.first }
                if (matching.isNotEmpty()) matching else allCats
            }

        var hydratedCount = 0
        for (cat in rankedCats) {
            if (hydratedCount >= maxCategories) break
            if (database.streamDao().countInCategory(cat.contentType, cat.externalId) == 0) {
                val ok = hydrateCategoryIfNeeded(cat.contentType, cat)
                if (ok) hydratedCount++
            }
        }
        hydratedCount
    }

    suspend fun hydrateSeriesEpisodes(series: StreamItemEntity) = withContext(Dispatchers.IO) {
        val provider = database.providerDao().getById(series.providerId) ?: return@withContext
        when (provider.type) {
            ProviderType.XTREAM -> runCatching {
                val eps = xtreamClient.fetchSeriesEpisodes(provider, series.externalId)
                if (eps.isNotEmpty()) {
                    database.episodeDao().deleteForSeries(series.providerId, series.externalId)
                    database.episodeDao().insertAll(eps)
                }
            }
            ProviderType.STALKER -> runCatching {
                val eps = stalkerClient.fetchSeriesEpisodes(provider, series.externalId) { ep, tok ->
                    database.providerDao().update(provider.copy(portalEndpoint = ep, stalkerToken = tok))
                }
                if (eps.isNotEmpty()) {
                    database.episodeDao().deleteForSeries(series.providerId, series.externalId)
                    database.episodeDao().insertAll(eps)
                }
            }
            ProviderType.M3U -> Unit
        }
    }

    suspend fun resolvePlayableUrl(
        item: StreamItemEntity,
        preferredFormat: StreamOutputFormat = StreamOutputFormat.HLS
    ): String = withContext(Dispatchers.IO) {
        val provider = database.providerDao().getById(item.providerId)
        if (provider != null && provider.type == ProviderType.STALKER && item.stalkerCmd.isNotBlank()) {
            return@withContext runCatching {
                stalkerClient.createPlaybackLink(
                    provider = provider,
                    cmd = item.stalkerCmd,
                    contentType = item.contentType,
                    channelExternalId = item.externalId
                ) { workingEp, freshToken ->
                    database.providerDao().update(provider.copy(portalEndpoint = workingEp, stalkerToken = freshToken))
                }
            }.getOrDefault(item.streamUrl)
        }
        if (provider != null && provider.type == ProviderType.XTREAM && item.contentType == ContentType.LIVE) {
            val url = item.streamUrl
            return@withContext when (preferredFormat) {
                StreamOutputFormat.MPEG_TS -> if (url.endsWith(".m3u8", true)) url.dropLast(5) + ".ts" else url
                StreamOutputFormat.HLS -> if (url.endsWith(".ts", true)) url.dropLast(3) + ".m3u8" else url
            }
        }
        item.streamUrl
    }

    /**
     * Refreshes dynamic stream credentials (fresh signed URLs, `#EXTHTTP` Akamai `__hdnea__` cookies,
     * and DRM license URIs/keys) for M3U, Stalker, and Xtream streams.
     *
     * For remote HTTP M3U playlists, coalesces & throttles playlist fetches per provider so parallel
     * 403 retries never spam the playlist worker, and updates sibling channels in Room DB at the same time.
     */
    suspend fun refreshStreamCredentials(
        item: StreamItemEntity,
        preferredFormat: StreamOutputFormat = StreamOutputFormat.HLS,
        forcePlaylistFetch: Boolean = false
    ): Pair<StreamItemEntity, String> = withContext(Dispatchers.IO) {
        val provider = database.providerDao().getById(item.providerId)
        if (provider == null) {
            return@withContext item to item.streamUrl
        }
        if (provider.type == ProviderType.STALKER || provider.type == ProviderType.XTREAM) {
            val resolved = resolvePlayableUrl(item, preferredFormat)
            return@withContext item to resolved
        }
        val playlistUrl = provider.url.trim()
        if (provider.type != ProviderType.M3U ||
            (!playlistUrl.startsWith("http://", ignoreCase = true) && !playlistUrl.startsWith("https://", ignoreCase = true))
        ) {
            return@withContext item to item.streamUrl
        }

        val lock = m3uRefreshLocks.computeIfAbsent(provider.id) { Mutex() }
        val freshList = lock.withLock {
            val now = System.currentTimeMillis()
            val cached = m3uRefreshCache[provider.id]
            val ttlMs = if (forcePlaylistFetch) 8_000L else 25_000L
            if (cached != null && (now - cached.fetchedAtMs) < ttlMs) {
                cached.items
            } else {
                val parsedItems = runCatching {
                    val ua = provider.customUserAgent.trim().ifBlank { "VortixTV-Android/2.1" }
                    val req = Request.Builder()
                        .url(playlistUrl)
                        .header("User-Agent", ua)
                        .header("Cache-Control", "no-cache")
                        .build()
                    syncOkHttpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("Playlist HTTP ${resp.code}")
                        val bodyStream = resp.body?.byteStream() ?: error("Empty playlist body")
                        M3uPlaylistParser.parse(bodyStream, provider.id, sourceUrl = playlistUrl).items
                    }
                }.getOrNull()
                if (!parsedItems.isNullOrEmpty()) {
                    m3uRefreshCache[provider.id] = CachedM3uRefresh(System.currentTimeMillis(), parsedItems)
                    persistRefreshedM3uCredentials(provider.id, item.contentType, parsedItems)
                    parsedItems
                } else {
                    cached?.items.orEmpty()
                }
            }
        }

        if (freshList.isEmpty()) {
            return@withContext item to item.streamUrl
        }

        val matched = matchFreshM3uItem(item, freshList) ?: return@withContext item to item.streamUrl
        val updated = item.copy(
            streamUrl = matched.streamUrl,
            httpHeadersJson = matched.httpHeadersJson.ifBlank { item.httpHeadersJson },
            drmLicenseUri = matched.drmLicenseUri.ifBlank { item.drmLicenseUri },
            drmHeadersJson = matched.drmHeadersJson.ifBlank { item.drmHeadersJson },
            drmClearKeyJson = matched.drmClearKeyJson.ifBlank { item.drmClearKeyJson }
        )
        if (item.id > 0L && (
                updated.streamUrl != item.streamUrl ||
                    updated.httpHeadersJson != item.httpHeadersJson ||
                    updated.drmLicenseUri != item.drmLicenseUri ||
                    updated.drmHeadersJson != item.drmHeadersJson ||
                    updated.drmClearKeyJson != item.drmClearKeyJson
                )
        ) {
            runCatching {
                database.streamDao().updateStreamCredentials(
                    id = item.id,
                    streamUrl = updated.streamUrl,
                    httpHeadersJson = updated.httpHeadersJson,
                    drmLicenseUri = updated.drmLicenseUri,
                    drmHeadersJson = updated.drmHeadersJson,
                    drmClearKeyJson = updated.drmClearKeyJson
                )
            }
        }
        updated to updated.streamUrl
    }

    private suspend fun persistRefreshedM3uCredentials(
        providerId: Long,
        contentType: ContentType,
        freshItems: List<StreamItemEntity>
    ) {
        val existing = runCatching {
            database.streamDao().getByProviderAndType(providerId, contentType)
        }.getOrDefault(emptyList())
        if (existing.isEmpty()) return

        val byHostPath = HashMap<String, StreamItemEntity>(freshItems.size)
        val byEpgAndTitle = HashMap<String, StreamItemEntity>(freshItems.size)
        val byTitle = HashMap<String, StreamItemEntity>(freshItems.size)
        for (f in freshItems) {
            if (f.contentType != contentType) continue
            val hp = normalizeUrlHostAndPath(f.streamUrl)
            if (hp.isNotEmpty()) byHostPath.putIfAbsent(hp, f)
            if (f.epgChannelId.isNotBlank()) {
                byEpgAndTitle.putIfAbsent("${f.epgChannelId.trim().lowercase(Locale.US)}|${f.title.trim().lowercase(Locale.US)}", f)
            }
            byTitle.putIfAbsent(f.title.trim().lowercase(Locale.US), f)
        }

        for (cur in existing) {
            val hp = normalizeUrlHostAndPath(cur.streamUrl)
            val fresh = (if (hp.isNotEmpty()) byHostPath[hp] else null)
                ?: (if (cur.epgChannelId.isNotBlank()) byEpgAndTitle["${cur.epgChannelId.trim().lowercase(Locale.US)}|${cur.title.trim().lowercase(Locale.US)}"] else null)
                ?: byTitle[cur.title.trim().lowercase(Locale.US)]
                ?: continue
            val newHeaders = fresh.httpHeadersJson.ifBlank { cur.httpHeadersJson }
            val newLic = fresh.drmLicenseUri.ifBlank { cur.drmLicenseUri }
            val newDrmHdrs = fresh.drmHeadersJson.ifBlank { cur.drmHeadersJson }
            val newCk = fresh.drmClearKeyJson.ifBlank { cur.drmClearKeyJson }
            if (fresh.streamUrl != cur.streamUrl ||
                newHeaders != cur.httpHeadersJson ||
                newLic != cur.drmLicenseUri ||
                newDrmHdrs != cur.drmHeadersJson ||
                newCk != cur.drmClearKeyJson
            ) {
                runCatching {
                    database.streamDao().updateStreamCredentials(
                        id = cur.id,
                        streamUrl = fresh.streamUrl,
                        httpHeadersJson = newHeaders,
                        drmLicenseUri = newLic,
                        drmHeadersJson = newDrmHdrs,
                        drmClearKeyJson = newCk
                    )
                }
            }
        }
    }

    private fun matchFreshM3uItem(target: StreamItemEntity, candidates: List<StreamItemEntity>): StreamItemEntity? {
        val targetHostPath = normalizeUrlHostAndPath(target.streamUrl)
        val targetEpg = target.epgChannelId.trim().lowercase(Locale.US)
        val targetTitle = target.title.trim().lowercase(Locale.US)
        var best: StreamItemEntity? = null
        var bestScore = 0
        for (cand in candidates) {
            var score = 0
            if (targetHostPath.isNotEmpty() && normalizeUrlHostAndPath(cand.streamUrl) == targetHostPath) {
                score = 4
            } else if (targetEpg.isNotEmpty() && cand.epgChannelId.trim().lowercase(Locale.US) == targetEpg &&
                cand.title.trim().lowercase(Locale.US) == targetTitle
            ) {
                score = 3
            } else if (targetEpg.isNotEmpty() && cand.epgChannelId.trim().lowercase(Locale.US) == targetEpg) {
                score = 2
            } else if (targetTitle.isNotEmpty() && cand.title.trim().lowercase(Locale.US) == targetTitle) {
                score = 1
            }
            if (score > bestScore) {
                bestScore = score
                best = cand
                if (score == 4) break
            }
        }
        return best
    }

    private fun normalizeUrlHostAndPath(rawUrl: String): String {
        val clean = rawUrl.substringBefore('|').substringBefore('?').substringBefore('#').trim()
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
            return ""
        }
        val withoutScheme = clean.substringAfter("://")
        val slash = withoutScheme.indexOf('/')
        return if (slash == -1) {
            withoutScheme.lowercase(Locale.US) + "/"
        } else {
            withoutScheme.substring(0, slash).lowercase(Locale.US) + withoutScheme.substring(slash)
        }
    }

    suspend fun resolveEpisodePlayableUrl(series: StreamItemEntity, episode: EpisodeEntity): String = withContext(Dispatchers.IO) {
        val raw = episode.streamUrl
        if (raw.startsWith("stalker://series|")) {
            val provider = database.providerDao().getById(series.providerId) ?: return@withContext raw
            val parts = raw.removePrefix("stalker://series|").split("|")
            val cmd = parts.getOrNull(0).orEmpty()
            val epNum = parts.getOrNull(1).orEmpty()
            return@withContext runCatching {
                stalkerClient.createPlaybackLink(
                    provider = provider,
                    cmd = cmd,
                    contentType = ContentType.SERIES,
                    channelExternalId = series.externalId,
                    seriesEpisodeNum = epNum
                ) { workingEp, freshToken ->
                    database.providerDao().update(provider.copy(portalEndpoint = workingEp, stalkerToken = freshToken))
                }
            }.getOrDefault(raw)
        }
        raw
    }

    suspend fun buildCatchUpUrl(channel: StreamItemEntity, program: EpgProgramEntity): String = withContext(Dispatchers.IO) {
        val durationSec = ((program.endTimeMs - program.startTimeMs) / 1000L).toInt().coerceAtLeast(60)
        val durationMin = (durationSec / 60).coerceAtLeast(1)
        val startSec = program.startTimeMs / 1000L
        val endSec = program.endTimeMs / 1000L
        val nowSec = System.currentTimeMillis() / 1000L
        val offsetSec = (nowSec - startSec).coerceAtLeast(0L)
        val provider = database.providerDao().getById(channel.providerId)

        fun applyPlaceholders(template: String): String {
            val utcFmt = { pattern: String ->
                SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                    .format(Date(program.startTimeMs))
            }
            return template
                .replace("\${start}", startSec.toString())
                .replace("\${end}", endSec.toString())
                .replace("\${timestamp}", startSec.toString())
                .replace("\${offset}", offsetSec.toString())
                .replace("\${duration}", durationSec.toString())
                .replace("{utc}", startSec.toString())
                .replace("{utcend}", endSec.toString())
                .replace("{lutc}", nowSec.toString())
                .replace("{start}", startSec.toString())
                .replace("{end}", endSec.toString())
                .replace("{timestamp}", startSec.toString())
                .replace("{offset}", offsetSec.toString())
                .replace("{duration}", durationSec.toString())
                .replace("{Y}", utcFmt("yyyy"))
                .replace("{m}", utcFmt("MM"))
                .replace("{d}", utcFmt("dd"))
                .replace("{H}", utcFmt("HH"))
                .replace("{M}", utcFmt("mm"))
                .replace("{S}", utcFmt("ss"))
        }

        // 1. Stalker Portal Catch-Up resolution
        if (channel.catchupType.equals("stalker", ignoreCase = true) || provider?.type == ProviderType.STALKER) {
            if (provider != null) {
                val resolved = runCatching {
                    stalkerClient.createArchiveLink(
                        provider = provider,
                        channelExternalId = channel.externalId,
                        programStartSec = startSec,
                        durationSec = durationSec
                    ) { workingEp, freshToken ->
                        database.providerDao().update(provider.copy(portalEndpoint = workingEp, stalkerToken = freshToken))
                    }
                }.getOrNull()
                if (!resolved.isNullOrBlank()) return@withContext resolved
            }
        }

        // 2. M3U catchup="append" -> append catchupSource template to channel.streamUrl
        if (channel.catchupType.equals("append", ignoreCase = true) && channel.catchupSource.isNotBlank()) {
            val suffix = applyPlaceholders(channel.catchupSource)
            val base = channel.streamUrl
            val joined = when {
                suffix.startsWith("http://", ignoreCase = true) || suffix.startsWith("https://", ignoreCase = true) -> suffix
                suffix.startsWith("?") && base.contains("?") -> base + "&" + suffix.removePrefix("?")
                suffix.startsWith("&") && !base.contains("?") -> base + "?" + suffix.removePrefix("&")
                else -> base + suffix
            }
            return@withContext joined
        }

        // 3. M3U explicit catchupSource template
        if (channel.catchupSource.isNotBlank()) {
            return@withContext applyPlaceholders(channel.catchupSource)
        }

        // 4. M3U catchup="shift" with blank catchupSource -> append ?utc=...&lutc=...
        if (channel.catchupType.equals("shift", ignoreCase = true)) {
            val sep = if (channel.streamUrl.contains("?")) "&" else "?"
            return@withContext "${channel.streamUrl}${sep}utc=$startSec&lutc=$nowSec"
        }

        // 5. Xtream Codes Catch-Up using preferred stream format extension
        if (provider != null && provider.type == ProviderType.XTREAM && channel.catchupType.equals("xtream", ignoreCase = true)) {
            val ext = runCatching { preferencesRepository.getCurrent().preferredStreamFormat.extension }
                .getOrDefault(StreamOutputFormat.MPEG_TS.extension)
            return@withContext xtreamClient.buildCatchUpUrl(provider, channel, program.startTimeMs, durationMin, ext)
        }

        // Fallback to direct channel stream URL (e.g., open-stream demo replay)
        channel.streamUrl
    }

    fun clearSyncError() {
        _syncProgress.value = SyncProgress()
    }

    /**
     * Loads legal, royalty-free public HLS, MPEG-DASH, Widevine, ClearKey, VOD, Series,
     * Radio, and 2D EPG test streams (Google Shaka / Blender Foundation / Dash-IF)
     * when the user explicitly clicks "Load Open-Stream Demo".
     */
    suspend fun loadPublicOpenStreamDemo() = withContext(Dispatchers.IO) {
        _syncProgress.value = SyncProgress(true, "Open-Stream Demo", "Preparing public HLS, DASH & DRM test streams…", 0.35f)
        val existing = database.providerDao().getAll().firstOrNull { it.url == "https://vortixtv.demo/open-streams.m3u8" }
        if (existing != null) {
            deleteProvider(existing.id)
        }

        val providerId = database.providerDao().insert(
            ProviderEntity(
                name = "Public Open-Stream Lab (HLS • DASH • DRM)",
                type = ProviderType.M3U,
                url = "https://vortixtv.demo/open-streams.m3u8",
                isActive = true,
                lastSyncedAt = System.currentTimeMillis(),
                channelCount = 10,
                vodCount = 4,
                seriesCount = 2
            )
        )

        val categories = listOf(
            CategoryEntity(providerId = providerId, externalId = "demo_drm", name = "DRM Reference (Widevine & ClearKey)", contentType = ContentType.LIVE, sortOrder = 0, isPinned = true),
            CategoryEntity(providerId = providerId, externalId = "demo_uhd", name = "4K UHD & Live Broadcast", contentType = ContentType.LIVE, sortOrder = 1),
            CategoryEntity(providerId = providerId, externalId = "demo_movies", name = "Open Cinema 4K", contentType = ContentType.VOD, sortOrder = 0, isPinned = true),
            CategoryEntity(providerId = providerId, externalId = "demo_series", name = "Open Animation Series", contentType = ContentType.SERIES, sortOrder = 0),
            CategoryEntity(providerId = providerId, externalId = "demo_radio", name = "Ambient & Hi-Fi Radio", contentType = ContentType.RADIO, sortOrder = 0)
        )
        database.categoryDao().insertAll(categories)

        val streams = listOf(
            // DRM Widevine & ClearKey Reference Channels
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_wv_1",
                categoryExternalId = "demo_drm",
                categoryName = "DRM Reference (Widevine & ClearKey)",
                contentType = ContentType.LIVE,
                title = "Shaka Angel One (Widevine DASH)",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one-widevine/dash.mpd",
                epgChannelId = "epg.shaka.wv",
                channelNumber = 101,
                drmScheme = DrmScheme.WIDEVINE,
                drmLicenseUri = "https://cwip-shaka-proxy.appspot.com/no_auth",
                drmMultiSession = true,
                catchupType = "default",
                catchupDays = 3,
                containerExt = "mpd",
                isFavorite = true,
                sortOrder = 1
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_wv_2",
                categoryExternalId = "demo_drm",
                categoryName = "DRM Reference (Widevine & ClearKey)",
                contentType = ContentType.LIVE,
                title = "Sintel 4K (Widevine Multi-Track)",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/sintel-widevine/dash.mpd",
                epgChannelId = "epg.sintel.wv",
                channelNumber = 102,
                drmScheme = DrmScheme.WIDEVINE,
                drmLicenseUri = "https://cwip-shaka-proxy.appspot.com/no_auth",
                drmMultiSession = true,
                catchupType = "default",
                catchupDays = 3,
                containerExt = "mpd",
                sortOrder = 2
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_ck_1",
                categoryExternalId = "demo_drm",
                categoryName = "DRM Reference (Widevine & ClearKey)",
                contentType = ContentType.LIVE,
                title = "Angel One (ClearKey Inline JWK)",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one-clearkey/dash.mpd",
                epgChannelId = "epg.clearkey.1",
                channelNumber = 103,
                drmScheme = DrmScheme.CLEARKEY,
                drmClearKeyJson = "4d97930a3d7b55fa81d0028653f5e499:429ec76475e7a952d224d8ef867f12b6",
                drmMultiSession = true,
                containerExt = "mpd",
                isFavorite = true,
                sortOrder = 3
            ),
            // Clear HLS & DASH Live Broadcast Reference
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_hls_1",
                categoryExternalId = "demo_uhd",
                categoryName = "4K UHD & Live Broadcast",
                contentType = ContentType.LIVE,
                title = "Mux Broadcast Test (HLS 1080p)",
                streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                epgChannelId = "epg.mux.hd",
                channelNumber = 201,
                catchupType = "default",
                catchupDays = 7,
                containerExt = "m3u8",
                isFavorite = true,
                sortOrder = 4
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_hls_2",
                categoryExternalId = "demo_uhd",
                categoryName = "4K UHD & Live Broadcast",
                contentType = ContentType.LIVE,
                title = "Apple BipBop Advanced (HLS)",
                streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                epgChannelId = "epg.apple.bipbop",
                channelNumber = 202,
                catchupType = "default",
                catchupDays = 5,
                containerExt = "m3u8",
                sortOrder = 5
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_dash_1",
                categoryExternalId = "demo_uhd",
                categoryName = "4K UHD & Live Broadcast",
                contentType = ContentType.LIVE,
                title = "Shaka Tears of Steel (DASH 4K)",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/tos-ttml/dash.mpd",
                epgChannelId = "epg.tos.4k",
                channelNumber = 203,
                catchupType = "default",
                catchupDays = 2,
                containerExt = "mpd",
                sortOrder = 6
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_dash_2",
                categoryExternalId = "demo_uhd",
                categoryName = "4K UHD & Live Broadcast",
                contentType = ContentType.LIVE,
                title = "Dash-IF Live Clock Reference",
                streamUrl = "https://livesim2.dashif.org/livesim2/testpic_2s/Manifest.mpd",
                epgChannelId = "epg.dashif.live",
                channelNumber = 204,
                containerExt = "mpd",
                sortOrder = 7
            ),
            // Cinema VOD
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_vod_1",
                categoryExternalId = "demo_movies",
                categoryName = "Open Cinema 4K",
                contentType = ContentType.VOD,
                title = "Tears of Steel",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/tos-ttml/dash.mpd",
                year = "2012",
                rating = "8.1",
                plot = "In an apocalyptic Amsterdam, a group of warriors and scientists gather at the Oude Kerk to stage a desperate technological experiment to rescue the world from destructive robots.",
                genres = "Sci-Fi, Action, Cyberpunk",
                director = "Ian Hubert",
                cast = "Derek de Lint, Sergio Hasselbaink, Rogier Schippers",
                trailerUrl = "https://www.youtube.com/watch?v=R6MlUcmOul8",
                containerExt = "mpd",
                sortOrder = 1
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_vod_2",
                categoryExternalId = "demo_movies",
                categoryName = "Open Cinema 4K",
                contentType = ContentType.VOD,
                title = "Sintel",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/sintel-mp4-only/dash.mpd",
                year = "2010",
                rating = "8.5",
                plot = "A lonely young woman named Sintel searches relentlessly for a baby dragon she rescued and named Scales, uncovering a haunting truth at the end of her journey.",
                genres = "Fantasy, Adventure, Animation",
                director = "Colin Levy",
                cast = "Halina Reijn, Thom Hoffman",
                trailerUrl = "https://www.youtube.com/watch?v=eRsGyueVLvQ",
                containerExt = "mpd",
                sortOrder = 2
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_vod_3",
                categoryExternalId = "demo_movies",
                categoryName = "Open Cinema 4K",
                contentType = ContentType.VOD,
                title = "Big Buck Bunny",
                streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                year = "2008",
                rating = "7.9",
                plot = "A giant, gentle rabbit deals with three mischievous forest rodents who relentlessly bully the woodland creatures around his burrow.",
                genres = "Comedy, Family, Animation",
                director = "Sacha Goedegebure",
                cast = "Blender Open Movie Studio",
                trailerUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
                containerExt = "m3u8",
                sortOrder = 3
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_vod_4",
                categoryExternalId = "demo_movies",
                categoryName = "Open Cinema 4K",
                contentType = ContentType.VOD,
                title = "Angel One (Multi-Language)",
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd",
                year = "2015",
                rating = "7.7",
                plot = "Reference multi-audio and multi-subtitle sci-fi broadcast showcase designed for validating track switching, captions, and adaptive bitrate transitions.",
                genres = "Sci-Fi, Showcase",
                director = "Shaka Reference Studio",
                cast = "Reference Broadcast Cast",
                containerExt = "mpd",
                sortOrder = 4
            ),
            // Series
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_series_1",
                categoryExternalId = "demo_series",
                categoryName = "Open Animation Series",
                contentType = ContentType.SERIES,
                title = "Blender Open Anthology",
                streamUrl = "",
                year = "2024",
                rating = "8.7",
                plot = "Curated multi-season showcase of open cinema shorts and technical HDR/DASH reference episodes with Up-Next countdown and Skip-Intro support.",
                genres = "Sci-Fi, Fantasy, Anthology",
                director = "Blender Studio Collective",
                cast = "Open Cinema Creators",
                trailerUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
                sortOrder = 1
            ),
            // Radio
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_radio_1",
                categoryExternalId = "demo_radio",
                categoryName = "Ambient & Hi-Fi Radio",
                contentType = ContentType.RADIO,
                title = "SomaFM Groove Salad (Ambient)",
                streamUrl = "https://ice2.somafm.com/groovesalad-128-mp3",
                channelNumber = 901,
                containerExt = "mp3",
                sortOrder = 1
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_radio_2",
                categoryExternalId = "demo_radio",
                categoryName = "Ambient & Hi-Fi Radio",
                contentType = ContentType.RADIO,
                title = "SomaFM Drone Zone (Atmospheric)",
                streamUrl = "https://ice2.somafm.com/dronezone-128-mp3",
                channelNumber = 902,
                containerExt = "mp3",
                sortOrder = 2
            ),
            StreamItemEntity(
                providerId = providerId,
                externalId = "demo_radio_3",
                categoryExternalId = "demo_radio",
                categoryName = "Ambient & Hi-Fi Radio",
                contentType = ContentType.RADIO,
                title = "SomaFM DEF CON Radio (Synth)",
                streamUrl = "https://ice2.somafm.com/defcon-128-mp3",
                channelNumber = 903,
                containerExt = "mp3",
                sortOrder = 3
            )
        )
        database.streamDao().insertChunked(streams)

        val demoEpisodes = listOf(
            EpisodeEntity(
                providerId = providerId,
                seriesExternalId = "demo_series_1",
                externalId = "ep_s1e1",
                seasonNumber = 1,
                episodeNumber = 1,
                title = "Episode 1: Angel One Pilot",
                plot = "Multi-track audio and subtitle showcase episode.",
                durationSec = 60,
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd",
                containerExt = "mpd"
            ),
            EpisodeEntity(
                providerId = providerId,
                seriesExternalId = "demo_series_1",
                externalId = "ep_s1e2",
                seasonNumber = 1,
                episodeNumber = 2,
                title = "Episode 2: Big Buck Bunny",
                plot = "High-bitrate HLS animation episode.",
                durationSec = 596,
                streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                containerExt = "m3u8"
            ),
            EpisodeEntity(
                providerId = providerId,
                seriesExternalId = "demo_series_1",
                externalId = "ep_s2e1",
                seasonNumber = 2,
                episodeNumber = 1,
                title = "Episode 1: Tears of Steel",
                plot = "Cyberpunk VFX live-action short in MPEG-DASH.",
                durationSec = 734,
                streamUrl = "https://storage.googleapis.com/shaka-demo-assets/tos-ttml/dash.mpd",
                containerExt = "mpd"
            )
        )
        database.episodeDao().insertAll(demoEpisodes)

        // Generate real-time 2D EPG timeline entries spanning past (Catch-Up) -> now -> +6h
        val now = System.currentTimeMillis()
        val hourMs = 3_600_000L
        val baseHour = (now / hourMs) * hourMs
        val channelEpgPairs = listOf(
            "epg.shaka.wv" to listOf("Widevine L1 Encryption Lab", "Adaptive 4K Streaming Live", "DRM Key Rotation Deep Dive", "HDR10 Broadcast Mastering", "Late Night Cinema Feed"),
            "epg.sintel.wv" to listOf("Sintel Director Commentary", "Multi-Audio Track Showcase", "4K Fantasy Feature Replay", "Behind the Render Farm", "Open Cinema Spotlight"),
            "epg.clearkey.1" to listOf("W3C ClearKey Inline JWK", "CENC Decryption Telemetry", "Low-Latency DASH Lab", "Subtitle Styling Demo", "Midnight Broadcast Test"),
            "epg.mux.hd" to listOf("Global News & Tech Live", "Mux Broadcast Hour", "Live Sports Telemetry", "Evening Documentary", "Overnight World Feed"),
            "epg.apple.bipbop" to listOf("fMP4 Low-Latency Broadcast", "Audio Sync & Closed Captions", "Adaptive Bitrate Stress Test", "Studio Control Live", "Nightly Signal Check"),
            "epg.tos.4k" to listOf("Sci-Fi Cinema Classics", "Tears of Steel 4K Feature", "Cyberpunk Visual Effects", "Director Q&A Archive", "Future Vision Marathon"),
            "epg.dashif.live" to listOf("UTC Sync Reference Feed", "Live Segment Clock", "DASH-IF Interop Stream", "Frame-Accurate Sync", "Continuous Live Signal")
        )

        val epgItems = ArrayList<EpgProgramEntity>()
        channelEpgPairs.forEach { (epgId, titles) ->
            titles.forEachIndexed { idx, showTitle ->
                val start = baseHour + (idx - 2) * hourMs
                val end = start + hourMs
                epgItems.add(
                    EpgProgramEntity(
                        providerId = providerId,
                        epgChannelId = epgId,
                        title = showTitle,
                        description = "Live adaptive stream showcase on VortixTV with telemetry HUD and instant Catch-Up archive support.",
                        category = if (epgId.contains("wv") || epgId.contains("clearkey")) "DRM Reference" else "Broadcast",
                        startTimeMs = start,
                        endTimeMs = end,
                        hasArchive = end <= now
                    )
                )
            }
        }
        database.epgDao().insertChunked(epgItems)
        _syncProgress.value = SyncProgress(false, "Ready", "Open-Stream Lab loaded (Widevine, ClearKey, HLS, DASH, EPG)", 1f)
    }
}
