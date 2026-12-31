package com.example.player

import android.content.Context
import android.media.MediaDrm
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.drm.ExoMediaDrm
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.HttpMediaDrmCallback
import androidx.media3.exoplayer.drm.LocalMediaDrmCallback
import androidx.media3.exoplayer.drm.MediaDrmCallback
import androidx.media3.exoplayer.drm.MediaDrmCallbackException
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import com.example.data.model.DrmScheme
import com.example.data.model.StreamItemEntity
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

data class DeviceDrmCapabilities(
    val widevineSupported: Boolean = true,
    val widevineSecurityLevel: String = "Engine Ready",
    val playReadySupported: Boolean = false,
    val clearKeySupported: Boolean = true,
    val isProbed: Boolean = false
)

data class RefreshedStreamCredentials(
    val streamUrl: String = "",
    val cookieHeader: String = "",
    val authQuery: String = "",
    val expiryEpochSec: Long = 0L
)

/**
 * Per-playback session state shared natively across ExoPlayer's manifest, segment,
 * key, and DRM license HTTP calls via OkHttp interceptors (zero local proxy needed).
 *
 * Handles:
 * - Host-scoped Set-Cookie capture & automatic expired-cookie pruning (prevents stale Akamai
 *   short-lived `hdntl` / `_alid_` cookies from triggering mid-stream HTTP 403)
 * - Redirect & refreshed auth-query tracking (`hdnea`, `__hdnea__`, `hdntl`, `hdnts`, etc.)
 * - Coalesced HTTP 401/403 recovery & proactive background CDN probe + M3U playlist fallback.
 */
class StreamSessionState(
    initialAuthQuery: String = "",
    initialCookies: String = "",
    val entryUrl: String = "",
    val streamHeaders: Map<String, String> = emptyMap(),
    val isCookieOnlyInitially: Boolean = false,
    private val credentialRefresher: ((reason: String) -> RefreshedStreamCredentials?)? = null
) {
    val entryHost: String = entryUrl.toHttpUrlOrNull()?.host?.lowercase(Locale.US).orEmpty()
    val finalHost = AtomicReference(entryHost)
    val runtimeAuthQuery = AtomicReference(initialAuthQuery)
    val carriedCookies = AtomicReference(initialCookies)
    val hasRefreshedAuthQuery = AtomicBoolean(false)
    val cookieMirroredToQuery = AtomicBoolean(false)
    val earliestExpiryEpochSec = AtomicLong(0L)

    private val cookieExpiriesSec = ConcurrentHashMap<String, Long>()
    private val refreshLock = Any()
    @Volatile
    private var lastRefreshAtMs: Long = 0L
    @Volatile
    private var lastRefreshResult: RefreshedStreamCredentials? = null

    init {
        considerExpiry(VortixDrmEngine.parseTokenExpiryEpochSec(initialAuthQuery))
        if (initialCookies.isNotBlank()) {
            recordCookieExpiries(initialCookies, emptyList(), System.currentTimeMillis())
        }
    }

    fun considerExpiry(epochSec: Long) {
        if (epochSec <= 0L) return
        while (true) {
            val cur = earliestExpiryEpochSec.get()
            if (cur == 0L || epochSec < cur) {
                if (earliestExpiryEpochSec.compareAndSet(cur, epochSec)) return
            } else {
                return
            }
        }
    }

    fun updateFinalHost(host: String?) {
        val clean = host?.trim()?.lowercase(Locale.US).orEmpty()
        if (clean.isNotEmpty()) {
            finalHost.set(clean)
        }
    }

    fun isHostMatchingSession(hostname: String?): Boolean {
        val clean = hostname?.trim()?.lowercase(Locale.US).orEmpty()
        if (clean.isEmpty()) return false
        val eHost = entryHost
        val fHost = finalHost.get()
        if (eHost.isEmpty() && fHost.isEmpty()) return true
        if (eHost.isNotEmpty() && clean == eHost) return true
        if (fHost.isNotEmpty() && clean == fHost) return true
        val cleanTail = VortixDrmEngine.registrableHostTail(clean)
        if (cleanTail.isEmpty()) return false
        if (eHost.isNotEmpty() && VortixDrmEngine.registrableHostTail(eHost) == cleanTail) return true
        if (fHost.isNotEmpty() && VortixDrmEngine.registrableHostTail(fHost) == cleanTail) return true
        return false
    }

    fun mergeAuthQuery(extraQuery: String, overrideExisting: Boolean = true) {
        if (extraQuery.isBlank()) return
        considerExpiry(VortixDrmEngine.parseTokenExpiryEpochSec(extraQuery))
        while (true) {
            val cur = runtimeAuthQuery.get()
            val merged = VortixDrmEngine.mergeAuthQueryStrings(cur, extraQuery, overrideExisting)
            if (merged == cur || runtimeAuthQuery.compareAndSet(cur, merged)) return
        }
    }

    fun applyRefreshedAuthQuery(newQuery: String) {
        if (newQuery.isBlank()) return
        val exp = VortixDrmEngine.parseTokenExpiryEpochSec(newQuery)
        if (exp > 0L) {
            earliestExpiryEpochSec.set(exp)
        }
        while (true) {
            val cur = runtimeAuthQuery.get()
            val merged = VortixDrmEngine.mergeAuthQueryStrings(cur, newQuery, overrideExisting = true)
            if (merged == cur || runtimeAuthQuery.compareAndSet(cur, merged)) {
                hasRefreshedAuthQuery.set(true)
                return
            }
        }
    }

    fun mergeCarriedCookies(
        extraCookies: String,
        setCookieHeaders: List<String> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (extraCookies.isBlank()) return
        recordCookieExpiries(extraCookies, setCookieHeaders, nowMs)
        while (true) {
            val cur = carriedCookies.get()
            val merged = VortixDrmEngine.mergeCookieStrings(cur, extraCookies)
            if (merged == cur || carriedCookies.compareAndSet(cur, merged)) return
        }
    }

    fun replaceCarriedCookies(
        freshCookies: String,
        setCookieHeaders: List<String> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (freshCookies.isBlank()) return
        cookieExpiriesSec.clear()
        earliestExpiryEpochSec.set(0L)
        recordCookieExpiries(freshCookies, setCookieHeaders, nowMs)
        carriedCookies.set(VortixDrmEngine.mergeCookieStrings("", freshCookies))
    }

    /**
     * Returns only non-expired carried cookies so an expired Akamai `hdntl` / `_alid_`
     * cookie never poisons subsequent manifest or segment requests with HTTP 403.
     */
    fun getActiveCarriedCookies(nowMs: Long = System.currentTimeMillis()): String {
        val raw = carriedCookies.get()
        if (raw.isBlank()) return ""
        val nowSec = nowMs / 1000L
        val kept = ArrayList<String>()
        var pruned = false
        for (part in raw.split(';')) {
            val seg = part.trim()
            val eq = seg.indexOf('=')
            if (eq <= 0) continue
            val lowName = seg.substring(0, eq).trim().lowercase(Locale.US)
            val expSec = cookieExpiriesSec[lowName] ?: 0L
            if (expSec > 0L && nowSec >= expSec) {
                pruned = true
                cookieExpiriesSec.remove(lowName)
            } else {
                kept.add(seg)
            }
        }
        val active = kept.joinToString("; ")
        if (pruned) {
            carriedCookies.compareAndSet(raw, active)
        }
        return active
    }

    /**
     * Coalesced CDN probe + M3U playlist credential refresh (ported from VortixTV Tizen).
     * Concurrent HTTP 401/403 retries share a single refresh pass with a short cooldown.
     */
    fun coalescedRefresh(
        reason: String,
        okHttpClient: OkHttpClient,
        userAgent: String,
        nowMs: Long = System.currentTimeMillis()
    ): RefreshedStreamCredentials? {
        synchronized(refreshLock) {
            if (lastRefreshAtMs > 0L && (nowMs - lastRefreshAtMs) < 8_000L && lastRefreshResult != null) {
                return lastRefreshResult
            }
            var best: RefreshedStreamCredentials? = null

            // Step 1: Direct CDN / 302 worker re-probe (captures fresh Location hdnea + fresh Set-Cookie)
            if (entryUrl.startsWith("http://", ignoreCase = true) || entryUrl.startsWith("https://", ignoreCase = true)) {
                val probed = VortixDrmEngine.probeCdnSession(
                    okHttpClient = okHttpClient,
                    entryUrl = entryUrl,
                    baseHeaders = streamHeaders,
                    userAgent = userAgent,
                    session = this
                )
                if (probed != null && (probed.authQuery.isNotBlank() || probed.cookieHeader.isNotBlank())) {
                    best = probed
                }
            }

            // Step 2: M3U playlist / provider credential refresh fallback when CDN probe rejected or yielded no update
            val refresher = credentialRefresher
            if (best == null && refresher != null) {
                val fromProvider = runCatching { refresher.invoke(reason) }.getOrNull()
                if (fromProvider != null && (
                        fromProvider.authQuery.isNotBlank() ||
                            fromProvider.cookieHeader.isNotBlank() ||
                            fromProvider.streamUrl.isNotBlank()
                        )
                ) {
                    best = fromProvider
                }
            }

            if (best != null) {
                if (best.authQuery.isNotBlank()) {
                    applyRefreshedAuthQuery(best.authQuery)
                }
                if (best.cookieHeader.isNotBlank()) {
                    replaceCarriedCookies(best.cookieHeader, nowMs = nowMs)
                }
                if (best.expiryEpochSec > 0L) {
                    earliestExpiryEpochSec.set(best.expiryEpochSec)
                }
                lastRefreshAtMs = System.currentTimeMillis()
                lastRefreshResult = best
            }
            return best
        }
    }

    private fun recordCookieExpiries(
        cookiePairs: String,
        setCookieHeaders: List<String>,
        nowMs: Long
    ) {
        for (hdr in setCookieHeaders) {
            val first = hdr.substringBefore(';').trim()
            val eq = first.indexOf('=')
            if (eq <= 0) continue
            val lowName = first.substring(0, eq).trim().lowercase(Locale.US)
            val exp = VortixDrmEngine.parseTokenExpiryEpochSec(hdr, nowMs)
            if (exp > 0L) {
                cookieExpiriesSec[lowName] = exp
                considerExpiry(exp)
            }
        }
        for (part in cookiePairs.split(';')) {
            val seg = part.trim()
            val eq = seg.indexOf('=')
            if (eq <= 0) continue
            val lowName = seg.substring(0, eq).trim().lowercase(Locale.US)
            val exp = VortixDrmEngine.parseTokenExpiryEpochSec(seg, nowMs)
            if (exp > 0L) {
                cookieExpiriesSec[lowName] = exp
                considerExpiry(exp)
            }
        }
    }
}

