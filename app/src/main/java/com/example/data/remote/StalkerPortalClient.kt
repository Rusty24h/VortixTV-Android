package com.example.data.remote

import android.util.JsonReader
import android.util.JsonToken
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

data class StalkerSyncSummary(
    val endpoint: String,
    val token: String,
    val accountStatus: String = "Active",
    val expiryDate: String = "",
    val categoryCount: Int = 0,
    val channelCount: Int = 0,
    val vodCount: Int = 0,
    val seriesCount: Int = 0
)

class StalkerPortalClient(private val okHttpClient: OkHttpClient) {

    private fun candidateEndpoints(rawUrl: String, preferredEndpoint: String = ""): List<String> {
        val cleaned = rawUrl.trim().trimEnd('/')
        val list = ArrayList<String>()
        if (preferredEndpoint.isNotBlank()) list.add(preferredEndpoint.trim())
        if (cleaned.endsWith(".php", ignoreCase = true)) {
            list.add(cleaned)
        } else {
            val root = cleaned.removeSuffix("/c").removeSuffix("/stalker_portal")
            list.add("$root/portal.php")
            list.add("$root/server/load.php")
            list.add("$root/stalker_portal/server/load.php")
            list.add("$root/c/portal.php")
        }
        return list.distinct()
    }

    private fun buildRequest(
        endpoint: String,
        query: String,
        provider: ProviderEntity,
        token: String = provider.stalkerToken
    ): Request {
        val encodedMac = URLEncoder.encode(provider.macAddress.uppercase(), "UTF-8")
        val refererRoot = endpoint.substringBeforeLast('/') + "/c/"
        val effectiveUa = provider.customUserAgent.trim().ifBlank { provider.stbModel.userAgentHeader }
        val builder = Request.Builder()
            .url("$endpoint?$query")
            .header("Cookie", "mac=$encodedMac; stb_lang=en; timezone=UTC")
            .header("User-Agent", effectiveUa)
            .header("X-User-Agent", "Model: ${provider.stbModel.label}; Link: WiFi")
            .header("Referer", refererRoot)
            .header("Accept", "*/*")
        if (token.isNotBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        return builder.build()
    }

    private fun executeJson(request: Request): JSONObject {
        okHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("Stalker HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty().trim()
            if (!body.startsWith("{")) error("Non-JSON Stalker response: ${body.take(80)}")
            return JSONObject(body)
        }
    }

    private fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray()).joinToString("") { "%02X".format(it) }

    suspend fun handshakeWithEndpoint(provider: ProviderEntity): Pair<String, String> = withContext(Dispatchers.IO) {
        val query = "type=stb&action=handshake&token=&JsHttpRequest=1-xml"
        var lastError: Throwable? = null

        for (endpoint in candidateEndpoints(provider.url, provider.portalEndpoint)) {
            val attempt = runCatching {
                val json = executeJson(buildRequest(endpoint, query, provider, token = ""))
                val token = json.optJSONObject("js")?.optString("token").orEmpty()
                if (token.isBlank()) error("No token from $endpoint")
                endpoint to token
            }
            if (attempt.isSuccess) return@withContext attempt.getOrThrow()
            lastError = attempt.exceptionOrNull()
        }
        throw IllegalStateException("Stalker handshake failed: ${lastError?.message}")
    }

    private fun authenticateProfile(endpoint: String, provider: ProviderEntity, token: String): String {
        val mac = provider.macAddress.uppercase()
        val sn = sha256Hex(mac).take(13)
        val devId = sha256Hex("$mac:dev1")
        val devId2 = sha256Hex("$mac:dev2")
        val profileQuery = buildString {
            append("type=stb&action=get_profile&hd=1")
            append("&ver=").append(URLEncoder.encode("ImageDescription: 0.2.18-r14-pub-250; ImageDate: Fri Jan 15 15:20:44 EET 2016; PORTAL version: 5.1.0; API Version: JS API version: 328; STB API version: 134; Player Engine version: 0x566", "UTF-8"))
            append("&num_banks=2&sn=").append(sn)
            append("&stb_type=").append(provider.stbModel.label)
            append("&image_version=218&video_out=hdmi&device_id=").append(devId)
            append("&device_id2=").append(devId2)
            append("&signature=&auth_second_step=1&hw_version=1.7-BD-00&not_valid_token=0&JsHttpRequest=1-xml")
        }
        val json = runCatching { executeJson(buildRequest(endpoint, profileQuery, provider, token)) }.getOrNull()
        val blocked = json?.optJSONObject("js")?.optString("blocked") == "1"
        return if (blocked) "Blocked" else "Active"
    }

    private fun fetchAccountExpiry(endpoint: String, provider: ProviderEntity, token: String): String {
        val json = runCatching {
            executeJson(buildRequest(endpoint, "type=account_info&action=get_main_info&JsHttpRequest=1-xml", provider, token))
        }.getOrNull() ?: return ""
        val js = json.optJSONObject("js") ?: return ""
        val endDate = js.optString("end_date", "").trim()
        if (endDate.isNotBlank() && !endDate.equals("null", ignoreCase = true) && endDate != "0") {
            return endDate
        }
        val phone = js.optString("phone", "").trim()
        if (phone.isNotBlank() && !phone.equals("null", ignoreCase = true) && phone != "0") {
            val looksLikeExpiry = phone.contains("-") ||
                phone.contains("/") ||
                phone.contains(".") ||
                phone.any { it.isLetter() }
            if (looksLikeExpiry) return phone
        }
        return ""
    }

