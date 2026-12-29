package com.example.data.parser

import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.DrmScheme
import com.example.data.model.StreamItemEntity
import com.example.player.VortixDrmEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URI
import java.net.URLDecoder

data class M3uParseResult(
    val detectedEpgUrl: String,
    val categories: List<CategoryEntity>,
    val items: List<StreamItemEntity>,
    val detectedEpgUrls: List<String> = if (detectedEpgUrl.isNotBlank()) listOf(detectedEpgUrl) else emptyList()
)

data class PipeHeaderParseResult(
    val url: String,
    val headers: LinkedHashMap<String, String>,
    val userAgent: String = "",
    val inlineDrmScheme: DrmScheme = DrmScheme.NONE,
    val inlineDrmLicense: String = ""
)

object M3uPlaylistParser {

    // Supports double-quoted, single-quoted, and unquoted M3U attributes
    private val attrRegex = Regex("""([a-zA-Z0-9_.-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s,]+))""")
    private val headerAttrRegex = Regex("""([a-zA-Z0-9_.-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s]+))""")
    private val hlsAttrRegex = Regex("""([A-Z0-9-]+)=("([^"]*)"|([^,\s]*))""", RegexOption.IGNORE_CASE)

    private val encodedPipeHeaderRegex = Regex(
        """^(?:http-)?(?:user-agent|referer|referrer|origin|cookie|authorization|accept|accept-language|content-type|soapaction|drmscheme|drmlicense|x-[a-z0-9_-]+|edge-[a-z0-9_-]+|sec-[a-z0-9_-]+)\s*[:=]""",
        RegexOption.IGNORE_CASE
    )
    private val ampHeaderKeyRegex = Regex("""&([A-Za-z][A-Za-z0-9_-]{1,32})\s*=""")
    private val outerEncodedCookieRegex = Regex("""^[^=;\s]+%3d""", RegexOption.IGNORE_CASE)
    private val kodiPlaceholderRegex = Regex("""^[rRbB](?:\{SSM\})?$""")
    private val commentedStreamUrlRegex = Regex("""^#\s*(?:https?|rtmps?|rtsp|mms[ht]?|udp|rtp)://""", RegexOption.IGNORE_CASE)
    private val bareTvgRegex = Regex("""^#?(?:url-tvg|x-tvg-url|tvg-url|epg-url|url-epg|x-epg-url)\s*[:=]""", RegexOption.IGNORE_CASE)
    private val bareTvgStripRegex = Regex("""^#?[^:=]+[:=]""", RegexOption.IGNORE_CASE)
    private val liveExtRegex = Regex("""\.(?:mpd|m3u8|ts)(?:$|\?)""", RegexOption.IGNORE_CASE)
    private val movieUrlRegex = Regex("""/(?:movie|vod)/""", RegexOption.IGNORE_CASE)
    private val seriesUrlRegex = Regex("""/series/""", RegexOption.IGNORE_CASE)
    private val videoFileRegex = Regex("""\.(?:mp4|mkv|avi|mov|wmv|m4v|flv)(?:$|\?)""", RegexOption.IGNORE_CASE)
    private val vodGroupRegex = Regex("""\bvod\b""", RegexOption.IGNORE_CASE)
    private val moviesGroupRegex = Regex("""\b(?:movies?|cinema|films?)\b""", RegexOption.IGNORE_CASE)
    private val seriesGroupRegex = Regex("""\b(?:series|tv\s*shows?|episodes?)\b""", RegexOption.IGNORE_CASE)
    private val epgAttrKeys = listOf("url-tvg", "x-tvg-url", "tvg-url", "epg-url", "url-epg", "x-epg-url")

    private class PendingDrmState {
        var drmScheme: DrmScheme = DrmScheme.NONE
        var drmLicenseUri: String = ""
        var clearKeyRaw: String = ""
        var drmCustomData: String = ""
        var drmServerCert: String = ""
        var manifestType: String = ""
        var multiSession: Boolean = true
        val drmHeaders = LinkedHashMap<String, String>()
        val httpHeaders = LinkedHashMap<String, String>()

        fun reset() {
            drmScheme = DrmScheme.NONE
            drmLicenseUri = ""
            clearKeyRaw = ""
            drmCustomData = ""
            drmServerCert = ""
            manifestType = ""
            multiSession = true
            drmHeaders.clear()
            httpHeaders.clear()
        }
    }

