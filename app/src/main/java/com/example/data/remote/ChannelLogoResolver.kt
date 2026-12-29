package com.example.data.remote

import com.example.data.model.StreamItemEntity
import java.util.Locale

/**
 * Resolves the highest-priority channel logo URL:
 * 1. User-defined per-channel custom logo override (`customLogoUrl`)
 * 2. Provider playlist logo (`logoUrl`)
 * 3. Community `tv-logos` CDN fallback matched cleanly from normalized channel titles
 *    (strips country prefixes like "US|", "[UK]", quality suffixes like "4K/FHD/HEVC/RAW").
 */
object ChannelLogoResolver {
    private const val TV_LOGOS_CDN = "https://raw.githubusercontent.com/tv-logo/tv-logos/main/logos"

    private val countryPrefixRegex = Regex("""^(?:\[[A-Za-z]{2,4}\]|[A-Za-z]{2,4}\s*[\|:\-/\u2022])\s*""")
    private val qualitySuffixRegex = Regex(
        """(?i)\b(?:4k|8k|uhd|fhd|hd|sd|hevc|h\.?265|h\.?264|raw|vip|dolby|atmos|hdr|hdr10|50fps|60fps|3840p|2160p|1080p|720p|backup|multi)\b"""
    )
    private val bracketTagRegex = Regex("""[\(\[\{][^\)\]\}]*[\)\]\}]""")
    private val nonAlnumRegex = Regex("""[^a-z0-9]+""")

    private val knownChannelMap: Map<String, String> = mapOf(
        "espn" to "united-states/espn-us.png",
        "espn-2" to "united-states/espn-2-us.png",
        "hbo" to "united-states/hbo-us.png",
        "cnn" to "united-states/cnn-us.png",
        "fox-news" to "united-states/fox-news-us.png",
        "abc" to "united-states/abc-us.png",
        "cbs" to "united-states/cbs-us.png",
        "nbc" to "united-states/nbc-us.png",
        "tnt" to "united-states/tnt-us.png",
        "discovery" to "united-states/discovery-channel-us.png",
        "discovery-channel" to "united-states/discovery-channel-us.png",
        "national-geographic" to "united-states/national-geographic-us.png",
        "nat-geo" to "united-states/national-geographic-us.png",
        "cartoon-network" to "united-states/cartoon-network-us.png",
        "disney-channel" to "united-states/disney-channel-us.png",
        "mtv" to "united-states/mtv-us.png",
        "bbc-one" to "united-kingdom/bbc-one-uk.png",
        "bbc-two" to "united-kingdom/bbc-two-uk.png",
        "bbc-news" to "united-kingdom/bbc-news-uk.png",
        "sky-sports" to "united-kingdom/sky-sports-main-event-uk.png",
        "sky-news" to "united-kingdom/sky-news-uk.png",
        "itv-1" to "united-kingdom/itv-1-uk.png",
        "tf1" to "france/tf1-fr.png",
        "france-2" to "france/france-2-fr.png",
        "france-24" to "france/france-24-fr.png",
        "france24" to "france/france-24-fr.png",
        "canal-plus" to "france/canal-plus-fr.png",
        "euronews" to "international/euronews-int.png",
        "al-jazeera" to "international/al-jazeera-english-int.png",
        "bein-sports" to "france/bein-sports-1-fr.png",
        "bein-sports-1" to "france/bein-sports-1-fr.png",
        "bein-sports-2" to "france/bein-sports-2-fr.png",
        "eurosport-1" to "international/eurosport-1-int.png",
        "eurosport-2" to "international/eurosport-2-int.png",
        "dazn" to "international/dazn-int.png",
        "bloomberg" to "united-states/bloomberg-tv-us.png",
        "dw" to "germany/dw-de.png",
        "ard" to "germany/das-erste-de.png",
        "zdf" to "germany/zdf-de.png",
        "rai-1" to "italy/rai-1-it.png",
        "mbc-1" to "arabia/mbc-1-ar.png",
        "mbc-2" to "arabia/mbc-2-ar.png",
        "mbc-action" to "arabia/mbc-action-ar.png"
    )

    fun resolveLogoUrl(item: StreamItemEntity): String {
        if (item.customLogoUrl.isNotBlank()) return item.customLogoUrl.trim()
        if (item.logoUrl.isNotBlank()) return item.logoUrl.trim()
        return buildCommunityLogoUrl(item.title)
    }

    fun normalizeChannelSlug(rawTitle: String): String {
        var s = rawTitle.trim()
        repeat(2) { s = countryPrefixRegex.replace(s, "").trim() }
        s = bracketTagRegex.replace(s, " ")
        s = qualitySuffixRegex.replace(s, " ")
        s = s.lowercase(Locale.US)
        s = nonAlnumRegex.replace(s, "-").trim('-')
        return s
    }

    fun buildCommunityLogoUrl(rawTitle: String): String {
        val slug = normalizeChannelSlug(rawTitle)
        if (slug.isBlank()) return ""
        knownChannelMap[slug]?.let { return "$TV_LOGOS_CDN/$it" }
        // Prefix match for numbered/regional variants (e.g. "espn-us-east" -> "espn")
        val prefixHit = knownChannelMap.entries.firstOrNull { (key, _) ->
            slug.startsWith("$key-") || slug == key
        }
        return if (prefixHit != null) "$TV_LOGOS_CDN/${prefixHit.value}" else ""
    }
}
