package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class EnrichedMediaMetadata(
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val plot: String = "",
    val rating: String = "",
    val year: String = "",
    val genres: String = "",
    val director: String = "",
    val cast: String = "",
    val titleLogoUrl: String = "",
    val trailerUrl: String = ""
)

/**
 * Enriches VOD Movies and TV Series with crisp posters, 16:9 hero backdrops, ratings,
 * plots, genres, cast, directors, and trailers.
 * - Uses official TMDB v3/v4 API when the user provides a TMDB API key / Read Access Token.
 * - Automatically falls back to public Cinemeta (IMDb-backed) metadata when no key is set
 *   so artwork and details work out of the box with zero configuration.
 */
class TmdbMetadataClient(private val okHttpClient: OkHttpClient) {

    suspend fun fetchMetadata(
        rawTitle: String,
        yearHint: String = "",
        isSeries: Boolean = false,
        apiKey: String = ""
    ): Result<EnrichedMediaMetadata?> = withContext(Dispatchers.IO) {
        val cleaned = OnlineSubtitleClient.cleanMediaTitleForSearch(rawTitle)
        if (cleaned.isBlank()) return@withContext Result.success(null)

        runCatching {
            val trimmedKey = apiKey.trim()
            if (trimmedKey.isNotEmpty()) {
                val tmdb = fetchFromTmdb(cleaned, yearHint, isSeries, trimmedKey)
                if (tmdb != null) return@runCatching tmdb
            }
            fetchFromCinemeta(cleaned, yearHint, isSeries)
        }
    }

    private fun fetchFromTmdb(
        title: String,
        yearHint: String,
        isSeries: Boolean,
        apiKey: String
    ): EnrichedMediaMetadata? {
        val mediaType = if (isSeries) "tv" else "movie"
        val isBearer = apiKey.length > 45 || apiKey.startsWith("eyJ")
        val encoded = URLEncoder.encode(title, "UTF-8")
        val sb = StringBuilder("https://api.themoviedb.org/3/search/$mediaType?query=$encoded&language=en-US&page=1")
        if (yearHint.length == 4 && yearHint.all { it.isDigit() }) {
            sb.append(if (isSeries) "&first_air_date_year=$yearHint" else "&year=$yearHint")
        }
        if (!isBearer) sb.append("&api_key=").append(URLEncoder.encode(apiKey, "UTF-8"))

        val req = Request.Builder()
            .url(sb.toString())
            .header("Accept", "application/json")
            .header("User-Agent", "VortixTV-Android/1.1")
            .apply { if (isBearer) header("Authorization", "Bearer $apiKey") }
            .build()

        val searchBody = okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string().orEmpty()
        }

        val (tmdbId, baseMeta) = parseTmdbSearchJson(searchBody, isSeries) ?: return null
        if (tmdbId <= 0) return baseMeta

        // Fetch full credits, genres & YouTube trailer
        val detailUrl = buildString {
            append("https://api.themoviedb.org/3/$mediaType/$tmdbId?append_to_response=credits,videos,images&include_image_language=en,null&language=en-US")
            if (!isBearer) append("&api_key=").append(URLEncoder.encode(apiKey, "UTF-8"))
        }
        val detailReq = Request.Builder()
            .url(detailUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "VortixTV-Android/1.1")
            .apply { if (isBearer) header("Authorization", "Bearer $apiKey") }
            .build()

        val detailBody = runCatching {
            okHttpClient.newCall(detailReq).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")

        return if (detailBody.isNotBlank()) parseTmdbDetailsJson(detailBody, baseMeta) else baseMeta
    }

    private fun fetchFromCinemeta(
        title: String,
        yearHint: String,
        isSeries: Boolean
    ): EnrichedMediaMetadata? {
        val type = if (isSeries) "series" else "movie"
        val encoded = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
        val url = "https://v3-cinemeta.strem.io/catalog/$type/top/search=$encoded.json"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "VortixTV-Android/1.1")
            .build()

