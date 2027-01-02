package com.example.data.remote

import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.InputStreamReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class XtreamSyncSummary(
    val liveCount: Int,
    val vodCount: Int,
    val seriesCount: Int,
    val categoryCount: Int,
    val xmltvUrl: String,
    val accountStatus: String = "Active",
    val expiryDate: String = "",
    val maxConnections: String = ""
)

class XtreamCodesClient(private val okHttpClient: OkHttpClient) {

    private fun baseUrl(raw: String): String = raw.trim().trimEnd('/')

    private fun apiUrl(provider: ProviderEntity, action: String? = null, extra: String = ""): String {
        val user = URLEncoder.encode(provider.username, "UTF-8")
        val pass = URLEncoder.encode(provider.password, "UTF-8")
        val sb = StringBuilder("${baseUrl(provider.url)}/player_api.php?username=$user&password=$pass")
        if (!action.isNullOrBlank()) sb.append("&action=$action")
        if (extra.isNotBlank()) sb.append("&$extra")
        return sb.toString()
    }

    private fun buildRequest(url: String, customUserAgent: String = ""): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", customUserAgent.trim().ifBlank { "VortixTV/2.1 (Android TV)" })
            .header("Accept", "application/json, */*")
            .build()

    private fun fetchString(url: String, customUserAgent: String = ""): String {
        okHttpClient.newCall(buildRequest(url, customUserAgent)).execute().use { resp ->
            if (!resp.isSuccessful) error("Xtream HTTP ${resp.code}: ${resp.message}")
            return resp.body?.string().orEmpty()
        }
    }

