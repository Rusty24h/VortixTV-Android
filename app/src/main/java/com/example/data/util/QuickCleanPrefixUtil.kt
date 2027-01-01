package com.example.data.util

import com.example.data.model.CategoryEntity
import java.util.Locale

data class CategoryPrefixGroup(
    val prefix: String,
    val displayLabel: String,
    val categoryIds: List<Long>,
    val visibleCount: Int,
    val hiddenCount: Int
)

/**
 * Bulk category prefix analyzer for mega-portals (250k+ channels / 600+ categories).
 *
 * Extracts structured country, language, quality, and bouquet prefixes (e.g. `UK |`, `US:`,
 * `AR -`, `[FR]`, `(ES)`, `NL|`, `4K |`, `★ VIP`, `DE •`, `IN/`) and aggregates categories
 * into bulk hide/show groups sorted by category count descending.
 */
object QuickCleanPrefixUtil {

    private val BRACKET_SQUARE_REGEX = Regex("""^\[([^\[\]]{1,16})]""")
    private val BRACKET_PAREN_REGEX = Regex("""^\(([^()]{1,16})\)""")
    private val BRACKET_PIPE_REGEX = Regex("""^\|([^|]{1,16})\|(?:\s|$)""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    private val STRONG_DELIMITERS = charArrayOf('|', '┃', '│', '¦', ':', '•', '·', '»', '›', '▸', '►', '→')
    private val DASH_DELIMITERS = charArrayOf('-', '–', '—')

    private val LEADING_BADGE_CHARS = hashSetOf(
        '★', '☆', '✦', '✧', '✪', '✫', '✬', '✭', '✮', '✯', '✰',
        '●', '•', '·', '◦', '▪', '▫', '▸', '▶', '►', '◆', '◇', '❖',
        '♦', '♠', '♥', '♣', '※', '✳', '✴', '❇', '»', '›', '⚡', '⭐',
        '✨', '❤', '➤', '➢', '➔', '➜', '➞', '➟', '➠', '➡', '➣', '➥', '➦', '➧', '➨'
    )

    private val DISPLAY_LABELS = mapOf(
        "UK" to "UK (United Kingdom)",
        "GB" to "GB (United Kingdom)",
        "US" to "US (United States)",
        "USA" to "USA (United States)",
        "CA" to "CA (Canada)",
        "AR" to "AR (Arabic)",
        "FR" to "FR (France)",
        "DE" to "DE (Germany)",
        "NL" to "NL (Netherlands)",
        "ES" to "ES (Spain)",
        "IT" to "IT (Italy)",
        "PT" to "PT (Portugal)",
        "BR" to "BR (Brazil)",
        "MX" to "MX (Mexico)",
        "TR" to "TR (Turkey)",
        "IN" to "IN (India)",
        "PK" to "PK (Pakistan)",
        "AU" to "AU (Australia)",
        "NZ" to "NZ (New Zealand)",
        "PL" to "PL (Poland)",
        "RU" to "RU (Russia)",
        "UA" to "UA (Ukraine)",
        "GR" to "GR (Greece)",
        "RO" to "RO (Romania)",
        "BG" to "BG (Bulgaria)",
        "CZ" to "CZ (Czechia)",
        "SK" to "SK (Slovakia)",
        "HU" to "HU (Hungary)",
        "SE" to "SE (Sweden)",
        "NO" to "NO (Norway)",
        "DK" to "DK (Denmark)",
        "FI" to "FI (Finland)",
        "BE" to "BE (Belgium)",
        "CH" to "CH (Switzerland)",
        "AT" to "AT (Austria)",
        "IE" to "IE (Ireland)",
        "ZA" to "ZA (South Africa)",
        "JP" to "JP (Japan)",
        "KR" to "KR (Korea)",
        "CN" to "CN (China)",
        "EU" to "EU (Europe)",
        "AF" to "AF (Africa)",
        "AS" to "AS (Asia)",
        "EXYU" to "EXYU (Balkans)",
        "EX-YU" to "EX-YU (Balkans)",
        "LAT" to "LAT (Latin America)",
        "LATAM" to "LATAM (Latin America)",
        "LATINO" to "LATINO (Latin America)",
        "NORDIC" to "NORDIC (Scandinavia)",
        "4K" to "4K UHD",
        "8K" to "8K UHD",
        "UHD" to "UHD (Ultra HD)",
        "FHD" to "FHD (Full HD)",
        "VIP" to "VIP",
        "PPV" to "PPV (Pay-Per-View)",
        "VOD" to "VOD (On Demand)",
        "24/7" to "24/7 Channels",
        "XXX" to "XXX (Adult)"
    )

    fun extractPrefix(categoryName: String): String? {
        val trimmed = categoryName.trim()
        if (trimmed.isEmpty()) return null

        val (body, hadLeadingBadge) = stripLeadingBadges(trimmed)
        if (body.isEmpty()) return null

        // 1. Bracketed / pipe-wrapped tags: [FR], (ES), |UK|
        BRACKET_SQUARE_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { raw ->
            normalizeValidatedPrefix(raw)?.let { return it }
        }
        BRACKET_PAREN_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { raw ->
            normalizeValidatedPrefix(raw)?.let { return it }
        }
        BRACKET_PIPE_REGEX.find(body)?.groupValues?.getOrNull(1)?.let { raw ->
            normalizeValidatedPrefix(raw)?.let { return it }
        }

        // 2. High-confidence delimiters: |, :, •, ·, », ›, ▸, ►, →
        val strongIdx = findEarliestDelimiter(body, STRONG_DELIMITERS)
        if (strongIdx > 0) {
            val delim = body[strongIdx]
            val isUrlScheme = delim == ':' &&
                strongIdx + 2 < body.length &&
                body[strongIdx + 1] == '/' &&
                body[strongIdx + 2] == '/'
            if (!isUrlScheme) {
                val candidate = body.substring(0, strongIdx).trim()
                normalizeValidatedPrefix(candidate)?.let { return it }
            }
        }

        // 3. Spaced dash delimiters: "AR - Sports", "AR -", "USA – News"
        val spacedDashIdx = findEarliestSpacedDash(body)
        if (spacedDashIdx > 0) {
            val candidate = body.substring(0, spacedDashIdx).trim()
            normalizeValidatedPrefix(candidate)?.let { return it }
        }

        // 4. Slash delimiter for short country/tag codes: "IN/Hindi", "IN / Sports", "IN/"
        val slashIdx = body.indexOf('/')
        if (slashIdx > 0) {
            val candidate = body.substring(0, slashIdx).trim()
            val afterSlash = body.substring(slashIdx + 1).trimStart()
            val isRatioLike = candidate.all { it.isDigit() } &&
                afterSlash.isNotEmpty() &&
                afterSlash[0].isDigit()
            if (!isRatioLike && candidate.length in 2..4) {
                normalizeValidatedPrefix(candidate)?.let { return it }
            }
        }

        // 5. Tight uppercase dash tags: "UK-Sports", "FR-Cinema", "4K-Movies"
        // (avoids hyphenated words like "Sci-Fi", "Non-Stop", "All-Star")
        val tightDashIdx = body.indexOf('-')
        if (tightDashIdx in 2..4) {
            val candidate = body.substring(0, tightDashIdx)
            val isAllUpperCode = candidate.none { it.isWhitespace() } &&
                candidate.any { it.isLetter() } &&
                candidate.all { !it.isLetter() || it.isUpperCase() } &&
                !candidate.equals("SCI", ignoreCase = true)
            if (isAllUpperCode) {
                normalizeValidatedPrefix(candidate)?.let { return it }
            }
        }

        // 6. Decorative symbol prefix: "★ VIP", "★ VIP Movies", "⭐ 4K Cinema"
        if (hadLeadingBadge) {
            val firstTokenEnd = body.indexOfFirst { it.isWhitespace() }.let { if (it < 0) body.length else it }
            val rawToken = stripTrailingBadges(body.substring(0, firstTokenEnd))
            if (rawToken.length in 2..6) {
                normalizeValidatedPrefix(rawToken)?.let { return it }
            }
        }

        return null
    }

    fun groupCategoriesByPrefix(categories: List<CategoryEntity>): List<CategoryPrefixGroup> {
        if (categories.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, MutableList<CategoryEntity>>()
        for (category in categories) {
            val prefix = extractPrefix(category.name) ?: continue
            grouped.getOrPut(prefix) { ArrayList() }.add(category)
        }

        val groups = ArrayList<CategoryPrefixGroup>(grouped.size)
        for ((prefix, items) in grouped) {
            if (items.size < 2 && !isClearShortTagCode(prefix)) continue

            var visible = 0
            var hidden = 0
            val ids = ArrayList<Long>(items.size)
            for (item in items) {
                ids.add(item.id)
                if (item.isHidden) hidden++ else visible++
            }

            groups.add(
                CategoryPrefixGroup(
                    prefix = prefix,
                    displayLabel = DISPLAY_LABELS[prefix] ?: prefix,
                    categoryIds = ids,
                    visibleCount = visible,
                    hiddenCount = hidden
                )
            )
        }

        groups.sortWith(
            compareByDescending<CategoryPrefixGroup> { it.categoryIds.size }
                .thenBy { it.prefix }
        )
        return groups
    }

    private fun isClearShortTagCode(prefix: String): Boolean {
        if (prefix == "24/7") return true
        return prefix.length in 2..4 && prefix.all { it.isLetterOrDigit() }
    }

    private fun normalizeValidatedPrefix(raw: String): String? {
        val cleaned = stripTrailingBadges(stripLeadingBadges(raw.trim()).first)
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
        if (cleaned.length !in 2..12) return null

        val upper = cleaned.uppercase(Locale.US)
        if (upper == "24/7") return upper

        // Reject pure numbers (e.g. "12:30", "[2024]")
        if (upper.none { it.isLetter() }) return null

        // Allow single structured tokens (UK, USA, ARABIC, EX-YU, 4K, PT-BR) or compact 2-token tags (<= 6 chars e.g. "UK HD")
        val hasSpace = upper.indexOf(' ') >= 0
        if (hasSpace && upper.length > 6) return null

        val validChars = upper.all { ch ->
            ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch == '+' || ch == ' '
        }
        if (!validChars) return null
        if (!upper.first().isLetterOrDigit() || !upper.last().isLetterOrDigit()) return null

        return upper
    }

    private fun findEarliestDelimiter(text: String, delimiters: CharArray): Int {
        for (i in text.indices) {
            val ch = text[i]
            for (d in delimiters) {
                if (ch == d) return i
            }
        }
        return -1
    }

    private fun findEarliestSpacedDash(text: String): Int {
        for (i in text.indices) {
            val ch = text[i]
            var isDash = false
            for (d in DASH_DELIMITERS) {
                if (ch == d) {
                    isDash = true
                    break
                }
            }
            if (!isDash) continue
            val spaceBefore = i > 0 && text[i - 1].isWhitespace()
            val spaceOrEndAfter = i + 1 == text.length || text[i + 1].isWhitespace()
            if (spaceBefore || spaceOrEndAfter) {
                return i
            }
        }
        return -1
    }

    private fun stripLeadingBadges(input: String): Pair<String, Boolean> {
        var idx = 0
        var strippedAny = false
        while (idx < input.length) {
            val cp = Character.codePointAt(input, idx)
            val charCount = Character.charCount(cp)
            if (isBadgeCodePoint(cp)) {
                strippedAny = true
                idx += charCount
                while (idx < input.length && input[idx].isWhitespace()) {
                    idx++
                }
            } else {
                break
            }
        }
        return input.substring(idx) to strippedAny
    }

    private fun stripTrailingBadges(input: String): String {
        var end = input.length
        while (end > 0) {
            val cp = Character.codePointBefore(input, end)
            val charCount = Character.charCount(cp)
            if (isBadgeCodePoint(cp) || (charCount == 1 && input[end - 1].isWhitespace())) {
                end -= charCount
            } else {
                break
            }
        }
        return input.substring(0, end)
    }

    private fun isBadgeCodePoint(cp: Int): Boolean {
        if (cp == 0xFE0F || cp == 0x200D) return true
        if (cp <= 0xFFFF && Char(cp) in LEADING_BADGE_CHARS) return true
        if (cp >= 0x1F000 && Character.getType(cp) == Character.OTHER_SYMBOL.toInt()) return true
        return false
    }
}
