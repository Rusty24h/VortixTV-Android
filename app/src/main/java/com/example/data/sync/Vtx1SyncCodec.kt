package com.example.data.sync

import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater

data class Vtx1SyncPayload(
    val version: Int = 1,
    val sourcePlatform: String = "android",
    val exportedAtMs: Long = System.currentTimeMillis(),
    val providers: List<Vtx1ProviderEntry> = emptyList(),
    val favoriteTitles: List<String> = emptyList(),
    val accentTheme: String = "",
    val surfaceStyle: String = "",
    val appLanguage: String = ""
)

data class Vtx1ProviderEntry(
    val name: String,
    val type: String,
    val url: String,
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val stbModel: String = "MAG254",
    val epgUrl: String = ""
)

/**
 * Portable cross-platform `VTX1:` sync code codec compatible across VortixTV
 * Tizen TV, Windows, and Android builds.
 *
 * Encodes compact UTF-8 JSON compressed with standard zlib (`Deflater`) and
 * URL-safe Base64 (no padding) prefixed with `VTX1:`. Decodes both zlib/deflate/gzip
 * compressed and plain UTF-8 JSON payloads, with flexible cross-platform field aliases.
 */
object Vtx1SyncCodec {

    const val PREFIX = "VTX1:"

    private const val MAX_DECOMPRESSED_BYTES = 4 * 1024 * 1024 // 4 MB safety ceiling
    private const val BASE64_URL_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val BASE64_DECODE_TABLE = IntArray(128) { -1 }.apply {
        for (c in 'A'..'Z') this[c.code] = c - 'A'
        for (c in 'a'..'z') this[c.code] = 26 + (c - 'a')
        for (c in '0'..'9') this[c.code] = 52 + (c - '0')
        this['+'.code] = 62
        this['-'.code] = 62
        this['/'.code] = 63
        this['_'.code] = 63
    }

    fun encode(payload: Vtx1SyncPayload): String {
        val root = JSONObject().apply {
            put("version", payload.version)
            put("sourcePlatform", payload.sourcePlatform)
            put("exportedAtMs", payload.exportedAtMs)

            val providersArray = JSONArray()
            for (provider in payload.providers) {
                providersArray.put(
                    JSONObject().apply {
                        put("name", provider.name)
                        put("type", provider.type)
                        put("url", provider.url)
                        put("username", provider.username)
                        put("password", provider.password)
                        put("macAddress", provider.macAddress)
                        put("stbModel", provider.stbModel)
                        put("epgUrl", provider.epgUrl)
                    }
                )
            }
            put("providers", providersArray)

            val favoritesArray = JSONArray()
            for (title in payload.favoriteTitles) {
                favoritesArray.put(title)
            }
            put("favoriteTitles", favoritesArray)

            put("accentTheme", payload.accentTheme)
            put("surfaceStyle", payload.surfaceStyle)
            put("appLanguage", payload.appLanguage)
        }

        val jsonBytes = root.toString().toByteArray(Charsets.UTF_8)
        val compressed = deflateZlib(jsonBytes)
        return PREFIX + encodeBase64UrlNoPadding(compressed)
    }

    fun decode(rawCode: String): Result<Vtx1SyncPayload> = runCatching {
        val trimmed = rawCode.trim()
        require(trimmed.startsWith(PREFIX, ignoreCase = true)) {
            "Sync code must start with '$PREFIX'"
        }

        val encodedBody = trimmed.substring(PREFIX.length).filterNot { it.isWhitespace() }
        require(encodedBody.isNotEmpty()) {
            "Sync code payload is empty"
        }

        val rawBytes = decodeBase64Flexible(encodedBody)
        require(rawBytes.isNotEmpty()) {
            "Decoded sync payload is empty"
        }

        val jsonText = extractJsonPayload(rawBytes)
        val root = JSONObject(jsonText)
        parsePayloadJson(root)
    }

