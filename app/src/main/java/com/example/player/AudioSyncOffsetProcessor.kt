package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight PCM AudioProcessor that shifts audio playback timing cleanly for Bluetooth
 * speakers/soundbars with lip-sync drift:
 * - Positive offsetMs (> 0): delays audio by inserting silence frames into the PCM ring buffer.
 * - Negative offsetMs (< 0): advances audio by trimming initial PCM frames on stream start/seek.
 */
@OptIn(UnstableApi::class)
class AudioSyncOffsetProcessor(initialOffsetMs: Long = 0L) : BaseAudioProcessor() {

    private val offsetMsRef = AtomicLong(initialOffsetMs.coerceIn(-500L, 500L))
    private var bytesPerMs: Int = 0
    private var pendingSilenceBytes: Int = 0
    private var pendingDropBytes: Int = 0

    fun setOffsetMs(offsetMs: Long) {
        val clamped = offsetMs.coerceIn(-500L, 500L)
        val prev = offsetMsRef.getAndSet(clamped)
        if (clamped != prev && bytesPerMs > 0) {
            val delta = clamped - prev
            if (delta > 0L) {
                pendingSilenceBytes += (delta * bytesPerMs).toInt()
            } else if (delta < 0L) {
                pendingDropBytes += ((-delta) * bytesPerMs).toInt()
            }
        }
    }

    fun getOffsetMs(): Long = offsetMsRef.get()

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        bytesPerMs = ((inputAudioFormat.sampleRate * inputAudioFormat.bytesPerFrame) / 1000).coerceAtLeast(inputAudioFormat.bytesPerFrame)
        return inputAudioFormat
    }

    override fun onFlush() {
        val ms = offsetMsRef.get()
        val frameSize = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)
        if (ms > 0L && bytesPerMs > 0) {
            pendingSilenceBytes = ((ms * bytesPerMs).toInt() / frameSize) * frameSize
            pendingDropBytes = 0
        } else if (ms < 0L && bytesPerMs > 0) {
            pendingDropBytes = (((-ms) * bytesPerMs).toInt() / frameSize) * frameSize
            pendingSilenceBytes = 0
        } else {
            pendingSilenceBytes = 0
            pendingDropBytes = 0
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val frameSize = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)

        // Trim leading PCM frames when negative offset is configured
        if (pendingDropBytes > 0) {
            val toDrop = (minOf(pendingDropBytes, remaining) / frameSize) * frameSize
            if (toDrop > 0) {
                inputBuffer.position(inputBuffer.position() + toDrop)
                pendingDropBytes -= toDrop
            }
            if (!inputBuffer.hasRemaining()) return
        }

        val inputBytes = inputBuffer.remaining()
        val silenceNow = if (pendingSilenceBytes > 0) {
            val chunk = (minOf(pendingSilenceBytes, 32_768) / frameSize) * frameSize
            pendingSilenceBytes -= chunk
            chunk
        } else 0

        val out = replaceOutputBuffer(silenceNow + inputBytes)
        for (i in 0 until silenceNow) {
            out.put(0.toByte())
        }
        out.put(inputBuffer)
        out.flip()
    }
}
