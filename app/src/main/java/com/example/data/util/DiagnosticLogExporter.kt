package com.example.data.util

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.VortixSettings
import com.example.player.DeviceDrmCapabilities
import com.example.player.VortixPlayerFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Privacy-safe diagnostic log & crash trace exporter for VortixTV support bundles.
 *
 * Redacts all credentials, tokens, API keys, HTTP Authorization/Cookie headers,
 * MAC addresses, `VTX1:` sync strings, Xtream credential paths/queries, and
 * embedded URL userinfo before persisting or exporting.
 */
object DiagnosticLogExporter {

    const val CRASH_LOG_FILENAME = "vortix_last_crash.log"
    private const val MAX_CRASH_LOG_BYTES = 64 * 1024
    private const val MAX_LOGCAT_LINES = 200
    private const val MAX_LOGCAT_BYTES = 64 * 1024

    private val VTX1_SYNC_REGEX = Regex("""(?i)\bVTX1:[A-Za-z0-9+/=_-]{4,}""")
    private val URL_USERINFO_REGEX = Regex("""(?i)\b((?:https?|rtsp|rtmp|smb|ftp|davs?)://)([^/\s@:]+):([^/\s@]+)@""")
    private val XTREAM_PATH_REGEX = Regex("""(?i)(/(?:live|movie|series|timeshift)/)([^/\s?#]+)/([^/\s?#]+)(/)""")
    private val JSON_SECRET_REGEX = Regex(
        """(?i)("(?:password|pass|pwd|passwd|token|access_token|accessToken|refresh_token|refreshToken|stalkerToken|api_key|apiKey|tmdbApiKey|openSubtitlesApiKey|secret|client_secret|clientSecret|traktClientSecret|traktAccessToken|traktRefreshToken|webdavPassword|nasSharePassword|parentalPin|authorization|cookie|set-cookie|x-api-key|api-key)"\s*:\s*")([^"]*)(")"""
    )
    private val AUTH_COOKIE_HEADER_REGEX = Regex(
        """(?im)(?<!")(\b(?:Proxy-)?Authorization|\bSet-Cookie|\bCookie|\bX-Api-Key|\bApi-Key)\s*:\s*([^\r\n]+)"""
    )
    private val QUERY_SECRET_REGEX = Regex(
        """(?im)((?:^|[?&\s;,(\[])(?:username|password|pass|pwd|token|access_token|refresh_token|api_key|apikey|api-key|secret|client_secret|auth|signature|sig|mac|__hdnea__|hdnea|hdntl|hdnts|wmsauthsign)=)([^&\s#"';,)\]]+)"""
    )
    private val KEY_VALUE_SECRET_REGEX = Regex(
        """(?i)\b([a-z0-9_-]*(?:password|passwd|pwd|api[\s_-]?key|access[_-]?token|refresh[_-]?token|auth[_-]?token|stalker[_-]?token|client[_-]?secret|secret[_-]?key|token|secret)\s*[:=]\s*)([^\s,;&"'}\]]+)"""
    )
    private val BEARER_BASIC_REGEX = Regex("""(?i)\b((?:Bearer|Basic)\s+)([A-Za-z0-9._~+/=-]{6,})""")
    private val MAC_ADDRESS_REGEX = Regex("""(?i)\b(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}\b""")
    private val ENCODED_MAC_REGEX = Regex("""(?i)\b(?:[0-9a-f]{2}%3a){5}[0-9a-f]{2}\b""")

