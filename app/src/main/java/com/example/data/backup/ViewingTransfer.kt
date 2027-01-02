package com.example.data.backup

import androidx.room.withTransaction
import com.example.data.local.VortixDatabase
import com.example.data.model.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/** Portable references use positions in this backup's provider/profile arrays, never local row IDs. */
internal object ViewingTransfer {
    suspend fun export(db: VortixDatabase, providers: List<ProviderEntity>, profiles: List<UserProfileEntity>): JSONArray {
        val rows = JSONArray()
        val providerIndex = providers.mapIndexed { index, provider -> provider.id to index }.toMap()
        fun reference(item: StreamItemEntity): JSONObject? {
            val provider = providerIndex[item.providerId] ?: return null
            if (item.externalId.isBlank()) return null
            val ref = JSONObject().put("source", provider).put("type", item.contentType.name)
            // M3U external IDs include device-local provider ID and playlist order.
            return if (providers[provider].type == ProviderType.M3U) ref.put("title", item.title)
            else ref.put("key", item.externalId)
        }
        for (item in db.streamDao().getWatchlistItems()) {
            reference(item)?.let { rows.put(it.put("list", true)) }
        }
        for ((index, profile) in profiles.withIndex()) {
            for (entry in db.profileStreamStateDao().observeViewing(profile.id).first()) {
                val item = entry.item(profile.id)
                val row = reference(item) ?: continue
                row.put("profile", index).put("at", item.lastWatchedAt).put("position", item.resumePositionMs)
                    .put("duration", item.durationMs).put("watched", item.isWatched)
                // Episode progress in the existing schema is shared across profiles.
                if (profile.id == 1L && item.contentType == ContentType.SERIES) {
                    val episodes = JSONArray()
                    for (ep in db.episodeDao().forSeries(item.providerId, item.externalId)) {
                        if (ep.isCompleted || ep.resumePositionMs > 0L) {
                            episodes.put(JSONObject().put("key", ep.externalId).put("s", ep.seasonNumber)
                                .put("e", ep.episodeNumber).put("position", ep.resumePositionMs).put("done", ep.isCompleted))
                        }
                    }
                    row.put("episodes", episodes)
                }
                rows.put(row)
            }
        }
        return rows
    }

    suspend fun merge(db: VortixDatabase, rows: JSONArray, providers: Map<Int, Long>, profiles: Map<Int, Long>) {
        val states = db.profileStreamStateDao()
        val streams = db.streamDao()
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            val provider = providers[row.optInt("source", -1)] ?: continue
            val type = ContentType.entries.find { it.name == row.optString("type") } ?: continue
            val title = row.optString("title")
            val key = row.optString("key")
            if (title.isBlank() && key.isBlank()) continue
            db.withTransaction {
                val stream = if (title.isNotBlank()) streams.matchPlaylistTitle(provider, type, title).singleOrNull()
                else streams.findByExternalIdAndType(key, type).singleOrNull { it.providerId == provider }
                if (stream == null) return@withTransaction
                if (row.optBoolean("list")) streams.setInWatchlist(stream.id, true)
                val profile = profiles[row.optInt("profile", -1)] ?: return@withTransaction
                val old = states.getState(profile, stream.id) ?: ProfileStreamStateEntity(profile, stream.id)
                val at = row.optLong("at", 0)
                if (at <= old.lastWatchedAt || (profile == 1L && at <= stream.lastWatchedAt)) return@withTransaction
                val duration = row.optLong("duration", 0).coerceAtLeast(0)
                val position = row.optLong("position", 0).coerceIn(0, duration.takeIf { it > 0 } ?: Long.MAX_VALUE)
                states.upsert(old.copy(lastWatchedAt = at, resumePositionMs = position, durationMs = duration))
                if (profile != 1L) return@withTransaction
                streams.updateWatchProgress(stream.id, at, position, duration)
                if (type == ContentType.VOD) streams.setWatched(stream.id, row.optBoolean("watched"))
                if (type != ContentType.SERIES) return@withTransaction
                val episodes = row.optJSONArray("episodes") ?: return@withTransaction
                val local = db.episodeDao().forSeries(provider, stream.externalId)
                    .associateBy { Triple(it.externalId, it.seasonNumber, it.episodeNumber) }
                for (j in 0 until episodes.length()) {
                    val e = episodes.optJSONObject(j) ?: continue
                    val ep = local[Triple(e.optString("key"), e.optInt("s"), e.optInt("e"))] ?: continue
                    db.episodeDao().updateProgress(ep.id, e.optLong("position").coerceAtLeast(0), e.optBoolean("done"))
                }
            }
        }
    }
}
