package com.example.ui.screens

import java.util.Locale

internal fun computeAdaptiveSeekStepMs(streakCount: Int): Long = when {
    streakCount <= 3 -> 10_000L
    streakCount <= 7 -> 30_000L
    streakCount <= 12 -> 120_000L
    else -> 300_000L
}

internal fun formatAdaptiveSeekStep(stepMs: Long): String {
    val sec = (stepMs / 1000L).coerceAtLeast(1L)
    return if (sec >= 60L && sec % 60L == 0L) "${sec / 60L}m" else "${sec}s"
}

internal fun formatSeekClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
}
