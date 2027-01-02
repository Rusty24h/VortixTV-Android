package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.PreferencesRepository
import com.example.data.local.VortixDatabase
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.CustomGroupMemberEntity
import com.example.data.model.DrmScheme
import com.example.data.model.ProfileStreamStateEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SyncProgress
import com.example.data.parser.M3uPlaylistParser
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.StalkerPortalClient
import com.example.data.remote.XtreamCodesClient
import com.example.data.util.ExperienceMetrics
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import okhttp3.Request

/** Owns catalog replacement and restores user state across changing provider IDs. */
internal class ProviderCatalogSync(
    private val context: Context,
    private val database: VortixDatabase,
    private val okHttpClient: OkHttpClient,
    private val syncOkHttpClient: OkHttpClient,
    private val preferencesRepository: PreferencesRepository,
    private val xtreamClient: XtreamCodesClient,
    private val stalkerClient: StalkerPortalClient,
    private val progress: MutableStateFlow<SyncProgress>,
    private val reconcileProviderCounts: suspend () -> Unit,
    private val syncExternalEpgSources: suspend () -> Int
) {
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

    suspend fun sync(
        provider: ProviderEntity,
        localM3uUri: Uri?,
        liveFormat: StreamOutputFormat
    ): ProviderEntity {
        val syncStart = if (ExperienceMetrics.benchmarking) android.os.SystemClock.elapsedRealtime() else 0L
        fun measureSync(step: String) {
            if (ExperienceMetrics.benchmarking) {
                val elapsed = android.os.SystemClock.elapsedRealtime() - syncStart
                android.util.Log.d("VortixSync", "${provider.type} $step ${elapsed}ms")
            }
        }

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
                measureSync("download")
                progress.value = SyncProgress(true, "Downloading M3U", "Streaming playlist entries…", 0.25f)
                val parsed = if (localM3uUri != null) {
                    context.contentResolver.openInputStream(localM3uUri)?.use { stream ->
                        M3uPlaylistParser.parse(stream, provider.id) { count ->
                            progress.value = SyncProgress(true, "Parsing M3U", "$count entries parsed…", 0.55f)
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
                            progress.value = SyncProgress(true, "Parsing M3U", "$count entries parsed…", 0.55f)
                        }
                    }
                }

                if (epgUrlToLoad.isBlank() && parsed.detectedEpgUrl.isNotBlank()) {
                    epgUrlToLoad = parsed.detectedEpgUrl
                }

                if (ExperienceMetrics.benchmarking) {
                    val protectedCount = parsed.items.count { it.drmScheme != com.example.data.model.DrmScheme.NONE }
                    measureSync("index items=${parsed.items.size} drm=$protectedCount")
                }
                progress.value = SyncProgress(true, "Indexing Catalog", "Writing ${parsed.items.size} items to Room…", 0.78f)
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
                        measureSync("stage=${(pct * 100).toInt()}")
                        progress.value = SyncProgress(true, "Xtream Sync", stage, pct)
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
                            measureSync("stage=${(pct * 100).toInt()}")
                            progress.value = SyncProgress(true, "Stalker MAG", stage, pct)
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

        measureSync("catalog")
        // Optional XMLTV EPG download (parses programs + fuzzy channel aliases) when updateEpgOnPlaylistChange is enabled
        if (shouldUpdateEpg) {
            if (epgUrlToLoad.isNotBlank() && epgUrlToLoad.startsWith("http") && provider.type != ProviderType.STALKER) {
                progress.value = SyncProgress(true, "Updating EPG Guide", "Fetching XMLTV schedule…", 0.94f)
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
                progress.value = SyncProgress(true, "Updating EPG Guide", "Syncing external EPG sources…", 0.97f)
                runCatching { syncExternalEpgSources() }
            }
        }

        database.providerDao().update(updatedProvider)
        measureSync("ready live=${updatedProvider.channelCount} movies=${updatedProvider.vodCount} series=${updatedProvider.seriesCount}")
        progress.value = SyncProgress(false, "Ready", "Synced ${updatedProvider.channelCount + updatedProvider.vodCount + updatedProvider.seriesCount} items", 1f)
        return updatedProvider
    }
}
