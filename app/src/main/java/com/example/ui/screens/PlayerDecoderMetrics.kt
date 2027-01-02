package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
internal fun PlayerDecoderMetrics(exoPlayer: ExoPlayer, requestedAtMs: Long) {
    // The benchmark samples actual decoder output, including stalls, without logging stream identifiers.
    LaunchedEffect(exoPlayer, requestedAtMs) {
        while (true) {
            delay(10_000L)
            val stats = exoPlayer.videoDecoderCounters ?: continue
            stats.ensureUpdated()
            val format = exoPlayer.videoFormat ?: continue
            android.util.Log.d("VortixVideo", "at=${android.os.SystemClock.elapsedRealtime()} " +
                "position=${exoPlayer.currentPosition} playing=${exoPlayer.isPlaying} " +
                "size=${format.width}x${format.height} sourceFps=${format.frameRate} " +
                "rendered=${stats.renderedOutputBufferCount} dropped=${stats.droppedBufferCount} " +
                "skipped=${stats.skippedOutputBufferCount}")
        }
    }
}
