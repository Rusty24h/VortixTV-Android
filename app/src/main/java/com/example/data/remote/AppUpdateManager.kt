package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

enum class UpdateStage {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    PERMISSION_REQUIRED,
    ERROR
}

data class AppUpdateState(
    val stage: UpdateStage = UpdateStage.IDLE,
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
    val latestRelease: AppReleaseInfo? = null,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String = "",
    val message: String = ""
)

/**
 * Checks GitHub Releases for Rusty24h/VortixTV-Android, downloads the signature-matching APK
 * into cacheDir/updates/, validates PKZIP/APK headers, and launches Android's Package Installer
 * via FileProvider (handling Android 8+ REQUEST_INSTALL_PACKAGES cleanly).
 */
class AppUpdateManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val _state = MutableStateFlow(AppUpdateState())
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    suspend fun checkForUpdates(
        latestApiUrl: String = RELEASES_LATEST_API,
        listApiUrl: String = RELEASES_LIST_API,
        currentVersionOverride: String = BuildConfig.VERSION_NAME,
        preferDebug: Boolean = BuildConfig.DEBUG
    ): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        _state.value = _state.value.copy(
            stage = UpdateStage.CHECKING,
            currentVersion = currentVersionOverride,
            message = "Checking GitHub Releases…"
        )

        runCatching {
            var release: AppReleaseInfo? = null
            var lastHttpCode = 0

            val latestReq = Request.Builder()
                .url(latestApiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "VortixTV-Android/${currentVersionOverride}")
                .build()

            okHttpClient.newCall(latestReq).execute().use { resp ->
                lastHttpCode = resp.code
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    release = parseReleaseJson(body, preferDebug)
                }
            }

            // Fallback to /releases list if /releases/latest returned 404 (e.g. only pre-release published)
            if (release == null && lastHttpCode == 404 && listApiUrl.isNotBlank()) {
                val listReq = Request.Builder()
                    .url(listApiUrl)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "VortixTV-Android/${currentVersionOverride}")
                    .build()
                okHttpClient.newCall(listReq).execute().use { resp ->
                    lastHttpCode = resp.code
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        release = parseReleaseJson(body, preferDebug)
                    }
                }
            }

            val found = release
            if (found == null) {
                val msg = when (lastHttpCode) {
                    404 -> "No public GitHub release found yet (if Rusty24h/VortixTV-Android is private, make it public for in-app updates)."
                    403, 429 -> "GitHub API rate limit reached. Try again in a few minutes."
                    in 500..599 -> "GitHub Releases is temporarily unavailable (HTTP $lastHttpCode)."
                    else -> if (lastHttpCode in 200..299) {
                        "No APK release asset found on GitHub yet."
                    } else {
                        "Unable to reach GitHub Releases (HTTP $lastHttpCode)."
                    }
                }
                _state.value = _state.value.copy(
                    stage = if (lastHttpCode == 404) UpdateStage.UP_TO_DATE else UpdateStage.ERROR,
                    latestRelease = null,
                    message = msg
                )
                return@runCatching null
            }

            val newer = isNewerVersion(found.versionName, currentVersionOverride)
            _state.value = _state.value.copy(
                stage = if (newer) UpdateStage.UPDATE_AVAILABLE else UpdateStage.UP_TO_DATE,
                latestRelease = found,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                totalBytes = found.apkSizeBytes,
                message = if (newer) {
                    "Update ${found.tagName} is available!"
                } else {
                    "You are running the latest version (v$currentVersionOverride)."
                }
            )
            found
        }.onFailure { err ->
            _state.value = _state.value.copy(
                stage = UpdateStage.ERROR,
                message = "Update check failed: ${err.message ?: "Network error"}"
            )
        }
    }

    suspend fun downloadUpdate(release: AppReleaseInfo): Result<File> = withContext(Dispatchers.IO) {
        if (release.apkDownloadUrl.isBlank()) {
            val err = IllegalStateException("This release does not attach an installable .apk file.")
            _state.value = _state.value.copy(stage = UpdateStage.ERROR, message = err.message.orEmpty())
            return@withContext Result.failure(err)
        }

        _state.value = _state.value.copy(
            stage = UpdateStage.DOWNLOADING,
            latestRelease = release,
            downloadProgress = 0f,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
            message = "Downloading ${release.apkName}…"
        )

        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean up older downloaded APKs
            updatesDir.listFiles()?.forEach { old ->
                if (old.isFile) runCatching { old.delete() }
            }

            val safeName = release.apkName
                .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                .ifBlank { "VortixTV-update.apk" }
                .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }
            val tempFile = File(updatesDir, "$safeName.part")
            val finalFile = File(updatesDir, safeName)

            val req = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", "VortixTV-Android/${BuildConfig.VERSION_NAME}")
                .build()

            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Download HTTP ${resp.code}")
                val body = resp.body ?: error("Empty APK download body")
                val expectedTotal = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes

                var copied = 0L
                var lastEmit = 0L
                val buf = ByteArray(32 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            copied += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || copied == expectedTotal) {
                                lastEmit = now
                                val pct = if (expectedTotal > 0L) (copied.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f) else 0f
                                _state.value = _state.value.copy(
                                    stage = UpdateStage.DOWNLOADING,
                                    downloadProgress = pct,
                                    downloadedBytes = copied,
                                    totalBytes = expectedTotal,
                                    message = "Downloading ${release.apkName}…"
                                )
                            }
                        }
                        output.flush()
                    }
                }

                // Validate APK starts with PKZIP magic bytes (0x50 0x4B 0x03 0x04)
                val magic = ByteArray(4)
                val headerRead = tempFile.inputStream().use { it.read(magic) }
                val isZipApk = headerRead == 4 &&
                    magic[0] == 0x50.toByte() &&
                    magic[1] == 0x4B.toByte() &&
                    magic[2] == 0x03.toByte() &&
                    magic[3] == 0x04.toByte()
                if (!isZipApk) {
                    tempFile.delete()
                    error("Downloaded file is not a valid APK package.")
                }

                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
            }

            _state.value = _state.value.copy(
                stage = UpdateStage.READY_TO_INSTALL,
                downloadProgress = 1f,
                downloadedBytes = finalFile.length(),
                totalBytes = finalFile.length(),
                downloadedApkPath = finalFile.absolutePath,
                message = "Update downloaded (${formatSizeMb(finalFile.length())}). Ready to install."
            )
            finalFile
        }.onFailure { err ->
            _state.value = _state.value.copy(
                stage = UpdateStage.ERROR,
                message = "Download failed: ${err.message ?: "Unknown error"}"
            )
        }
    }

    fun canInstallPackages(ctx: Context = context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { ctx.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openUnknownSourcesPermissionSettings(ctx: Context = context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${ctx.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Launches Android's package installer for the downloaded APK using FileProvider.
     * Returns true if the installer intent was launched, false if unknown-sources permission is needed first.
     */
    fun launchApkInstaller(ctx: Context = context, apkPath: String = _state.value.downloadedApkPath): Boolean {
        val file = File(apkPath)
        if (!file.exists() || !file.isFile) {
            _state.value = _state.value.copy(
                stage = UpdateStage.ERROR,
                message = "Downloaded APK not found. Please download the update again."
            )
            return false
        }

        if (!canInstallPackages(ctx)) {
            _state.value = _state.value.copy(
                stage = UpdateStage.PERMISSION_REQUIRED,
                downloadedApkPath = file.absolutePath,
                message = "Enable \"Install unknown apps\" for VortixTV, then press Install Downloaded APK."
            )
            openUnknownSourcesPermissionSettings(ctx)
            return false
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                ctx,
                "${ctx.packageName}.fileprovider",
                file
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(installIntent)
            _state.value = _state.value.copy(
                stage = UpdateStage.READY_TO_INSTALL,
                message = "Installer opened for ${file.name}."
            )
            true
        }.getOrElse { err ->
            _state.value = _state.value.copy(
                stage = UpdateStage.ERROR,
                message = "Could not launch installer: ${err.message}"
            )
            false
        }
    }

    companion object {
        const val GITHUB_REPO_URL = "https://github.com/Rusty24h/VortixTV-Android"
        const val GITHUB_RELEASES_URL = "https://github.com/Rusty24h/VortixTV-Android/releases"
        const val KOFI_URL = "https://ko-fi.com/rusty24h"
        const val RELEASES_LATEST_API = "https://api.github.com/repos/Rusty24h/VortixTV-Android/releases/latest"
        const val RELEASES_LIST_API = "https://api.github.com/repos/Rusty24h/VortixTV-Android/releases?per_page=5"

        fun parseReleaseJson(rawJson: String, preferDebug: Boolean = false): AppReleaseInfo? {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return null
            val releaseObj: JSONObject = when {
                trimmed.startsWith("{") -> runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
                trimmed.startsWith("[") -> {
                    val arr = runCatching { JSONArray(trimmed) }.getOrNull() ?: return null
                    var picked: JSONObject? = null
                    for (i in 0 until arr.length()) {
                        val candidate = arr.optJSONObject(i) ?: continue
                        if (!candidate.optBoolean("draft", false)) {
                            picked = candidate
                            break
                        }
                    }
                    picked ?: return null
                }
                else -> return null
            }

            val tag = releaseObj.optString("tag_name").trim()
            if (tag.isEmpty()) return null
            val versionName = normalizeVersionString(tag)
            val title = releaseObj.optString("name").trim().ifBlank { "VortixTV $tag" }
            val body = releaseObj.optString("body").trim()
            val htmlUrl = releaseObj.optString("html_url").trim().ifBlank { GITHUB_RELEASES_URL }
            val publishedAt = releaseObj.optString("published_at").trim().substringBefore('T')

            val assets = releaseObj.optJSONArray("assets")
            val apkAsset = pickBestApkAsset(assets, preferDebug)

            return AppReleaseInfo(
                tagName = tag,
                versionName = versionName,
                title = title,
                releaseNotes = body,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                apkName = apkAsset?.optString("name").orEmpty(),
                apkDownloadUrl = apkAsset?.optString("browser_download_url").orEmpty(),
                apkSizeBytes = apkAsset?.optLong("size", 0L) ?: 0L
            )
        }

        fun pickBestApkAsset(assets: JSONArray?, preferDebug: Boolean): JSONObject? {
            if (assets == null || assets.length() == 0) return null
            val apkList = ArrayList<JSONObject>()
            for (i in 0 until assets.length()) {
                val obj = assets.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val url = obj.optString("browser_download_url").trim()
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    apkList.add(obj)
                }
            }
            if (apkList.isEmpty()) return null
            return if (preferDebug) {
                apkList.firstOrNull { it.optString("name").contains("debug", ignoreCase = true) }
                    ?: apkList.first()
            } else {
                apkList.firstOrNull { it.optString("name").contains("release", ignoreCase = true) }
                    ?: apkList.firstOrNull { !it.optString("name").contains("debug", ignoreCase = true) }
                    ?: apkList.first()
            }
        }

        fun normalizeVersionString(raw: String): String {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
                .trim()
        }

        /**
         * Semver comparison: returns true if [latestRaw] is strictly newer than [currentRaw].
         * Examples: "v1.1.0" > "1.0" -> true; "v1.0.0" > "1.0" -> false; "v2.0" > "1.9.9" -> true.
         */
        fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
            val latestParts = normalizeVersionString(latestRaw).split('.').map { it.toIntOrNull() ?: 0 }
            val currentParts = normalizeVersionString(currentRaw).split('.').map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(latestParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l > c) return true
                if (l < c) return false
            }
            return false
        }

        fun formatSizeMb(bytes: Long): String {
            if (bytes <= 0L) return "Unknown size"
            return String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
        }
    }
}
