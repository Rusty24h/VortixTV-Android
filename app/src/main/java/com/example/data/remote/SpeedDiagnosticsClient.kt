package com.example.data.remote

import com.example.data.model.BufferProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SpeedDiagnosticReport(
    val latencyMs: Long,
    val jitterMs: Long,
    val downloadMbps: Double,
    val ratingLabel: String,
    val recommendedBuffer: BufferProfile,
    val summary: String
)

/**
 * Built-in IPTV network latency, jitter, sustained throughput, and buffer recommendation
 * diagnostics client (ported from VortixTV `/speed-diag`).
 */
class SpeedDiagnosticsClient(
    private val okHttpClient: OkHttpClient
) {

    private val diagClient: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .cache(null)
        .retryOnConnectionFailure(false)
        .build()

    suspend fun runDiagnostics(
        probeUrl: String = DEFAULT_PROBE_URL,
        latencyUrl: String = DEFAULT_LATENCY_URL
    ): Result<SpeedDiagnosticReport> = withContext(Dispatchers.IO) {
        try {
            val latencySamples = ArrayList<Long>(LATENCY_PROBE_COUNT)
            var lastError: Throwable? = null

            // Phase 1: 3 lightweight HTTP HEAD/GET latency probes
            var activeLatencyUrl = latencyUrl
            for (attempt in 0 until LATENCY_PROBE_COUNT) {
                currentCoroutineContext().ensureActive()
                val probeResult = measureLatencyProbe(activeLatencyUrl)
                if (probeResult.isSuccess) {
                    latencySamples.add(probeResult.getOrThrow())
                } else {
                    lastError = probeResult.exceptionOrNull()
                    // Fall back to probeUrl HEAD if primary latencyUrl failed on first attempt
                    if (attempt == 0) {
                        if (activeLatencyUrl != probeUrl && probeUrl.isNotBlank()) {
                            val fallbackResult = measureLatencyProbe(probeUrl)
                            if (fallbackResult.isSuccess) {
                                activeLatencyUrl = probeUrl
                                latencySamples.add(fallbackResult.getOrThrow())
                            } else {
                                lastError = fallbackResult.exceptionOrNull() ?: lastError
                                break
                            }
                        } else {
                            break
                        }
                    }
                }
            }

            // Phase 2: Bounded 2 MB download throughput burst
            currentCoroutineContext().ensureActive()
            val throughputResult = measureDownloadBurst(probeUrl)
            var downloadMbps: Double? = null
            if (throughputResult.isSuccess) {
                val burst = throughputResult.getOrThrow()
                downloadMbps = burst.mbps
                if (latencySamples.isEmpty() && burst.ttfbMs > 0L) {
                    latencySamples.add(burst.ttfbMs)
                }
            } else {
                lastError = throughputResult.exceptionOrNull() ?: lastError
            }

            if (latencySamples.isEmpty() && downloadMbps == null) {
                return@withContext Result.failure(
                    lastError ?: IOException("Speed diagnostic endpoints are unreachable")
                )
            }

            val (medianLatencyMs, jitterMs) = computeLatencyStats(latencySamples)
            val measuredMbps = downloadMbps ?: 0.0
            val baseReport = evaluate(
                latencyMs = medianLatencyMs,
                jitterMs = jitterMs,
                downloadMbps = measuredMbps
            )

            val finalReport = if (downloadMbps == null) {
                baseReport.copy(
                    summary = "${baseReport.summary} (Throughput probe unreachable)"
                )
            } else {
                baseReport
            }
            Result.success(finalReport)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun measureLatencyProbe(url: String): Result<Long> = runCatching {
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "Invalid latency probe URL: $url"
        }
        val headReq = Request.Builder()
            .url(url)
            .head()
            .header("Cache-Control", "no-store, no-cache")
            .header("Pragma", "no-cache")
            .build()

        val startNs = System.nanoTime()
        diagClient.newCall(headReq).execute().use { resp ->
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            if (resp.code in 200..399) {
                return@runCatching elapsedMs
            }
            if (resp.code != 405 && resp.code != 501) {
                throw IOException("Latency probe returned HTTP ${resp.code}")
            }
        }

        // Fallback to lightweight GET when server rejects HEAD
        val getReq = Request.Builder()
            .url(url)
            .get()
            .header("Cache-Control", "no-store, no-cache")
            .header("Pragma", "no-cache")
            .header("Range", "bytes=0-1023")
            .build()

        val getStartNs = System.nanoTime()
        val call = diagClient.newCall(getReq)
        call.execute().use { resp ->
            if (resp.code !in 200..399) {
                throw IOException("Latency GET probe returned HTTP ${resp.code}")
            }
            resp.body?.byteStream()?.use { stream ->
                val discard = ByteArray(1024)
                stream.read(discard)
            }
            val elapsedMs = ((System.nanoTime() - getStartNs) / 1_000_000L).coerceAtLeast(1L)
            call.cancel()
            elapsedMs
        }
    }

    private data class BurstMeasurement(
        val bytesRead: Long,
        val ttfbMs: Long,
        val mbps: Double
    )

    private suspend fun measureDownloadBurst(url: String): Result<BurstMeasurement> {
        return try {
            require(url.startsWith("http://") || url.startsWith("https://")) {
                "Invalid throughput probe URL: $url"
            }
            val req = Request.Builder()
                .url(url)
                .get()
                .header("Cache-Control", "no-store, no-cache")
                .header("Pragma", "no-cache")
                .header("Accept-Encoding", "identity")
                .build()

            val call = diagClient.newCall(req)
            val reqStartNs = System.nanoTime()
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Throughput probe returned HTTP ${resp.code}")
                }
                val ttfbMs = ((System.nanoTime() - reqStartNs) / 1_000_000L).coerceAtLeast(1L)
                val body = resp.body ?: throw IOException("Throughput probe returned empty body")

                val transferStartNs = System.nanoTime()
                val buffer = ByteArray(16 * 1024)
                var totalBytes = 0L
                var stoppedEarly = false

                body.byteStream().use { stream ->
                    while (totalBytes < MAX_DOWNLOAD_BYTES) {
                        currentCoroutineContext().ensureActive()
                        val remaining = (MAX_DOWNLOAD_BYTES - totalBytes).coerceAtMost(buffer.size.toLong()).toInt()
                        val read = stream.read(buffer, 0, remaining)
                        if (read <= 0) break
                        totalBytes += read
                        val elapsedMs = (System.nanoTime() - transferStartNs) / 1_000_000L
                        if (elapsedMs >= MAX_DOWNLOAD_DURATION_MS) {
                            stoppedEarly = true
                            break
                        }
                    }
                }

                val transferNs = (System.nanoTime() - transferStartNs).coerceAtLeast(1_000_000L)
                if (stoppedEarly || totalBytes >= MAX_DOWNLOAD_BYTES) {
                    call.cancel()
                }
                if (totalBytes <= 0L) {
                    throw IOException("Throughput probe transferred 0 bytes")
                }

                val seconds = transferNs / 1_000_000_000.0
                val mbps = (totalBytes * 8.0) / seconds / 1_000_000.0
                Result.success(
                    BurstMeasurement(
                        bytesRead = totalBytes,
                        ttfbMs = ttfbMs,
                        mbps = mbps
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    companion object {
        const val DEFAULT_PROBE_URL = "https://speed.cloudflare.com/__down?bytes=2000000"
        const val DEFAULT_LATENCY_URL = "https://1.1.1.1/cdn-cgi/trace"

        private const val LATENCY_PROBE_COUNT = 3
        private const val MAX_DOWNLOAD_BYTES = 2L * 1024L * 1024L
        private const val MAX_DOWNLOAD_DURATION_MS = 10_000L

        fun evaluate(
            latencyMs: Long,
            jitterMs: Long,
            downloadMbps: Double
        ): SpeedDiagnosticReport {
            val safeLatency = latencyMs.coerceAtLeast(0L)
            val safeJitter = jitterMs.coerceAtLeast(0L)
            val safeMbps = if (downloadMbps.isFinite() && downloadMbps > 0.0) downloadMbps else 0.0

            val (ratingLabel, recommendedBuffer) = when {
                safeMbps >= 35.0 && safeLatency < 80L ->
                    "Ultra 4K UHD Ready" to BufferProfile.LOW_LATENCY
                safeMbps >= 15.0 && safeLatency < 150L ->
                    "Full HD / 4K Ready" to BufferProfile.BALANCED
                safeMbps >= 6.0 ->
                    "HD Ready (High Buffer Recommended)" to BufferProfile.HIGH_STABILITY
                else ->
                    "Low Bandwidth (Max Buffer Recommended)" to BufferProfile.VERY_LARGE
            }

            val speedText = String.format(Locale.US, "%.1f Mbps", safeMbps)
            val summary = "$speedText · ${safeLatency}ms ping (±${safeJitter}ms) · $ratingLabel · Buffer: ${recommendedBuffer.displayName}"

            return SpeedDiagnosticReport(
                latencyMs = safeLatency,
                jitterMs = safeJitter,
                downloadMbps = safeMbps,
                ratingLabel = ratingLabel,
                recommendedBuffer = recommendedBuffer,
                summary = summary
            )
        }

        internal fun computeLatencyStats(samplesMs: List<Long>): Pair<Long, Long> {
            if (samplesMs.isEmpty()) return 0L to 0L
            val sorted = samplesMs.map { it.coerceAtLeast(0L) }.sorted()
            val mid = sorted.size / 2
            val median = if (sorted.size % 2 == 1) {
                sorted[mid]
            } else {
                (sorted[mid - 1] + sorted[mid]) / 2L
            }
            val spread = (sorted.last() - sorted.first()).coerceAtLeast(0L)
            return median to spread
        }
    }
}