    private suspend fun streamJsonArray(
        url: String,
        customUserAgent: String = "",
        onObject: suspend (Map<String, String>) -> Unit
    ) {
        okHttpClient.newCall(buildRequest(url, customUserAgent)).execute().use { resp ->
            if (!resp.isSuccessful) return
            val stream = resp.body?.byteStream() ?: return
            JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                reader.isLenient = true
                if (reader.peek() != JsonToken.BEGIN_ARRAY) return
                reader.beginArray()
                val reusableMap = HashMap<String, String>(20)
                while (reader.hasNext()) {
                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                        reusableMap.clear()
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val name = reader.nextName()
                            when (reader.peek()) {
                                JsonToken.STRING, JsonToken.NUMBER -> reusableMap[name] = reader.nextString()
                                JsonToken.BOOLEAN -> reusableMap[name] = reader.nextBoolean().toString()
                                JsonToken.NULL -> reader.nextNull()
                                JsonToken.BEGIN_ARRAY -> {
                                    reader.beginArray()
                                    var firstVal = ""
                                    while (reader.hasNext()) {
                                        if (firstVal.isEmpty() && reader.peek() == JsonToken.STRING) {
                                            firstVal = reader.nextString()
                                        } else {
                                            reader.skipValue()
                                        }
                                    }
                                    reader.endArray()
                                    if (firstVal.isNotEmpty()) reusableMap[name] = firstVal
                                }
                                else -> reader.skipValue()
                            }
                        }
                        reader.endObject()
                        onObject(reusableMap)
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endArray()
            }
        }
    }

    /**
     * Streams Live, VOD, and Series catalogs in constant memory using 2,500-row batches.
     * For massive 8K servers (60+ VOD/Series categories where full VOD JSON can exceed 100MB),
     * preloads the top featured categories immediately and supports instant 0.3s on-demand category hydration.
     */
    suspend fun syncFullCatalogBatched(
        provider: ProviderEntity,
        batchSize: Int = 2500,
        liveFormat: StreamOutputFormat = StreamOutputFormat.HLS,
        onCategoriesBatch: suspend (List<CategoryEntity>) -> Unit,
        onStreamsBatch: suspend (List<StreamItemEntity>) -> Unit,
        onStage: (String, Float) -> Unit = { _, _ -> }
    ): XtreamSyncSummary = withContext(Dispatchers.IO) {
        onStage("Authenticating Xtream Codes…", 0.08f)
        val ua = provider.customUserAgent
        val authJson = JSONObject(fetchString(apiUrl(provider), ua))
        val userInfo = authJson.optJSONObject("user_info")
        if (userInfo != null && userInfo.optInt("auth", 1) == 0) {
            error("Xtream authentication failed")
        }
        val accountStatus = userInfo?.optString("status", "Active").orEmpty().ifBlank { "Active" }
        val expSec = userInfo?.optString("exp_date", "")?.toLongOrNull() ?: 0L
        val expiryDate = if (expSec > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(expSec * 1000L))
        } else ""
        val maxConns = userInfo?.optString("max_connections", "").orEmpty()

        val catNameByExt = HashMap<Pair<ContentType, String>, String>(1024)
        val catBatch = ArrayList<CategoryEntity>(512)
        val streamBatch = ArrayList<StreamItemEntity>(batchSize)
        val base = baseUrl(provider.url)
        val liveExt = liveFormat.extension
        var totalCats = 0

        suspend fun flushCats() {
            if (catBatch.isNotEmpty()) {
                onCategoriesBatch(catBatch.toList())
                totalCats += catBatch.size
                catBatch.clear()
            }
        }

        suspend fun flushStreams() {
            if (streamBatch.isNotEmpty()) {
                onStreamsBatch(streamBatch.toList())
                streamBatch.clear()
            }
        }

        // 1. Live Categories & Streams
        onStage("Syncing Live categories…", 0.16f)
        var liveCatIdx = 0
        runCatching {
            streamJsonArray(apiUrl(provider, "get_live_categories"), ua) { o ->
                val id = o["category_id"] ?: liveCatIdx.toString()
                val name = o["category_name"] ?: "Live"
                catBatch.add(CategoryEntity(providerId = provider.id, externalId = id, name = name, contentType = ContentType.LIVE, sortOrder = liveCatIdx++))
                catNameByExt[ContentType.LIVE to id] = name
                if (catBatch.size >= 500) flushCats()
            }
        }
        flushCats()

        onStage("Syncing Live TV channels…", 0.24f)
        var liveCount = 0
        runCatching {
            streamJsonArray(apiUrl(provider, "get_live_streams"), ua) { o ->
                val streamId = o["stream_id"] ?: return@streamJsonArray
                val catId = o["category_id"] ?: "0"
                val archive = o["tv_archive"]?.toIntOrNull() ?: 0
                val archiveDays = o["tv_archive_duration"]?.toIntOrNull() ?: 0
                val streamType = o["stream_type"].orEmpty().lowercase()
                val contentType = if (streamType == "radio_streams") ContentType.RADIO else ContentType.LIVE
                liveCount++
                streamBatch.add(
                    StreamItemEntity(
                        providerId = provider.id,
                        externalId = "xt_live_$streamId",
                        categoryExternalId = catId,
                        categoryName = catNameByExt[ContentType.LIVE to catId] ?: "Live TV",
                        contentType = contentType,
                        title = o["name"]?.ifBlank { "Channel $liveCount" } ?: "Channel $liveCount",
                        streamUrl = "$base/live/${provider.username}/${provider.password}/$streamId.$liveExt",
                        logoUrl = o["stream_icon"].orEmpty(),
                        epgChannelId = o["epg_channel_id"].orEmpty(),
                        channelNumber = o["num"]?.toIntOrNull() ?: liveCount,
                        catchupType = if (archive == 1) "xtream" else "",
                        catchupDays = archiveDays,
                        containerExt = liveExt,
                        sortOrder = liveCount
                    )
                )
                if (streamBatch.size >= batchSize) {
                    flushStreams()
                    if (liveCount % 10_000 == 0) onStage("Indexed $liveCount Live channels…", 0.44f)
                }
            }
        }
        flushStreams()

        // 2. VOD Categories & Movies (smart preload for massive servers with > 60 VOD categories)
        onStage("Syncing Movie categories…", 0.54f)
        val vodCatIds = ArrayList<Pair<String, String>>()
        var vodCatIdx = 0
        runCatching {
            streamJsonArray(apiUrl(provider, "get_vod_categories"), ua) { o ->
                val id = o["category_id"] ?: vodCatIdx.toString()
                val name = o["category_name"] ?: "Movies"
                catBatch.add(CategoryEntity(providerId = provider.id, externalId = id, name = name, contentType = ContentType.VOD, sortOrder = vodCatIdx++))
                catNameByExt[ContentType.VOD to id] = name
                vodCatIds.add(id to name)
                if (catBatch.size >= 500) flushCats()
            }
        }
        flushCats()

        // Overlap two independent metadata requests at a time. Keep the stream
        // writer sequential and in provider order, even if responses arrive out of order.
        suspend fun preloadCategories(
            categories: List<Pair<String, String>>,
            fetch: suspend (String, String) -> List<StreamItemEntity>
        ): Int {
            var count = 0
            for (pair in categories.take(6).chunked(2)) {
                val results = coroutineScope {
                    pair.map { (id, name) ->
                        async {
                            try {
                                fetch(id, name)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                    }.awaitAll()
                }
                for (items in results) {
                    if (items.isNotEmpty()) onStreamsBatch(items)
                    count += items.size
                }
            }
            return count
        }

        var vodCount = 0
        if (vodCatIds.size > 60) {
            onStage("Preloading featured Movies…", 0.64f)
            vodCount = preloadCategories(vodCatIds) { id, name ->
                fetchVodCategory(provider, id, name)
            }
        } else {
            onStage("Syncing Movies…", 0.64f)
            runCatching {
                streamJsonArray(apiUrl(provider, "get_vod_streams"), ua) { o ->
                    val item = mapVodObject(provider, base, o, catNameByExt, vodCount + 1) ?: return@streamJsonArray
                    vodCount++
                    streamBatch.add(item)
                    if (streamBatch.size >= batchSize) {
                        flushStreams()
                        if (vodCount % 15_000 == 0) onStage("Indexed $vodCount Movies…", 0.72f)
                    }
                }
            }
            flushStreams()
        }

        // 3. Series Categories & Series (smart preload for massive servers with > 60 Series categories)
        onStage("Syncing Series categories…", 0.78f)
        val serCatIds = ArrayList<Pair<String, String>>()
        var serCatIdx = 0
        runCatching {
            streamJsonArray(apiUrl(provider, "get_series_categories"), ua) { o ->
                val id = o["category_id"] ?: serCatIdx.toString()
                val name = o["category_name"] ?: "Series"
                catBatch.add(CategoryEntity(providerId = provider.id, externalId = id, name = name, contentType = ContentType.SERIES, sortOrder = serCatIdx++))
                catNameByExt[ContentType.SERIES to id] = name
                serCatIds.add(id to name)
                if (catBatch.size >= 500) flushCats()
            }
        }
        flushCats()

        var seriesCount = 0
        if (serCatIds.size > 60) {
            onStage("Preloading featured Series…", 0.86f)
            seriesCount = preloadCategories(serCatIds) { id, name ->
                fetchSeriesCategory(provider, id, name)
            }
        } else {
            onStage("Syncing Series…", 0.86f)
            runCatching {
                streamJsonArray(apiUrl(provider, "get_series"), ua) { o ->
                    val item = mapSeriesObject(provider, o, catNameByExt, seriesCount + 1) ?: return@streamJsonArray
                    seriesCount++
                    streamBatch.add(item)
                    if (streamBatch.size >= batchSize) {
                        flushStreams()
                        if (seriesCount % 10_000 == 0) onStage("Indexed $seriesCount Series…", 0.90f)
                    }
                }
            }
            flushStreams()
        }

        val xmltvUrl = "$base/xmltv.php?username=${URLEncoder.encode(provider.username, "UTF-8")}&password=${URLEncoder.encode(provider.password, "UTF-8")}"
        XtreamSyncSummary(
            liveCount = liveCount,
            vodCount = vodCount,
            seriesCount = seriesCount,
            categoryCount = totalCats,
            xmltvUrl = xmltvUrl,
            accountStatus = accountStatus,
            expiryDate = expiryDate,
            maxConnections = maxConns
        )
    }

    suspend fun fetchVodCategory(
        provider: ProviderEntity,
        categoryId: String,
        categoryName: String
    ): List<StreamItemEntity> = withContext(Dispatchers.IO) {
        val base = baseUrl(provider.url)
        val map = mapOf((ContentType.VOD to categoryId) to categoryName)
        val out = ArrayList<StreamItemEntity>()
        streamJsonArray(apiUrl(provider, "get_vod_streams", "category_id=$categoryId"), provider.customUserAgent) { o ->
            mapVodObject(provider, base, o, map, out.size + 1)?.let { out.add(it) }
        }
        out
    }

    suspend fun fetchSeriesCategory(
        provider: ProviderEntity,
        categoryId: String,
        categoryName: String
    ): List<StreamItemEntity> = withContext(Dispatchers.IO) {
        val map = mapOf((ContentType.SERIES to categoryId) to categoryName)
        val out = ArrayList<StreamItemEntity>()
        streamJsonArray(apiUrl(provider, "get_series", "category_id=$categoryId"), provider.customUserAgent) { o ->
            mapSeriesObject(provider, o, map, out.size + 1)?.let { out.add(it) }
        }
        out
    }

    suspend fun fetchShortEpg(
        provider: ProviderEntity,
        channel: StreamItemEntity,
        limit: Int = 8
    ): List<EpgProgramEntity> = withContext(Dispatchers.IO) {
        val streamId = channel.externalId.removePrefix("xt_live_")
        if (streamId.isBlank()) return@withContext emptyList()
        val raw = runCatching { fetchString(apiUrl(provider, "get_short_epg", "stream_id=$streamId&limit=$limit"), provider.customUserAgent) }.getOrNull()
            ?: return@withContext emptyList()
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext emptyList()
        val arr = root.optJSONArray("epg_listings") ?: return@withContext emptyList()
        val epgKey = channel.epgChannelId.ifBlank { channel.externalId }
        val out = ArrayList<EpgProgramEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val title = decodeBase64IfEncoded(o.optString("title"))
            val desc = decodeBase64IfEncoded(o.optString("description"))
            val startSec = o.optString("start_timestamp").toLongOrNull() ?: 0L
            val stopSec = o.optString("stop_timestamp").toLongOrNull() ?: 0L
            if (title.isNotBlank() && startSec > 0L && stopSec > startSec) {
                out.add(
                    EpgProgramEntity(
                        providerId = provider.id,
                        epgChannelId = epgKey,
                        title = title,
                        description = desc,
                        startTimeMs = startSec * 1000L,
                        endTimeMs = stopSec * 1000L,
                        hasArchive = o.optInt("has_archive", 0) == 1
                    )
                )
            }
        }
        out
    }

    private fun decodeBase64IfEncoded(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val decoded = String(Base64.decode(trimmed, Base64.DEFAULT), Charsets.UTF_8).trim()
            if (decoded.isNotEmpty() && decoded.none { it.code < 9 }) decoded else trimmed
        }.getOrDefault(trimmed)
    }

    private fun mapVodObject(
        provider: ProviderEntity,
        base: String,
        o: Map<String, String>,
        catNames: Map<Pair<ContentType, String>, String>,
        sortOrder: Int
    ): StreamItemEntity? {
        val streamId = o["stream_id"] ?: return null
        val catId = o["category_id"] ?: "0"
        val ext = o["container_extension"]?.ifBlank { "mp4" } ?: "mp4"
        return StreamItemEntity(
            providerId = provider.id,
            externalId = "xt_vod_$streamId",
            categoryExternalId = catId,
            categoryName = catNames[ContentType.VOD to catId] ?: "Movies",
            contentType = ContentType.VOD,
            title = o["name"]?.ifBlank { "Movie $sortOrder" } ?: "Movie $sortOrder",
            streamUrl = "$base/movie/${provider.username}/${provider.password}/$streamId.$ext",
            logoUrl = o["stream_icon"].orEmpty(),
            rating = o["rating"].orEmpty(),
            containerExt = ext,
            sortOrder = sortOrder
        )
    }

    private fun mapSeriesObject(
        provider: ProviderEntity,
        o: Map<String, String>,
        catNames: Map<Pair<ContentType, String>, String>,
        sortOrder: Int
    ): StreamItemEntity? {
        val seriesId = o["series_id"] ?: return null
        val catId = o["category_id"] ?: "0"
        return StreamItemEntity(
            providerId = provider.id,
            externalId = seriesId,
            categoryExternalId = catId,
            categoryName = catNames[ContentType.SERIES to catId] ?: "Series",
            contentType = ContentType.SERIES,
            title = o["name"]?.ifBlank { "Series $sortOrder" } ?: "Series $sortOrder",
            streamUrl = "",
            logoUrl = o["cover"].orEmpty(),
            backdropUrl = o["backdrop_path"].orEmpty(),
            year = o["releaseDate"].orEmpty().take(4),
            rating = o["rating"].orEmpty(),
            plot = o["plot"].orEmpty(),
            genres = o["genre"].orEmpty(),
            director = o["director"].orEmpty(),
            cast = o["cast"].orEmpty(),
            trailerUrl = normalizeTrailerUrl(o["youtube_trailer"].orEmpty()),
            sortOrder = sortOrder
        )
    }

    suspend fun fetchSeriesEpisodes(provider: ProviderEntity, seriesExternalId: String): List<EpisodeEntity> =
        withContext(Dispatchers.IO) {
            val raw = fetchString(apiUrl(provider, "get_series_info", "series_id=$seriesExternalId"), provider.customUserAgent)
            val root = JSONObject(raw)
            val episodesObj = root.optJSONObject("episodes") ?: return@withContext emptyList()
            val base = baseUrl(provider.url)
            val result = ArrayList<EpisodeEntity>()
            episodesObj.keys().forEach { seasonKey ->
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                val arr = episodesObj.optJSONArray(seasonKey) ?: return@forEach
                for (i in 0 until arr.length()) {
                    val ep = arr.optJSONObject(i) ?: continue
                    val id = ep.optString("id")
                    val ext = ep.optString("container_extension", "mp4").ifBlank { "mp4" }
                    val info = ep.optJSONObject("info")
                    val epUrl = "$base/series/${provider.username}/${provider.password}/$id.$ext"
                    result.add(
                        EpisodeEntity(
                            providerId = provider.id,
                            seriesExternalId = seriesExternalId,
                            externalId = id,
                            seasonNumber = seasonNum,
                            episodeNumber = ep.optInt("episode_num", i + 1),
                            title = ep.optString("title", "Episode ${i + 1}"),
                            plot = info?.optString("plot", "").orEmpty(),
                            durationSec = info?.optInt("duration_secs", 0) ?: 0,
                            stillUrl = info?.optString("movie_image", "").orEmpty(),
                            streamUrl = epUrl,
                            containerExt = ext
                        )
                    )
                }
            }
            result
        }

    private fun normalizeTrailerUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http")) trimmed else "https://www.youtube.com/watch?v=$trimmed"
    }

    fun buildCatchUpUrl(
        provider: ProviderEntity,
        channel: StreamItemEntity,
        startMs: Long,
        durationMinutes: Int,
        extension: String = "ts"
    ): String = Companion.buildCatchUpUrl(provider, channel, startMs, durationMinutes, extension)

    companion object {
        fun buildCatchUpUrl(
            provider: ProviderEntity,
            channel: StreamItemEntity,
            startMs: Long,
            durationMinutes: Int,
            extension: String = "ts"
        ): String {
            val base = provider.url.trim().trimEnd('/')
            val rawId = channel.externalId.removePrefix("xt_live_")
            val encodedUser = URLEncoder.encode(provider.username, "UTF-8").replace("+", "%20")
            val encodedPass = URLEncoder.encode(provider.password, "UTF-8").replace("+", "%20")
            val safeExt = extension.trim().trimStart('.').ifBlank { "ts" }
            val fmt = SimpleDateFormat("yyyy-MM-dd:HH-mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val startStr = fmt.format(Date(startMs))
            val mins = durationMinutes.coerceAtLeast(1)
            return "$base/timeshift/$encodedUser/$encodedPass/$mins/$startStr/$rawId.$safeExt"
        }

        fun buildTimeshiftUrl(
            provider: ProviderEntity,
            channel: StreamItemEntity,
            startMs: Long,
            durationMinutes: Int,
            extension: String = "ts"
        ): String = buildCatchUpUrl(provider, channel, startMs, durationMinutes, extension)
    }
}
