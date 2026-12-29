package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.Metadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.id3.ChapterFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import java.util.Locale

data class MediaChapterMarker(
    val title: String,
    val startMs: Long,
    val endMs: Long
)

data class DetectedSkipWindows(
    val introStartMs: Long = -1L,
    val introEndMs: Long = -1L,
    val introLabel: String = "",
    val creditsStartMs: Long = -1L,
    val creditsLabel: String = ""
) {
    val hasIntroChapter: Boolean get() = introStartMs >= 0L && introEndMs > introStartMs + 5_000L
    val hasCreditsChapter: Boolean get() = creditsStartMs > 0L
}

/**
 * Extracts MP4 / MKV / ID3 media chapter markers (`CHAP` frames) during Media3 playback
 * to locate exact Intro / Opening / Recap and End-Credits / Outro chapter boundaries.
 * Falls back cleanly to user-configured `skipIntroSeconds` and final-45s window when absent.
 */
@OptIn(UnstableApi::class)
object ChapterSkipDetector {

    private val introKeywords = listOf(
        "intro", "opening", "opening credits", "opening theme", "theme song",
        "title sequence", "main titles", "recap", "previously on", "op"
    )
    private val creditsKeywords = listOf(
        "credits", "end credits", "closing credits", "outro", "ending",
        "ending theme", "post-credit", "post credit", "ed"
    )

    fun extractChaptersFromMetadata(metadata: Metadata): List<MediaChapterMarker> {
        val result = mutableListOf<MediaChapterMarker>()
        for (i in 0 until metadata.length()) {
            val entry = metadata.get(i)
            if (entry is ChapterFrame) {
                var title = entry.chapterId
                for (subIdx in 0 until entry.subFrameCount) {
                    val sub = entry.getSubFrame(subIdx)
                    if (sub is TextInformationFrame && (sub.id == "TIT2" || sub.id == "TT2")) {
                        val candidate = sub.values.firstOrNull()?.trim().orEmpty()
                        if (candidate.isNotEmpty()) {
                            title = candidate
                            break
                        }
                    }
                }
                val start = entry.startTimeMs.toLong().coerceAtLeast(0L)
                val end = entry.endTimeMs.toLong().coerceAtLeast(start)
                result += MediaChapterMarker(title = title, startMs = start, endMs = end)
            }
        }
        return result.sortedBy { it.startMs }
    }

    fun detectSkipWindows(
        chapters: List<MediaChapterMarker>,
        durationMs: Long
    ): DetectedSkipWindows {
        if (chapters.isEmpty()) return DetectedSkipWindows()

        var introStart = -1L
        var introEnd = -1L
        var introLabel = ""
        var creditsStart = -1L
        var creditsLabel = ""

        for (ch in chapters) {
            val norm = ch.title.trim().lowercase(Locale.US)
            if (norm.isEmpty()) continue

            // Intro chapter typically starts within the first 10 minutes
            if (introStart < 0L && ch.startMs <= 600_000L && matchesAnyKeyword(norm, introKeywords)) {
                introStart = ch.startMs
                introEnd = ch.endMs
                introLabel = if (norm.contains("recap") || norm.contains("previously")) "Skip Recap" else "Skip Intro"
            }

            // Credits / Outro chapter typically sits in the final 35% of the video
            val isNearEnd = durationMs <= 0L || ch.startMs >= (durationMs * 0.65).toLong()
            if (creditsStart < 0L && isNearEnd && matchesAnyKeyword(norm, creditsKeywords)) {
                creditsStart = ch.startMs
                creditsLabel = ch.title.trim().ifBlank { "End Credits" }
            }
        }

        return DetectedSkipWindows(
            introStartMs = introStart,
            introEndMs = introEnd,
            introLabel = introLabel,
            creditsStartMs = creditsStart,
            creditsLabel = creditsLabel
        )
    }

    private fun matchesAnyKeyword(normalizedTitle: String, keywords: List<String>): Boolean {
        return keywords.any { kw ->
            if (kw.length <= 2) {
                normalizedTitle == kw || normalizedTitle.startsWith("$kw ") || normalizedTitle.endsWith(" $kw")
            } else {
                normalizedTitle.contains(kw)
            }
        }
    }
}