        val body = okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            resp.body?.string().orEmpty()
        }
        return parseCinemetaCatalogJson(body, yearHint)
    }

    companion object {
        private const val TMDB_POSTER_BASE = "https://image.tmdb.org/t/p/w500"
        private const val TMDB_BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"

        fun parseTmdbSearchJson(rawJson: String, isSeries: Boolean): Pair<Int, EnrichedMediaMetadata>? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val arr = root.optJSONArray("results") ?: return null
            if (arr.length() == 0) return null
            val first = arr.optJSONObject(0) ?: return null
            val id = first.optInt("id", 0)
            val poster = first.optString("poster_path").trim().takeIf { it.isNotEmpty() && it != "null" }?.let { "$TMDB_POSTER_BASE$it" }.orEmpty()
            val backdrop = first.optString("backdrop_path").trim().takeIf { it.isNotEmpty() && it != "null" }?.let { "$TMDB_BACKDROP_BASE$it" }.orEmpty()
            val overview = first.optString("overview").trim()
            val vote = first.optDouble("vote_average", 0.0)
            val rating = if (vote > 0.0) String.format(Locale.US, "%.1f", vote) else ""
            val dateField = if (isSeries) first.optString("first_air_date") else first.optString("release_date")
            val year = dateField.trim().take(4).takeIf { it.length == 4 } ?: ""

            return id to EnrichedMediaMetadata(
                posterUrl = poster,
                backdropUrl = backdrop,
                plot = overview,
                rating = rating,
                year = year
            )
        }

        fun parseTmdbDetailsJson(rawJson: String, fallback: EnrichedMediaMetadata): EnrichedMediaMetadata {
            val obj = runCatching { JSONObject(rawJson) }.getOrNull() ?: return fallback
            val genresArr = obj.optJSONArray("genres")
            val genres = buildList {
                if (genresArr != null) {
                    for (i in 0 until genresArr.length()) {
                        val name = genresArr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                        if (name.isNotEmpty()) add(name)
                    }
                }
            }.joinToString(", ")

            val credits = obj.optJSONObject("credits")
            val castArr = credits?.optJSONArray("cast")
            val cast = buildList {
                if (castArr != null) {
                    for (i in 0 until minOf(castArr.length(), 6)) {
                        val name = castArr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                        if (name.isNotEmpty()) add(name)
                    }
                }
            }.joinToString(", ")

            val crewArr = credits?.optJSONArray("crew")
            var director = ""
            if (crewArr != null) {
                for (i in 0 until crewArr.length()) {
                    val member = crewArr.optJSONObject(i) ?: continue
                    if (member.optString("job").equals("Director", ignoreCase = true)) {
                        director = member.optString("name").trim()
                        break
                    }
                }
            }

            var trailerUrl = ""
            val videosArr = obj.optJSONObject("videos")?.optJSONArray("results")
            if (videosArr != null) {
                for (i in 0 until videosArr.length()) {
                    val v = videosArr.optJSONObject(i) ?: continue
                    if (v.optString("site").equals("YouTube", ignoreCase = true) &&
                        v.optString("type").equals("Trailer", ignoreCase = true)
                    ) {
                        val key = v.optString("key").trim()
                        if (key.isNotEmpty()) {
                            trailerUrl = "https://www.youtube.com/watch?v=$key"
                            break
                        }
                    }
                }
            }

            val logo = obj.optJSONObject("images")?.optJSONArray("logos")?.optJSONObject(0)
                ?.optString("file_path")?.takeIf { it.startsWith("/") }?.let { "$TMDB_POSTER_BASE$it" }.orEmpty()
            return fallback.copy(
                titleLogoUrl = logo,
                plot = obj.optString("overview").trim().ifBlank { fallback.plot },
                genres = genres.ifBlank { fallback.genres },
                director = director.ifBlank { fallback.director },
                cast = cast.ifBlank { fallback.cast },
                trailerUrl = trailerUrl.ifBlank { fallback.trailerUrl }
            )
        }

        fun parseCinemetaCatalogJson(rawJson: String, yearHint: String = ""): EnrichedMediaMetadata? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val metas = root.optJSONArray("metas") ?: return null
            if (metas.length() == 0) return null

            var picked = metas.optJSONObject(0) ?: return null
            if (yearHint.length == 4) {
                for (i in 0 until minOf(metas.length(), 8)) {
                    val cand = metas.optJSONObject(i) ?: continue
                    if (cand.optString("releaseInfo").startsWith(yearHint) || cand.optString("year") == yearHint) {
                        picked = cand
                        break
                    }
                }
            }

            val poster = picked.optString("poster").trim().takeIf { it.startsWith("http") }.orEmpty()
            val backdrop = picked.optString("background").trim().takeIf { it.startsWith("http") }.orEmpty()
            val plot = picked.optString("description").trim()
            val rating = picked.optString("imdbRating").trim().takeIf { it.isNotEmpty() && it != "null" }.orEmpty()
            val year = picked.optString("releaseInfo").trim().take(4).takeIf { it.length == 4 && it.all { c -> c.isDigit() } }
                ?: picked.optString("year").trim().take(4)

            val genres = buildList {
                val arr = picked.optJSONArray("genres") ?: picked.optJSONArray("genre")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val g = arr.optString(i).trim()
                        if (g.isNotEmpty()) add(g)
                    }
                }
            }.joinToString(", ")

            val cast = buildList {
                val arr = picked.optJSONArray("cast")
                if (arr != null) {
                    for (i in 0 until minOf(arr.length(), 6)) {
                        val c = arr.optString(i).trim()
                        if (c.isNotEmpty()) add(c)
                    }
                }
            }.joinToString(", ")

            val director = buildList {
                val arr = picked.optJSONArray("director")
                if (arr != null) {
                    for (i in 0 until minOf(arr.length(), 2)) {
                        val d = arr.optString(i).trim()
                        if (d.isNotEmpty()) add(d)
                    }
                }
            }.joinToString(", ")

            if (poster.isEmpty() && backdrop.isEmpty() && plot.isEmpty()) return null
            return EnrichedMediaMetadata(
                posterUrl = poster,
                backdropUrl = backdrop,
                plot = plot,
                rating = rating,
                year = year,
                genres = genres,
                director = director,
                titleLogoUrl = picked.optString("logo").takeIf { it.startsWith("https://") }.orEmpty(),
                cast = cast
            )
        }
    }
}