@OptIn(UnstableApi::class)
object VortixDrmEngine {

    const val DEFAULT_EXOPLAYER_UA = "ExoPlayerLib/2.18.1"

    private val AUTH_QUERY_KEYS = setOf(
        "__hdnea__", "hdnea", "hdntl", "hdnts", "token", "auth",
        "policy", "signature", "key-pair-id", "hmac", "st", "exp",
        "sig", "session", "dvr", "wmsauthsign"
    )

    private val AUTH_COOKIE_NAMES = setOf(
        "__hdnea__", "hdnea", "hdntl", "hdnts", "token", "auth",
        "expires", "hmac", "signature", "sig", "key", "wmsauthsign"
    )

    private val CLEARKEY_WRAPPERS = listOf(
        "base64", "data", "clearkey", "clearKey", "result", "response", "hex"
    )

    private val CLEARKEY_GET_RETRY_STATUSES = setOf(400, 403, 404, 405, 406, 501)

    fun parseJsonMap(rawJson: String): Map<String, String> {
        if (rawJson.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(rawJson)
            val map = LinkedHashMap<String, String>()
            obj.keys().forEach { k ->
                val v = obj.optString(k)
                if (v.isNotBlank()) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    /**
     * Case-insensitive header merger: values in [override] replace any differently-cased key from [base].
     */
    fun mergeHeadersCI(
        base: Map<String, String>?,
        override: Map<String, String>?
    ): LinkedHashMap<String, String> {
        val out = LinkedHashMap<String, String>()
        val lowToKey = HashMap<String, String>()
        fun ingest(src: Map<String, String>?) {
            if (src.isNullOrEmpty()) return
            for ((rawK, rawV) in src) {
                val k = rawK.trim()
                val v = rawV.trim()
                if (k.isEmpty() || v.isEmpty()) continue
                val low = k.lowercase()
                val prevKey = lowToKey[low]
                if (prevKey != null && prevKey != k) {
                    out.remove(prevKey)
                }
                lowToKey[low] = k
                out[k] = v
            }
        }
        ingest(base)
        ingest(override)
        return out
    }

    // ──────────────────────────────────────────────────────────────────────────
    // ClearKey Token Coercion & Response Normalization (ported from VortixTV Tizen)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Coerces a ClearKey KID or Key token (32-char hex, UUID with hyphens, or Base64/Base64URL)
     * into a normalized lowercase hex string, or returns "" if invalid / dummy placeholder.
     */
    fun coerceClearKeyTokenToHex(raw: String?): String {
        val cleaned = raw?.trim()?.trim('"', '\'').orEmpty()
        if (cleaned.isEmpty()) return ""
        val noHyphens = cleaned.replace("-", "")
        if (noHyphens.length >= 16 && noHyphens.length <= 64 && noHyphens.length % 2 == 0 &&
            noHyphens.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        ) {
            return noHyphens.lowercase()
        }
        // Reject obvious short placeholder tokens like "AAA" or "000"
        if (cleaned.length < 16) return ""
        return base64UrlToHex(cleaned)
    }

    fun base64UrlToHex(input: String): String {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return ""
        var std = cleaned.replace('-', '+').replace('_', '/')
        while (std.length % 4 != 0) std += '='
        val bytes = runCatching { Base64.decode(std, Base64.DEFAULT) }.getOrNull() ?: return ""
        if (bytes.size < 8 || bytes.size > 32) return ""
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_CHARS[v ushr 4])
            sb.append(HEX_CHARS[v and 0x0F])
        }
        return sb.toString()
    }

    fun hexToBase64Url(hex: String): String {
        val cleaned = hex.trim().replace("-", "")
        if (cleaned.length < 16 || cleaned.length % 2 != 0 ||
            !cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
        ) {
            return ""
        }
        val bytes = ByteArray(cleaned.length / 2)
        for (i in bytes.indices) {
            bytes[i] = cleaned.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun hexOrBase64ToBase64Url(input: String): String {
        val hex = coerceClearKeyTokenToHex(input)
        if (hex.isNotEmpty()) {
            val b64 = hexToBase64Url(hex)
            if (b64.isNotEmpty()) return b64
        }
        return input.trim().replace("-", "").replace('+', '-').replace('/', '_').trimEnd('=')
    }

    /**
     * Normalizes ANY ClearKey payload (inline or remote license response) into strict W3C
     * `{"keys":[{"kty":"oct","k":"...","kid":"..."}],"type":"temporary"}` JSON:
     * - Standard W3C `{"keys":[...],"type":"temporary"}` (even with extra top-level metadata fields)
     * - Single JWK object `{"kid":"...","k":"..."}` (even wrapped in single/double quotes)
     * - Nested wrapper JSON (`base64`, `data`, `clearkey`, `clearKey`, `result`, `response`, `hex`)
     * - Flat JSON map `{"hexKid":"hexKey"}` or unquoted Kodi dict `{kid:key}`
     * - Plain-text single or multi-pair `KID:KEY` (hex, UUID, or Base64URL)
     */
    fun normalizeClearKeyLicenseJson(rawText: String?): String? {
        var trimmed = rawText?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        if (trimmed.length >= 2 &&
            ((trimmed.startsWith('"') && trimmed.endsWith('"')) ||
                (trimmed.startsWith('\'') && trimmed.endsWith('\'')))
        ) {
            val unquoted = trimmed.substring(1, trimmed.length - 1).trim()
            if (unquoted.startsWith("{")) {
                trimmed = unquoted
            }
        }

        // Plain-text "KID:KEY" (single or multi-pair)
        if (!trimmed.startsWith("{")) {
            if (trimmed.contains(':') && !trimmed.contains('<') && trimmed.length <= 4096 &&
                !trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                val keysArray = JSONArray()
                trimmed.split(Regex("[\\r\\n,;\\s]+")).forEach { seg ->
                    val colonIdx = seg.indexOf(':')
                    if (colonIdx > 0 && colonIdx + 1 < seg.length) {
                        val hKid = coerceClearKeyTokenToHex(seg.substring(0, colonIdx))
                        val hKey = coerceClearKeyTokenToHex(seg.substring(colonIdx + 1))
                        if (hKid.isNotEmpty() && hKey.isNotEmpty()) {
                            val bKid = hexToBase64Url(hKid)
                            val bKey = hexToBase64Url(hKey)
                            if (bKid.isNotEmpty() && bKey.isNotEmpty()) {
                                keysArray.put(
                                    JSONObject().apply {
                                        put("kty", "oct")
                                        put("k", bKey)
                                        put("kid", bKid)
                                    }
                                )
                            }
                        }
                    }
                }
                if (keysArray.length() > 0) {
                    return JSONObject().apply {
                        put("keys", keysArray)
                        put("type", "temporary")
                    }.toString()
                }
            }
            return null
        }

        // JSON object or unquoted Kodi dict {kid:key,...}
        val parsedObj: JSONObject = runCatching { JSONObject(trimmed) }.getOrNull() ?: run {
            val fallback = JSONObject()
            val inner = trimmed.removePrefix("{").removeSuffix("}")
            inner.split(',').forEach { seg ->
                val ci = seg.indexOf(':')
                if (ci > 0) {
                    val uk = seg.substring(0, ci).trim().trim('"', '\'')
                    val uv = seg.substring(ci + 1).trim().trim('"', '\'')
                    if (uk.isNotEmpty() && uv.isNotEmpty()) {
                        fallback.put(uk, uv)
                    }
                }
            }
            if (fallback.length() == 0) return null
            fallback
        }

        var rawKeysArr: JSONArray? = null
        var mapCandidate: JSONObject? = null
        var licenseType = "temporary"

        val directKeys = parsedObj.optJSONArray("keys")
        if (directKeys != null) {
            rawKeysArr = directKeys
            val t = parsedObj.optString("type").trim()
            if (t.isNotEmpty()) licenseType = t
        } else if (parsedObj.has("kid") && parsedObj.has("k")) {
            rawKeysArr = JSONArray().put(parsedObj)
        } else {
            for (wrapper in CLEARKEY_WRAPPERS) {
                val wObj = parsedObj.optJSONObject(wrapper) ?: continue
                val wKeys = wObj.optJSONArray("keys")
                if (wKeys != null) {
                    rawKeysArr = wKeys
                    val wt = wObj.optString("type").trim()
                    if (wt.isNotEmpty()) licenseType = wt
                    break
                }
                if (mapCandidate == null) {
                    mapCandidate = wObj
                }
            }
            if (rawKeysArr == null && mapCandidate == null) {
                mapCandidate = parsedObj
            }
        }

        val normalizedKeys = JSONArray()
        if (rawKeysArr != null) {
            for (i in 0 until rawKeysArr.length()) {
                val entry = rawKeysArr.optJSONObject(i) ?: continue
                val hKid = coerceClearKeyTokenToHex(entry.optString("kid"))
                val hKey = coerceClearKeyTokenToHex(entry.optString("k"))
                if (hKid.isNotEmpty() && hKey.isNotEmpty()) {
                    val bKid = hexToBase64Url(hKid)
                    val bKey = hexToBase64Url(hKey)
                    if (bKid.isNotEmpty() && bKey.isNotEmpty()) {
                        normalizedKeys.put(
                            JSONObject().apply {
                                put("kty", "oct")
                                put("k", bKey)
                                put("kid", bKid)
                            }
                        )
                    }
                }
            }
        } else if (mapCandidate != null) {
            val it = mapCandidate.keys()
            while (it.hasNext()) {
                val mk = it.next()
                val mv = mapCandidate.optString(mk)
                val hKid = coerceClearKeyTokenToHex(mk)
                val hKey = coerceClearKeyTokenToHex(mv)
                if (hKid.isNotEmpty() && hKey.isNotEmpty()) {
                    val bKid = hexToBase64Url(hKid)
                    val bKey = hexToBase64Url(hKey)
                    if (bKid.isNotEmpty() && bKey.isNotEmpty()) {
                        normalizedKeys.put(
                            JSONObject().apply {
                                put("kty", "oct")
                                put("k", bKey)
                                put("kid", bKid)
                            }
                        )
                    }
                }
            }
        }

        if (normalizedKeys.length() == 0) return null
        return JSONObject().apply {
            put("keys", normalizedKeys)
            put("type", licenseType)
        }.toString()
    }

    /**
     * Detects placeholder/dummy ClearKey payloads (e.g. `{"base64":{"keys":[{"kty":"oct","k":"AAA","kid":"AAA"}]}}`)
     * used by some portals on clear HLS streams.
     */
    fun isDummyClearKeyPayload(rawText: String?): Boolean {
        val trimmed = rawText?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        if (normalizeClearKeyLicenseJson(trimmed) != null) return false
        if (!trimmed.startsWith("{")) return false
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return false
        var rawArr = obj.optJSONArray("keys")
        if (rawArr == null) {
            for (wrapper in CLEARKEY_WRAPPERS) {
                val cand = obj.optJSONObject(wrapper)?.optJSONArray("keys")
                if (cand != null) {
                    rawArr = cand
                    break
                }
            }
        }
        if (rawArr == null || rawArr.length() == 0) return false
        for (i in 0 until rawArr.length()) {
            val entry = rawArr.optJSONObject(i) ?: continue
            if (entry.has("kid") || entry.has("k")) {
                val rKid = entry.optString("kid").trim()
                val rKey = entry.optString("k").trim()
                if ((rKid.isNotEmpty() && rKid.length < 16) ||
                    (rKey.isNotEmpty() && rKey.length < 16) ||
                    Regex("^A+$", RegexOption.IGNORE_CASE).matches(rKid) ||
                    Regex("^0+$").matches(rKid)
                ) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Converts any ClearKey representation into a valid W3C ClearKey JSON string
     * ready for Media3 LocalMediaDrmCallback.
     */
    fun buildClearKeyJwkJson(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        return normalizeClearKeyLicenseJson(trimmed) ?: ""
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Auth-Query & Cookie Propagation Rules (Native OkHttp — Zero Proxy)
    // ──────────────────────────────────────────────────────────────────────────

    fun extractAuthQueryFromUrl(rawUrl: String?): String {
        var s = rawUrl?.trim().orEmpty()
        if (s.isEmpty() || !s.contains('?')) return ""
        val hashIdx = s.indexOf('#')
        if (hashIdx != -1) s = s.substring(0, hashIdx)
        val qIdx = s.indexOf('?')
        val queryStr = s.substring(qIdx + 1)
        if (queryStr.isEmpty()) return ""
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        for (seg in queryStr.split('&')) {
            if (seg.isEmpty()) continue
            val eq = seg.indexOf('=')
            if (eq <= 0) continue
            val name = seg.substring(0, eq).trim()
            val value = seg.substring(eq + 1).trim()
            if (name.isEmpty() || value.isEmpty()) continue
            val lowName = name.lowercase()
            if (lowName !in AUTH_QUERY_KEYS) continue
            if (seen.add(lowName)) {
                out.add("$name=$value")
            }
        }
        return out.joinToString("&")
    }

    fun extractAuthQueryFromHeaders(headers: Map<String, String>?): String {
        if (headers.isNullOrEmpty()) return ""
        val cookieVal = headers.entries.firstOrNull { it.key.equals("Cookie", ignoreCase = true) }?.value.orEmpty()
        if (cookieVal.isBlank()) return ""
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        for (part in cookieVal.split(';')) {
            val seg = part.trim()
            if (seg.isEmpty()) continue
            val eq = seg.indexOf('=')
            if (eq <= 0) continue
            val name = seg.substring(0, eq).trim()
            val value = seg.substring(eq + 1).trim()
            if (name.isEmpty() || value.isEmpty()) continue
            val lowName = name.lowercase()
            if (lowName !in AUTH_COOKIE_NAMES) continue
            if (seen.add(lowName)) {
                out.add("$name=$value")
            }
        }
        return out.joinToString("&")
    }

    fun mergeAuthQueryStrings(
        baseQuery: String?,
        extraQuery: String?,
        overrideExisting: Boolean = false
    ): String {
        val map = LinkedHashMap<String, String>()
        val sources = listOf(baseQuery.orEmpty(), extraQuery.orEmpty())
        for ((srcIdx, raw) in sources.withIndex()) {
            val q = raw.trim().trimStart('?', '&')
            if (q.isEmpty()) continue
            for (seg in q.split('&')) {
                if (seg.isEmpty()) continue
                val eq = seg.indexOf('=')
                if (eq <= 0) continue
                val k = seg.substring(0, eq).trim()
                val v = seg.substring(eq + 1).trim()
                if (k.isEmpty() || v.isEmpty()) continue
                val lowK = k.lowercase()
                if (!map.containsKey(lowK) || (srcIdx == 1 && overrideExisting)) {
                    map[lowK] = "$k=$v"
                }
            }
        }
        return map.values.joinToString("&")
    }

    /**
     * Appends missing auth query pairs onto [targetUrl] without duplicating existing keys,
     * and respects Hotstar's `?cookie=hdntl%3D...` encoding rule so `&hdntl=` is never duplicated.
     */
    fun appendAuthQueryIfMissing(targetUrl: String, authQuery: String?): String {
        val q = authQuery?.trim().orEmpty()
        if (targetUrl.isBlank() || q.isEmpty() ||
            (!targetUrl.startsWith("http://", ignoreCase = true) && !targetUrl.startsWith("https://", ignoreCase = true))
        ) {
            return targetUrl
        }
        val hashIdx = targetUrl.indexOf('#')
        val hash = if (hashIdx != -1) targetUrl.substring(hashIdx) else ""
        var base = if (hashIdx != -1) targetUrl.substring(0, hashIdx) else targetUrl
        for (pair in q.split('&')) {
            if (pair.isEmpty()) continue
            val eq = pair.indexOf('=')
            val key = (if (eq != -1) pair.substring(0, eq) else pair).trim()
            if (key.isEmpty()) continue
            if (!isAuthQueryKeyPresent(base, key)) {
                val sep = when {
                    !base.contains('?') -> "?"
                    base.endsWith("?") || base.endsWith("&") -> ""
                    else -> "&"
                }
                base += sep + pair
            }
        }
        return base + hash
    }

    private fun isAuthQueryKeyPresent(urlWithoutHash: String, key: String): Boolean {
        val qIdx = urlWithoutHash.indexOf('?')
        if (qIdx == -1) return false
        val len = urlWithoutHash.length
        val keyLen = key.length

        fun matchesAt(start: Int): Boolean {
            if (!urlWithoutHash.regionMatches(start, key, 0, keyLen, ignoreCase = true)) return false
            val after = start + keyLen
            return after == len ||
                urlWithoutHash[after] == '=' ||
                urlWithoutHash[after] == '&' ||
                urlWithoutHash.regionMatches(after, "%3d", 0, 3, ignoreCase = true)
        }

        var i = qIdx
        while (i < len) {
            val c = urlWithoutHash[i]
            if (c == '?' || c == '&') {
                val pos = i + 1
                if (pos < len) {
                    if (matchesAt(pos)) return true
                    if (urlWithoutHash.regionMatches(pos, "cookie=", 0, 7, ignoreCase = true) && matchesAt(pos + 7)) {
                        return true
                    }
                }
            }
            i++
        }
        return false
    }

    fun mergeCookieStrings(baseCookie: String?, extraCookie: String?): String {
        val map = LinkedHashMap<String, String>()
        fun ingest(raw: String?) {
            if (raw.isNullOrBlank()) return
            for (part in raw.split(';')) {
                val seg = part.trim()
                if (seg.isEmpty()) continue
                val eq = seg.indexOf('=')
                if (eq <= 0) continue
                val name = seg.substring(0, eq).trim()
                val value = seg.substring(eq + 1).trim()
                if (name.isEmpty()) continue
                map[name.lowercase()] = "$name=$value"
            }
        }
        ingest(baseCookie)
        ingest(extraCookie)
        return map.values.joinToString("; ")
    }

    fun extractSetCookiePairs(setCookieHeaders: List<String>): String {
        if (setCookieHeaders.isEmpty()) return ""
        val pairs = ArrayList<String>(setCookieHeaders.size)
        for (hdr in setCookieHeaders) {
            val firstPart = hdr.substringBefore(';').trim()
            if (firstPart.indexOf('=') > 0) {
                pairs.add(firstPart)
            }
        }
        return pairs.joinToString("; ")
    }

    /**
     * Extracts the earliest valid Unix epoch expiry timestamp (seconds) from an Akamai/CloudFront
     * token string, URL query, Cookie pair, or Set-Cookie header (`exp=`, `expires=`, `Max-Age=`, `Expires=`).
     */
    fun parseTokenExpiryEpochSec(raw: String?, nowMs: Long = System.currentTimeMillis()): Long {
        if (raw.isNullOrBlank()) return 0L
        val nowSec = nowMs / 1000L
        var earliest = 0L
        fun consider(epochSec: Long) {
            if (epochSec in 1_577_836_800L..4_102_444_800L) {
                if (earliest == 0L || epochSec < earliest) {
                    earliest = epochSec
                }
            }
        }
        TOKEN_EXP_REGEX.findAll(raw).forEach { m ->
            m.groupValues[1].toLongOrNull()?.let { consider(it) }
        }
        CF_EXPIRES_REGEX.findAll(raw).forEach { m ->
            m.groupValues[1].toLongOrNull()?.let { consider(it) }
        }
        COOKIE_MAX_AGE_REGEX.find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let { ma ->
            if (ma in 1L..31_536_000L) consider(nowSec + ma)
        }
        COOKIE_EXPIRES_REGEX.find(raw)?.groupValues?.getOrNull(1)?.trim()?.let { dateStr ->
            parseHttpDateEpochSec(dateStr)?.let { consider(it) }
        }
        return earliest
    }

    /**
     * Returns true when a stream URL or stored `#EXTHTTP` Cookie contains a signed token (`exp=`)
     * that is already expired or will expire within [leadSeconds].
     */
    fun isTokenExpiredOrExpiringSoon(
        streamUrl: String,
        httpHeadersJson: String = "",
        leadSeconds: Long = 120L,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val urlExp = parseTokenExpiryEpochSec(streamUrl, nowMs)
        val headers = parseJsonMap(httpHeadersJson)
        val cookieExp = parseTokenExpiryEpochSec(
            headers.entries.firstOrNull { it.key.equals("Cookie", ignoreCase = true) }?.value,
            nowMs
        )
        val earliest = when {
            urlExp > 0L && cookieExp > 0L -> minOf(urlExp, cookieExp)
            urlExp > 0L -> urlExp
            cookieExp > 0L -> cookieExp
            else -> 0L
        }
        if (earliest <= 0L) return false
        return earliest <= (nowMs / 1000L) + leadSeconds
    }

    /**
     * Replaces existing auth query parameters (`hdnea`, `__hdnea__`, `hdntl`, `hdnts`, `token`, etc.)
     * in [targetUrl] with fresh values from [newAuthQuery], preserving non-auth query params and hash.
     * Also updates Akamai path-embedded `/hdntl=.../` segments if a fresh `hdntl=` is supplied.
     */
    fun replaceAuthQueryInUrl(targetUrl: String, newAuthQuery: String?): String {
        val q = newAuthQuery?.trim()?.trimStart('?', '&').orEmpty()
        if (targetUrl.isBlank() || q.isEmpty() ||
            (!targetUrl.startsWith("http://", ignoreCase = true) && !targetUrl.startsWith("https://", ignoreCase = true))
        ) {
            return targetUrl
        }
        val hashIdx = targetUrl.indexOf('#')
        val hash = if (hashIdx != -1) targetUrl.substring(hashIdx) else ""
        val withoutHash = if (hashIdx != -1) targetUrl.substring(0, hashIdx) else targetUrl
        val qIdx = withoutHash.indexOf('?')
        var basePath = if (qIdx != -1) withoutHash.substring(0, qIdx) else withoutHash
        val existingQ = if (qIdx != -1) withoutHash.substring(qIdx + 1) else ""

        val newMap = LinkedHashMap<String, String>()
        for (pair in q.split('&')) {
            if (pair.isEmpty()) continue
            val eq = pair.indexOf('=')
            val key = (if (eq != -1) pair.substring(0, eq) else pair).trim()
            val low = key.lowercase(Locale.US)
            if (low.isEmpty() || low !in AUTH_QUERY_KEYS) continue
            newMap[low] = pair
        }
        if (newMap.isEmpty()) return targetUrl

        // If Akamai embedded /hdntl=.../ in the path and we have a refreshed hdntl, update it cleanly
        val freshHdntl = newMap["hdntl"]
        if (freshHdntl != null && basePath.contains("/hdntl=", ignoreCase = true)) {
            basePath = AKAMAI_PATH_HDNTL_REGEX.replace(basePath, "/$freshHdntl/")
        }

        val outPairs = ArrayList<String>()
        val used = HashSet<String>()
        if (existingQ.isNotEmpty()) {
            for (cp in existingQ.split('&')) {
                if (cp.isEmpty()) continue
                val ceq = cp.indexOf('=')
                val cLow = (if (ceq != -1) cp.substring(0, ceq) else cp).trim().lowercase(Locale.US)
                if (newMap.containsKey(cLow)) {
                    if (used.add(cLow)) {
                        outPairs.add(newMap[cLow]!!)
                    }
                } else {
                    outPairs.add(cp)
                }
            }
        }
        for ((k, pair) in newMap) {
            if (used.add(k) && !(k == "hdntl" && basePath.contains("/hdntl=", ignoreCase = true))) {
                outPairs.add(pair)
            }
        }
        return basePath + (if (outPairs.isNotEmpty()) "?" + outPairs.joinToString("&") else "") + hash
    }

    internal fun registrableHostTail(hostname: String): String {
        val clean = hostname.trim().lowercase(Locale.US)
        if (clean.isEmpty() || clean.all { it.isDigit() || it == '.' || it == ':' }) return clean
        val parts = clean.split('.')
        return if (parts.size <= 2) clean else "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
    }

    /**
     * Lightweight manual-redirect CDN probe (ported from Tizen proxy.js `probeCdnCookiesForStream`):
     * Re-hits the channel's entry URL (e.g. a 302 Cloudflare Worker or `master.m3u8?hdnea=...`),
     * captures fresh `Location` auth tokens + fresh `Set-Cookie` headers across hops, and aborts
     * reading the body immediately so zero unnecessary bandwidth is spent.
     */
    fun probeCdnSession(
        okHttpClient: OkHttpClient,
        entryUrl: String,
        baseHeaders: Map<String, String>,
        userAgent: String,
        session: StreamSessionState? = null,
        maxHops: Int = 6
    ): RefreshedStreamCredentials? {
        if (!entryUrl.startsWith("http://", ignoreCase = true) && !entryUrl.startsWith("https://", ignoreCase = true)) {
            return null
        }
        val probeClient = okHttpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        var curUrl = entryUrl
        var carriedCookies = ""
        var capturedAuthQuery = ""
        var earliestExp = 0L
        var anyFreshCookie = false
        var finalHttpCode = 0
        val initialAuthQuery = extractAuthQueryFromUrl(entryUrl)
        val baseCookie = baseHeaders.entries.firstOrNull { it.key.equals("Cookie", ignoreCase = true) }?.value.orEmpty()
        val nowMs = System.currentTimeMillis()
        val nowSec = nowMs / 1000L

        // Don't send an already-expired initial Cookie on the probe itself
        val baseCookieExp = parseTokenExpiryEpochSec(baseCookie, nowMs)
        val sendBaseCookie = if (baseCookieExp > 0L && nowSec >= baseCookieExp) "" else baseCookie

        fun noteExp(sec: Long) {
            if (sec > 0L && (earliestExp == 0L || sec < earliestExp)) {
                earliestExp = sec
            }
        }

        for (hop in 0 until maxHops) {
            val reqBuilder = Request.Builder().url(curUrl).get()
            reqBuilder.header("User-Agent", userAgent.ifBlank { DEFAULT_EXOPLAYER_UA })
            for ((k, v) in baseHeaders) {
                val low = k.lowercase(Locale.US)
                if (low == "user-agent" || low == "cookie" || low == "host" || low == "range") continue
                reqBuilder.header(k, v)
            }
            val mergedCookie = mergeCookieStrings(sendBaseCookie, carriedCookies)
            if (mergedCookie.isNotBlank()) {
                reqBuilder.header("Cookie", mergedCookie)
            }
            val lowerPath = curUrl.substringBefore('?').lowercase(Locale.US)
            val isManifest = lowerPath.endsWith(".m3u8") || lowerPath.endsWith(".mpd") || lowerPath.endsWith(".m3u")
            if (!isManifest) {
                reqBuilder.header("Range", "bytes=0-0")
            }

            val resp = runCatching { probeClient.newCall(reqBuilder.build()).execute() }.getOrNull() ?: break
            try {
                finalHttpCode = resp.code
                session?.updateFinalHost(resp.request.url.host)
                val setCookies = resp.headers("Set-Cookie")
                if (setCookies.isNotEmpty()) {
                    val pairs = extractSetCookiePairs(setCookies)
                    if (pairs.isNotBlank()) {
                        carriedCookies = mergeCookieStrings(carriedCookies, pairs)
                        anyFreshCookie = true
                    }
                    for (sc in setCookies) {
                        noteExp(parseTokenExpiryEpochSec(sc, nowMs))
                    }
                }
                if (resp.isRedirect) {
                    val loc = resp.header("Location")
                    if (!loc.isNullOrBlank()) {
                        val resolved = resp.request.url.resolve(loc)?.toString() ?: loc
                        val locAuth = extractAuthQueryFromUrl(resolved)
                        if (locAuth.isNotBlank()) {
                            capturedAuthQuery = locAuth
                            noteExp(parseTokenExpiryEpochSec(locAuth, nowMs))
                        }
                        curUrl = resolved
                        continue
                    }
                }
                break
            } finally {
                runCatching { resp.close() }
            }
        }

        val hasNewAuth = capturedAuthQuery.isNotBlank() &&
            (capturedAuthQuery != initialAuthQuery || finalHttpCode in 200..399)
        if (!anyFreshCookie && !hasNewAuth) {
            return null
        }
        return RefreshedStreamCredentials(
            streamUrl = curUrl,
            cookieHeader = if (anyFreshCookie) carriedCookies else "",
            authQuery = capturedAuthQuery,
            expiryEpochSec = earliestExp
        )
    }

    /**
     * Builds a stream-scoped OkHttpClient sharing the parent connection pool that natively:
     * 1. Propagates redirected manifest auth-query tokens (`__hdnea__`, `hdnea`, `hdntl`, `hdnts`, `token`, etc.)
     *    onto subsequent sub-playlists, init segments, media segments, and AES-128 keys — and replaces
     *    expired auth tokens in-place when a CDN probe or M3U refresh issues a newer token.
     * 2. Captures `Set-Cookie` headers across redirects, scopes them to matching session hosts,
     *    prunes expired short-lived Akamai cookies (`hdntl` / `_alid_`), and merges active cookies
     *    case-insensitively with explicit M3U `Cookie` headers on every hop.
     * 3. On HTTP 401/403 from a matching media host, runs coalesced CDN re-probe + M3U refresh
     *    and transparently retries the request once so playback continues uninterrupted.
     */
    fun buildStreamOkHttpClient(
        baseClient: OkHttpClient,
        session: StreamSessionState,
        propagateAuthQuery: Boolean,
        userAgent: String = DEFAULT_EXOPLAYER_UA
    ): OkHttpClient {
        val builder = baseClient.newBuilder()

        if (propagateAuthQuery) {
            builder.addInterceptor(Interceptor { chain ->
                val origReq = chain.request()
                val reqHost = origReq.url.host

                fun applySessionToRequest(baseReq: Request, forceReplaceAuth: Boolean, forceCookieMirror: Boolean): Request {
                    var req = baseReq
                    val curAuthQ = if (forceCookieMirror) {
                        mergeAuthQueryStrings(
                            extractAuthQueryFromHeaders(session.streamHeaders),
                            session.runtimeAuthQuery.get(),
                            overrideExisting = true
                        )
                    } else {
                        session.runtimeAuthQuery.get()
                    }
                    if (curAuthQ.isNotBlank() && session.isHostMatchingSession(req.url.host)) {
                        val origUrl = req.url.toString()
                        val updatedUrl = if (forceReplaceAuth || session.hasRefreshedAuthQuery.get()) {
                            replaceAuthQueryInUrl(origUrl, curAuthQ)
                        } else {
                            appendAuthQueryIfMissing(origUrl, curAuthQ)
                        }
                        if (updatedUrl != origUrl) {
                            val parsed = updatedUrl.toHttpUrlOrNull()
                            if (parsed != null) {
                                req = req.newBuilder().url(parsed).build()
                            }
                        }
                    }
                    // Ensure refreshed cookies replace any stale defaultRequestProperties Cookie on this hop
                    val activeCarried = session.getActiveCarriedCookies()
                    if (activeCarried.isNotBlank() && session.isHostMatchingSession(req.url.host)) {
                        val explicit = req.header("Cookie").orEmpty()
                        val merged = mergeCookieStrings(explicit, activeCarried)
                        if (merged.isNotBlank() && merged != explicit) {
                            req = req.newBuilder().header("Cookie", merged).build()
                        }
                    }
                    return req
                }

                val firstReq = applySessionToRequest(origReq, forceReplaceAuth = false, forceCookieMirror = false)
                var resp = chain.proceed(firstReq)

                // Walk redirect chain + final URL to capture fresh CDN auth tokens & final host
                fun ingestRedirectChain(response: okhttp3.Response) {
                    var cursor: okhttp3.Response? = response
                    while (cursor != null) {
                        session.updateFinalHost(cursor.request.url.host)
                        val hopAuth = extractAuthQueryFromUrl(cursor.request.url.toString())
                        if (hopAuth.isNotBlank()) {
                            session.mergeAuthQuery(hopAuth, overrideExisting = true)
                        }
                        val loc = cursor.header("Location")
                        if (!loc.isNullOrBlank()) {
                            val resolvedLoc = cursor.request.url.resolve(loc)?.toString() ?: loc
                            resolvedLoc.toHttpUrlOrNull()?.host?.let { session.updateFinalHost(it) }
                            val locAuth = extractAuthQueryFromUrl(resolvedLoc)
                            if (locAuth.isNotBlank()) {
                                session.mergeAuthQuery(locAuth, overrideExisting = true)
                            }
                        }
                        cursor = cursor.priorResponse
                    }
                }

                ingestRedirectChain(resp)

                // Seamless coalesced HTTP 401/403 recovery (CDN re-probe + M3U playlist refresh + optional cookie->query fallback)
                if ((resp.code == 401 || resp.code == 403) && session.isHostMatchingSession(reqHost)) {
                    val effectiveUa = origReq.header("User-Agent").orEmpty().ifBlank { userAgent }
                    val refreshed = session.coalescedRefresh("http_${resp.code}", baseClient, effectiveUa)
                    if (refreshed != null) {
                        runCatching { resp.close() }
                        val retryReq = applySessionToRequest(origReq, forceReplaceAuth = true, forceCookieMirror = false)
                        resp = chain.proceed(retryReq)
                        ingestRedirectChain(resp)
                    } else if (session.isCookieOnlyInitially &&
                        session.cookieMirroredToQuery.compareAndSet(false, true)
                    ) {
                        val headerAuth = extractAuthQueryFromHeaders(session.streamHeaders)
                        if (headerAuth.isNotBlank()) {
                            runCatching { resp.close() }
                            val mirroredReq = applySessionToRequest(origReq, forceReplaceAuth = false, forceCookieMirror = true)
                            val mirroredResp = chain.proceed(mirroredReq)
                            if (mirroredResp.isSuccessful) {
                                session.mergeAuthQuery(headerAuth, overrideExisting = false)
                            }
                            resp = mirroredResp
                            ingestRedirectChain(resp)
                        }
                    }
                }

                normalizeHlsManifestResponseIfNeeded(resp)
            })
        }

        // Network interceptor runs on EVERY HTTP hop (including redirect hops) for host-scoped cookie carry
        builder.addNetworkInterceptor(Interceptor { chain ->
            val req = chain.request()
            val matchesHost = session.isHostMatchingSession(req.url.host)
            val carried = if (matchesHost) session.getActiveCarriedCookies() else ""
            val hopReq = if (carried.isNotBlank()) {
                val explicit = req.header("Cookie").orEmpty()
                val mergedCookie = mergeCookieStrings(explicit, carried)
                if (mergedCookie.isNotBlank() && mergedCookie != explicit) {
                    req.newBuilder().header("Cookie", mergedCookie).build()
                } else {
                    req
                }
            } else {
                req
            }

            val resp = chain.proceed(hopReq)

            val setCookies = resp.headers("Set-Cookie")
            if (setCookies.isNotEmpty() && session.isHostMatchingSession(resp.request.url.host)) {
                val pairs = extractSetCookiePairs(setCookies)
                if (pairs.isNotBlank()) {
                    session.mergeCarriedCookies(pairs, setCookieHeaders = setCookies)
                }
            }
            if (propagateAuthQuery && resp.isRedirect) {
                val loc = resp.header("Location")
                if (!loc.isNullOrBlank()) {
                    val resolvedLoc = resp.request.url.resolve(loc)?.toString() ?: loc
                    resolvedLoc.toHttpUrlOrNull()?.host?.let { session.updateFinalHost(it) }
                    val locAuth = extractAuthQueryFromUrl(resolvedLoc)
                    if (locAuth.isNotBlank()) {
                        session.mergeAuthQuery(locAuth, overrideExisting = true)
                    }
                }
            }
            resp
        })

        return builder.build()
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Media3 MediaSourceFactory & DRM Session Manager Wiring
    // ──────────────────────────────────────────────────────────────────────────

    fun isSchemeSupportedOnDevice(scheme: DrmScheme): Boolean {
        val uuid = schemeToUuid(scheme) ?: return true
        return runCatching { MediaDrm.isCryptoSchemeSupported(uuid) }.getOrDefault(false)
    }

    /**
     * Quotes unquoted `URI=key0.bin` attributes on `#EXT-X-KEY` / `#EXT-X-MAP` lines in HLS playlists
     * (e.g. Google's sintel-fmp4-aes or legacy IPTV servers) so Media3's strict HlsPlaylistParser succeeds.
     */
    fun sanitizeHlsManifestText(rawM3u8: String): String {
        if (!rawM3u8.contains("#EXT-X-KEY:", ignoreCase = true) &&
            !rawM3u8.contains("#EXT-X-MAP:", ignoreCase = true)
        ) {
            return rawM3u8
        }
        return rawM3u8.lines().joinToString("\n") { line ->
            if (line.startsWith("#EXT-X-KEY:", ignoreCase = true) ||
                line.startsWith("#EXT-X-MAP:", ignoreCase = true)
            ) {
                HLS_UNQUOTED_URI_REGEX.replace(line, """$1URI="$2"""")
            } else {
                line
            }
        }
    }

    private fun normalizeHlsManifestResponseIfNeeded(resp: okhttp3.Response): okhttp3.Response {
        if (!resp.isSuccessful) return resp
        val urlPath = resp.request.url.encodedPath.lowercase()
        val ct = resp.header("Content-Type").orEmpty().lowercase()
        val isHls = urlPath.endsWith(".m3u8") || urlPath.endsWith(".m3u") ||
            ct.contains("mpegurl") || ct.contains("x-mpegurl")
        if (!isHls) return resp
        val body = resp.body ?: return resp
        val maxBytes = 2L * 1024L * 1024L
        val cl = body.contentLength()
        if (cl >= maxBytes) return resp
        val peeked = runCatching { resp.peekBody(maxBytes) }.getOrNull() ?: return resp
        val peekedLen = peeked.contentLength()
        if (peekedLen < 0L || peekedLen >= maxBytes) {
            runCatching { peeked.close() }
            return resp
        }
        val rawText = runCatching { peeked.use { it.string() } }.getOrNull() ?: return resp
        val sanitized = sanitizeHlsManifestText(rawText)
        if (sanitized == rawText) return resp
        val mediaType = body.contentType()
            ?: "application/vnd.apple.mpegurl".toMediaTypeOrNull()
            ?: "application/octet-stream".toMediaType()
        runCatching { body.close() }
        return resp.newBuilder()
            .body(okhttp3.ResponseBody.Companion.run { sanitized.toResponseBody(mediaType) })
            .removeHeader("Content-Length")
            .build()
    }

    fun schemeToUuid(scheme: DrmScheme): UUID? = when (scheme) {
        DrmScheme.WIDEVINE -> C.WIDEVINE_UUID
        DrmScheme.PLAYREADY -> C.PLAYREADY_UUID
        DrmScheme.CLEARKEY -> C.CLEARKEY_UUID
        DrmScheme.NONE -> null
    }

    fun decodeServerCertificateBytes(rawCert: String?): ByteArray? {
        val cleaned = rawCert?.trim()?.trim('"', '\'').orEmpty()
        if (cleaned.isEmpty()) return null
        var std = cleaned.replace('-', '+').replace('_', '/')
        while (std.length % 4 != 0) std += '='
        val bytes = runCatching { Base64.decode(std, Base64.DEFAULT) }.getOrNull() ?: return null
        return bytes.takeIf { it.isNotEmpty() }
    }

    fun buildMediaSourceFactory(
        context: Context,
        okHttpClient: OkHttpClient,
        stream: StreamItemEntity,
        defaultUserAgent: String = "VortixTV-Android/2.0 (ExoPlayer/Media3)",
        resolvedUrl: String = stream.streamUrl,
        credentialRefresher: ((reason: String) -> RefreshedStreamCredentials?)? = null,
        onSessionCreated: ((StreamSessionState) -> Unit)? = null
    ): MediaSource.Factory {
        val effectiveUrl = resolvedUrl.ifBlank { stream.streamUrl }
        val httpHeaders = mergeHeadersCI(parseJsonMap(stream.httpHeadersJson), null)
        val initialCookieHeader = httpHeaders.entries
            .firstOrNull { it.key.equals("Cookie", ignoreCase = true) }?.value.orEmpty()
        // Keep URL clean on attempt #1 when auth lives solely in `#EXTHTTP` Cookie (e.g. JioTV+ BTS
        // `jiotvpllive.cdn.jio.com`), sending native HTTP Cookie headers without mutating the URL.
        // URL-originated auth query params (e.g. SonyLiv `?hdnea=...`) still propagate natively.
        val initialUrlAuthQuery = extractAuthQueryFromUrl(effectiveUrl)
        val isCookieOnlyInitially = initialUrlAuthQuery.isBlank() &&
            extractAuthQueryFromHeaders(httpHeaders).isNotBlank()

        val sessionState = StreamSessionState(
            initialAuthQuery = initialUrlAuthQuery,
            initialCookies = initialCookieHeader,
            entryUrl = effectiveUrl,
            streamHeaders = httpHeaders,
            isCookieOnlyInitially = isCookieOnlyInitially,
            credentialRefresher = credentialRefresher
        )
        onSessionCreated?.invoke(sessionState)

        val mediaUa = httpHeaders.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
            ?: defaultUserAgent
        val mediaHttpClient = buildStreamOkHttpClient(
            baseClient = okHttpClient,
            session = sessionState,
            propagateAuthQuery = true,
            userAgent = mediaUa
        )

        val mediaNonUaHeaders = httpHeaders.filterKeys { !it.equals("User-Agent", ignoreCase = true) }

        val okHttpFactory = OkHttpDataSource.Factory(mediaHttpClient).apply {
            setUserAgent(mediaUa)
            if (mediaNonUaHeaders.isNotEmpty()) {
                setDefaultRequestProperties(mediaNonUaHeaders)
            }
        }
        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val drmUuid = schemeToUuid(stream.drmScheme)
        if (drmUuid != null) {
            val isInlineDummyClearKey = drmUuid == C.CLEARKEY_UUID &&
                stream.drmClearKeyJson.isNotBlank() &&
                isDummyClearKeyPayload(stream.drmClearKeyJson)

            if (!isInlineDummyClearKey) {
                val explicitDrmHeaders = parseJsonMap(stream.drmHeadersJson)
                val drmHttpClient = buildStreamOkHttpClient(
                    baseClient = okHttpClient,
                    session = sessionState,
                    propagateAuthQuery = false,
                    userAgent = mediaUa
                )
                val provider = DrmSessionManagerProvider {
                    buildDrmSessionManager(
                        uuid = drmUuid,
                        licenseUri = stream.drmLicenseUri,
                        clearKeyRaw = stream.drmClearKeyJson,
                        streamHeaders = httpHeaders,
                        explicitDrmHeaders = explicitDrmHeaders,
                        drmCustomData = stream.drmCustomData,
                        drmServerCert = stream.drmServerCert,
                        multiSession = stream.drmMultiSession,
                        drmOkHttpClient = drmHttpClient,
                        defaultUserAgent = defaultUserAgent
                    )
                }
                mediaSourceFactory.setDrmSessionManagerProvider(provider)
            }
        }

        return mediaSourceFactory
    }

    private fun buildDrmSessionManager(
        uuid: UUID,
        licenseUri: String,
        clearKeyRaw: String,
        streamHeaders: Map<String, String>,
        explicitDrmHeaders: Map<String, String>,
        drmCustomData: String,
        drmServerCert: String,
        multiSession: Boolean,
        drmOkHttpClient: OkHttpClient,
        defaultUserAgent: String
    ): DrmSessionManager {
        // 1. Inline ClearKey via LocalMediaDrmCallback (do NOT force DRM sessions on clear content,
        //    so clear HLS streams tagged with unused ClearKey props play cleanly without CDM stalls)
        if (uuid == C.CLEARKEY_UUID && clearKeyRaw.isNotBlank()) {
            val jwkJson = buildClearKeyJwkJson(clearKeyRaw)
            if (jwkJson.isNotBlank()) {
                val callback = LocalMediaDrmCallback(jwkJson.toByteArray(Charsets.UTF_8))
                return DefaultDrmSessionManager.Builder()
                    .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
                    .setMultiSession(multiSession)
                    .build(callback)
            }
        }

        // Merge stream headers (Cookie, Referer, Origin, User-Agent) as base, with explicit DRM headers winning CI
        val effectiveDrmHeaders = mergeHeadersCI(streamHeaders, explicitDrmHeaders)
        if (drmCustomData.isNotBlank() &&
            effectiveDrmHeaders.keys.none { it.equals("X-Custom-Data", ignoreCase = true) }
        ) {
            effectiveDrmHeaders["X-Custom-Data"] = drmCustomData.trim()
        }

        val explicitUa = effectiveDrmHeaders.entries
            .firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value

        // 2. Remote ClearKey License Server: custom callback with POST->GET fallback + wrapped/plain normalization
        if (uuid == C.CLEARKEY_UUID && licenseUri.isNotBlank()) {
            val clearKeyUa = explicitUa ?: DEFAULT_EXOPLAYER_UA
            val clearKeyHeaders = LinkedHashMap<String, String>()
            effectiveDrmHeaders.forEach { (k, v) ->
                if (!k.equals("User-Agent", ignoreCase = true)) {
                    clearKeyHeaders[k] = v
                }
            }
            val callback = VortixClearKeyDrmCallback(
                defaultLicenseUrl = licenseUri,
                okHttpClient = drmOkHttpClient,
                headers = clearKeyHeaders,
                userAgent = clearKeyUa
            )
            return DefaultDrmSessionManager.Builder()
                .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
                .setMultiSession(multiSession)
                .build(callback)
        }

        // 3. Widevine & PlayReady via native Media3 HttpMediaDrmCallback
        val drmUa = explicitUa ?: defaultUserAgent
        val drmHttpDataSourceFactory = OkHttpDataSource.Factory(drmOkHttpClient).apply {
            setUserAgent(drmUa)
        }
        val httpCallback = HttpMediaDrmCallback(licenseUri, licenseUri.isNotBlank(), drmHttpDataSourceFactory).apply {
            effectiveDrmHeaders.forEach { (k, v) ->
                val low = k.lowercase()
                if (low == "user-agent") return@forEach
                // Preserve Media3's default Content-Type / SOAPAction unless explicitly overridden in drmHeaders
                if ((low == "content-type" || low == "soapaction") &&
                    explicitDrmHeaders.keys.none { it.equals(k, ignoreCase = true) }
                ) {
                    return@forEach
                }
                setKeyRequestProperty(k, v)
            }
        }

        val certBytes = if (uuid == C.WIDEVINE_UUID) decodeServerCertificateBytes(drmServerCert) else null
        val mediaDrmProvider = if (certBytes != null) {
            ExoMediaDrm.Provider { reqUuid ->
                val drm = FrameworkMediaDrm.DEFAULT_PROVIDER.acquireExoMediaDrm(reqUuid)
                if (reqUuid == C.WIDEVINE_UUID) {
                    runCatching { drm.setPropertyByteArray("serviceCertificate", certBytes) }
                }
                drm
            }
        } else {
            FrameworkMediaDrm.DEFAULT_PROVIDER
        }

        return DefaultDrmSessionManager.Builder()
            .setUuidAndExoMediaDrmProvider(uuid, mediaDrmProvider)
            .setMultiSession(multiSession)
            .setUseDrmSessionsForClearContent(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_AUDIO)
            .build(httpCallback)
    }

    fun extractFailoverCandidates(primary: StreamItemEntity): List<StreamItemEntity> {
        val list = ArrayList<StreamItemEntity>()
        list.add(primary)
        if (primary.backupLinksJson.isBlank()) return list
        runCatching {
            val arr = JSONArray(primary.backupLinksJson)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val url = o.optString("streamUrl")
                if (url.isNotBlank()) {
                    list.add(
                        primary.copy(
                            streamUrl = url,
                            drmScheme = runCatching { DrmScheme.valueOf(o.optString("drmScheme")) }.getOrDefault(DrmScheme.NONE),
                            drmLicenseUri = o.optString("drmLicenseUri", ""),
                            drmClearKeyJson = o.optString("drmClearKeyJson", ""),
                            drmHeadersJson = o.optString("drmHeadersJson", ""),
                            drmCustomData = o.optString("drmCustomData", ""),
                            drmServerCert = o.optString("drmServerCert", ""),
                            httpHeadersJson = o.optString("httpHeadersJson", ""),
                            containerExt = o.optString("containerExt", primary.containerExt)
                        )
                    )
                }
            }
        }
        return list
    }

    fun buildMediaItem(
        stream: StreamItemEntity,
        resolvedUrl: String,
        localSubtitleUri: Uri? = null
    ): MediaItem {
        val builder = MediaItem.Builder()
            .setUri(Uri.parse(resolvedUrl))
            .setMediaId(stream.id.toString())

        val mimeType = inferMimeType(resolvedUrl, stream.containerExt)
        if (mimeType != null) {
            builder.setMimeType(mimeType)
        }

        val uuid = schemeToUuid(stream.drmScheme)
        if (uuid != null && stream.drmLicenseUri.isNotBlank() && stream.drmClearKeyJson.isBlank()) {
            val drmConfigBuilder = MediaItem.DrmConfiguration.Builder(uuid)
                .setLicenseUri(stream.drmLicenseUri)
                .setForceDefaultLicenseUri(true)
                .setMultiSession(stream.drmMultiSession)
            if (uuid != C.CLEARKEY_UUID) {
                drmConfigBuilder.setForceSessionsForAudioAndVideoTracks(true)
            }
            val drmHeaders = mergeHeadersCI(
                parseJsonMap(stream.httpHeadersJson),
                parseJsonMap(stream.drmHeadersJson)
            )
            if (stream.drmCustomData.isNotBlank() &&
                drmHeaders.keys.none { it.equals("X-Custom-Data", ignoreCase = true) }
            ) {
                drmHeaders["X-Custom-Data"] = stream.drmCustomData.trim()
            }
            if (drmHeaders.isNotEmpty()) {
                drmConfigBuilder.setLicenseRequestHeaders(drmHeaders)
            }
            builder.setDrmConfiguration(drmConfigBuilder.build())
        }

        if (localSubtitleUri != null) {
            val subMime = inferSubtitleMimeType(localSubtitleUri.toString())
            val subConfig = MediaItem.SubtitleConfiguration.Builder(localSubtitleUri)
                .setMimeType(subMime)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .setLabel("Local Subtitle")
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }

        return builder.build()
    }

    fun inferSubtitleMimeType(uriString: String): String {
        val lower = uriString.substringBefore('?').lowercase()
        return when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            lower.endsWith(".ttml") || lower.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    fun inferMimeType(url: String, containerExt: String): String? {
        val lower = url.substringBefore('?').lowercase()
        val queryLower = url.substringAfter('?', "").lowercase()
        val ext = containerExt.lowercase()
        return when {
            lower.endsWith(".mpd") || ext == "mpd" || ext == "dash" ||
                Regex("(?:^|&)(?:output|type|extension|format)=mpd(?:&|$)").containsMatchIn(queryLower) ->
                MimeTypes.APPLICATION_MPD
            lower.endsWith(".m3u8") || ext == "m3u8" || ext == "hls" ||
                Regex("(?:^|&)(?:output|type|extension|format)=m3u8(?:&|$)").containsMatchIn(queryLower) ->
                MimeTypes.APPLICATION_M3U8
            lower.endsWith(".ism") || lower.endsWith(".ism/manifest") || ext == "ism" ->
                MimeTypes.APPLICATION_SS
            lower.startsWith("rtsp://") || ext == "rtsp" ->
                MimeTypes.APPLICATION_RTSP
            else -> null
        }
    }

    fun detectDeviceDrmCapabilities(): DeviceDrmCapabilities {
        val supportedUuids: Set<UUID>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { MediaDrm.getSupportedCryptoSchemes().toSet() }.getOrNull()
        } else {
            null
        }

        val wvSupported = supportedUuids?.contains(C.WIDEVINE_UUID)
            ?: runCatching { MediaDrm.isCryptoSchemeSupported(C.WIDEVINE_UUID) }.getOrDefault(false)
        val prSupported = supportedUuids?.contains(C.PLAYREADY_UUID)
            ?: runCatching { MediaDrm.isCryptoSchemeSupported(C.PLAYREADY_UUID) }.getOrDefault(false)
        val ckSupported = supportedUuids?.contains(C.CLEARKEY_UUID)
            ?: runCatching { MediaDrm.isCryptoSchemeSupported(C.CLEARKEY_UUID) }.getOrDefault(false)

        val wvLevel = if (wvSupported) {
            runCatching {
                val drm = MediaDrm(C.WIDEVINE_UUID)
                try {
                    drm.getPropertyString("securityLevel")
                } finally {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        drm.close()
                    } else {
                        @Suppress("DEPRECATION")
                        drm.release()
                    }
                }
            }.getOrDefault("L3")
        } else {
            "Unavailable"
        }

        return DeviceDrmCapabilities(
            widevineSupported = wvSupported,
            widevineSecurityLevel = wvLevel,
            playReadySupported = prSupported,
            clearKeySupported = ckSupported,
            isProbed = true
        )
    }

    internal val CLEARKEY_RETRY_CODES = CLEARKEY_GET_RETRY_STATUSES
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private val HLS_UNQUOTED_URI_REGEX = Regex("""([,:])URI=([^",\s\r\n]+)""", RegexOption.IGNORE_CASE)
    private val TOKEN_EXP_REGEX = Regex(
        """(?:^|[;&~?=]|%7e|%3d)exp(?:=|%3d)(\d{9,11})(?=$|[;&~,\s]|%7e|%26)""",
        RegexOption.IGNORE_CASE
    )
    private val CF_EXPIRES_REGEX = Regex(
        """(?:^|[;&?])(?:expires|CloudFront-Expires)=(\d{9,11})(?=$|[;&\s])""",
        RegexOption.IGNORE_CASE
    )
    private val COOKIE_MAX_AGE_REGEX = Regex(""";\s*max-age\s*=\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val COOKIE_EXPIRES_REGEX = Regex(""";\s*expires\s*=\s*([^;]+)""", RegexOption.IGNORE_CASE)
    private val AKAMAI_PATH_HDNTL_REGEX = Regex("""/hdntl=[^/?#]+/""", RegexOption.IGNORE_CASE)

    private fun parseHttpDateEpochSec(rawDate: String): Long? {
        val patterns = arrayOf(
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "EEE, dd-MMM-yyyy HH:mm:ss zzz",
            "EEE, dd MMM yy HH:mm:ss zzz"
        )
        for (pat in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pat, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("GMT")
                }.parse(rawDate)
            }.getOrNull()
            if (parsed != null) return parsed.time / 1000L
        }
        return null
    }
}

/**
 * Native Media3 ClearKey [MediaDrmCallback] backed directly by OkHttp (no local proxy):
 * - Sends W3C ClearKey JSON challenge via POST with custom headers & default ExoPlayer UA
 * - Automatically retries with HTTP GET on 400/403/404/405/406/501 (or non-key POST responses)
 *   for GET-only ClearKey workers (PlayIndia, JioTV, Cloudflare Workers, CWIP)
 * - Normalizes wrapped JSON (`{"base64":{"keys":[...]}}`), flat hex maps, and plain-text `KID:KEY`
 *   responses into strict W3C ClearKey JSON for Android's ClearKey CDM.
 */
@OptIn(UnstableApi::class)
class VortixClearKeyDrmCallback(
    private val defaultLicenseUrl: String,
    private val okHttpClient: OkHttpClient,
    private val headers: Map<String, String> = emptyMap(),
    private val userAgent: String = VortixDrmEngine.DEFAULT_EXOPLAYER_UA
) : MediaDrmCallback {

    override fun executeProvisionRequest(uuid: UUID, request: ExoMediaDrm.ProvisionRequest): ByteArray {
        val sep = if (request.defaultUrl.contains("?")) "&" else "?"
        val url = "${request.defaultUrl}${sep}signedRequest=${String(request.data, Charsets.UTF_8)}"
        val req = Request.Builder()
            .url(url)
            .post(ByteArray(0).toRequestBody(null))
            .header("User-Agent", userAgent)
            .build()
        return try {
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Provision HTTP ${resp.code}")
                }
                resp.body?.bytes() ?: ByteArray(0)
            }
        } catch (e: Exception) {
            val uri = Uri.parse(url)
            throw MediaDrmCallbackException(DataSpec(uri), uri, emptyMap(), 0L, e)
        }
    }

    override fun executeKeyRequest(uuid: UUID, request: ExoMediaDrm.KeyRequest): ByteArray {
        val targetUrl = defaultLicenseUrl.ifBlank { request.licenseServerUrl }
        if (targetUrl.isBlank()) {
            throw MediaDrmCallbackException(
                DataSpec(Uri.EMPTY),
                Uri.EMPTY,
                emptyMap(),
                0L,
                IllegalStateException("Missing ClearKey license URL")
            )
        }
        val uri = Uri.parse(targetUrl)
        val dataSpec = DataSpec(uri)

        fun buildRequest(method: String): Request {
            val b = Request.Builder().url(targetUrl)
            b.header("User-Agent", userAgent)
            for ((k, v) in headers) {
                val low = k.lowercase()
                if (low == "user-agent") continue
                if (method == "GET" && low == "content-type") continue
                b.header(k, v)
            }
            if (method == "POST") {
                val explicitCt = headers.entries
                    .firstOrNull { it.key.equals("Content-Type", ignoreCase = true) }?.value
                    ?: "application/json"
                val mediaType = explicitCt.toMediaTypeOrNull() ?: "application/octet-stream".toMediaType()
                b.post(request.data.toRequestBody(mediaType))
            } else {
                b.get()
            }
            return b.build()
        }

        var postStatus = 0
        var postBytes: ByteArray? = null
        var postHeaders: Map<String, List<String>> = emptyMap()
        var postFinalUri: Uri = uri
        var lastError: Throwable? = null

        try {
            okHttpClient.newCall(buildRequest("POST")).execute().use { resp ->
                postStatus = resp.code
                postFinalUri = Uri.parse(resp.request.url.toString())
                postHeaders = resp.headers.toMultimap()
                val raw = resp.body?.bytes() ?: ByteArray(0)
                if (resp.isSuccessful) {
                    if (raw.size in 1..65536) {
                        val txt = raw.toString(Charsets.UTF_8)
                        val normalized = VortixDrmEngine.normalizeClearKeyLicenseJson(txt)
                        if (normalized != null) {
                            return normalized.toByteArray(Charsets.UTF_8)
                        }
                        if (VortixDrmEngine.isDummyClearKeyPayload(txt)) {
                            lastError = IOException("Dummy ClearKey placeholder returned by license server")
                        } else {
                            postBytes = raw
                        }
                    } else {
                        postBytes = raw
                    }
                }
            }
        } catch (e: Exception) {
            lastError = e
        }

        // Fallback to HTTP GET if POST returned a GET-only error code OR a 200 payload that didn't parse as ClearKey
        val shouldTryGet = postStatus in VortixDrmEngine.CLEARKEY_RETRY_CODES ||
            (postStatus in 200..299 && postBytes != null) ||
            postStatus == 0

        if (shouldTryGet) {
            try {
                okHttpClient.newCall(buildRequest("GET")).execute().use { getResp ->
                    if (getResp.isSuccessful) {
                        val getRaw = getResp.body?.bytes() ?: ByteArray(0)
                        if (getRaw.size in 1..65536) {
                            val txt = getRaw.toString(Charsets.UTF_8)
                            val normalized = VortixDrmEngine.normalizeClearKeyLicenseJson(txt)
                            if (normalized != null) {
                                return normalized.toByteArray(Charsets.UTF_8)
                            }
                            if (VortixDrmEngine.isDummyClearKeyPayload(txt)) {
                                lastError = IOException("Dummy ClearKey placeholder returned by license server")
                                return@use
                            }
                        }
                        if (postBytes == null && getRaw.isNotEmpty()) {
                            return getRaw
                        }
                    } else if (postBytes == null) {
                        lastError = IOException("ClearKey GET HTTP ${getResp.code}")
                    }
                }
            } catch (e: Exception) {
                if (lastError == null) lastError = e
            }
        }

        val fallbackPost = postBytes
        if (fallbackPost != null && postStatus in 200..299) {
            return fallbackPost
        }

        throw MediaDrmCallbackException(
            dataSpec,
            postFinalUri,
            postHeaders,
            0L,
            lastError ?: IOException("ClearKey license HTTP $postStatus")
        )
    }
}