    fun fromEntities(
        providers: List<ProviderEntity>,
        favorites: List<StreamItemEntity>,
        settings: VortixSettings
    ): Vtx1SyncPayload {
        val providerEntries = providers.map { p ->
            Vtx1ProviderEntry(
                name = p.name,
                type = p.type.name,
                url = p.url,
                username = p.username,
                password = p.password,
                macAddress = p.macAddress,
                stbModel = p.stbModel.name,
                epgUrl = p.epgUrl
            )
        }

        val favoriteTitles = favorites
            .asSequence()
            .map { it.title.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .toList()

        return Vtx1SyncPayload(
            version = 1,
            sourcePlatform = "android",
            exportedAtMs = System.currentTimeMillis(),
            providers = providerEntries,
            favoriteTitles = favoriteTitles,
            accentTheme = settings.accentTheme.name,
            surfaceStyle = settings.surfaceStyle.name,
            appLanguage = settings.appLanguage
        )
    }

    private fun parsePayloadJson(root: JSONObject): Vtx1SyncPayload {
        val settingsObj = root.optJSONObject("settings")

        val version = root.optIntAliases("version", "schemaVersion", "v", default = 1)
        val sourcePlatform = root.optStringAliases(
            "sourcePlatform", "platform", "source",
            default = "unknown"
        )
        val exportedAtMs = root.optLongAliases(
            "exportedAtMs", "exportedAt", "timestamp", "createdAt",
            default = 0L
        )

        val providersArray = root.optArrayAliases("providers", "profiles", "sources", "playlists")
        val providers = ArrayList<Vtx1ProviderEntry>(providersArray?.length() ?: 0)
        if (providersArray != null) {
            for (i in 0 until providersArray.length()) {
                val obj = providersArray.optJSONObject(i) ?: continue
                val name = obj.optStringAliases("name", "title", "label", "profileName", default = "")
                val url = obj.optStringAliases(
                    "url", "portalUrl", "m3uUrl", "serverUrl", "playlistUrl", "host",
                    default = ""
                )
                val username = obj.optStringAliases("username", "user", "login", default = "")
                val password = obj.optStringAliases("password", "pass", "pwd", default = "")
                val macAddress = obj.optStringAliases("macAddress", "mac", "mac_address", "stbMac", default = "")
                val stbModel = obj.optStringAliases("stbModel", "stb_model", "stbType", "model", default = "MAG254")
                val epgUrl = obj.optStringAliases("epgUrl", "epg_url", "xmltvUrl", "epg", default = "")
                val rawType = obj.optStringAliases("type", "providerType", "mode", "kind", default = "")
                val normalizedType = normalizeProviderType(
                    rawType = rawType,
                    macAddress = macAddress,
                    username = username,
                    password = password
                )

                if (url.isBlank() && name.isBlank()) continue
                providers.add(
                    Vtx1ProviderEntry(
                        name = name,
                        type = normalizedType,
                        url = url,
                        username = username,
                        password = password,
                        macAddress = macAddress,
                        stbModel = stbModel,
                        epgUrl = epgUrl
                    )
                )
            }
        }

        val favoritesArray = root.optArrayAliases("favoriteTitles", "favorites", "favs")
        val favoriteTitles = ArrayList<String>(favoritesArray?.length() ?: 0)
        if (favoritesArray != null) {
            val seen = HashSet<String>()
            for (i in 0 until favoritesArray.length()) {
                val item = favoritesArray.opt(i) ?: continue
                val title = when (item) {
                    is String -> item.trim()
                    is JSONObject -> item.optStringAliases("title", "name", default = "").trim()
                    else -> item.toString().trim()
                }
                if (title.isNotEmpty() && seen.add(title)) {
                    favoriteTitles.add(title)
                }
            }
        }

        val accentTheme = root.optStringAliases("accentTheme", "accent", "themeAccent", default = "")
            .ifEmpty { settingsObj?.optStringAliases("accentTheme", "accent", "themeAccent", default = "").orEmpty() }

        val surfaceStyle = root.optStringAliases("surfaceStyle", "surface", "themeSurface", default = "")
            .ifEmpty { settingsObj?.optStringAliases("surfaceStyle", "surface", "themeSurface", default = "").orEmpty() }

        val appLanguage = root.optStringAliases("appLanguage", "lang", "language", "locale", default = "")
            .ifEmpty { settingsObj?.optStringAliases("appLanguage", "lang", "language", "locale", default = "").orEmpty() }

        return Vtx1SyncPayload(
            version = version,
            sourcePlatform = sourcePlatform,
            exportedAtMs = exportedAtMs,
            providers = providers,
            favoriteTitles = favoriteTitles,
            accentTheme = accentTheme,
            surfaceStyle = surfaceStyle,
            appLanguage = appLanguage
        )
    }

    private fun normalizeProviderType(
        rawType: String,
        macAddress: String,
        username: String,
        password: String
    ): String {
        val cleaned = rawType.trim()
        if (cleaned.isEmpty()) {
            return when {
                macAddress.isNotBlank() -> "STALKER"
                username.isNotBlank() && password.isNotBlank() -> "XTREAM"
                else -> "M3U"
            }
        }
        return when (cleaned.lowercase(Locale.US)) {
            "m3u", "m3u8", "playlist", "hls", "dash" -> "M3U"
            "xtream", "xtream_codes", "xtreamcodes", "xc" -> "XTREAM"
            "stalker", "mag", "portal", "stb", "stalker_portal" -> "STALKER"
            else -> cleaned
        }
    }

    private fun extractJsonPayload(rawBytes: ByteArray): String {
        if (looksLikePlainJsonObject(rawBytes)) {
            val plain = decodeUtf8StrippingBom(rawBytes).trim()
            if (plain.startsWith("{")) return plain
        }

        // GZIP magic header (0x1F, 0x8B)
        if (rawBytes.size >= 2 &&
            (rawBytes[0].toInt() and 0xFF) == 0x1F &&
            (rawBytes[1].toInt() and 0xFF) == 0x8B
        ) {
            runCatching { gunzipBounded(rawBytes) }.getOrNull()?.let { inflated ->
                val text = decodeUtf8StrippingBom(inflated).trim()
                if (text.startsWith("{")) return text
            }
        }

        // Standard zlib (RFC 1950)
        runCatching { inflateBounded(rawBytes, nowrap = false) }.getOrNull()?.let { inflated ->
            val text = decodeUtf8StrippingBom(inflated).trim()
            if (text.startsWith("{")) return text
        }

        // Raw deflate (RFC 1951) fallback for cross-platform web/Tizen encoders
        runCatching { inflateBounded(rawBytes, nowrap = true) }.getOrNull()?.let { inflated ->
            val text = decodeUtf8StrippingBom(inflated).trim()
            if (text.startsWith("{")) return text
        }

        // Final fallback: direct UTF-8 JSON
        val fallbackText = decodeUtf8StrippingBom(rawBytes).trim()
        require(fallbackText.startsWith("{")) {
            "VTX1 payload is neither valid compressed data nor a JSON object"
        }
        return fallbackText
    }

    private fun looksLikePlainJsonObject(bytes: ByteArray): Boolean {
        var idx = 0
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
        ) {
            idx = 3
        }
        while (idx < bytes.size) {
            val b = bytes[idx].toInt() and 0xFF
            if (b == ' '.code || b == '\t'.code || b == '\r'.code || b == '\n'.code) {
                idx++
            } else {
                return b == '{'.code
            }
        }
        return false
    }

