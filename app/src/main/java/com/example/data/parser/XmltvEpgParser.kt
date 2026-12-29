package com.example.data.parser

import android.util.Xml
import com.example.data.model.EpgChannelAliasEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.text.Normalizer
import java.util.Locale
import java.util.zip.GZIPInputStream

data class XmltvParseResult(
    val programs: List<EpgProgramEntity>,
    val aliases: List<EpgChannelAliasEntity>
)

object XmltvEpgParser {

    private val DIACRITICS_RE = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NON_ALNUM_RE = Regex("""[\s\u00A0\-_.:/\\|()\[\]{}'",+!?@#%^&*=~`<>]+""")
    private val LEADING_COUNTRY_PREFIX_RE = Regex(
        """^\s*(?:\[[A-Z0-9]{2,6}]|\([A-Z0-9]{2,6}\)|\|[A-Z0-9]{2,6}\||[A-Z]{2,3}\s*[:|\-])\s*""",
        RegexOption.IGNORE_CASE
    )
    private val BRACKETED_QUALITY_RE = Regex(
        """[\[(]\s*(?:FHD|UHD|4K|8K|HD|SD|1080p|720p|480p|HEVC|H\.?265|H\.?264|RAW|VIP|DRM|BACKUP|MULTI|AUTO|LQ|HQ|50FPS|60FPS|LIVE)\s*[\])]""",
        RegexOption.IGNORE_CASE
    )
    private val WORD_QUALITY_RE = Regex(
        """\b(?:FHD|UHD|4K|8K|HD|SD|1080p|720p|480p|HEVC|H265|H264|RAW|VIP|DRM|BACKUP|MULTI|AUTO|LQ|HQ|50FPS|60FPS)\b""",
        RegexOption.IGNORE_CASE
    )
    private val TLD_SUFFIX_RE = Regex("""\.[a-z0-9]{2,12}$""", RegexOption.IGNORE_CASE)
    private val PREFIX_NUM_RE = Regex("""^(?:ts|ch|jio|tp|sl|tv|id|epg)[_-]?(\d{1,6})(?:\.[a-z0-9_-]+)?$""", RegexOption.IGNORE_CASE)
    private val COMPACT_DATE_RE = Regex(
        """^(\d{4})(\d{2})(\d{2})(\d{2})(\d{2})(\d{2})?(?:\s*(?:(?:UTC|GMT)\s*([+-]\d{2}:?\d{2}|[+-]\d{2})|(Z|UTC|GMT|[+-]\d{2}:?\d{2}|[+-]\d{2})))?""",
        RegexOption.IGNORE_CASE
    )
    private val ISO_DATE_RE = Regex(
        """^(\d{4})-(\d{2})-(\d{2})[T\s](\d{2}):(\d{2})(?::(\d{2}))?(?:\.\d+)?(?:\s*(?:(?:UTC|GMT)\s*([+-]\d{2}:?\d{2}|[+-]\d{2})|(Z|UTC|GMT|[+-]\d{2}:?\d{2}|[+-]\d{2})))?""",
        RegexOption.IGNORE_CASE
    )
    private val multiSpaceRegex = Regex("\\s+")

    fun parse(
        rawStream: InputStream,
        providerId: Long,
        maxPrograms: Int = 50_000
    ): List<EpgProgramEntity> = parseWithAliases(rawStream, providerId, maxPrograms).programs