    suspend fun syncPortalBatched(
        provider: ProviderEntity,
        batchSize: Int = 2500,
        onCategoriesBatch: suspend (List<CategoryEntity>) -> Unit,
        onStreamsBatch: suspend (List<StreamItemEntity>) -> Unit,
        onEpgBatch: suspend (List<EpgProgramEntity>) -> Unit = {},
        onStage: (String, Float) -> Unit = { _, _ -> }
    ): StalkerSyncSummary = withContext(Dispatchers.IO) {
        onStage("Connecting ${provider.stbModel.label}…", 0.08f)
        val (endpoint, token) = handshakeWithEndpoint(provider)

        onStage("Authenticating MAC…", 0.16f)
        val accountStatus = authenticateProfile(endpoint, provider, token)
        val expiryDate = fetchAccountExpiry(endpoint, provider, token)

        // 1. Load ITV Live Genres (skipping duplicate "*" "All" entry)
        onStage("Loading Live genres…", 0.24f)
        val genresJson = executeJson(buildRequest(endpoint, "type=itv&action=get_genres&JsHttpRequest=1-xml", provider, token))
        val genresArr = genresJson.optJSONArray("js") ?: JSONArray()
        val liveCategories = ArrayList<CategoryEntity>(genresArr.length())
        val catNames = HashMap<String, String>(genresArr.length())
        for (i in 0 until genresArr.length()) {
            val g = genresArr.optJSONObject(i) ?: continue
            val id = g.optString("id", i.toString())
            if (id == "*" || id.equals("all", ignoreCase = true)) continue
            val title = g.optString("title", "Genre ${i + 1}").trim()
            if (title.isBlank()) continue
            val extId = "stk_$id"
            liveCategories.add(
                CategoryEntity(
                    providerId = provider.id,
                    externalId = extId,
                    name = title,
                    contentType = ContentType.LIVE,
                    sortOrder = liveCategories.size
                )
            )
            catNames[extId] = title
        }
        if (liveCategories.isNotEmpty()) onCategoriesBatch(liveCategories)

        // 2. Load VOD & Series Categories (lightweight JSON, allows instant on-demand browsing of 100k+ VOD/Series)
        onStage("Loading Movies & Series categories…", 0.32f)
        val vodCategories = parseStalkerCategoryList(
            endpoint = endpoint,
            query = "type=vod&action=get_categories&JsHttpRequest=1-xml",
            provider = provider,
            token = token,
            contentType = ContentType.VOD,
            prefix = "stkvod_"
        )
        if (vodCategories.isNotEmpty()) onCategoriesBatch(vodCategories)

        val seriesCategories = parseStalkerCategoryList(
            endpoint = endpoint,
            query = "type=series&action=get_categories&JsHttpRequest=1-xml",
            provider = provider,
            token = token,
            contentType = ContentType.SERIES,
            prefix = "stkser_"
        )
        if (seriesCategories.isNotEmpty()) onCategoriesBatch(seriesCategories)

        // 3. Streamed batch parsing of get_all_channels (constant memory even for 58MB / 44,000+ channels)
        onStage("Syncing Live channels…", 0.45f)
        val headersJson = JSONObject().apply {
            put("User-Agent", provider.customUserAgent.trim().ifBlank { provider.stbModel.userAgentHeader })
            put("X-User-Agent", "Model: ${provider.stbModel.label}; Link: WiFi")
        }.toString()

        var channelCount = 0
        val allChReq = buildRequest(endpoint, "type=itv&action=get_all_channels&JsHttpRequest=1-xml", provider, token)
        okHttpClient.newCall(allChReq).execute().use { resp ->
            if (resp.isSuccessful) {
                resp.body?.byteStream()?.let { stream ->
                    channelCount = parseStalkerChannelsBatched(
                        inputStream = stream,
                        providerId = provider.id,
                        catNames = catNames,
                        headersJson = headersJson,
                        batchSize = batchSize,
                        onBatch = onStreamsBatch,
                        onCount = { count ->
                            if (count % 10_000 == 0) onStage("Indexed $count Live channels…", 0.68f)
                        }
                    )
                }
            }
        }

        if (channelCount == 0) {
            val pageReq = buildRequest(endpoint, "type=itv&action=get_ordered_list&genre=*&p=1&JsHttpRequest=1-xml", provider, token)
            okHttpClient.newCall(pageReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.byteStream()?.let { stream ->
                        channelCount = parseStalkerChannelsBatched(
                            inputStream = stream,
                            providerId = provider.id,
                            catNames = catNames,
                            headersJson = headersJson,
                            batchSize = batchSize,
                            onBatch = onStreamsBatch,
                            onCount = {}
                        )
                    }
                }
            }
        }

        // 4. Preload first featured pages of Stalker VOD & Series so Cinema screens populate immediately
        onStage("Preloading featured Movies & Series…", 0.78f)
        val vodPreload = runCatching {
            val firstCat = vodCategories.firstOrNull()
            fetchVodOrSeriesPage(
                endpoint = endpoint,
                provider = provider,
                token = token,
                contentType = ContentType.VOD,
                categoryExternalId = firstCat?.externalId ?: "stkvod_*",
                categoryName = firstCat?.name ?: "Movies",
                pages = 2
            )
        }.getOrDefault(emptyList())
        if (vodPreload.isNotEmpty()) onStreamsBatch(vodPreload)

        val seriesPreload = runCatching {
            val firstCat = seriesCategories.firstOrNull()
            fetchVodOrSeriesPage(
                endpoint = endpoint,
                provider = provider,
                token = token,
                contentType = ContentType.SERIES,
                categoryExternalId = firstCat?.externalId ?: "stkser_*",
                categoryName = firstCat?.name ?: "Series",
                pages = 2
            )
        }.getOrDefault(emptyList())
        if (seriesPreload.isNotEmpty()) onStreamsBatch(seriesPreload)