    private fun decodeUtf8StrippingBom(bytes: ByteArray): String {
        val offset = if (
            bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
        ) 3 else 0
        return String(bytes, offset, bytes.size - offset, Charsets.UTF_8)
    }

    private fun deflateZlib(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION)
        try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size.coerceAtLeast(64))
            val buffer = ByteArray(4096)
            while (!deflater.finished()) {
                val written = deflater.deflate(buffer)
                if (written > 0) {
                    out.write(buffer, 0, written)
                } else if (deflater.needsInput()) {
                    break
                }
            }
            return out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun inflateBounded(compressed: ByteArray, nowrap: Boolean): ByteArray {
        val inflater = Inflater(nowrap)
        try {
            // JDK Inflater(true) requires a trailing dummy byte per Javadoc to finish reliably
            val input = if (nowrap) compressed + byteArrayOf(0) else compressed
            inflater.setInput(input)
            val out = ByteArrayOutputStream(compressed.size * 2)
            val buffer = ByteArray(4096)
            var total = 0
            while (!inflater.finished()) {
                val read = inflater.inflate(buffer)
                if (read > 0) {
                    total += read
                    if (total > MAX_DECOMPRESSED_BYTES) {
                        error("VTX1 decompressed payload exceeds $MAX_DECOMPRESSED_BYTES bytes")
                    }
                    out.write(buffer, 0, read)
                } else {
                    if (inflater.needsDictionary() || inflater.needsInput()) {
                        break
                    }
                }
            }
            require(inflater.finished() && out.size() > 0) { "Decompressed payload is incomplete or empty" }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    private fun gunzipBounded(compressed: ByteArray): ByteArray {
        GZIPInputStream(ByteArrayInputStream(compressed)).use { gzip ->
            val out = ByteArrayOutputStream(compressed.size * 2)
            val buffer = ByteArray(4096)
            var total = 0
            while (true) {
                val read = gzip.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_DECOMPRESSED_BYTES) {
                    error("VTX1 gunzipped payload exceeds $MAX_DECOMPRESSED_BYTES bytes")
                }
                out.write(buffer, 0, read)
            }
            require(out.size() > 0) { "Decompressed GZIP payload is empty" }
            return out.toByteArray()
        }
    }

    /**
     * Pure Kotlin RFC 4648 URL-safe Base64 encoder (no padding, no line wraps).
     * Works identically on Android API 24+, Robolectric, and plain JVM unit tests.
     */
    private fun encodeBase64UrlNoPadding(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            out.append(BASE64_URL_ALPHABET[b0 ushr 2])
            if (i + 1 < bytes.size) {
                val b1 = bytes[i + 1].toInt() and 0xFF
                out.append(BASE64_URL_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
                if (i + 2 < bytes.size) {
                    val b2 = bytes[i + 2].toInt() and 0xFF
                    out.append(BASE64_URL_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)])
                    out.append(BASE64_URL_ALPHABET[b2 and 0x3F])
                } else {
                    out.append(BASE64_URL_ALPHABET[(b1 and 0x0F) shl 2])
                }
            } else {
                out.append(BASE64_URL_ALPHABET[(b0 and 0x03) shl 4])
            }
            i += 3
        }
        return out.toString()
    }

    /**
     * Pure Kotlin RFC 4648 Base64 decoder accepting both URL-safe (`-`, `_`) and
     * standard (`+`, `/`) alphabets with or without `=` padding.
     */
    private fun decodeBase64Flexible(input: String): ByteArray {
        val clean = input.trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        require(clean.length % 4 != 1) {
            "Invalid Base64 length: ${clean.length}"
        }

        val out = ByteArray((clean.length * 3) / 4)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val v0 = decodeBase64Char(clean[i])
            val v1 = decodeBase64Char(clean[i + 1])
            out[outIdx++] = ((v0 shl 2) or (v1 ushr 4)).toByte()
            if (i + 2 < clean.length) {
                val v2 = decodeBase64Char(clean[i + 2])
                out[outIdx++] = (((v1 and 0x0F) shl 4) or (v2 ushr 2)).toByte()
                if (i + 3 < clean.length) {
                    val v3 = decodeBase64Char(clean[i + 3])
                    out[outIdx++] = (((v2 and 0x03) shl 6) or v3).toByte()
                }
            }
            i += 4
        }
        return out
    }

    private fun decodeBase64Char(ch: Char): Int {
        val code = ch.code
        val value = if (code in 0 until 128) BASE64_DECODE_TABLE[code] else -1
        require(value >= 0) { "Invalid Base64 character: '$ch'" }
        return value
    }

    private fun JSONObject.optStringAliases(vararg keys: String, default: String): String {
        var foundPresentEmpty = false
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val v = optString(key, "")
                if (v.isNotEmpty()) return v
                foundPresentEmpty = true
            }
        }
        return if (foundPresentEmpty) "" else default
    }

    private fun JSONObject.optIntAliases(vararg keys: String, default: Int): Int {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                when (raw) {
                    is Number -> return raw.toInt()
                    is String -> raw.trim().toIntOrNull()?.let { return it }
                }
            }
        }
        return default
    }

    private fun JSONObject.optLongAliases(vararg keys: String, default: Long): Long {
        for (key in keys) {
            if (has(key) && !isNull(key)) {
                val raw = opt(key)
                when (raw) {
                    is Number -> return raw.toLong()
                    is String -> raw.trim().toLongOrNull()?.let { return it }
                }
            }
        }
        return default
    }

    private fun JSONObject.optArrayAliases(vararg keys: String): JSONArray? {
        var firstPresent: JSONArray? = null
        for (key in keys) {
            val arr = optJSONArray(key)
            if (arr != null) {
                if (arr.length() > 0) return arr
                if (firstPresent == null) firstPresent = arr
            }
        }
        return firstPresent
    }
}