    fun parseWithAliases(
        rawStream: InputStream,
        providerId: Long,
        maxPrograms: Int = 50_000
    ): XmltvParseResult {
        val buffered = BufferedInputStream(rawStream, 32 * 1024)
        buffered.mark(4)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()

        val isGzip = (b0 == 0x1f && b1 == 0x8b)
        val input: InputStream = if (isGzip) GZIPInputStream(buffered) else buffered

        val programs = ArrayList<EpgProgramEntity>(1024)
        val channelDisplayNames = LinkedHashMap<String, MutableList<String>>(512)
        val activeProgramChannels = LinkedHashSet<String>(512)
        val now = System.currentTimeMillis()
        val keepAfterMs = now - 7L * 24 * 60 * 60 * 1000 // Keep up to 7 days past for Catch-Up
        val keepBeforeMs = now + 3L * 24 * 60 * 60 * 1000 // Keep up to 3 days ahead

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(input, null)

        var eventType = parser.eventType
        var insideChannel = false
        var currentDefChannelId = ""

        var insideProgramme = false
        var currentChannel = ""
        var currentStart = 0L
        var currentStop = 0L
        var currentTitle = ""
        var currentDesc = ""
        var currentCategory = ""
        var currentHasArchive = false

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name.lowercase(Locale.US)) {
                        "channel" -> {
                            insideChannel = true
                            currentDefChannelId = parser.getAttributeValue(null, "id").orEmpty().trim()
                            if (currentDefChannelId.isNotEmpty()) {
                                channelDisplayNames.getOrPut(currentDefChannelId) { ArrayList(2) }
                            }
                        }
                        "display-name" -> if (insideChannel && currentDefChannelId.isNotEmpty()) {
                            val dn = runCatching { parser.nextText().trim() }.getOrDefault("")
                            if (dn.isNotEmpty()) {
                                channelDisplayNames.getOrPut(currentDefChannelId) { ArrayList(2) }.add(dn)
                            }
                        }
                        "programme" -> if (programs.size < maxPrograms) {
                            insideProgramme = true
                            currentChannel = parser.getAttributeValue(null, "channel").orEmpty().trim()
                            currentStart = parseXmltvTime(parser.getAttributeValue(null, "start"))
                            currentStop = parseXmltvTime(parser.getAttributeValue(null, "stop"))
                            if (currentStart > 0L && currentStop <= currentStart) {
                                currentStop = currentStart + 30 * 60_000L
                            }
                            currentTitle = ""
                            currentDesc = ""
                            currentCategory = ""
                            val catchupId = parser.getAttributeValue(null, "catchup-id")
                            currentHasArchive = !catchupId.isNullOrBlank() || (currentStop in 1 until now)
                        }
                        "title" -> if (insideProgramme) {
                            currentTitle = runCatching { parser.nextText().trim() }.getOrDefault("")
                        }
                        "desc" -> if (insideProgramme) {
                            currentDesc = runCatching { parser.nextText().trim() }.getOrDefault("")
                        }
                        "category" -> if (insideProgramme) {
                            currentCategory = runCatching { parser.nextText().trim() }.getOrDefault("")
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase(Locale.US)
                    if (tag == "channel") {
                        insideChannel = false
                        currentDefChannelId = ""
                    } else if (tag == "programme" && insideProgramme) {
                        insideProgramme = false
                        if (currentChannel.isNotBlank() &&
                            currentStart > 0L &&
                            currentStop > currentStart &&
                            currentStop >= keepAfterMs &&
                            currentStart <= keepBeforeMs
                        ) {
                            activeProgramChannels.add(currentChannel)
                            programs.add(
                                EpgProgramEntity(
                                    providerId = providerId,
                                    epgChannelId = currentChannel,
                                    title = currentTitle.ifBlank { "Untitled Broadcast" },
                                    description = currentDesc,
                                    category = currentCategory,
                                    startTimeMs = currentStart,
                                    endTimeMs = currentStop,
                                    hasArchive = currentHasArchive
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }

        // Build normalized alias map (ported from VortixTV Tizen finalizeXmltvCatalog)
        val aliasToProgKey = LinkedHashMap<String, String>(activeProgramChannels.size * 3)
        val progKeyByNorm = HashMap<String, String>(activeProgramChannels.size)

        for (progKey in activeProgramChannels) {
            val normPk = normalizeXmltvLookupKey(progKey)
            if (normPk.isNotEmpty() && !progKeyByNorm.containsKey(normPk)) {
                progKeyByNorm[normPk] = progKey
            }
            for (tok in buildXmltvLookupTokens(progKey, isChannelId = true)) {
                aliasToProgKey.putIfAbsent(tok, progKey)
            }
        }

        for ((cid, displayNames) in channelDisplayNames) {
            val normCid = normalizeXmltvLookupKey(cid)
            val resolvedProgKey = when {
                activeProgramChannels.contains(cid) -> cid
                normCid.isNotEmpty() && progKeyByNorm.containsKey(normCid) -> progKeyByNorm[normCid].orEmpty()
                else -> ""
            }
            if (resolvedProgKey.isEmpty()) continue

            val cidTokens = buildXmltvLookupTokens(cid, isChannelId = true)
            cidTokens.forEachIndexed { idx, tok ->
                if (idx == 0) {
                    aliasToProgKey[tok] = resolvedProgKey
                } else {
                    aliasToProgKey.putIfAbsent(tok, resolvedProgKey)
                }
            }
            for (dn in displayNames) {
                for (tok in buildXmltvLookupTokens(dn, isChannelId = false)) {
                    aliasToProgKey.putIfAbsent(tok, resolvedProgKey)
                }
            }
        }

        val aliasEntities = aliasToProgKey.entries.map { (aliasKey, epgChannelId) ->
            EpgChannelAliasEntity(
                providerId = providerId,
                aliasKey = aliasKey,
                epgChannelId = epgChannelId
            )
        }

        return XmltvParseResult(programs = programs, aliases = aliasEntities)
    }

    /**
     * Ported from VortixTV Tizen: strips diacritics, country tags, quality suffixes, punctuation & spaces.
     */
    fun normalizeXmltvLookupKey(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        val noDiacritics = DIACRITICS_RE.replace(decomposed, "")
        return NON_ALNUM_RE.replace(noDiacritics.lowercase(Locale.US), "")
    }

    /**
     * Ported from VortixTV Tizen: removes country prefixes ("[IN]", "UK |", "US:") and quality badges ("FHD", "4K", "HEVC").
     */
    fun stripChannelNameForEpgLookup(rawName: String?): String {
        val s = rawName?.trim().orEmpty()
        if (s.isEmpty()) return ""
        return s
            .replace(LEADING_COUNTRY_PREFIX_RE, "")
            .replace(BRACKETED_QUALITY_RE, " ")
            .replace(WORD_QUALITY_RE, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    /**
     * Ported from VortixTV Tizen: generates candidate lookup tokens for XMLTV IDs and channel titles.
     * Examples:
     * - "StarPlus.in" (isChannelId=true) -> ["starplusin", "starplus"]
     * - "ts24.tataplay" (isChannelId=true) -> ["ts24tataplay", "ts24", "24"]
     * - "[IN] Star Plus FHD" (isChannelId=false) -> ["instarplusfhd", "starplus"]
     */
    fun buildXmltvLookupTokens(rawStr: String?, isChannelId: Boolean): List<String> {
        val s = rawStr?.trim().orEmpty()
        if (s.isEmpty()) return emptyList()
        val out = ArrayList<String>(4)
        val seen = HashSet<String>(6)
        fun add(value: String) {
            val norm = normalizeXmltvLookupKey(value)
            if (norm.isNotEmpty() && seen.add(norm)) {
                out.add(norm)
            }
        }
        add(s)
        if (isChannelId) {
            val dotIdx = s.indexOf('.')
            if (dotIdx > 0) {
                add(s.substring(0, dotIdx))
                val noTld = TLD_SUFFIX_RE.replace(s, "").trim()
                if (noTld.isNotEmpty() && noTld != s) {
                    add(noTld)
                }
            }
            val atIdx = s.indexOf('@')
            if (atIdx > 0) {
                add(s.substring(0, atIdx))
            }
            val prefixNum = PREFIX_NUM_RE.matchEntire(s)
            if (prefixNum != null) {
                add(prefixNum.groupValues[1])
            }
        }
        val stripped = stripChannelNameForEpgLookup(s)
        if (stripped.isNotEmpty() && stripped != s) {
            add(stripped)
        }
        return out
    }

    /**
     * Resolves EPG programs for a channel using exact `epgChannelId` first, then fuzzy XMLTV aliases
     * built from `<channel><display-name>`, TLD-stripped IDs, numeric prefix IDs, and stripped channel titles.
     */
    fun resolveChannelPrograms(
        channel: StreamItemEntity,
        epgByChannel: Map<String, List<EpgProgramEntity>>,
        aliasMap: Map<String, String>
    ): List<EpgProgramEntity> {
        if (epgByChannel.isEmpty()) return emptyList()

        // 1. User-assigned manual EPG channel ID override takes highest priority
        val customEpgId = channel.customEpgChannelId.trim()
        if (customEpgId.isNotEmpty()) {
            epgByChannel[customEpgId]?.takeIf { it.isNotEmpty() }?.let { return it }
            for (tok in buildXmltvLookupTokens(customEpgId, isChannelId = true)) {
                val mapped = aliasMap[tok]
                if (!mapped.isNullOrEmpty()) {
                    epgByChannel[mapped]?.takeIf { it.isNotEmpty() }?.let { return it }
                }
            }
        }

        // 2. Playlist tvg-id / epgChannelId
        val rawEpgId = channel.epgChannelId.trim()
        if (rawEpgId.isNotEmpty()) {
            epgByChannel[rawEpgId]?.takeIf { it.isNotEmpty() }?.let { return it }
            for (tok in buildXmltvLookupTokens(rawEpgId, isChannelId = true)) {
                val mapped = aliasMap[tok]
                if (!mapped.isNullOrEmpty()) {
                    epgByChannel[mapped]?.takeIf { it.isNotEmpty() }?.let { return it }
                }
            }
        }

        val rawTitle = channel.title.trim()
        if (rawTitle.isNotEmpty()) {
            epgByChannel[rawTitle]?.takeIf { it.isNotEmpty() }?.let { return it }
            for (tok in buildXmltvLookupTokens(rawTitle, isChannelId = false)) {
                val mapped = aliasMap[tok]
                if (!mapped.isNullOrEmpty()) {
                    epgByChannel[mapped]?.takeIf { it.isNotEmpty() }?.let { return it }
                }
            }
        }

        return emptyList()
    }

    /**
     * Builds a fallback alias map directly from in-memory EPG channel IDs merged with persisted XMLTV aliases
     * so even providers without explicit `<channel>` tags benefit from fuzzy TLD/prefix/title matching.
     */
    fun buildRuntimeAliasMap(
        epgByChannel: Map<String, List<EpgProgramEntity>>,
        persistedAliases: Map<String, String>
    ): Map<String, String> {
        if (epgByChannel.isEmpty()) return persistedAliases
        val merged = HashMap<String, String>(persistedAliases.size + epgByChannel.size * 2)
        for (epgKey in epgByChannel.keys) {
            for (tok in buildXmltvLookupTokens(epgKey, isChannelId = true)) {
                merged.putIfAbsent(tok, epgKey)
            }
        }
        // Persisted aliases from `<channel><display-name>` take priority
        for ((alias, epgKey) in persistedAliases) {
            merged[alias] = epgKey
        }
        return merged
    }

    /**
     * Thread-safe XMLTV timestamp parser supporting:
     * - "yyyyMMddHHmmss +HHmm" / "yyyyMMddHHmmss -HHmm" / "yyyyMMddHHmmss+HHmm"
     * - "yyyyMMddHHmmss UTC+0530" / "yyyyMMddHHmmss GMT-04:00" / "yyyyMMddHHmmss Z"
     * - ISO-8601 "yyyy-MM-ddTHH:mm:ss+HH:mm"
     * - "yyyyMMddHHmmss" (UTC)
     */
    fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val s = raw.trim()

        // Fast path for standard 14-char or 20-char XMLTV timestamps
        if (s.length >= 14) {
            val year = parseDigits(s, 0, 4)
            val month = parseDigits(s, 4, 2)
            val day = parseDigits(s, 6, 2)
            val hour = parseDigits(s, 8, 2)
            val minute = parseDigits(s, 10, 2)
            val second = parseDigits(s, 12, 2)
            if (year != null && month != null && day != null && hour != null && minute != null && second != null) {
                if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..60) {
                    return 0L
                }
                val tzRaw = s.substring(14).trim()
                val offsetMs = parseTimezoneOffsetMs(tzRaw)
                val daysSinceEpoch = daysFromCivil(year, month, day)
                val localEpochSec = daysSinceEpoch * 86_400L + hour * 3600L + minute * 60L + second
                return localEpochSec * 1000L - offsetMs
            }
        }

        val match = COMPACT_DATE_RE.find(s) ?: ISO_DATE_RE.find(s) ?: return 0L
        val year = match.groupValues[1].toIntOrNull() ?: return 0L
        val month = match.groupValues[2].toIntOrNull() ?: return 0L
        val day = match.groupValues[3].toIntOrNull() ?: return 0L
        val hour = match.groupValues[4].toIntOrNull() ?: return 0L
        val minute = match.groupValues[5].toIntOrNull() ?: return 0L
        val second = match.groupValues[6].toIntOrNull() ?: 0
        if (month !in 1..12 || day !in 1..31 || hour !in 0..23 || minute !in 0..59 || second !in 0..60) {
            return 0L
        }
        val tzToken = match.groupValues[7].ifBlank { match.groupValues[8] }
        val offsetMs = parseTimezoneOffsetMs(tzToken)
        val daysSinceEpoch = daysFromCivil(year, month, day)
        val localEpochSec = daysSinceEpoch * 86_400L + hour * 3600L + minute * 60L + second
        return localEpochSec * 1000L - offsetMs
    }

    private fun parseTimezoneOffsetMs(rawTz: String): Long {
        var tz = rawTz.trim().uppercase(Locale.US)
        if (tz.isEmpty() || tz == "Z" || tz == "UTC" || tz == "GMT") return 0L
        if (tz.startsWith("UTC")) tz = tz.removePrefix("UTC").trim()
        else if (tz.startsWith("GMT")) tz = tz.removePrefix("GMT").trim()
        if (tz.isEmpty() || (tz[0] != '+' && tz[0] != '-')) return 0L
        val sign = if (tz[0] == '-') -1L else 1L
        val digits = tz.substring(1).replace(":", "").trim()
        val tzHour = digits.take(2).toIntOrNull() ?: return 0L
        val tzMin = if (digits.length >= 4) digits.substring(2, 4).toIntOrNull() ?: 0 else 0
        return sign * (tzHour * 3_600_000L + tzMin * 60_000L)
    }

    private fun parseDigits(s: String, start: Int, len: Int): Int? {
        if (start + len > s.length) return null
        var acc = 0
        for (i in start until start + len) {
            val d = s[i] - '0'
            if (d !in 0..9) return null
            acc = acc * 10 + d
        }
        return acc
    }

    // Howard Hinnant's civil-from-days inverse algorithm (exact proleptic Gregorian UTC epoch days)
    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mAdj = month + (if (month > 2) -3 else 9)
        val doy = (153L * mAdj + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097L + doe - 719_468L
    }
}