    private class VortixCrashHandler(
        private val appContext: Context,
        private val previous: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            runCatching {
                val trace = StringWriter()
                PrintWriter(trace).use { pw ->
                    pw.println("=== VortixTV Uncaught Crash ===")
                    pw.println("Timestamp (UTC): ${formatUtcNow()}")
                    pw.println("App Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                    pw.println("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    pw.println("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                    pw.println("Thread: ${thread.name} (id=${thread.id})")
                    pw.println()
                    throwable.printStackTrace(pw)
                }
                val sanitized = sanitizeText(trace.toString())
                val capped = truncateUtf8(sanitized, MAX_CRASH_LOG_BYTES)
                File(appContext.filesDir, CRASH_LOG_FILENAME).writeBytes(capped)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    @Synchronized
    fun installCrashHandler(context: Context) {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is VortixCrashHandler) return
        Thread.setDefaultUncaughtExceptionHandler(
            VortixCrashHandler(context.applicationContext, current)
        )
    }

    fun sanitizeText(raw: String): String {
        if (raw.isEmpty()) return raw
        var out = raw
        out = VTX1_SYNC_REGEX.replace(out, "VTX1:[REDACTED]")
        out = URL_USERINFO_REGEX.replace(out, "$1[REDACTED]:[REDACTED]@")
        out = XTREAM_PATH_REGEX.replace(out, "$1[REDACTED]/[REDACTED]$4")
        out = JSON_SECRET_REGEX.replace(out, "$1[REDACTED]$3")
        out = AUTH_COOKIE_HEADER_REGEX.replace(out, "$1: [REDACTED]")
        out = QUERY_SECRET_REGEX.replace(out, "$1[REDACTED]")
        out = KEY_VALUE_SECRET_REGEX.replace(out, "$1[REDACTED]")
        out = BEARER_BASIC_REGEX.replace(out, "$1[REDACTED]")
        out = MAC_ADDRESS_REGEX.replace(out, "[REDACTED]")
        out = ENCODED_MAC_REGEX.replace(out, "[REDACTED]")
        return out
    }

    fun buildSanitizedReport(
        context: Context,
        settings: VortixSettings,
        providers: List<ProviderEntity>,
        drmCapabilities: DeviceDrmCapabilities,
        includeLogcat: Boolean = true
    ): String {
        val appContext = context.applicationContext
        val sb = StringBuilder(4096)

        sb.appendLine("====================================================")
        sb.appendLine("VortixTV Android Diagnostic Report (Sanitized)")
        sb.appendLine("====================================================")
        sb.appendLine("Generated (UTC): ${formatUtcNow()}")
        sb.appendLine("App Version: ${BuildConfig.VERSION_NAME} (versionCode=${BuildConfig.VERSION_CODE})")
        sb.appendLine("Build Type: ${if (BuildConfig.DEBUG) "debug" else "release"}")
        sb.appendLine("Package: ${appContext.packageName}")
        sb.appendLine()

        sb.appendLine("--- Recent local timings ---")
        sb.appendLine(ExperienceMetrics.report())
        sb.appendLine("--- Device & Memory ---")
        sb.appendLine("Android Version: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        sb.appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
        sb.appendLine("Supported ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "unknown" }}")
        val memSummary = readMemorySummary(appContext)
        sb.appendLine("RAM: $memSummary")
        sb.appendLine("JVM Max Heap: ${Runtime.getRuntime().maxMemory() / (1024L * 1024L)} MB")
        sb.appendLine()

        sb.appendLine("--- Media, DRM & Decoders ---")
        sb.appendLine("DRM Probed: ${drmCapabilities.isProbed}")
        sb.appendLine("Widevine: supported=${drmCapabilities.widevineSupported}, level=${drmCapabilities.widevineSecurityLevel}")
        sb.appendLine("PlayReady: supported=${drmCapabilities.playReadySupported}")
        sb.appendLine("ClearKey: supported=${drmCapabilities.clearKeySupported}")
        val ffmpegAvailable = runCatching { VortixPlayerFactory.detectFfmpegAudioAvailable() }.getOrDefault(false)
        sb.appendLine("FFmpeg Audio Extension: ${if (ffmpegAvailable) "Available" else "Unavailable"}")
        sb.appendLine()

        sb.appendLine("--- Settings Summary (Non-Secret) ---")
        sb.appendLine("Theme / Surface / Language: ${settings.accentTheme.name} / ${settings.surfaceStyle.name} / ${settings.appLanguage}")
        sb.appendLine("Buffer Profile: ${settings.bufferProfile.name} (preferredFormat=${settings.preferredStreamFormat.name})")
        sb.appendLine("Hardware Decoding: ${settings.preferHardwareDecoding} | Audio Passthrough: ${settings.audioPassthroughEnabled}")
        sb.appendLine("Auto Frame Rate: ${settings.autoFrameRateEnabled} (nonSeamless=${settings.nonSeamlessAutoFrameRate})")
        sb.appendLine("Low-RAM Mode: ${settings.lowRamMode} | External Player: ${settings.externalPlayerMode.name}")
        sb.appendLine("Timeshift Buffer: ${settings.timeshiftBufferMinutes}m | Auto-Reconnect: ${settings.autoReconnectStream}")
        sb.appendLine("Auto-Tune Reminders: ${settings.autoTuneReminders} | Parental Lock Enabled: ${settings.parentalLockEnabled}")
        sb.appendLine("DVR Padding: -${settings.dvrStartPaddingMinutes}m / +${settings.dvrEndPaddingMinutes}m | Custom DVR Folder Set: ${settings.dvrFolderTreeUri.isNotBlank()}")
        sb.appendLine("TMDB Enabled: ${settings.tmdbEnrichmentEnabled} (customKeySet=${settings.tmdbApiKey.isNotBlank()})")
        sb.appendLine("OpenSubtitles Free: ${settings.onlineSubtitlesFreeEnabled} (customKeySet=${settings.openSubtitlesApiKey.isNotBlank()})")
        sb.appendLine("Trakt Connected: ${settings.traktAccessToken.isNotBlank()} (autoScrobble=${settings.traktAutoScrobble})")
        sb.appendLine("WebDAV Sync Configured: ${settings.webdavUrl.isNotBlank()} (autoSync=${settings.webdavAutoSyncEnabled})")
        sb.appendLine("NAS Share Configured: ${settings.nasShareUrl.isNotBlank()} (autoUploadDvr=${settings.nasAutoUploadDvr}, autoUploadBackup=${settings.nasAutoUploadBackup})")
        sb.appendLine()

        sb.appendLine("--- Providers Summary (Redacted) ---")
        val m3uCount = providers.count { it.type == ProviderType.M3U }
        val xtreamCount = providers.count { it.type == ProviderType.XTREAM }
        val stalkerCount = providers.count { it.type == ProviderType.STALKER }
        val activeCount = providers.count { it.isActive }
        sb.appendLine("Total Providers: ${providers.size} (Active: $activeCount)")
        sb.appendLine("By Type: M3U=$m3uCount, XTREAM=$xtreamCount, STALKER=$stalkerCount")
        sb.appendLine(
            "Indexed Totals: Live=${providers.sumOf { it.channelCount }}, " +
                "Movies=${providers.sumOf { it.vodCount }}, " +
                "Series=${providers.sumOf { it.seriesCount }}"
        )
        sb.appendLine()

        sb.appendLine("--- Last Recorded Crash ---")
        val crashFile = File(appContext.filesDir, CRASH_LOG_FILENAME)
        val crashText = runCatching {
            if (crashFile.exists() && crashFile.isFile && crashFile.canRead()) {
                crashFile.readText(Charsets.UTF_8).trim()
            } else {
                ""
            }
        }.getOrDefault("")
        if (crashText.isNotEmpty()) {
            sb.appendLine(sanitizeText(crashText))
        } else {
            sb.appendLine("None recorded")
        }
        sb.appendLine()

        if (includeLogcat) {
            sb.appendLine("--- Recent Logcat (Last $MAX_LOGCAT_LINES Lines, Sanitized) ---")
            sb.appendLine(captureSanitizedLogcat())
        }

        return sanitizeText(sb.toString())
    }

    suspend fun exportReportToUri(
        context: Context,
        uri: Uri,
        report: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val sanitizedBytes = sanitizeText(report).toByteArray(Charsets.UTF_8)
            val outStream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination file for diagnostic report")
            outStream.use { os ->
                os.write(sanitizedBytes)
                os.flush()
            }
            sanitizedBytes.size
        }
    }

    private fun readMemorySummary(context: Context): String {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching "unavailable"
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val totalMb = memInfo.totalMem / (1024L * 1024L)
            val availMb = memInfo.availMem / (1024L * 1024L)
            "total=${totalMb}MB, avail=${availMb}MB, lowMemory=${memInfo.lowMemory}, isLowRamDevice=${am.isLowRamDevice}"
        }.getOrDefault("unavailable")
    }

    private fun captureSanitizedLogcat(): String {
        var process: Process? = null
        return runCatching {
            process = ProcessBuilder("logcat", "-d", "-v", "time", "-t", MAX_LOGCAT_LINES.toString())
                .redirectErrorStream(true)
                .start()
            val collected = ArrayList<String>(MAX_LOGCAT_LINES)
            var byteCount = 0
            BufferedReader(InputStreamReader(process!!.inputStream, Charsets.UTF_8)).use { reader ->
                while (collected.size < MAX_LOGCAT_LINES && byteCount < MAX_LOGCAT_BYTES) {
                    val line = reader.readLine() ?: break
                    val clean = sanitizeText(line)
                    collected.add(clean)
                    byteCount += clean.length + 1
                }
            }
            if (collected.isEmpty()) "(no logcat lines available)" else collected.joinToString("\n")
        }.getOrElse {
            "(logcat unavailable in this environment)"
        }.also {
            runCatching { process?.destroy() }
        }
    }

    private fun formatUtcNow(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun truncateUtf8(text: String, maxBytes: Int): ByteArray {
        val raw = text.toByteArray(Charsets.UTF_8)
        if (raw.size <= maxBytes) return raw
        var end = maxBytes
        while (end > 0 && (raw[end].toInt() and 0xC0) == 0x80) {
            end--
        }
        return raw.copyOf(end)
    }
}
