package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * Lightweight PCM AudioProcessor that shifts audio playback timing cleanly for Bluetooth
 * speakers/soundbars with lip-sync drift:
 * - Positive offsetMs (> 0): delays audio by inserting silence frames into the PCM ring buffer.
 * - Negative offsetMs (< 0): advances audio by trimming initial PCM frames on stream start/seek.
 */
@OptIn(UnstableApi::class)
class AudioSyncOffsetProcessor(initialOffsetMs: Long = 0L) : BaseAudioProcessor() {

    private val offsetMsRef = AtomicLong(initialOffsetMs.coerceIn(-500L, 500L))
    @Volatile
    private var bytesPerMs: Int = 0
    private var appliedOffsetMs: Long = 0L
    private var pendingSilenceBytes: Int = 0
    private var pendingDropBytes: Int = 0

    fun setOffsetMs(offsetMs: Long) {
        offsetMsRef.set(offsetMs.coerceIn(-500L, 500L))
    }

    fun getOffsetMs(): Long = offsetMsRef.get()

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)
        bytesPerMs = ((inputAudioFormat.sampleRate.toLong() * bpf) / 1000L).toInt().coerceAtLeast(bpf)
        return inputAudioFormat
    }

    override fun onFlush() {
        val ms = offsetMsRef.get()
        appliedOffsetMs = ms
        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)
        val bpm = bytesPerMs
        if (bpm <= 0 || ms == 0L) {
            pendingSilenceBytes = 0
            pendingDropBytes = 0
            return
        }
        val rawBytes = (abs(ms) * bpm.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val alignedBytes = (rawBytes / bpf) * bpf
        if (ms > 0L) {
            pendingSilenceBytes = alignedBytes
            pendingDropBytes = 0
        } else {
            pendingDropBytes = alignedBytes
            pendingSilenceBytes = 0
        }
    }

    override fun onReset() {
        bytesPerMs = 0
        appliedOffsetMs = 0L
        pendingSilenceBytes = 0
        pendingDropBytes = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)
        val bpm = bytesPerMs

        // Apply any live offset updates strictly on the audio thread, frame-aligned to bytesPerFrame
        val targetMs = offsetMsRef.get()
        if (targetMs != appliedOffsetMs && bpm > 0) {
            val deltaMs = targetMs - appliedOffsetMs
            appliedOffsetMs = targetMs
            val deltaBytes = (abs(deltaMs) * bpm.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val alignedDelta = (deltaBytes / bpf) * bpf
            if (deltaMs > 0L) {
                if (pendingDropBytes >= alignedDelta) {
                    pendingDropBytes -= alignedDelta
                } else {
                    pendingSilenceBytes += alignedDelta - pendingDropBytes
                    pendingDropBytes = 0
                }
            } else if (deltaMs < 0L) {
                if (pendingSilenceBytes >= alignedDelta) {
                    pendingSilenceBytes -= alignedDelta
                } else {
                    pendingDropBytes += alignedDelta - pendingSilenceBytes
                    pendingSilenceBytes = 0
                }
            }
        }

        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        // Trim leading PCM frames when negative offset is configured
        if (pendingDropBytes > 0) {
            val toDrop = (minOf(pendingDropBytes, remaining) / bpf) * bpf
            if (toDrop > 0) {
                inputBuffer.position(inputBuffer.position() + toDrop)
                pendingDropBytes -= toDrop
            }
            if (!inputBuffer.hasRemaining()) return
        }

        val inputBytes = inputBuffer.remaining()
        val silenceNow = if (pendingSilenceBytes > 0) {
            val chunk = (minOf(pendingSilenceBytes, 32_768) / bpf) * bpf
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