        // 5. Stream-parse Stalker Live EPG (get_epg_info) in constant memory (capped to 12k upcoming entries)
        onStage("Syncing Stalker EPG…", 0.90f)
        runCatching {
            val epgReq = buildRequest(endpoint, "type=itv&action=get_epg_info&period=2&JsHttpRequest=1-xml", provider, token)
            okHttpClient.newCall(epgReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    resp.body?.byteStream()?.let { stream ->
                        parseStalkerEpgBatched(
                            inputStream = stream,
                            providerId = provider.id,
                            maxPrograms = 12_000,
                            onBatch = onEpgBatch
                        )
                    }
                }
            }
        }

        StalkerSyncSummary(
            endpoint = endpoint,
            token = token,
            accountStatus = accountStatus,
            expiryDate = expiryDate,
            categoryCount = liveCategories.size + vodCategories.size + seriesCategories.size,
            channelCount = channelCount,
            vodCount = vodPreload.size,
            seriesCount = seriesPreload.size
        )
    }

    private fun parseStalkerCategoryList(
        endpoint: String,
        query: String,
        provider: ProviderEntity,
        token: String,
        contentType: ContentType,
        prefix: String
    ): List<CategoryEntity> {
        val json = runCatching { executeJson(buildRequest(endpoint, query, provider, token)) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONArray("js") ?: return emptyList()
        val list = ArrayList<CategoryEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "")
            if (id.isBlank() || id == "*" || id.equals("all", ignoreCase = true)) continue
            val title = o.optString("title", "").trim()
            if (title.isBlank()) continue
            list.add(
                CategoryEntity(
                    providerId = provider.id,
                    externalId = "$prefix$id",
                    name = title,
                    contentType = contentType,
                    sortOrder = list.size
                )
            )
        }
        return list
    }

    suspend fun fetchCategoryVodOrSeries(
        provider: ProviderEntity,
        contentType: ContentType,
        categoryExternalId: String,
        categoryName: String,
        onTokenRefreshed: suspend (String, String) -> Unit
    ): List<StreamItemEntity> = withContext(Dispatchers.IO) {
        val (endpoint, token) = ensureActiveSession(provider, onTokenRefreshed)
        fetchVodOrSeriesPage(
            endpoint = endpoint,
            provider = provider,
            token = token,
            contentType = contentType,
            categoryExternalId = categoryExternalId,
            categoryName = categoryName,
            pages = 4
        )
    }

    private fun fetchVodOrSeriesPage(
        endpoint: String,
        provider: ProviderEntity,
        token: String,
        contentType: ContentType,
        categoryExternalId: String,
        categoryName: String,
        pages: Int
    ): List<StreamItemEntity> {
        val typeParam = if (contentType == ContentType.SERIES) "series" else "vod"
        val rawCatId = categoryExternalId
            .removePrefix("stkvod_")
            .removePrefix("stkser_")
            .ifBlank { "*" }
        val headersJson = JSONObject().apply {
            put("User-Agent", provider.customUserAgent.trim().ifBlank { provider.stbModel.userAgentHeader })
            put("X-User-Agent", "Model: ${provider.stbModel.label}; Link: WiFi")
        }.toString()

        val items = ArrayList<StreamItemEntity>()
        for (page in 1..pages) {
            val q = "type=$typeParam&action=get_ordered_list&category=$rawCatId&p=$page&sortby=added&JsHttpRequest=1-xml"
            val json = runCatching { executeJson(buildRequest(endpoint, q, provider, token)) }.getOrNull() ?: break
            val data = json.optJSONObject("js")?.optJSONArray("data") ?: break
            if (data.length() == 0) break
            for (i in 0 until data.length()) {
                val o = data.optJSONObject(i) ?: continue
                val id = o.optString("id", "").ifBlank { "${page}_$i" }
                val cmd = o.optString("cmd", "")
                val logo = o.optString("screenshot_uri", "").ifBlank { o.optString("pic", "") }
                items.add(
                    StreamItemEntity(
                        providerId = provider.id,
                        externalId = "${typeParam}_$id",
                        categoryExternalId = categoryExternalId,
                        categoryName = categoryName,
                        contentType = contentType,
                        title = o.optString("name", "Untitled").trim(),
                        streamUrl = extractDirectUrlFromCmd(cmd),
                        logoUrl = logo,
                        year = o.optString("year", "").takeIf { it != "N/A" && it != "0" }.orEmpty(),
                        rating = o.optString("rating_imdb", "").takeIf { it != "N/A" && it != "0" }.orEmpty(),
                        plot = o.optString("description", "").trim(),
                        genres = o.optString("genres_str", "").trim(),
                        director = o.optString("director", "").trim(),
                        cast = o.optString("actors", "").trim(),
                        httpHeadersJson = headersJson,
                        stalkerCmd = cmd,
                        containerExt = if (contentType == ContentType.VOD) "mp4" else "",
                        sortOrder = items.size + 1
                    )
                )
            }
        }
        return items
    }

    suspend fun fetchSeriesEpisodes(
        provider: ProviderEntity,
        seriesExternalId: String,
        onTokenRefreshed: suspend (String, String) -> Unit
    ): List<EpisodeEntity> = withContext(Dispatchers.IO) {
        val rawSeriesId = seriesExternalId.removePrefix("series_").trim()
        if (rawSeriesId.isEmpty()) return@withContext emptyList()
        val encodedSeriesId = URLEncoder.encode(rawSeriesId, "UTF-8")

        var (endpoint, token) = ensureActiveSession(provider, onTokenRefreshed)
        var usedCategoryIdQuery = false

        // 1. Fetch top-level seasons/items via movie_id + season_id=0 (refreshing stale token once on error)
        val initialAttempt = runCatching {
            fetchOrderedListAllPagesStrict(
                endpoint = endpoint,
                baseQueryWithoutPage = "type=series&action=get_ordered_list&movie_id=$encodedSeriesId&season_id=0",
                provider = provider,
                token = token
            )
        }
        var topLevelItems = if (initialAttempt.isSuccess) {
            initialAttempt.getOrDefault(emptyList())
        } else {
            val refreshed = runCatching {
                val (freshEp, freshTok) = handshakeWithEndpoint(provider)
                authenticateProfile(freshEp, provider, freshTok)
                onTokenRefreshed(freshEp, freshTok)
                freshEp to freshTok
            }.getOrNull()
            if (refreshed != null) {
                endpoint = refreshed.first
                token = refreshed.second
                fetchOrderedListAllPages(
                    endpoint = endpoint,
                    baseQueryWithoutPage = "type=series&action=get_ordered_list&movie_id=$encodedSeriesId&season_id=0",
                    provider = provider,
                    token = token
                )
            } else {
                emptyList()
            }
        }

        // Fallback A: portals that reject season_id=0 and expect movie_id only
        if (topLevelItems.isEmpty()) {
            topLevelItems = fetchOrderedListAllPages(
                endpoint = endpoint,
                baseQueryWithoutPage = "type=series&action=get_ordered_list&movie_id=$encodedSeriesId",
                provider = provider,
                token = token
            )
        }

        // Fallback B: portals that map series to category_id=<seriesId>
        if (topLevelItems.isEmpty()) {
            usedCategoryIdQuery = true
            topLevelItems = fetchOrderedListAllPages(
                endpoint = endpoint,
                baseQueryWithoutPage = "type=series&action=get_ordered_list&category_id=$encodedSeriesId",
                provider = provider,
                token = token
            )
        }

        val episodeMap = LinkedHashMap<Pair<Int, Int>, EpisodeEntity>()
        collectSeriesEpisodesFromTopLevel(
            topLevelItems = topLevelItems,
            endpoint = endpoint,
            provider = provider,
            token = token,
            seriesExternalId = seriesExternalId,
            encodedSeriesId = encodedSeriesId,
            fromCategoryIdQuery = usedCategoryIdQuery,
            episodeMap = episodeMap
        )

        // Final fallback if movie_id returned unusable entries with zero episodes: try category_id=<seriesId>
        if (episodeMap.isEmpty() && !usedCategoryIdQuery) {
            val catItems = fetchOrderedListAllPages(
                endpoint = endpoint,
                baseQueryWithoutPage = "type=series&action=get_ordered_list&category_id=$encodedSeriesId",
                provider = provider,
                token = token
            )
            if (catItems.isNotEmpty()) {
                collectSeriesEpisodesFromTopLevel(
                    topLevelItems = catItems,
                    endpoint = endpoint,
                    provider = provider,
                    token = token,
                    seriesExternalId = seriesExternalId,
                    encodedSeriesId = encodedSeriesId,
                    fromCategoryIdQuery = true,
                    episodeMap = episodeMap
                )
            }
        }

        episodeMap.values.sortedWith(compareBy<EpisodeEntity> { it.seasonNumber }.thenBy { it.episodeNumber })
    }

    private fun collectSeriesEpisodesFromTopLevel(
        topLevelItems: List<JSONObject>,
        endpoint: String,
        provider: ProviderEntity,
        token: String,
        seriesExternalId: String,
        encodedSeriesId: String,
        fromCategoryIdQuery: Boolean,
        episodeMap: LinkedHashMap<Pair<Int, Int>, EpisodeEntity>
    ) {
        fun putEpisode(ep: EpisodeEntity) {
            val key = ep.seasonNumber to ep.episodeNumber
            val existing = episodeMap[key]
            if (existing == null) {
                episodeMap[key] = ep
                return
            }
            val existingHasCmd = existing.streamUrl.isNotBlank() && !existing.streamUrl.endsWith("||")
            val newHasCmd = ep.streamUrl.isNotBlank() && !ep.streamUrl.endsWith("||")
            val existingGeneric = existing.title.equals("Episode ${existing.episodeNumber}", ignoreCase = true)
            val newGeneric = ep.title.equals("Episode ${ep.episodeNumber}", ignoreCase = true)
            if ((!existingHasCmd && newHasCmd) || (existingGeneric && !newGeneric && newHasCmd)) {
                episodeMap[key] = ep
            }
        }

        for ((idx, item) in topLevelItems.withIndex()) {
            val itemId = item.optString("id", "${idx + 1}").trim()
            val itemCmd = item.optString("cmd", "").trim()
            val itemPlot = item.optString("description", "").trim()
            val itemStill = item.optString("screenshot_uri", "").ifBlank { item.optString("pic", "") }.trim()
            val itemDuration = parseDurationSeconds(item)
            val embeddedEpNums = parseEmbeddedSeriesNumbers(item)
            val isExplicitEpisode = item.optBoolean("is_episode", false) || item.optString("is_episode") == "1"
            val isExplicitSeason = item.optBoolean("is_season", false) || item.optString("is_season") == "1"

            // Case 1: Season object carrying an embedded `series` array `[1, 2, 3...]` and a playable `cmd`
            if (embeddedEpNums.isNotEmpty() && itemCmd.isNotBlank()) {
                val seasonNum = parseSeasonNumber(item, idx + 1)
                val ext = inferContainerExt(itemCmd)
                for (epNum in embeddedEpNums) {
                    putEpisode(
                        EpisodeEntity(
                            providerId = provider.id,
                            seriesExternalId = seriesExternalId,
                            externalId = "${itemId}_$epNum",
                            seasonNumber = seasonNum,
                            episodeNumber = epNum,
                            title = "Episode $epNum",
                            plot = itemPlot,
                            durationSec = itemDuration,
                            stillUrl = itemStill,
                            streamUrl = "stalker://series|$itemCmd|$epNum",
                            containerExt = ext
                        )
                    )
                }
                continue
            }

            // Case 2: Explicit flat episode entry (common on category_id portals)
            if (isExplicitEpisode && itemCmd.isNotBlank()) {
                val seasonNum = parseExplicitSeasonNumber(item) ?: 1
                val epNum = parseEpisodeNumber(item, idx + 1)
                val title = item.optString("name", "").trim().ifBlank { "Episode $epNum" }
                putEpisode(
                    EpisodeEntity(
                        providerId = provider.id,
                        seriesExternalId = seriesExternalId,
                        externalId = itemId.ifBlank { "${seasonNum}_$epNum" },
                        seasonNumber = seasonNum,
                        episodeNumber = epNum,
                        title = title,
                        plot = itemPlot,
                        durationSec = itemDuration,
                        stillUrl = itemStill,
                        streamUrl = "stalker://series|$itemCmd|",
                        containerExt = inferContainerExt(itemCmd)
                    )
                )
                continue
            }

            // Case 3: Standard Stalker season_id portal — paginate episodes for this season
            val seasonNum = parseSeasonNumber(item, idx + 1)
            val encodedSeasonId = URLEncoder.encode(itemId, "UTF-8")
            var seasonEpisodes = if (itemId.isNotEmpty()) {
                fetchOrderedListAllPages(
                    endpoint = endpoint,
                    baseQueryWithoutPage = "type=series&action=get_ordered_list&movie_id=$encodedSeriesId&season_id=$encodedSeasonId",
                    provider = provider,
                    token = token
                )
            } else {
                emptyList()
            }
            if (seasonEpisodes.isEmpty() && fromCategoryIdQuery && itemId.isNotEmpty() && itemId != seriesExternalId.removePrefix("series_")) {
                seasonEpisodes = fetchOrderedListAllPages(
                    endpoint = endpoint,
                    baseQueryWithoutPage = "type=series&action=get_ordered_list&category_id=$encodedSeasonId",
                    provider = provider,
                    token = token
                )
            }

            if (seasonEpisodes.isNotEmpty()) {
                for ((epIdx, epObj) in seasonEpisodes.withIndex()) {
                    val epId = epObj.optString("id", "${itemId}_${epIdx + 1}").trim()
                    val epEmbedded = parseEmbeddedSeriesNumbers(epObj)
                    var epCmd = epObj.optString("cmd", "").trim()

                    // 3-level Ministra fallback: episode object without cmd -> query episode_id for file cmd
                    if (epCmd.isEmpty() && epEmbedded.isEmpty() && epId.isNotEmpty() && itemId.isNotEmpty()) {
                        val fileQuery = "type=series&action=get_ordered_list&movie_id=$encodedSeriesId&season_id=$encodedSeasonId&episode_id=${URLEncoder.encode(epId, "UTF-8")}&p=1&JsHttpRequest=1-xml"
                        val fileJson = runCatching { executeJson(buildRequest(endpoint, fileQuery, provider, token)) }.getOrNull()
                        val firstFile = fileJson?.optJSONObject("js")?.optJSONArray("data")?.optJSONObject(0)
                        epCmd = firstFile?.optString("cmd", "")?.trim().orEmpty()
                    }

                    val effectiveCmd = epCmd.ifBlank { itemCmd }
                    val epPlot = epObj.optString("description", "").trim().ifBlank { itemPlot }
                    val epStill = epObj.optString("screenshot_uri", "").ifBlank { epObj.optString("pic", "") }.trim().ifBlank { itemStill }
                    val epDuration = parseDurationSeconds(epObj).takeIf { it > 0 } ?: itemDuration
                    val epSeason = parseExplicitSeasonNumber(epObj) ?: seasonNum

                    if (epEmbedded.size > 1) {
                        for (subEpNum in epEmbedded) {
                            putEpisode(
                                EpisodeEntity(
                                    providerId = provider.id,
                                    seriesExternalId = seriesExternalId,
                                    externalId = "${epId}_$subEpNum",
                                    seasonNumber = epSeason,
                                    episodeNumber = subEpNum,
                                    title = "Episode $subEpNum",
                                    plot = epPlot,
                                    durationSec = epDuration,
                                    stillUrl = epStill,
                                    streamUrl = "stalker://series|$effectiveCmd|$subEpNum",
                                    containerExt = inferContainerExt(effectiveCmd)
                                )
                            )
                        }
                    } else {
                        val epNum = epEmbedded.firstOrNull() ?: parseEpisodeNumber(epObj, epIdx + 1)
                        val epTitle = epObj.optString("name", "").trim().ifBlank { "Episode $epNum" }
                        val usesSharedSeasonCmd = epEmbedded.isNotEmpty() || (epCmd.isEmpty() && itemCmd.isNotEmpty())
                        val seriesParam = if (usesSharedSeasonCmd) epNum.toString() else ""
                        putEpisode(
                            EpisodeEntity(
                                providerId = provider.id,
                                seriesExternalId = seriesExternalId,
                                externalId = epId.ifBlank { "${itemId}_$epNum" },
                                seasonNumber = epSeason,
                                episodeNumber = epNum,
                                title = epTitle,
                                plot = epPlot,
                                durationSec = epDuration,
                                stillUrl = epStill,
                                streamUrl = "stalker://series|$effectiveCmd|$seriesParam",
                                containerExt = inferContainerExt(effectiveCmd)
                            )
                        )
                    }
                }
            } else if (embeddedEpNums.isNotEmpty()) {
                for (epNum in embeddedEpNums) {
                    putEpisode(
                        EpisodeEntity(
                            providerId = provider.id,
                            seriesExternalId = seriesExternalId,
                            externalId = "${itemId}_$epNum",
                            seasonNumber = seasonNum,
                            episodeNumber = epNum,
                            title = "Episode $epNum",
                            plot = itemPlot,
                            durationSec = itemDuration,
                            stillUrl = itemStill,
                            streamUrl = "stalker://series|$itemCmd|$epNum",
                            containerExt = inferContainerExt(itemCmd)
                        )
                    )
                }
            } else if (itemCmd.isNotBlank() && !isExplicitSeason) {
                val flatSeason = parseExplicitSeasonNumber(item) ?: 1
                val flatEp = parseEpisodeNumber(item, idx + 1)
                val flatTitle = item.optString("name", "").trim().ifBlank { "Episode $flatEp" }
                putEpisode(
                    EpisodeEntity(
                        providerId = provider.id,
                        seriesExternalId = seriesExternalId,
                        externalId = itemId.ifBlank { "${flatSeason}_$flatEp" },
                        seasonNumber = flatSeason,
                        episodeNumber = flatEp,
                        title = flatTitle,
                        plot = itemPlot,
                        durationSec = itemDuration,
                        stillUrl = itemStill,
                        streamUrl = "stalker://series|$itemCmd|",
                        containerExt = inferContainerExt(itemCmd)
                    )
                )
            }
        }
    }

    private fun fetchOrderedListAllPages(
        endpoint: String,
        baseQueryWithoutPage: String,
        provider: ProviderEntity,
        token: String,
        maxPages: Int = MAX_SERIES_PAGES
    ): List<JSONObject> = runCatching {
        fetchOrderedListAllPagesStrict(endpoint, baseQueryWithoutPage, provider, token, maxPages)
    }.getOrDefault(emptyList())

    private fun fetchOrderedListAllPagesStrict(
        endpoint: String,
        baseQueryWithoutPage: String,
        provider: ProviderEntity,
        token: String,
        maxPages: Int = MAX_SERIES_PAGES
    ): List<JSONObject> {
        val allItems = ArrayList<JSONObject>()
        val seenFingerprints = HashSet<String>()
        val safeMax = maxPages.coerceAtLeast(1)
        var totalPages = 1
        var page = 1

        while (page <= totalPages && page <= safeMax) {
            val query = "$baseQueryWithoutPage&p=$page&JsHttpRequest=1-xml"
            val json = if (page == 1) {
                executeJson(buildRequest(endpoint, query, provider, token))
            } else {
                runCatching { executeJson(buildRequest(endpoint, query, provider, token)) }.getOrNull() ?: break
            }
            val js = json.optJSONObject("js") ?: break
            val data = js.optJSONArray("data") ?: break
            val count = data.length()
            if (count == 0) break

            var addedOnPage = 0
            for (i in 0 until count) {
                val obj = data.optJSONObject(i) ?: continue
                val fp = "${obj.optString("id")}|${obj.optString("name")}|${obj.optString("cmd")}|${obj.optJSONArray("series")?.toString().orEmpty()}"
                if (seenFingerprints.add(fp)) {
                    allItems.add(obj)
                    addedOnPage++
                }
            }
            if (addedOnPage == 0) break

            val totalItems = js.optString("total_items", "").trim().toIntOrNull()
                ?: js.optInt("total_items", 0)
            val declaredPageSize = js.optString("max_page_items", "").trim().toIntOrNull()
                ?: js.optInt("max_page_items", 0)
            val pageSize = declaredPageSize.takeIf { it > 0 } ?: count

            if (page == 1) {
                totalPages = if (totalItems > 0) {
                    computeTotalPages(totalItems, pageSize, safeMax)
                } else if (declaredPageSize > 0 && count >= declaredPageSize) {
                    safeMax
                } else {
                    1
                }
            }

            if (count < pageSize) break
            if (totalItems > 0 && allItems.size >= totalItems) break
            page++
        }
        return allItems
    }

    private fun parseEmbeddedSeriesNumbers(obj: JSONObject): List<Int> {
        val arr = obj.optJSONArray("series") ?: return emptyList()
        if (arr.length() == 0) return emptyList()
        val nums = ArrayList<Int>(arr.length())
        for (j in 0 until arr.length()) {
            val n = arr.optString(j, "").trim().toIntOrNull() ?: arr.optInt(j, 0)
            if (n > 0) nums.add(n)
        }
        return nums
    }

    private fun parseExplicitSeasonNumber(obj: JSONObject): Int? {
        val direct = obj.optString("season_number", "").trim().toIntOrNull()
            ?: obj.optInt("season_number", 0).takeIf { it > 0 }
        if (direct != null && direct > 0) return direct
        val name = obj.optString("name", "").trim()
        val match = SEASON_NAME_REGEX.find(name) ?: return null
        val captured = match.groupValues.getOrNull(1)?.takeIf { it.isNotEmpty() }
            ?: match.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }
        return captured?.toIntOrNull()?.takeIf { it > 0 }
    }

    private fun parseSeasonNumber(obj: JSONObject, fallbackIndex: Int): Int {
        parseExplicitSeasonNumber(obj)?.let { return it }
        val name = obj.optString("name", "").trim()
        val firstNum = FIRST_INT_REGEX.find(name)?.value?.toIntOrNull()
        return firstNum?.takeIf { it > 0 } ?: fallbackIndex
    }

    private fun parseEpisodeNumber(obj: JSONObject, fallbackIndex: Int): Int {
        val direct = obj.optString("series_number", "").trim().toIntOrNull()
            ?: obj.optInt("series_number", 0).takeIf { it > 0 }
            ?: obj.optString("episode_number", "").trim().toIntOrNull()
            ?: obj.optInt("episode_number", 0).takeIf { it > 0 }
            ?: obj.optString("episode_num", "").trim().toIntOrNull()
            ?: obj.optInt("episode_num", 0).takeIf { it > 0 }
            ?: obj.optString("number", "").trim().toIntOrNull()
            ?: obj.optInt("number", 0).takeIf { it > 0 }
        if (direct != null && direct > 0) return direct
        val name = obj.optString("name", "").trim()
        val match = EPISODE_NAME_REGEX.find(name)
        val captured = match?.groupValues?.getOrNull(1)?.takeIf { it.isNotEmpty() }
            ?: match?.groupValues?.getOrNull(2)?.takeIf { it.isNotEmpty() }
            ?: match?.groupValues?.getOrNull(3)?.takeIf { it.isNotEmpty() }
        val parsed = captured?.toIntOrNull() ?: FIRST_INT_REGEX.find(name)?.value?.toIntOrNull()
        return parsed?.takeIf { it > 0 } ?: fallbackIndex
    }

    private fun parseDurationSeconds(obj: JSONObject): Int {
        val raw = obj.optString("time", "").trim().ifBlank { obj.optString("duration", "").trim() }
        if (raw.isEmpty() || raw == "0" || raw.equals("N/A", ignoreCase = true)) return 0
        if (raw.contains(':')) {
            val parts = raw.split(':').mapNotNull { it.trim().toIntOrNull() }
            return when (parts.size) {
                3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                2 -> parts[0] * 60 + parts[1]
                else -> 0
            }
        }
        val num = FIRST_INT_REGEX.find(raw)?.value?.toIntOrNull() ?: return 0
        if (num <= 0) return 0
        return if (num <= 300) num * 60 else num
    }

    private fun inferContainerExt(cmd: String): String {
        val clean = extractDirectUrlFromCmd(cmd).substringBefore('?').lowercase(Locale.US)
        return when {
            clean.endsWith(".mkv") -> "mkv"
            clean.endsWith(".ts") -> "ts"
            clean.endsWith(".m3u8") -> "m3u8"
            clean.endsWith(".avi") -> "avi"
            else -> "mp4"
        }
    }

    private suspend fun parseStalkerEpgBatched(
        inputStream: InputStream,
        providerId: Long,
        maxPrograms: Int,
        onBatch: suspend (List<EpgProgramEntity>) -> Unit
    ) {
        val batch = ArrayList<EpgProgramEntity>(1000)
        var total = 0
        val nowMs = System.currentTimeMillis()
        val keepAfterMs = nowMs - 4L * 3_600_000L
        val keepBeforeMs = nowMs + 12L * 3_600_000L

        runCatching {
            JsonReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                reader.isLenient = true
                if (reader.peek() != JsonToken.BEGIN_OBJECT) return
                reader.beginObject()
                while (reader.hasNext() && total < maxPrograms) {
                    if (reader.nextName() == "js" && reader.peek() == JsonToken.BEGIN_OBJECT) {
                        reader.beginObject()
                        while (reader.hasNext() && total < maxPrograms) {
                            if (reader.nextName() == "data" && reader.peek() == JsonToken.BEGIN_OBJECT) {
                                reader.beginObject()
                                while (reader.hasNext() && total < maxPrograms) {
                                    val chId = reader.nextName()
                                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                        reader.beginArray()
                                        while (reader.hasNext() && total < maxPrograms) {
                                            if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                                var title = ""
                                                var desc = ""
                                                var cat = ""
                                                var startSec = 0L
                                                var stopSec = 0L
                                                reader.beginObject()
                                                while (reader.hasNext()) {
                                                    when (reader.nextName()) {
                                                        "name" -> title = if (reader.peek() == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                                                        "descr" -> desc = if (reader.peek() == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                                                        "category" -> cat = if (reader.peek() == JsonToken.STRING) reader.nextString() else { reader.skipValue(); "" }
                                                        "start_timestamp" -> startSec = if (reader.peek() == JsonToken.NUMBER || reader.peek() == JsonToken.STRING) reader.nextString().toLongOrNull() ?: 0L else { reader.skipValue(); 0L }
                                                        "stop_timestamp" -> stopSec = if (reader.peek() == JsonToken.NUMBER || reader.peek() == JsonToken.STRING) reader.nextString().toLongOrNull() ?: 0L else { reader.skipValue(); 0L }
                                                        else -> reader.skipValue()
                                                    }
                                                }
                                                reader.endObject()
                                                val startMs = startSec * 1000L
                                                val stopMs = stopSec * 1000L
                                                if (title.isNotBlank() && startMs > 0L && stopMs > startMs && stopMs >= keepAfterMs && startMs <= keepBeforeMs) {
                                                    batch.add(
                                                        EpgProgramEntity(
                                                            providerId = providerId,
                                                            epgChannelId = chId,
                                                            title = title.trim(),
                                                            description = desc.trim(),
                                                            category = cat.trim(),
                                                            startTimeMs = startMs,
                                                            endTimeMs = stopMs,
                                                            hasArchive = stopMs < nowMs
                                                        )
                                                    )
                                                    total++
                                                    if (batch.size >= 1500) {
                                                        onBatch(batch.toList())
                                                        batch.clear()
                                                    }
                                                }
                                            } else {
                                                reader.skipValue()
                                            }
                                        }
                                        reader.endArray()
                                    } else {
                                        reader.skipValue()
                                    }
                                }
                                reader.endObject()
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endObject()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
        }
    }

    private suspend fun ensureActiveSession(
        provider: ProviderEntity,
        onTokenRefreshed: suspend (String, String) -> Unit
    ): Pair<String, String> {
        val ep = provider.portalEndpoint.ifBlank { candidateEndpoints(provider.url).first() }
        if (provider.stalkerToken.isNotBlank() && provider.portalEndpoint.isNotBlank()) {
            return ep to provider.stalkerToken
        }
        val (workingEndpoint, freshToken) = handshakeWithEndpoint(provider)
        authenticateProfile(workingEndpoint, provider, freshToken)
        onTokenRefreshed(workingEndpoint, freshToken)
        return workingEndpoint to freshToken
    }

    private suspend fun parseStalkerChannelsBatched(
        inputStream: InputStream,
        providerId: Long,
        catNames: Map<String, String>,
        headersJson: String,
        batchSize: Int,
        onBatch: suspend (List<StreamItemEntity>) -> Unit,
        onCount: (Int) -> Unit
    ): Int {
        val batch = ArrayList<StreamItemEntity>(batchSize)
        var total = 0
        runCatching {
            JsonReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                reader.isLenient = true
                if (reader.peek() != JsonToken.BEGIN_OBJECT) return 0
                reader.beginObject()
                val map = HashMap<String, String>(16)
                while (reader.hasNext()) {
                    val topKey = reader.nextName()
                    if (topKey == "js" && reader.peek() == JsonToken.BEGIN_OBJECT) {
                        reader.beginObject()
                        while (reader.hasNext()) {
                            val jsKey = reader.nextName()
                            if (jsKey == "data" && reader.peek() == JsonToken.BEGIN_ARRAY) {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                        map.clear()
                                        reader.beginObject()
                                        while (reader.hasNext()) {
                                            val k = reader.nextName()
                                            when (reader.peek()) {
                                                JsonToken.STRING, JsonToken.NUMBER -> map[k] = reader.nextString()
                                                JsonToken.BOOLEAN -> map[k] = reader.nextBoolean().toString()
                                                else -> reader.skipValue()
                                            }
                                        }
                                        reader.endObject()
                                        total++
                                        val id = map["id"] ?: total.toString()
                                        val genreId = "stk_${map["tv_genre_id"] ?: "0"}"
                                        val cmd = map["cmd"].orEmpty()
                                        val tvArchiveDuration = map["tv_archive_duration"]?.toIntOrNull() ?: 0
                                        val computedCatchupDays = if (tvArchiveDuration > 0) (tvArchiveDuration / 24).coerceAtLeast(1) else 0
                                        batch.add(
                                            StreamItemEntity(
                                                providerId = providerId,
                                                externalId = "stk_ch_$id",
                                                categoryExternalId = genreId,
                                                categoryName = catNames[genreId] ?: "Live TV",
                                                contentType = ContentType.LIVE,
                                                title = map["name"]?.ifBlank { "Channel $total" } ?: "Channel $total",
                                                streamUrl = extractDirectUrlFromCmd(cmd),
                                                logoUrl = map["logo"].orEmpty(),
                                                epgChannelId = map["xmltv_id"]?.ifBlank { id } ?: id,
                                                channelNumber = map["number"]?.toIntOrNull() ?: total,
                                                httpHeadersJson = headersJson,
                                                catchupType = if (map["enable_tv_archive"] == "1") "stalker" else "",
                                                catchupDays = computedCatchupDays,
                                                stalkerCmd = cmd,
                                                containerExt = "ts",
                                                sortOrder = total
                                            )
                                        )
                                        if (batch.size >= batchSize) {
                                            onBatch(batch.toList())
                                            batch.clear()
                                            onCount(total)
                                        }
                                    } else {
                                        reader.skipValue()
                                    }
                                }
                                reader.endArray()
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endObject()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(batch.toList())
            batch.clear()
        }
        return total
    }

    suspend fun createPlaybackLink(
        provider: ProviderEntity,
        cmd: String,
        contentType: ContentType = ContentType.LIVE,
        channelExternalId: String = "",
        seriesEpisodeNum: String = "",
        onTokenRefreshed: suspend (String, String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val numericId = channelExternalId.removePrefix("stk_ch_").removePrefix("vod_").removePrefix("series_")
        // On XUI/Trex Stalker portals, passing a pre-tokenized play/live.php URL into create_link wipes stream=<id> to empty.
        // Passing ffrt http://localhost/ch/<id> preserves stream=<id> and returns a fresh play_token!
        val effectiveCmd = if (contentType == ContentType.LIVE && numericId.all { it.isDigit() } && numericId.isNotEmpty() && cmd.contains("play/live.php", ignoreCase = true)) {
            "ffrt http://localhost/ch/$numericId"
        } else {
            cmd
        }
        val typeParam = when (contentType) {
            ContentType.VOD -> "vod"
            ContentType.SERIES -> "vod"
            else -> "itv"
        }
        val encodedCmd = URLEncoder.encode(effectiveCmd, "UTF-8")
        val query = "type=$typeParam&action=create_link&cmd=$encodedCmd&series=$seriesEpisodeNum&forced_storage=undefined&disable_ad=0&JsHttpRequest=1-xml"

        fun requestWith(endpoint: String, token: String): String {
            val json = executeJson(buildRequest(endpoint, query, provider, token))
            val returnedCmd = json.optJSONObject("js")?.optString("cmd").orEmpty()
            val extracted = extractDirectUrlFromCmd(returnedCmd)
            return if (extracted.contains("stream=&") && numericId.isNotEmpty()) {
                extracted.replace("stream=&", "stream=$numericId&")
            } else {
                extracted
            }
        }

        val preferredEp = provider.portalEndpoint.ifBlank { candidateEndpoints(provider.url).first() }
        if (provider.stalkerToken.isNotBlank()) {
            val resolved = runCatching { requestWith(preferredEp, provider.stalkerToken) }.getOrNull()
            if (!resolved.isNullOrBlank() && resolved.startsWith("http")) return@withContext resolved
        }

        val (workingEndpoint, freshToken) = handshakeWithEndpoint(provider)
        authenticateProfile(workingEndpoint, provider, freshToken)
        onTokenRefreshed(workingEndpoint, freshToken)
        runCatching { requestWith(workingEndpoint, freshToken) }
            .getOrDefault(extractDirectUrlFromCmd(cmd))
            .ifBlank { extractDirectUrlFromCmd(cmd) }
    }

    suspend fun createArchiveLink(
        provider: ProviderEntity,
        channelExternalId: String,
        programStartSec: Long,
        durationSec: Int,
        onTokenRefreshed: suspend (String, String) -> Unit = { _, _ -> }
    ): String? = withContext(Dispatchers.IO) {
        val numericId = channelExternalId
            .removePrefix("stk_ch_")
            .removePrefix("vod_")
            .removePrefix("series_")
            .trim()
        if (numericId.isBlank()) return@withContext null

        val safeDuration = durationSec.coerceAtLeast(60)
        val archiveCmdEncoded = "auto%20/media/$numericId.mpg"
        val itvCmdEncoded = URLEncoder.encode("ffrt http://localhost/ch/$numericId", "UTF-8").replace("+", "%20")

        val queries = listOf(
            "type=tv_archive&action=create_link&cmd=$archiveCmdEncoded&series=&forced_storage=undefined&disable_ad=0&download=0&force_ch_link_check=0&time=$programStartSec&start=$programStartSec&duration=$safeDuration&JsHttpRequest=1-xml",
            "type=itv&action=create_link&cmd=$itvCmdEncoded&series=&forced_storage=undefined&disable_ad=0&time=$programStartSec&start=$programStartSec&duration=$safeDuration&JsHttpRequest=1-xml"
        )

        fun tryResolve(endpoint: String, token: String): String? {
            for (q in queries) {
                val url = runCatching {
                    val json = executeJson(buildRequest(endpoint, q, provider, token))
                    val returnedCmd = json.optJSONObject("js")?.optString("cmd").orEmpty()
                    val extracted = extractDirectUrlFromCmd(returnedCmd)
                    val fixed = if (extracted.contains("stream=&")) {
                        extracted.replace("stream=&", "stream=$numericId&")
                    } else {
                        extracted
                    }
                    fixed.takeIf { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
                }.getOrNull()
                if (!url.isNullOrBlank()) return url
            }
            return null
        }

        val preferredEp = provider.portalEndpoint.ifBlank { candidateEndpoints(provider.url).first() }
        if (provider.stalkerToken.isNotBlank()) {
            tryResolve(preferredEp, provider.stalkerToken)?.let { return@withContext it }
        }

        val (workingEndpoint, freshToken) = runCatching { handshakeWithEndpoint(provider) }.getOrNull()
            ?: return@withContext null
        authenticateProfile(workingEndpoint, provider, freshToken)
        onTokenRefreshed(workingEndpoint, freshToken)
        tryResolve(workingEndpoint, freshToken)
    }

    companion object {
        const val MAX_SERIES_PAGES = 20

        private val SEASON_NAME_REGEX = Regex("""(?i)(?:\b(?:season|temporada|saison|staffel|sezon)\s*0*(\d+)|\bS0*(\d+)(?:\s*E\d+|\b))""")
        private val EPISODE_NAME_REGEX = Regex("""(?i)(?:\b(?:episode|episodio|ep\.?)\s*0*(\d+)|\bS\d+\s*E0*(\d+)|\bE0*(\d+)\b)""")
        private val FIRST_INT_REGEX = Regex("""\d+""")

        fun computeTotalPages(totalItems: Int, pageSize: Int, maxPages: Int = MAX_SERIES_PAGES): Int {
            if (maxPages <= 0) return 0
            if (totalItems <= 0 || pageSize <= 0) return 1
            val pages = (totalItems.toLong() + pageSize.toLong() - 1L) / pageSize.toLong()
            return pages.coerceIn(1L, maxPages.toLong()).toInt()
        }

        fun extractDirectUrlFromCmd(cmd: String): String {
            val trimmed = cmd.trim()
            val idx = trimmed.indexOf("http", ignoreCase = true)
            return if (idx >= 0) trimmed.substring(idx).trim() else trimmed
        }

        fun toggleHlsTsFailover(url: String): String {
            return when {
                url.contains("extension=m3u8", ignoreCase = true) -> url.replace("extension=m3u8", "extension=ts", ignoreCase = true)
                url.contains("extension=ts", ignoreCase = true) -> url.replace("extension=ts", "extension=m3u8", ignoreCase = true)
                url.contains(".m3u8", ignoreCase = true) -> url.replace(".m3u8", ".ts", ignoreCase = true)
                url.contains(".ts", ignoreCase = true) -> url.replace(".ts", ".m3u8", ignoreCase = true)
                else -> url
            }
        }
    }
}
