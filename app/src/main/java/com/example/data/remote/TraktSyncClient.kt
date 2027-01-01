package com.example.data.remote

import com.example.data.model.ContentType
import com.example.data.model.StreamItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class TraktDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val expiresInSec: Int,
    val intervalSec: Int
)

sealed class TraktPollResult {
    data object Pending : TraktPollResult()
    data object SlowDown : TraktPollResult()
    data object Expired : TraktPollResult()
    data object Denied : TraktPollResult()
    data class Authorized(
        val accessToken: String,
        val refreshToken: String,
        val username: String
    ) : TraktPollResult()
    data class Error(val message: String) : TraktPollResult()
}

data class TraktSyncResult(
    val pushedWatchedCount: Int,
    val pushedWatchlistCount: Int,
    val remoteWatchedTitles: Set<String>,
    val remoteWatchlistTitles: Set<String>
)

/**
 * Trakt.tv v2 API integration using TV-friendly Device OAuth Flow (`trakt.tv/activate`),
 * bidirectional Watched History & Watchlist sync, and real-time playback scrobbling.
 */
class TraktSyncClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = "https://api.trakt.tv"
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun requestDeviceCode(clientId: String): Result<TraktDeviceCode> = withContext(Dispatchers.IO) {
        val cid = clientId.trim()
        if (cid.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Enter your Trakt Client ID first"))
        runCatching {
            val payload = JSONObject().put("client_id", cid).toString()
            val req = Request.Builder()
                .url("$baseUrl/oauth/device/code")
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", cid)
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Trakt device code HTTP ${resp.code}")
                parseDeviceCodeJson(body) ?: error("Invalid Trakt device code payload")
            }
        }
    }

    suspend fun pollDeviceToken(
        clientId: String,
        clientSecret: String,
        deviceCode: String
    ): TraktPollResult = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("code", deviceCode)
                .put("client_id", clientId.trim())
                .apply {
                    val sec = clientSecret.trim()
                    if (sec.isNotEmpty()) put("client_secret", sec)
                }
                .toString()
            val req = Request.Builder()
                .url("$baseUrl/oauth/device/token")
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", clientId.trim())
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    200 -> {
                        val body = resp.body?.string().orEmpty()
                        val (access, refresh) = parseTokenJson(body)
                            ?: return@use TraktPollResult.Error("Missing access token")
                        val user = fetchUsernameInternal(clientId.trim(), access)
                        TraktPollResult.Authorized(access, refresh, user)
                    }
                    400 -> TraktPollResult.Pending
                    410 -> TraktPollResult.Expired
                    418 -> TraktPollResult.Denied
                    429 -> TraktPollResult.SlowDown
                    else -> TraktPollResult.Error("HTTP ${resp.code}")
                }
            }
        }.getOrElse { TraktPollResult.Error(it.message ?: "Network error") }
    }

    suspend fun scrobble(
        clientId: String,
        accessToken: String,
        action: String, // "start", "pause", "stop"
        item: StreamItemEntity,
        progressPercent: Float
    ): Boolean = withContext(Dispatchers.IO) {
        val cid = clientId.trim()
        val tok = accessToken.trim()
        if (cid.isEmpty() || tok.isEmpty()) return@withContext false
        if (item.contentType != ContentType.VOD && item.contentType != ContentType.SERIES) return@withContext false
        runCatching {
            val payload = buildScrobblePayload(item, progressPercent)
            val req = Request.Builder()
                .url("$baseUrl/scrobble/$action")
                .post(payload.toRequestBody(jsonMediaType))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer $tok")
                .header("trakt-api-version", "2")
                .header("trakt-api-key", cid)
                .build()
            okHttpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun syncWatchedAndWatchlist(
        clientId: String,
        accessToken: String,
        localWatched: List<StreamItemEntity>,
        localWatchlist: List<StreamItemEntity>
    ): Result<TraktSyncResult> = withContext(Dispatchers.IO) {
        val cid = clientId.trim()
        val tok = accessToken.trim()
        if (cid.isEmpty() || tok.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Connect Trakt.tv first"))
        }
        runCatching {
            var pushedWatched = 0
            if (localWatched.isNotEmpty()) {
                val payload = buildSyncItemsPayload(localWatched)
                val req = authedPost("$baseUrl/sync/history", cid, tok, payload)
                okHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) pushedWatched = localWatched.size
                }
            }

            var pushedWatchlist = 0
            if (localWatchlist.isNotEmpty()) {
                val payload = buildSyncItemsPayload(localWatchlist)
                val req = authedPost("$baseUrl/sync/watchlist", cid, tok, payload)
                okHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) pushedWatchlist = localWatchlist.size
                }
            }

            val remoteWatched = mutableSetOf<String>()
            listOf("$baseUrl/sync/watched/movies", "$baseUrl/sync/watched/shows").forEach { url ->
                okHttpClient.newCall(authedGet(url, cid, tok)).execute().use { resp ->
                    if (resp.isSuccessful) {
                        remoteWatched += parseTraktTitleSetJson(resp.body?.string().orEmpty())
                    }
                }
            }

            val remoteWatchlist = mutableSetOf<String>()
            okHttpClient.newCall(authedGet("$baseUrl/sync/watchlist", cid, tok)).execute().use { resp ->
                if (resp.isSuccessful) {
                    remoteWatchlist += parseTraktTitleSetJson(resp.body?.string().orEmpty())
                }
            }

            TraktSyncResult(
                pushedWatchedCount = pushedWatched,
                pushedWatchlistCount = pushedWatchlist,
                remoteWatchedTitles = remoteWatched,
                remoteWatchlistTitles = remoteWatchlist
            )
        }
    }

    private fun fetchUsernameInternal(clientId: String, accessToken: String): String {
        return runCatching {
            okHttpClient.newCall(authedGet("$baseUrl/users/settings", clientId, accessToken)).execute().use { resp ->
                if (!resp.isSuccessful) return@use ""
                val root = JSONObject(resp.body?.string().orEmpty())
                root.optJSONObject("user")?.optString("username").orEmpty()
            }
        }.getOrDefault("")
    }

    private fun authedGet(url: String, clientId: String, accessToken: String): Request =
        Request.Builder()
            .url(url)
            .get()
            .header("Authorization", "Bearer $accessToken")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .build()

    private fun authedPost(url: String, clientId: String, accessToken: String, bodyJson: String): Request =
        Request.Builder()
            .url(url)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $accessToken")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId)
            .build()

    companion object {
        fun parseDeviceCodeJson(rawJson: String): TraktDeviceCode? {
            val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val deviceCode = obj.optString("device_code").trim()
            val userCode = obj.optString("user_code").trim()
            if (deviceCode.isEmpty() || userCode.isEmpty()) return null
            return TraktDeviceCode(
                deviceCode = deviceCode,
                userCode = userCode,
                verificationUrl = obj.optString("verification_url", "https://trakt.tv/activate").trim(),
                expiresInSec = obj.optInt("expires_in", 600),
                intervalSec = obj.optInt("interval", 5).coerceAtLeast(3)
            )
        }

        fun parseTokenJson(rawJson: String): Pair<String, String>? {
            val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val access = obj.optString("access_token").trim()
            if (access.isEmpty()) return null
            return access to obj.optString("refresh_token").trim()
        }

        fun buildScrobblePayload(item: StreamItemEntity, progressPercent: Float): String {
            val cleanedTitle = OnlineSubtitleClient.cleanMediaTitleForSearch(item.title).ifBlank { item.title }
            val mediaObj = JSONObject().put("title", cleanedTitle)
            item.year.trim().toIntOrNull()?.let { mediaObj.put("year", it) }
            val key = if (item.contentType == ContentType.SERIES) "show" else "movie"
            return JSONObject()
                .put(key, mediaObj)
                .put("progress", progressPercent.coerceIn(0f, 100f).toDouble())
                .toString()
        }

        fun buildSyncItemsPayload(items: List<StreamItemEntity>): String {
            val movies = JSONArray()
            val shows = JSONArray()
            items.forEach { item ->
                val cleanedTitle = OnlineSubtitleClient.cleanMediaTitleForSearch(item.title).ifBlank { item.title }
                val entry = JSONObject().put("title", cleanedTitle)
                item.year.trim().toIntOrNull()?.let { entry.put("year", it) }
                if (item.contentType == ContentType.SERIES) shows.put(entry) else movies.put(entry)
            }
            return JSONObject().apply {
                if (movies.length() > 0) put("movies", movies)
                if (shows.length() > 0) put("shows", shows)
            }.toString()
        }

        fun parseTraktTitleSetJson(rawJson: String): Set<String> {
            val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return emptySet()
            val out = mutableSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val media = obj.optJSONObject("movie") ?: obj.optJSONObject("show") ?: continue
                val title = media.optString("title").trim().lowercase(Locale.US)
                if (title.isNotEmpty()) out += title
            }
            return out
        }
    }
}
