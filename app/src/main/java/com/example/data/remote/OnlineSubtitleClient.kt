package com.example.data.remote

import android.content.Context
import android.net.Uri
import com.example.data.model.SubtitleEncoding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.File
import java.net.URLEncoder
import java.nio.charset.Charset
import java.util.Locale
import java.util.zip.GZIPInputStream

data class OnlineSubtitleResult(
    val id: String,
    val title: String,
    val languageCode: String,
    val languageName: String,
    val format: String,
    val downloadUrl: String,
    val source: String = "Online",
    val isHearingImpaired: Boolean = false
)

/**
 * Searches public community subtitle APIs (Wyzie Subs / OpenSubtitles REST) and downloads
 * sidecar .srt / .vtt files directly into app cache for instant attachment in ExoPlayer.
 */
class OnlineSubtitleClient(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    suspend fun searchSubtitles(
        rawTitle: String,
        languageCode: String = "",
        year: String = "",
        season: Int? = null,
        episode: Int? = null
    ): Result<List<OnlineSubtitleResult>> = withContext(Dispatchers.IO) {
        val cleanedTitle = cleanMediaTitleForSearch(rawTitle)
        if (cleanedTitle.isBlank()) return@withContext Result.success(emptyList())

        runCatching {
            val langIso2 = languageCode.trim().lowercase(Locale.US).takeIf { it.isNotEmpty() && it != "off" && it != "auto" }.orEmpty()

            // Primary: OpenSubtitles REST public catalog (reliable title-based lookup without IMDB ID)
            val osResults = queryOpenSubtitlesRest(cleanedTitle, langIso2, season, episode)
            if (osResults.isNotEmpty()) return@runCatching osResults

            // Fallback: Wyzie public subtitle search
            val wyzieResults = queryWyzieSubs(cleanedTitle, langIso2, year, season, episode)
            wyzieResults
        }
    }

    private fun queryOpenSubtitlesRest(
        title: String,
        langIso2: String,
        season: Int?,
        episode: Int?
    ): List<OnlineSubtitleResult> {
        val encodedQuery = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
        val sb = StringBuilder("https://rest.opensubtitles.org/search")
        if (episode != null && episode > 0) sb.append("/episode-").append(episode)
        sb.append("/query-").append(encodedQuery)
        if (season != null && season > 0) sb.append("/season-").append(season)
        val iso3 = iso2ToIso3(langIso2)
        if (iso3.isNotEmpty()) sb.append("/sublanguageid-").append(iso3)

        val req = Request.Builder()
            .url(sb.toString())
            .header("User-Agent", "VortixTV-Android/2.1")
            .header("X-User-Agent", "TemporaryUserAgent")
            .header("Accept", "application/json")
            .build()

        return runCatching {
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                parseSearchResultsJson(body, sourceLabel = "OpenSubtitles")
            }
        }.getOrDefault(emptyList())
    }

    private fun queryWyzieSubs(
        title: String,
        langIso2: String,
        year: String,
        season: Int?,
        episode: Int?
    ): List<OnlineSubtitleResult> {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val sb = StringBuilder("https://sub.wyzie.ru/search?q=$encoded")
        if (langIso2.isNotEmpty()) sb.append("&language=").append(URLEncoder.encode(langIso2, "UTF-8"))
        if (year.isNotBlank()) sb.append("&year=").append(URLEncoder.encode(year.trim(), "UTF-8"))
        if (season != null && season > 0) sb.append("&season=").append(season)
        if (episode != null && episode > 0) sb.append("&episode=").append(episode)

        val req = Request.Builder()
            .url(sb.toString())
            .header("User-Agent", "VortixTV-Android/2.1")
            .header("Accept", "application/json")
            .build()

        return runCatching {
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                parseSearchResultsJson(body, sourceLabel = "Wyzie")
            }
        }.getOrDefault(emptyList())
    }

    suspend fun downloadSubtitle(
        result: OnlineSubtitleResult,
        encoding: SubtitleEncoding = SubtitleEncoding.UTF_8
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(result.downloadUrl)
                .header("User-Agent", "VortixTV-Android/2.1")
                .header("X-User-Agent", "TemporaryUserAgent")
                .build()

            val subDir = File(context.cacheDir, "subtitles").apply { mkdirs() }
            val ext = result.format.lowercase(Locale.US).let {
                when {
                    it.contains("vtt") -> "vtt"
                    it.contains("ass") || it.contains("ssa") -> "ass"
                    else -> "srt"
                }
            }
            val safeName = result.title
                .replace(SAFE_FILENAME_RE, "_")
                .take(48)
                .ifBlank { "subtitle_${System.currentTimeMillis()}" }
            val destFile = File(subDir, "${safeName}_${result.languageCode}.$ext")

            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Subtitle HTTP ${resp.code}")
                val rawStream = resp.body?.byteStream() ?: error("Empty subtitle body")
                val buffered = BufferedInputStream(rawStream, 16 * 1024)
                buffered.mark(4)
                val b0 = buffered.read()
                val b1 = buffered.read()
                buffered.reset()
                val isGzip = (b0 == 0x1F && b1 == 0x8B)
                val decodedStream = if (isGzip) GZIPInputStream(buffered) else buffered
                val rawBytes = decodedStream.use { it.readBytes() }
                if (rawBytes.isEmpty()) error("Downloaded subtitle file is empty")

                val charset = runCatching { Charset.forName(encoding.charsetName) }.getOrDefault(Charsets.UTF_8)
                val text = decodeSubtitleBytes(rawBytes, charset)
                destFile.writeText(text, Charsets.UTF_8)
            }
            Uri.fromFile(destFile)
        }
    }

    companion object {
        private val YEAR_BRACKET_RE = Regex("""[\[(]\s*(?:19|20)\d{2}\s*[\])]""")
        private val BRACKETED_TAG_RE = Regex(
            """[\[(]\s*(?:4K|UHD|FHD|HD|SD|1080p|720p|2160p|HEVC|H\.?265|H\.?264|WEB-?DL|BluRay|HDR|Multi|Sub)\s*[\])]""",
            RegexOption.IGNORE_CASE
        )
        private val RELEASE_TOKEN_RE = Regex(
            """\b(?:S\d{1,2}E\d{1,2}|4K|UHD|FHD|1080p|720p|2160p|HEVC|WEB-?DL|BluRay|HDR10)\b""",
            RegexOption.IGNORE_CASE
        )
        private val LANG_PREFIX_RE = Regex("""^\s*(?:[A-Z]{2,3}\s*[:|\-]\s*)""")
        private val MULTI_SPACE_RE = Regex("""\s+""")
        private val SAFE_FILENAME_RE = Regex("""[^A-Za-z0-9._-]""")
        private val CUE_TIMING_RE = Regex(
            """^([\uFEFF \t]*)((?:\d{1,3}:)?\d{2}:\d{2}[.,]\d{3})(\s*-->\s*)((?:\d{1,3}:)?\d{2}:\d{2}[.,]\d{3})""",
            RegexOption.MULTILINE
        )

        fun cleanMediaTitleForSearch(raw: String): String {
            return raw
                .substringBefore(" • ")
                .replace(YEAR_BRACKET_RE, " ")
                .replace(BRACKETED_TAG_RE, " ")
                .replace(RELEASE_TOKEN_RE, " ")
                .replace(LANG_PREFIX_RE, "")
                .replace(MULTI_SPACE_RE, " ")
                .trim()
        }

        fun shiftSubtitleTimestamps(content: String, offsetMs: Long): String {
            if (offsetMs == 0L || content.isEmpty()) return content
            return CUE_TIMING_RE.replace(content) { match ->
                val indent = match.groupValues[1]
                val start = shiftSingleTimestamp(match.groupValues[2], offsetMs)
                val arrow = match.groupValues[3]
                val end = shiftSingleTimestamp(match.groupValues[4], offsetMs)
                "$indent$start$arrow$end"
            }
        }

        private fun shiftSingleTimestamp(raw: String, offsetMs: Long): String {
            val sepIdx = raw.lastIndexOf(',').let { if (it >= 0) it else raw.lastIndexOf('.') }
            if (sepIdx < 0 || sepIdx + 4 > raw.length) return raw
            val sepChar = raw[sepIdx]
            val ms = raw.substring(sepIdx + 1).toLongOrNull() ?: return raw
            val timePart = raw.substring(0, sepIdx)
            val firstColon = timePart.indexOf(':')
            if (firstColon < 0) return raw
            val secondColon = timePart.indexOf(':', firstColon + 1)

            val hasHours: Boolean
            val hours: Long
            val minutes: Long
            val seconds: Long
            if (secondColon >= 0) {
                hasHours = true
                hours = timePart.substring(0, firstColon).toLongOrNull() ?: return raw
                minutes = timePart.substring(firstColon + 1, secondColon).toLongOrNull() ?: return raw
                seconds = timePart.substring(secondColon + 1).toLongOrNull() ?: return raw
            } else {
                hasHours = false
                hours = 0L
                minutes = timePart.substring(0, firstColon).toLongOrNull() ?: return raw
                seconds = timePart.substring(firstColon + 1).toLongOrNull() ?: return raw
            }

            val totalMs = ((hours * 3600L + minutes * 60L + seconds) * 1000L + ms + offsetMs).coerceAtLeast(0L)
            val outHours = totalMs / 3_600_000L
            val remAfterHours = totalMs % 3_600_000L
            val outMinutes = remAfterHours / 60_000L
            val remAfterMinutes = remAfterHours % 60_000L
            val outSeconds = remAfterMinutes / 1000L
            val outMillis = remAfterMinutes % 1000L

            return buildString(12) {
                if (hasHours || outHours > 0L) {
                    if (outHours < 10L) append('0')
                    append(outHours)
                    append(':')
                }
                if (outMinutes < 10L) append('0')
                append(outMinutes)
                append(':')
                if (outSeconds < 10L) append('0')
                append(outSeconds)
                append(sepChar)
                if (outMillis < 100L) append('0')
                if (outMillis < 10L) append('0')
                append(outMillis)
            }
        }

        fun decodeSubtitleBytes(rawBytes: ByteArray, fallbackCharset: Charset = Charsets.UTF_8): String {
            if (rawBytes.size >= 3 && rawBytes[0] == 0xEF.toByte() && rawBytes[1] == 0xBB.toByte() && rawBytes[2] == 0xBF.toByte()) {
                return String(rawBytes, 3, rawBytes.size - 3, Charsets.UTF_8)
            }
            if (rawBytes.size >= 2 && rawBytes[0] == 0xFF.toByte() && rawBytes[1] == 0xFE.toByte()) {
                return String(rawBytes, 2, rawBytes.size - 2, Charsets.UTF_16LE)
            }
            if (rawBytes.size >= 2 && rawBytes[0] == 0xFE.toByte() && rawBytes[1] == 0xFF.toByte()) {
                return String(rawBytes, 2, rawBytes.size - 2, Charsets.UTF_16BE)
            }
            return String(rawBytes, fallbackCharset)
        }

        fun parseSearchResultsJson(rawJson: String, sourceLabel: String = "Online"): List<OnlineSubtitleResult> {
            val trimmed = rawJson.trim()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = runCatching { JSONArray(trimmed) }.getOrNull() ?: return emptyList()
            val out = ArrayList<OnlineSubtitleResult>(arr.length().coerceAtMost(25))
            val seenUrls = HashSet<String>()

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                // OpenSubtitles REST format
                val osUrl = obj.optString("SubDownloadLink").trim()
                    .ifBlank { obj.optString("url").trim() }
                if (osUrl.isBlank() || !seenUrls.add(osUrl)) continue

                val fileName = obj.optString("SubFileName").trim()
                    .ifBlank { obj.optString("fileName").trim() }
                    .ifBlank { obj.optString("MovieReleaseName").trim() }
                    .ifBlank { obj.optString("display").trim() }
                    .ifBlank { "Subtitle #${i + 1}" }

                val langCode = obj.optString("ISO639").trim()
                    .ifBlank { obj.optString("language").trim() }
                    .lowercase(Locale.US)
                    .ifBlank { "und" }

                val langName = obj.optString("LanguageName").trim()
                    .ifBlank { obj.optString("display").trim() }
                    .ifBlank { langCode.uppercase(Locale.US) }

                val format = obj.optString("SubFormat").trim()
                    .ifBlank { obj.optString("format").trim() }
                    .lowercase(Locale.US)
                    .ifBlank { "srt" }

                val id = obj.optString("IDSubtitleFile").trim()
                    .ifBlank { obj.optString("id").trim() }
                    .ifBlank { "${sourceLabel}_$i" }

                val hi = obj.optString("SubHearingImpaired") == "1" || obj.optBoolean("isHearingImpaired", false)

                out.add(
                    OnlineSubtitleResult(
                        id = id,
                        title = fileName,
                        languageCode = langCode,
                        languageName = langName,
                        format = format,
                        downloadUrl = osUrl,
                        source = sourceLabel,
                        isHearingImpaired = hi
                    )
                )
                if (out.size >= 20) break
            }
            return out
        }

        fun iso2ToIso3(iso2: String): String = when (iso2.lowercase(Locale.US)) {
            "en" -> "eng"
            "ar" -> "ara"
            "fr" -> "fre"
            "es" -> "spa"
            "de" -> "ger"
            "it" -> "ita"
            "pt" -> "por"
            "tr" -> "tur"
            "ru" -> "rus"
            "hi" -> "hin"
            "nl" -> "dut"
            "pl" -> "pol"
            "ja" -> "jpn"
            "ko" -> "kor"
            "zh" -> "chi"
            else -> ""
        }
    }
}
