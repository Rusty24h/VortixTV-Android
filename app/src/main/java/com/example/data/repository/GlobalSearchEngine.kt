package com.example.data.repository

import com.example.data.model.CategoryEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import java.text.Normalizer
import java.util.Locale

data class EpgSearchHit(
    val program: EpgProgramEntity,
    val channel: StreamItemEntity?,
    val isNow: Boolean,
    val score: Int
)

data class GlobalSearchResults(
    val query: String = "",
    val liveChannels: List<StreamItemEntity> = emptyList(),
    val epgPrograms: List<EpgSearchHit> = emptyList(),
    val movies: List<StreamItemEntity> = emptyList(),
    val series: List<StreamItemEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val isSearching: Boolean = false,
    val isSearchingRemote: Boolean = false,
    val remoteStatus: String = ""
) {
    val totalCount: Int
        get() = liveChannels.size + epgPrograms.size + movies.size + series.size + categories.size
}

/**
 * Ranked relevance scorer ported from VortixTV Tizen `scoreSearchTextMatch`.
 * Ranks exact (1000) > prefix (800) > whole-word (650) > word-prefix (580) >
 * substring (500) > multi-token (350) > secondary metadata (220).
 */
object GlobalSearchEngine {
    private val DIACRITICS_RE = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val PUNCT_RE = Regex("""[\-_'’.:/\\|()\[\]{},+!?@#%^&*=~`<>"]+""")
    private val MULTI_SPACE_RE = Regex("\\s+")

    fun normalizeComparable(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        val noDiacritics = DIACRITICS_RE.replace(decomposed, "")
        return PUNCT_RE.replace(noDiacritics.lowercase(Locale.US), " ")
            .replace(MULTI_SPACE_RE, " ")
            .trim()
    }

    fun scoreMatch(query: String, primary: String, secondary: String = ""): Int {
        val qRaw = query.trim().lowercase(Locale.US)
        if (qRaw.isEmpty()) return 0
        val pRaw = primary.trim().lowercase(Locale.US)
        if (pRaw == qRaw) return 1000
        if (pRaw.startsWith(qRaw)) return 800

        val qNorm = normalizeComparable(qRaw)
        val pNorm = normalizeComparable(pRaw)
        if (qNorm.isEmpty()) return 0

        if (pNorm == qNorm) return 1000
        if (pNorm.startsWith(qNorm)) return 800
        if (" $pNorm ".contains(" $qNorm ")) return 650
        if (" $pNorm".contains(" $qNorm")) return 580
        if (pRaw.contains(qRaw) || pNorm.contains(qNorm)) return 500

        val tokens = qNorm.split(' ').filter { it.isNotEmpty() }
        if (tokens.size > 1) {
            val allInPrimary = tokens.all { pRaw.contains(it) || pNorm.contains(it) }
            if (allInPrimary) {
                val allWordPrefix = tokens.all { " $pNorm".contains(" $it") }
                return if (allWordPrefix) 350 else 320
            }
        }

        if (secondary.isNotBlank()) {
            val sRaw = secondary.lowercase(Locale.US)
            val sNorm = normalizeComparable(sRaw)
            if (sRaw.contains(qRaw) || sNorm.contains(qNorm)) return 220
            if (tokens.size > 1) {
                val combined = "$pNorm $sNorm"
                if (tokens.all { combined.contains(it) }) return 150
            }
        }
        return 0
    }
}