    fun parse(
        inputStream: InputStream,
        providerId: Long,
        sourceUrl: String = "",
        onProgress: (Int) -> Unit = {}
    ): M3uParseResult {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 64 * 1024)
        val rawLines = ArrayList<String>(512)
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            rawLines.add(line!!)
        }
        return parseLines(rawLines, providerId, sourceUrl, onProgress)
    }

    private fun parseLines(
        rawLines: List<String>,
        providerId: Long,
        sourceUrl: String,
        onProgress: (Int) -> Unit
    ): M3uParseResult {
        val cleanSourceUrl = sourceUrl.trim()

        // Direct HLS Master / Media Manifest Detection (so pasting a raw .m3u8 URL creates playable Live streams)
        val hlsDetect = detectHlsStreamManifest(rawLines)
        if (hlsDetect.first) {
            return buildHlsManifestResult(rawLines, providerId, cleanSourceUrl, isMaster = hlsDetect.second)
        }

        val detectedEpgUrls = ArrayList<String>()
        val detectedEpgSeen = HashSet<String>()
        fun addEpgCandidates(rawSpec: String) {
            for (u in splitXmltvUrlList(rawSpec)) {
                if (detectedEpgSeen.add(u) && detectedEpgUrls.size < 6) {
                    detectedEpgUrls.add(u)
                }
            }
        }

        val categoryMap = LinkedHashMap<Pair<ContentType, String>, CategoryEntity>()
        val items = ArrayList<StreamItemEntity>(512)
        val dedupIndexMap = HashMap<String, Int>(512)

        var hasPendingInf = false
        var pendingTitle = ""
        var pendingGroup = "General"
        var currentExtGrp = ""
        var pendingTvgId = ""
        var pendingLogo = ""
        var pendingChno = 0
        var pendingIsRadio = false
        var pendingCatchup = ""
        var pendingCatchupDays = 0
        var pendingCatchupSource = ""

        val pendingDrm = PendingDrmState()

        fun resetPendingInf() {
            hasPendingInf = false
            pendingTitle = ""
            pendingGroup = "General"
            pendingTvgId = ""
            pendingLogo = ""
            pendingChno = 0
            pendingIsRadio = false
            pendingCatchup = ""
            pendingCatchupDays = 0
            pendingCatchupSource = ""
        }

        var sortOrder = 0
        val hasHttpSource = cleanSourceUrl.startsWith("http://", ignoreCase = true) ||
            cleanSourceUrl.startsWith("https://", ignoreCase = true)

        for (rawLine in rawLines) {
            val trimmed = rawLine.trimStart('\uFEFF').trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.startsWith("#")) {
                when {
                    // Commented-out stream URL: drop abandoned channel & DRM so keys never leak!
                    commentedStreamUrlRegex.containsMatchIn(trimmed) -> {
                        resetPendingInf()
                        pendingDrm.reset()
                    }

                    trimmed.startsWith("#EXTM3U", ignoreCase = true) -> {
                        // Multi-section concatenated playlists: prevent #EXTGRP or pending DRM bleed
                        currentExtGrp = ""
                        if (hasPendingInf) {
                            resetPendingInf()
                            pendingDrm.reset()
                        }
                        val attrs = parseHeaderAttributes(trimmed.substring(7))
                        for (k in epgAttrKeys) {
                            attrs[k]?.let { addEpgCandidates(it) }
                        }
                    }

                    trimmed.startsWith("#EXT-X-TVG-URL:", ignoreCase = true) -> {
                        addEpgCandidates(trimmed.substring(15))
                    }

                    bareTvgRegex.containsMatchIn(trimmed) -> {
                        addEpgCandidates(trimmed.replace(bareTvgStripRegex, ""))
                    }

                    trimmed.startsWith("#EXTINF:", ignoreCase = true) -> {
                        // If a previous #EXTINF had no stream URL (abandoned/commented), drop its stale DRM/headers!
                        // Preserves #KODIPROP-before-#EXTINF when hasPendingInf is false.
                        if (hasPendingInf) {
                            pendingDrm.reset()
                        }
                        val commaIdx = findExtInfTitleComma(trimmed)
                        val attrPart = if (commaIdx >= 0) trimmed.substring(8, commaIdx) else trimmed.substring(8)
                        val rawTitle = if (commaIdx >= 0 && commaIdx + 1 < trimmed.length) {
                            trimmed.substring(commaIdx + 1).trim()
                        } else {
                            ""
                        }
                        val attrs = parseAttributes(attrPart)
                        pendingTitle = rawTitle.ifBlank {
                            attrs["tvg-name"].orEmpty().ifBlank { "Channel ${sortOrder + 1}" }
                        }
                        pendingTvgId = attrs["tvg-id"]
                            ?: attrs["channel-id"]
                            ?: attrs["epg-id"]
                            ?: ""
                        pendingLogo = attrs["tvg-logo"] ?: attrs["logo"] ?: ""
                        pendingGroup = attrs["group-title"].orEmpty().ifBlank { currentExtGrp.ifBlank { "General" } }
                        pendingChno = (attrs["tvg-chno"] ?: attrs["channel-number"])?.toIntOrNull() ?: 0
                        pendingIsRadio = attrs["radio"]?.equals("true", ignoreCase = true) == true
                        pendingCatchup = attrs["catchup"].orEmpty()
                        pendingCatchupDays = attrs["catchup-days"]?.toIntOrNull() ?: attrs["tvg-rec"]?.toIntOrNull() ?: 0
                        pendingCatchupSource = attrs["catchup-source"].orEmpty()

                        // Inline #EXTINF DRM & HTTP header attributes
                        val inlineDrmType = attrs["drm-type"]
                            ?: attrs["license-type"]
                            ?: attrs["inputstream.adaptive.license_type"]
                        if (!inlineDrmType.isNullOrBlank()) {
                            pendingDrm.drmScheme = parseDrmScheme(inlineDrmType)
                        }
                        val inlineLicKey = attrs["license-key"]
                            ?: attrs["drm-license-url"]
                            ?: attrs["clearkey"]
                            ?: attrs["inputstream.adaptive.license_key"]
                        if (!inlineLicKey.isNullOrBlank()) {
                            applyLicenseKeyToState(inlineLicKey, pendingDrm)
                        }
                        val inlineUa = attrs["http-user-agent"] ?: attrs["user-agent"]
                        if (!inlineUa.isNullOrBlank()) {
                            putHeaderCI(pendingDrm.httpHeaders, "User-Agent", inlineUa)
                        }
                        val inlineRef = attrs["http-referrer"] ?: attrs["http-referer"]
                        if (!inlineRef.isNullOrBlank()) {
                            putHeaderCI(pendingDrm.httpHeaders, "Referer", inlineRef)
                        }
                        hasPendingInf = true
                    }

                    trimmed.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = trimmed.substringAfter(":").trim()
                        if (grp.isNotEmpty()) {
                            currentExtGrp = grp
                            if (hasPendingInf && (pendingGroup.isBlank() || pendingGroup == "General")) {
                                pendingGroup = grp
                            }
                        }
                    }

                    trimmed.startsWith("#KODIPROP:", ignoreCase = true) -> {
                        val body = trimmed.substringAfter(":").trim()
                        val eqIdx = body.indexOf('=')
                        if (eqIdx > 0) {
                            val key = body.substring(0, eqIdx).trim().lowercase()
                            val value = body.substring(eqIdx + 1).trim()
                            when {
                                key.contains("manifest_type") -> {
                                    pendingDrm.manifestType = normalizeManifestType(value)
                                }
                                key.contains("drm_legacy") -> {
                                    val pipeIdx = value.indexOf('|')
                                    if (pipeIdx > 0) {
                                        val schemePart = value.substring(0, pipeIdx).trim()
                                        val keyPart = value.substring(pipeIdx + 1).trim()
                                        pendingDrm.drmScheme = parseDrmScheme(schemePart)
                                        applyLicenseKeyToState(keyPart, pendingDrm)
                                    } else {
                                        pendingDrm.drmScheme = parseDrmScheme(value)
                                    }
                                }
                                key.contains("license_type") -> {
                                    pendingDrm.drmScheme = parseDrmScheme(value)
                                }
                                key.contains("license_key") -> {
                                    applyLicenseKeyToState(value, pendingDrm)
                                }
                                key.contains("license_headers") -> {
                                    val parsed = splitM3uPipeHeaders("http://x|$value")
                                    mergeHeadersIntoCI(pendingDrm.drmHeaders, parsed.headers)
                                }
                                key.contains("stream_headers") || key.contains("manifest_headers") -> {
                                    val parsed = splitM3uPipeHeaders("http://x|$value")
                                    mergeHeadersIntoCI(pendingDrm.httpHeaders, parsed.headers)
                                }
                                key.contains("server_certificate") -> {
                                    pendingDrm.drmServerCert = value
                                }
                                key.contains("license_data") -> {
                                    pendingDrm.drmCustomData = value
                                }
                                key.contains("license_flags") && value.contains("persistent", ignoreCase = true) -> {
                                    pendingDrm.multiSession = true
                                }
                                key == "http-cookie" || key == "cookie" -> {
                                    // Preserve existing percent-encoded Cookie (e.g. from #EXTHTTP acl=%2f*)
                                    val prevCk = getHeaderCI(pendingDrm.httpHeaders, "Cookie")
                                    if (prevCk.isEmpty() || (!prevCk.contains('%') && value.contains('%'))) {
                                        putHeaderCI(pendingDrm.httpHeaders, "Cookie", value)
                                    }
                                }
                                key == "http-user-agent" || key == "user-agent" -> {
                                    putHeaderCI(pendingDrm.httpHeaders, "User-Agent", value)
                                }
                                key == "http-referrer" || key == "http-referer" || key == "referer" -> {
                                    putHeaderCI(pendingDrm.httpHeaders, "Referer", value)
                                }
                                key == "http-origin" || key == "origin" -> {
                                    putHeaderCI(pendingDrm.httpHeaders, "Origin", value)
                                }
                            }
                        }
                    }

                    trimmed.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                        val body = trimmed.substringAfter(":").trim()
                        val eqIdx = body.indexOf('=')
                        if (eqIdx > 0) {
                            val key = body.substring(0, eqIdx).trim().lowercase()
                            val value = body.substring(eqIdx + 1).trim()
                            when (key) {
                                "http-user-agent", "user-agent" -> putHeaderCI(pendingDrm.httpHeaders, "User-Agent", value)
                                "http-referrer", "http-referer", "referer" -> putHeaderCI(pendingDrm.httpHeaders, "Referer", value)
                                "http-origin", "origin" -> putHeaderCI(pendingDrm.httpHeaders, "Origin", value)
                                "http-authorization", "authorization" -> putHeaderCI(pendingDrm.httpHeaders, "Authorization", value)
                                "http-cookie", "cookie" -> {
                                    val prevCk = getHeaderCI(pendingDrm.httpHeaders, "Cookie")
                                    if (!shouldKeepEncodedCookie(prevCk, value)) {
                                        putHeaderCI(pendingDrm.httpHeaders, "Cookie", value)
                                    }
                                }
                                "http-extra-headers" -> {
                                    val pairs = value.split(Regex("""\s*(?:;|\\r?\\n|\r?\n)\s*"""))
                                    for (ep in pairs) {
                                        val colon = ep.indexOf(':')
                                        if (colon <= 0) continue
                                        val epName = ep.substring(0, colon).trim()
                                        val epVal = ep.substring(colon + 1).trim()
                                        if (epName.isEmpty() || epVal.isEmpty()) continue
                                        putHeaderCI(pendingDrm.httpHeaders, canonicalHeaderKey(epName), epVal)
                                    }
                                }
                            }
                        }
                    }

                    trimmed.startsWith("#EXTHTTP:", ignoreCase = true) -> {
                        val rawJson = trimmed.substringAfter(":").trim()
                        runCatching {
                            val obj = JSONObject(rawJson)
                            obj.keys().forEach { k ->
                                val hv = obj.optString(k)
                                if (hv.isNotBlank()) {
                                    val canon = canonicalHeaderKey(k)
                                    putHeaderCI(pendingDrm.httpHeaders, canon, hv)
                                    putHeaderCI(pendingDrm.drmHeaders, canon, hv)
                                }
                            }
                        }
                    }
                }
                continue
            }

            // Bare non-comment x-tvg-url="..." line
            if (!isDirectStreamProto(trimmed) && !trimmed.startsWith("//") && bareTvgRegex.containsMatchIn(trimmed)) {
                addEpgCandidates(trimmed.replace(bareTvgStripRegex, ""))
                continue
            }

            // Resolve relative or protocol-relative stream URLs against sourceUrl
            val resolvedLineUrl = when {
                isDirectStreamProto(trimmed) || trimmed.startsWith("//") ->
                    resolveRelativeM3uUrl(trimmed, cleanSourceUrl)
                hasPendingInf && hasHttpSource && !trimmed.substringBefore('|').any { it.isWhitespace() } ->
                    resolveRelativeM3uUrl(trimmed, cleanSourceUrl)
                else -> ""
            }

            if (resolvedLineUrl.isEmpty() || !isSupportedStreamUrl(resolvedLineUrl.substringBefore('|'))) {
                continue
            }

            val pipeInfo = splitM3uPipeHeaders(resolvedLineUrl)
            val cleanUrl = pipeInfo.url
            if (isSupportedStreamUrl(cleanUrl)) {
                // Apply inline pipe DRM parameters if present
                if (pipeInfo.inlineDrmScheme != DrmScheme.NONE) {
                    pendingDrm.drmScheme = pipeInfo.inlineDrmScheme
                }
                if (pipeInfo.inlineDrmLicense.isNotBlank()) {
                    applyLicenseKeyToState(pipeInfo.inlineDrmLicense, pendingDrm)
                }

                // Merge pipe headers preserving percent-encoded #EXTHTTP Cookie against decoded duplicate
                val prevCookie = getHeaderCI(pendingDrm.httpHeaders, "Cookie")
                val pipeCookie = getHeaderCI(pipeInfo.headers, "Cookie")
                val pipeHeadersToMerge = LinkedHashMap(pipeInfo.headers)
                if (shouldKeepEncodedCookie(prevCookie, pipeCookie)) {
                    pipeHeadersToMerge.keys.removeAll { it.equals("Cookie", ignoreCase = true) }
                }
                mergeHeadersIntoCI(pendingDrm.httpHeaders, pipeHeadersToMerge)
                if (pendingDrm.drmScheme != DrmScheme.NONE || pendingDrm.drmHeaders.isNotEmpty()) {
                    // Pipe headers carry into DRM headers as base unless overridden by explicit drmHeaders
                    val mergedDrm = VortixDrmEngine.mergeHeadersCI(pipeHeadersToMerge, pendingDrm.drmHeaders)
                    pendingDrm.drmHeaders.clear()
                    pendingDrm.drmHeaders.putAll(mergedDrm)
                }

                val hasCatchup = pendingCatchup.isNotBlank() || pendingCatchupDays > 0 || pendingCatchupSource.isNotBlank()
                val hasLiveChannelSignal = pendingTvgId.isNotBlank() ||
                    hasCatchup ||
                    pendingDrm.drmScheme != DrmScheme.NONE ||
                    pendingDrm.drmLicenseUri.isNotBlank() ||
                    pendingDrm.manifestType == "mpd" ||
                    pendingDrm.manifestType == "m3u8" ||
                    liveExtRegex.containsMatchIn(cleanUrl)

                val effectiveTitle = pendingTitle.ifBlank { deriveTitleFromUrl(cleanUrl) }
                val effectiveGroup = pendingGroup.ifBlank { currentExtGrp.ifBlank { "General" } }

                val contentType = classifyContentType(
                    url = cleanUrl,
                    group = effectiveGroup,
                    title = effectiveTitle,
                    isRadioFlag = pendingIsRadio,
                    hasLiveChannelSignal = hasLiveChannelSignal
                )
                val catExtId = "${contentType.name}_${effectiveGroup.lowercase().hashCode()}"
                val catKey = contentType to catExtId
                if (!categoryMap.containsKey(catKey)) {
                    categoryMap[catKey] = CategoryEntity(
                        providerId = providerId,
                        externalId = catExtId,
                        name = effectiveGroup,
                        contentType = contentType,
                        sortOrder = categoryMap.size
                    )
                }

                val containerExt = pendingDrm.manifestType.ifBlank { detectContainerExt(cleanUrl) }
                val drmHeadersStr = mapToJsonString(pendingDrm.drmHeaders)
                val httpHeadersStr = mapToJsonString(pendingDrm.httpHeaders)

                val dedupKey = if (pendingTvgId.isNotBlank()) {
                    "${contentType.name}|id|${pendingTvgId.lowercase()}|${effectiveTitle.lowercase()}"
                } else {
                    "${contentType.name}|t|${effectiveGroup.lowercase()}|${effectiveTitle.lowercase()}"
                }
                val existingIdx = dedupIndexMap[dedupKey]
                if (existingIdx != null && items[existingIdx].streamUrl != cleanUrl) {
                    // Attach as failover backup link WITHOUT mutating primary channel's DRM/headers!
                    val existing = items[existingIdx]
                    val backupArray = if (existing.backupLinksJson.isNotBlank()) {
                        runCatching { JSONArray(existing.backupLinksJson) }.getOrDefault(JSONArray())
                    } else {
                        JSONArray()
                    }
                    backupArray.put(
                        JSONObject().apply {
                            put("streamUrl", cleanUrl)
                            put("drmScheme", pendingDrm.drmScheme.name)
                            put("drmLicenseUri", pendingDrm.drmLicenseUri)
                            put("drmClearKeyJson", pendingDrm.clearKeyRaw)
                            put("drmHeadersJson", drmHeadersStr)
                            put("drmCustomData", pendingDrm.drmCustomData)
                            put("drmServerCert", pendingDrm.drmServerCert)
                            put("httpHeadersJson", httpHeadersStr)
                            put("containerExt", containerExt)
                        }
                    )
                    items[existingIdx] = existing.copy(backupLinksJson = backupArray.toString())
                } else {
                    sortOrder++
                    val entity = StreamItemEntity(
                        providerId = providerId,
                        externalId = "m3u_${providerId}_$sortOrder",
                        categoryExternalId = catExtId,
                        categoryName = effectiveGroup,
                        contentType = contentType,
                        title = effectiveTitle.ifBlank { "Stream #$sortOrder" },
                        streamUrl = cleanUrl,
                        logoUrl = pendingLogo,
                        epgChannelId = pendingTvgId,
                        channelNumber = if (pendingChno > 0) pendingChno else sortOrder,
                        drmScheme = pendingDrm.drmScheme,
                        drmLicenseUri = pendingDrm.drmLicenseUri,
                        drmClearKeyJson = pendingDrm.clearKeyRaw,
                        drmHeadersJson = drmHeadersStr,
                        drmCustomData = pendingDrm.drmCustomData,
                        drmServerCert = pendingDrm.drmServerCert,
                        drmMultiSession = pendingDrm.multiSession,
                        httpHeadersJson = httpHeadersStr,
                        catchupType = pendingCatchup,
                        catchupDays = pendingCatchupDays,
                        catchupSource = pendingCatchupSource,
                        containerExt = containerExt,
                        sortOrder = sortOrder
                    )
                    dedupIndexMap[dedupKey] = items.size
                    items.add(entity)
                    if (sortOrder % 500 == 0) {
                        onProgress(sortOrder)
                    }
                }
            }
            resetPendingInf()
            pendingDrm.reset()
        }

        return M3uParseResult(
            detectedEpgUrl = detectedEpgUrls.firstOrNull().orEmpty(),
            categories = categoryMap.values.toList(),
            items = items,
            detectedEpgUrls = detectedEpgUrls
        )
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Public Helpers (Directly Testable & Reusable)
    // ──────────────────────────────────────────────────────────────────────────

    fun parseDrmScheme(raw: String): DrmScheme {
        val v = raw.trim().lowercase()
        return when {
            v.contains("widevine") || v == "com.widevine.alpha" -> DrmScheme.WIDEVINE
            v.contains("playready") || v == "com.microsoft.playready" -> DrmScheme.PLAYREADY
            v.contains("clearkey") || v == "org.w3.clearkey" || v.contains("clear_key") -> DrmScheme.CLEARKEY
            else -> DrmScheme.NONE
        }
    }

    fun normalizeManifestType(raw: String): String {
        return when (val v = raw.trim().lowercase()) {
            "dash", "mpeg-dash", "application/dash+xml", "mpd" -> "mpd"
            "hls", "m3u8", "application/vnd.apple.mpegurl", "application/x-mpegurl" -> "m3u8"
            "ism", "smooth", "application/vnd.ms-sstr+xml" -> "ism"
            else -> v
        }
    }

    /**
     * Splits multi-URL XMLTV attributes cleanly while preserving commas inside query strings
     * (e.g. `https://epg.example/feed.xml.gz?cats=1,2,3,https://backup.example/epg.xml`).
     */
    fun splitXmltvUrlList(rawVal: String?): List<String> {
        val s = rawVal?.trim().orEmpty()
        if (s.isEmpty()) return emptyList()
        val normalized = s.replace(Regex(""",\s*(?=["']?https?://)""", RegexOption.IGNORE_CASE), " ")
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        for (part in normalized.split(Regex("""[\s;]+"""))) {
            val u = part.trim('"', '\'', ',', ' ')
            if (u.isEmpty() || !(u.startsWith("http://", true) || u.startsWith("https://", true))) continue
            if (seen.add(u)) {
                out.add(u)
                if (out.size >= 6) break
            }
        }
        return out
    }

    /**
     * Splits pipe header pairs on `|` and on `&` ONLY when followed by a known HTTP/DRM header key,
     * preserving `&` inside Referer query strings like `Referer=https://portal.example/watch?id=10&token=abc+def`.
     */
    fun splitHeaderPairsPreservingValues(rawHeaderPart: String): List<String> {
        val str = rawHeaderPart.trim()
        if (str.isEmpty()) return emptyList()
        val pairs = ArrayList<String>()
        for (rawChunk in str.split('|')) {
            val chunk = rawChunk.trim()
            if (chunk.isEmpty()) continue
            var start = 0
            for (match in ampHeaderKeyRegex.findAll(chunk)) {
                val candKey = match.groupValues[1].lowercase()
                if (isKnownPipeHeaderKey(candKey)) {
                    val seg = chunk.substring(start, match.range.first).trim()
                    if (seg.isNotEmpty()) pairs.add(seg)
                    start = match.range.first + 1
                }
            }
            val tail = chunk.substring(start).trim()
            if (tail.isNotEmpty()) pairs.add(tail)
        }
        return pairs
    }

    /**
     * Decodes a pipe header value safely:
     * - Preserves `+` in Cookie, Authorization, drmLicense, and `X-*` headers (Base64/JWT/HMAC tokens!)
     * - Preserves percent-escapes inside Cookie (`acl=%2f*`) unless outer-encoded (`foo%3Dbar`)
     * - Converts `+` to spaces in User-Agent only when `+` is present and no literal space exists.
     */
    fun decodePipeHeaderValue(headerKey: String, rawVal: String): String {
        val value = rawVal.trim()
        if (value.isEmpty()) return ""
        val lowK = headerKey.trim().lowercase()
        val isCookie = lowK == "cookie" || lowK == "http-cookie"
        val preservePlus = isCookie || lowK == "authorization" || lowK == "drmlicense" || lowK.startsWith("x-")
        return runCatching {
            if (value.contains('%')) {
                if (isCookie) {
                    val isOuterEncoded = (!value.contains('=') && value.contains("%3d", ignoreCase = true)) ||
                        outerEncodedCookieRegex.containsMatchIn(value)
                    if (isOuterEncoded) decodePercentOnly(value) else value
                } else {
                    if (preservePlus) decodePercentOnly(value) else URLDecoder.decode(value, "UTF-8")
                }
            } else if (!preservePlus && (lowK == "user-agent" || lowK == "http-user-agent") &&
                value.contains('+') && !value.contains(' ')
            ) {
                value.replace('+', ' ')
            } else {
                value
            }
        }.getOrDefault(value)
    }

    /**
     * Splits an M3U stream line into clean URL + headers + optional inline DRM params:
     * - Supports raw `|` AND `%7C` ONLY when followed by a known header key (so `?token=abc%7Cdef` is never truncated!)
     * - Strips trailing `?` left behind by `?|`
     * - Preserves `&` inside Referer URLs and `+` inside Cookie / Authorization / X-* headers
     * - Re-attaches `edge-*` params to the URL query string.
     */
    fun splitM3uPipeHeaders(rawUrlLine: String): PipeHeaderParseResult {
        val str = rawUrlLine.trim()
        var pipeIdx = str.indexOf('|')
        var encIdx = -1
        if (str.contains('%')) {
            val lowStr = str.lowercase()
            var searchFrom = 0
            while (searchFrom < lowStr.length) {
                val candEnc = lowStr.indexOf("%7c", searchFrom)
                if (candEnc == -1) break
                val afterEnc = str.substring(candEnc + 3).trim()
                if (encodedPipeHeaderRegex.containsMatchIn(afterEnc)) {
                    encIdx = candEnc
                    break
                }
                searchFrom = candEnc + 3
            }
        }
        var delimLen = 1
        if (encIdx != -1 && (pipeIdx == -1 || encIdx < pipeIdx)) {
            pipeIdx = encIdx
            delimLen = 3
        }
        if (pipeIdx == -1) {
            return PipeHeaderParseResult(url = str, headers = LinkedHashMap())
        }

        var cleanUrl = str.substring(0, pipeIdx).trim()
        if (cleanUrl.endsWith("?")) {
            cleanUrl = cleanUrl.dropLast(1)
        }
        val rawHeaderPart = str.substring(pipeIdx + delimLen).trim()
        val headers = LinkedHashMap<String, String>()
        var userAgent = ""
        var inlineDrmScheme = DrmScheme.NONE
        var inlineDrmLicense = ""
        val edgeParams = ArrayList<String>()

        if (rawHeaderPart.isNotEmpty()) {
            for (kv in splitHeaderPairsPreservingValues(rawHeaderPart)) {
                var eqIdx = kv.indexOf('=')
                if (eqIdx == -1) eqIdx = kv.indexOf(':')
                if (eqIdx <= 0) continue
                val hKey = kv.substring(0, eqIdx).trim()
                val hVal = decodePipeHeaderValue(hKey, kv.substring(eqIdx + 1))
                if (hKey.isEmpty() || hVal.isEmpty()) continue
                when {
                    hKey.equals("drmscheme", ignoreCase = true) -> {
                        inlineDrmScheme = parseDrmScheme(hVal)
                    }
                    hKey.equals("drmlicense", ignoreCase = true) -> {
                        inlineDrmLicense = hVal
                    }
                    hKey.startsWith("edge-", ignoreCase = true) -> {
                        edgeParams.add("$hKey=$hVal")
                    }
                    else -> {
                        val canon = canonicalHeaderKey(hKey)
                        if (canon == "User-Agent") userAgent = hVal
                        putHeaderCI(headers, canon, hVal)
                    }
                }
            }
        }

        if (edgeParams.isNotEmpty()) {
            cleanUrl += (if (cleanUrl.contains('?')) "&" else "?") + edgeParams.joinToString("&")
        }

        return PipeHeaderParseResult(
            url = cleanUrl,
            headers = headers,
            userAgent = userAgent,
            inlineDrmScheme = inlineDrmScheme,
            inlineDrmLicense = inlineDrmLicense
        )
    }

    fun splitInlineUrlHeaders(rawUrl: String): Pair<String, Map<String, String>> {
        val parsed = splitM3uPipeHeaders(rawUrl)
        return parsed.url to parsed.headers
    }

    fun resolveRelativeM3uUrl(rawLine: String, baseUrl: String): String {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return ""
        val pipeIdx = trimmed.indexOf('|')
        val uriOnly = if (pipeIdx != -1) trimmed.substring(0, pipeIdx).trim() else trimmed
        val pipeSuffix = if (pipeIdx != -1) trimmed.substring(pipeIdx) else ""
        if (isDirectStreamProto(uriOnly)) {
            return uriOnly + pipeSuffix
        }
        if (uriOnly.startsWith("//")) {
            val proto = if (baseUrl.startsWith("http://", ignoreCase = true)) "http:" else "https:"
            return proto + uriOnly + pipeSuffix
        }
        val cleanBase = baseUrl.trim()
        if (cleanBase.isEmpty() ||
            !(cleanBase.startsWith("http://", true) || cleanBase.startsWith("https://", true))
        ) {
            return ""
        }
        return runCatching {
            URI(cleanBase).resolve(uriOnly).toString() + pipeSuffix
        }.getOrElse {
            val originMatch = Regex("""^(https?://[^/?#]+)""", RegexOption.IGNORE_CASE).find(cleanBase)
                ?: return ""
            val origin = originMatch.groupValues[1]
            if (uriOnly.startsWith("/")) {
                origin + uriOnly + pipeSuffix
            } else {
                val noQuery = cleanBase.substringBefore('?').substringBefore('#')
                val lastSlash = noQuery.lastIndexOf('/')
                val baseDir = if (lastSlash > origin.length - 1) noQuery.substring(0, lastSlash + 1) else "$origin/"
                baseDir + uriOnly + pipeSuffix
            }
        }
    }

    fun parseLicenseKey(
        rawValue: String,
        currentScheme: DrmScheme,
        onSchemeResolved: (DrmScheme) -> Unit,
        onUriResolved: (String) -> Unit,
        onClearKeyResolved: (String) -> Unit,
        onHeadersResolved: (Map<String, String>) -> Unit,
        onCustomDataResolved: (String) -> Unit = {}
    ) {
        val state = PendingDrmState().apply { drmScheme = currentScheme }
        applyLicenseKeyToState(rawValue, state)
        if (state.drmScheme != currentScheme) onSchemeResolved(state.drmScheme)
        if (state.drmLicenseUri.isNotBlank()) onUriResolved(state.drmLicenseUri)
        if (state.clearKeyRaw.isNotBlank()) onClearKeyResolved(state.clearKeyRaw)
        if (state.drmHeaders.isNotEmpty()) onHeadersResolved(state.drmHeaders)
        if (state.drmCustomData.isNotBlank()) onCustomDataResolved(state.drmCustomData)
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Internal Helpers
    // ──────────────────────────────────────────────────────────────────────────

    private fun applyLicenseKeyToState(rawSpec: String, state: PendingDrmState) {
        var spec = rawSpec.trim()
        if (spec.isEmpty()) return

        if ((spec.startsWith('"') && spec.endsWith('"')) ||
            (spec.startsWith('\'') && spec.endsWith('\''))
        ) {
            val unquoted = spec.substring(1, spec.length - 1).trim()
            if (unquoted.startsWith("{")) spec = unquoted
        }

        // Case 1 & 2: Inline ClearKey JSON (W3C, single JWK, wrapped base64.keys, flat map, unquoted Kodi dict)
        // OR single/multi-pair KID:KEY (hex, UUID with hyphens, or Base64URL)
        val isHttpUrl = spec.startsWith("http://", ignoreCase = true) || spec.startsWith("https://", ignoreCase = true)
        if (!isHttpUrl) {
            val normalizedJwk = VortixDrmEngine.normalizeClearKeyLicenseJson(spec)
            if (normalizedJwk != null) {
                state.clearKeyRaw = normalizedJwk
                if (state.drmScheme == DrmScheme.NONE) {
                    state.drmScheme = DrmScheme.CLEARKEY
                }
                return
            }
            if (VortixDrmEngine.isDummyClearKeyPayload(spec)) {
                state.clearKeyRaw = spec
                if (state.drmScheme == DrmScheme.NONE) {
                    state.drmScheme = DrmScheme.CLEARKEY
                }
                return
            }
        }

        // Case 3: Pipe-separated License Server URL: https://lic.example|Header=Val&...|CustomData|ResponseFilter
        val parts = spec.split('|')
        val licUrl = parts[0].trim()
        if (licUrl.startsWith("http://", ignoreCase = true) || licUrl.startsWith("https://", ignoreCase = true)) {
            state.drmLicenseUri = licUrl
            if (state.drmScheme == DrmScheme.NONE) {
                state.drmScheme = when {
                    licUrl.contains("playready", ignoreCase = true) -> DrmScheme.PLAYREADY
                    licUrl.contains("clearkey", ignoreCase = true) -> DrmScheme.CLEARKEY
                    else -> DrmScheme.WIDEVINE
                }
            }
        }
        if (parts.size > 1 && parts[1].isNotBlank()) {
            for (pair in splitHeaderPairsPreservingValues(parts[1])) {
                var eq = pair.indexOf('=')
                if (eq == -1) eq = pair.indexOf(':')
                if (eq <= 0) continue
                val k = pair.substring(0, eq).trim()
                val v = decodePipeHeaderValue(k, pair.substring(eq + 1))
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    putHeaderCI(state.drmHeaders, canonicalHeaderKey(k), v)
                }
            }
        }
        if (parts.size > 2 && parts[2].isNotBlank()) {
            val bodySpec = parts[2].trim()
            if (bodySpec.isNotEmpty() && !kodiPlaceholderRegex.matches(bodySpec)) {
                state.drmCustomData = bodySpec
            }
        }
    }

    private fun detectHlsStreamManifest(lines: List<String>): Pair<Boolean, Boolean> {
        val sample = lines.take(120).joinToString("\n")
        val hasStreamInf = Regex("""^\s*#EXT-X-STREAM-INF:""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            .containsMatchIn(sample)
        val hasMediaTags = Regex(
            """^\s*#EXT-X-(?:TARGETDURATION|MEDIA-SEQUENCE|PLAYLIST-TYPE|ENDLIST|MAP|BYTERANGE|DISCONTINUITY)\b""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)
        ).containsMatchIn(sample)
        val hasIptvExtinf = Regex("""^\s*#EXTINF:\s*(?:-1|0)\b""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
            .containsMatchIn(sample) ||
            Regex("""^\s*#EXTINF:[^\r\n]*(?:tvg-|group-title=)""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
                .containsMatchIn(sample)
        if (hasStreamInf && !hasIptvExtinf) return true to true
        if (hasMediaTags && !hasIptvExtinf) return true to false
        return false to false
    }

    private fun buildHlsManifestResult(
        lines: List<String>,
        providerId: Long,
        cleanSourceUrl: String,
        isMaster: Boolean
    ): M3uParseResult {
        val catExtId = "${ContentType.LIVE.name}_hls_streams"
        val items = ArrayList<StreamItemEntity>()
        val seenUrls = HashSet<String>()
        val baseTitle = deriveTitleFromUrl(cleanSourceUrl)

        fun addHlsEntry(title: String, href: String) {
            val clean = href.trim()
            if (clean.isEmpty() || !seenUrls.add(clean)) return
            val idx = items.size + 1
            items.add(
                StreamItemEntity(
                    providerId = providerId,
                    externalId = "m3u_${providerId}_$idx",
                    categoryExternalId = catExtId,
                    categoryName = "HLS Streams",
                    contentType = ContentType.LIVE,
                    title = title,
                    streamUrl = clean,
                    channelNumber = idx,
                    containerExt = "m3u8",
                    sortOrder = idx
                )
            )
        }

        if (cleanSourceUrl.startsWith("http://", true) || cleanSourceUrl.startsWith("https://", true)) {
            addHlsEntry(if (isMaster) "$baseTitle (Auto ABR)" else baseTitle, cleanSourceUrl)
        }

        if (isMaster) {
            var pendingAttrs: Map<String, String>? = null
            var variantIdx = 0
            for (rawLine in lines) {
                val hLine = rawLine.trimStart('\uFEFF').trim()
                if (hLine.isEmpty()) continue
                if (hLine.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                    val map = LinkedHashMap<String, String>()
                    hlsAttrRegex.findAll(hLine.substring(18)).forEach { m ->
                        val v = (m.groupValues[3].ifEmpty { m.groupValues[4] }).trim()
                        map[m.groupValues[1].uppercase()] = v
                    }
                    pendingAttrs = map
                    continue
                }
                if (hLine.startsWith("#")) continue
                val attrs = pendingAttrs ?: continue
                variantIdx++
                val resolved = resolveRelativeM3uUrl(hLine, cleanSourceUrl)
                if (resolved.isNotEmpty()) {
                    val parts = ArrayList<String>()
                    attrs["NAME"]?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
                    attrs["RESOLUTION"]?.takeIf { it.isNotBlank() }?.let { res ->
                        val rm = Regex("""(\d+)x(\d+)""", RegexOption.IGNORE_CASE).find(res)
                        parts.add(if (rm != null) "${rm.groupValues[2]}p" else res)
                    }
                    val bw = (attrs["AVERAGE-BANDWIDTH"] ?: attrs["BANDWIDTH"])?.toLongOrNull() ?: 0L
                    if (bw > 0L) {
                        parts.add(
                            if (bw >= 1_000_000L) String.format(java.util.Locale.US, "%.1f Mbps", bw / 1_000_000.0)
                            else "${(bw / 1000L)} kbps"
                        )
                    }
                    val label = if (parts.isNotEmpty()) "$baseTitle — ${parts.joinToString(" • ")}" else "$baseTitle — Variant $variantIdx"
                    addHlsEntry(label, resolved)
                }
                pendingAttrs = null
            }
        }

        val categories = if (items.isNotEmpty()) {
            listOf(
                CategoryEntity(
                    providerId = providerId,
                    externalId = catExtId,
                    name = "HLS Streams",
                    contentType = ContentType.LIVE,
                    sortOrder = 0
                )
            )
        } else {
            emptyList()
        }
        return M3uParseResult(detectedEpgUrl = "", categories = categories, items = items)
    }

    private fun deriveTitleFromUrl(urlStr: String): String {
        val clean = urlStr.substringBefore('|').substringBefore('?').substringBefore('#')
        val pathOnly = clean.replace(Regex("""^https?://[^/]+""", RegexOption.IGNORE_CASE), "")
        var candidate = ""
        for (seg in pathOnly.split('/').asReversed()) {
            val s = seg.trim()
            if (s.isEmpty()) continue
            val stripped = s.replace(Regex("""\.(?:m3u8?|mpd|ts|mp4|mkv)$""", RegexOption.IGNORE_CASE), "")
            if (stripped.isNotEmpty() &&
                !Regex("""^(?:index|master|playlist|manifest|live|chunklist|prog_index|stream)$""", RegexOption.IGNORE_CASE).matches(stripped)
            ) {
                candidate = stripped
                break
            }
            if (candidate.isEmpty() && stripped.isNotEmpty()) candidate = stripped
        }
        if (candidate.isEmpty()) {
            candidate = Regex("""^https?://([^/:]+)""", RegexOption.IGNORE_CASE).find(clean)?.groupValues?.get(1) ?: "HLS Stream"
        }
        candidate = runCatching { decodePercentOnly(candidate) }.getOrDefault(candidate)
        return candidate.replace(Regex("""[_-]+"""), " ").replace(Regex("""\s+"""), " ").trim().ifBlank { "HLS Stream" }
    }

    private fun findExtInfTitleComma(line: String): Int {
        var inQuotes = false
        for (i in 8 until line.length) {
            val ch = line[i]
            if (ch == '"') {
                inQuotes = !inQuotes
            } else if (ch == ',' && !inQuotes) {
                return i
            }
        }
        val fallback = line.lastIndexOf(',')
        return if (fallback > 8) fallback else -1
    }

    private fun parseAttributes(line: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        attrRegex.findAll(line).forEach { match ->
            val v = match.groups[2]?.value ?: match.groups[3]?.value ?: match.groups[4]?.value.orEmpty()
            map[match.groupValues[1].lowercase()] = v.trim()
        }
        return map
    }

    private fun parseHeaderAttributes(line: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        headerAttrRegex.findAll(line).forEach { match ->
            val v = match.groups[2]?.value ?: match.groups[3]?.value ?: match.groups[4]?.value.orEmpty()
            map[match.groupValues[1].lowercase()] = v.trim()
        }
        return map
    }

    private fun isKnownPipeHeaderKey(lowKey: String): Boolean {
        return lowKey == "user-agent" ||
            lowKey == "http-user-agent" ||
            lowKey == "referer" ||
            lowKey == "referrer" ||
            lowKey == "http-referer" ||
            lowKey == "http-referrer" ||
            lowKey == "origin" ||
            lowKey == "http-origin" ||
            lowKey == "cookie" ||
            lowKey == "http-cookie" ||
            lowKey == "authorization" ||
            lowKey == "accept" ||
            lowKey == "accept-language" ||
            lowKey == "content-type" ||
            lowKey == "soapaction" ||
            lowKey == "drmscheme" ||
            lowKey == "drmlicense" ||
            lowKey.startsWith("x-") ||
            lowKey.startsWith("edge-") ||
            lowKey.startsWith("sec-")
    }

    private fun canonicalHeaderKey(rawKey: String): String {
        val k = rawKey.trim()
        return when (k.lowercase()) {
            "user-agent", "http-user-agent", "ua" -> "User-Agent"
            "referer", "referrer", "http-referer", "http-referrer" -> "Referer"
            "origin", "http-origin" -> "Origin"
            "cookie", "http-cookie" -> "Cookie"
            "authorization", "http-authorization" -> "Authorization"
            else -> k
        }
    }

    private fun putHeaderCI(target: LinkedHashMap<String, String>, key: String, value: String) {
        val k = key.trim()
        val v = value.trim()
        if (k.isEmpty() || v.isEmpty()) return
        val existingKey = target.keys.firstOrNull { it.equals(k, ignoreCase = true) }
        if (existingKey != null && existingKey != k) {
            target.remove(existingKey)
        }
        target[k] = v
    }

    private fun getHeaderCI(map: Map<String, String>, key: String): String {
        return map.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value.orEmpty()
    }

    private fun mergeHeadersIntoCI(target: LinkedHashMap<String, String>, extra: Map<String, String>) {
        for ((k, v) in extra) {
            putHeaderCI(target, canonicalHeaderKey(k), v)
        }
    }

    private fun shouldKeepEncodedCookie(prevCookie: String, nextCookie: String): Boolean {
        if (prevCookie.isEmpty() || nextCookie.isEmpty()) return false
        if (!prevCookie.contains('%') || nextCookie.contains('%')) return false
        return runCatching { decodePercentOnly(prevCookie) == nextCookie }.getOrDefault(false)
    }

    /**
     * Decodes `%XX` UTF-8 escapes WITHOUT converting literal `+` to spaces (matches JS `decodeURIComponent`).
     */
    private fun decodePercentOnly(s: String): String {
        if (!s.contains('%')) return s
        val safePlus = s.replace("+", "%2B")
        return runCatching { URLDecoder.decode(safePlus, "UTF-8") }.getOrDefault(s)
    }

    private fun classifyContentType(
        url: String,
        group: String,
        title: String,
        isRadioFlag: Boolean,
        hasLiveChannelSignal: Boolean
    ): ContentType {
        val g = group.lowercase()
        val u = url.lowercase()
        val t = title.lowercase()
        val isVideoFile = videoFileRegex.containsMatchIn(u)
        val isMovieUrl = movieUrlRegex.containsMatchIn(u)
        val isSeriesUrl = seriesUrlRegex.containsMatchIn(u)
        return when {
            isRadioFlag || g.contains("radio") || g.contains("fm ") || t.endsWith(" fm") || u.endsWith(".mp3") || u.endsWith(".aac") ->
                ContentType.RADIO
            isSeriesUrl || (seriesGroupRegex.containsMatchIn(g) && (!hasLiveChannelSignal || isVideoFile)) ->
                ContentType.SERIES
            isMovieUrl || vodGroupRegex.containsMatchIn(g) || (moviesGroupRegex.containsMatchIn(g) && !hasLiveChannelSignal) || isVideoFile ->
                ContentType.VOD
            else -> ContentType.LIVE
        }
    }

    private fun isDirectStreamProto(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("rtmps://") ||
            lower.startsWith("udp://") ||
            lower.startsWith("rtp://") ||
            lower.startsWith("mms://") ||
            lower.startsWith("mmsh://") ||
            lower.startsWith("mmst://") ||
            lower.startsWith("file://") ||
            lower.startsWith("content://")
    }

    private fun isSupportedStreamUrl(url: String): Boolean = isDirectStreamProto(url)

    private fun detectContainerExt(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".mpd") -> "mpd"
            clean.endsWith(".m3u8") -> "m3u8"
            clean.endsWith(".ism/manifest") || clean.endsWith(".ism") -> "ism"
            clean.endsWith(".ts") -> "ts"
            clean.endsWith(".mp4") -> "mp4"
            clean.endsWith(".mkv") -> "mkv"
            clean.startsWith("rtsp://") -> "rtsp"
            else -> "stream"
        }
    }

    private fun mapToJsonString(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}
