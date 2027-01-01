package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Locale

/**
 * Lightweight, zero-dependency LAN NAS WebDAV / HTTP share client supporting
 * Synology, QNAP, TrueNAS, Nextcloud, OpenWrt, and SMB-to-WebDAV gateways.
 *
 * Streams DVR recordings (`video/mp2t`) directly from disk without buffering into RAM,
 * and uploads VortixTV backup JSON snapshots with optional HTTP Basic Authentication.
 */
class NasShareClient(
    private val okHttpClient: OkHttpClient
) {
    suspend fun testShareConnection(
        shareUrl: String,
        username: String = "",
        password: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeShareBaseUrl(shareUrl)

            val propfindReq = Request.Builder()
                .url(baseUrl)
                .method("PROPFIND", null)
                .header("Depth", "0")
                .applyBasicAuth(username, password)
                .build()

            okHttpClient.newCall(propfindReq).execute().use { resp ->
                when (resp.code) {
                    in CONNECTED_STATUS_CODES -> return@runCatching "NAS share connected (HTTP ${resp.code})"
                    401, 403 -> error("NAS authentication failed (HTTP ${resp.code}) — check username and password")
                }
            }

            val optionsReq = Request.Builder()
                .url(baseUrl)
                .method("OPTIONS", null)
                .applyBasicAuth(username, password)
                .build()

            okHttpClient.newCall(optionsReq).execute().use { optResp ->
                when (optResp.code) {
                    in CONNECTED_STATUS_CODES -> return@runCatching "NAS share connected via OPTIONS (HTTP ${optResp.code})"
                    401, 403 -> error("NAS authentication failed (HTTP ${optResp.code}) — check username and password")
                }
            }

            val headReq = Request.Builder()
                .url(baseUrl)
                .head()
                .applyBasicAuth(username, password)
                .build()

            okHttpClient.newCall(headReq).execute().use { headResp ->
                when (headResp.code) {
                    in CONNECTED_STATUS_CODES -> "NAS share connected via HEAD (HTTP ${headResp.code})"
                    401, 403 -> error("NAS authentication failed (HTTP ${headResp.code}) — check username and password")
                    else -> error("NAS share unreachable or rejected request (HTTP ${headResp.code})")
                }
            }
        }
    }

    suspend fun uploadDvrRecording(
        shareUrl: String,
        username: String,
        password: String,
        file: File,
        remoteFileName: String = file.name
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeShareBaseUrl(shareUrl)
            require(file.exists() && file.isFile && file.canRead()) {
                "Local DVR recording file not found: ${file.name}"
            }

            val safeName = sanitizeRemoteFileName(remoteFileName, file.name.ifBlank { "recording.ts" })
            val dvrDirUrl = resolveChildUrl(baseUrl, DVR_FOLDER_NAME).toString().trimEnd('/') + "/"

            // Ensure VortixTV-DVR/ directory exists on WebDAV shares; ignore 405/409 (already exists / unsupported)
            val mkcolReq = Request.Builder()
                .url(dvrDirUrl)
                .method("MKCOL", null)
                .applyBasicAuth(username, password)
                .build()
            runCatching {
                okHttpClient.newCall(mkcolReq).execute().use { mkResp ->
                    if (mkResp.code == 401 || mkResp.code == 403) {
                        error("NAS authentication failed (HTTP ${mkResp.code}) — check username and password")
                    }
                    // 201 Created, 200/204, 405 Method Not Allowed, 409 Conflict -> continue to PUT
                }
            }.onFailure { err ->
                if (err is IllegalStateException && err.message?.contains("authentication failed", ignoreCase = true) == true) {
                    throw err
                }
            }

            val targetUrl = resolveChildUrl(baseUrl, DVR_FOLDER_NAME, safeName)
            val putReq = Request.Builder()
                .url(targetUrl)
                .put(file.asRequestBody(TS_MEDIA_TYPE))
                .applyBasicAuth(username, password)
                .build()

            okHttpClient.newCall(putReq).execute().use { putResp ->
                if (putResp.code == 401 || putResp.code == 403) {
                    error("NAS authentication failed (HTTP ${putResp.code}) — check username and password")
                }
                if (!putResp.isSuccessful) {
                    error("NAS DVR upload failed (HTTP ${putResp.code})")
                }
                "Uploaded $safeName (${formatByteSize(file.length())}) to NAS/$DVR_FOLDER_NAME/"
            }
        }
    }

    suspend fun uploadBackupJson(
        shareUrl: String,
        username: String,
        password: String,
        json: String,
        fileName: String = DEFAULT_BACKUP_FILENAME
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeShareBaseUrl(shareUrl)
            val safeName = sanitizeRemoteFileName(fileName, DEFAULT_BACKUP_FILENAME)
            val targetUrl = resolveChildUrl(baseUrl, safeName)
            val payloadBytes = json.toByteArray(Charsets.UTF_8)

            val putReq = Request.Builder()
                .url(targetUrl)
                .put(payloadBytes.toRequestBody(JSON_MEDIA_TYPE))
                .applyBasicAuth(username, password)
                .build()

            okHttpClient.newCall(putReq).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) {
                    error("NAS authentication failed (HTTP ${resp.code}) — check username and password")
                }
                if (!resp.isSuccessful) {
                    error("NAS backup upload failed (HTTP ${resp.code})")
                }
                "Uploaded $safeName (${formatByteSize(payloadBytes.size.toLong())}) to NAS"
            }
        }
    }

    private fun Request.Builder.applyBasicAuth(username: String, password: String): Request.Builder {
        if (username.isNotBlank() || password.isNotBlank()) {
            header("Authorization", Credentials.basic(username.trim(), password, Charsets.UTF_8))
        }
        return this
    }

    companion object {
        const val DVR_FOLDER_NAME = "VortixTV-DVR"
        const val DEFAULT_BACKUP_FILENAME = "vortixtv-nas-backup.vortix.json"

        private val CONNECTED_STATUS_CODES = setOf(200, 204, 207, 301, 302)
        private val TS_MEDIA_TYPE = "video/mp2t".toMediaType()
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun normalizeShareBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            require(trimmed.isNotEmpty()) {
                "Enter your NAS WebDAV/HTTP share URL (e.g. http://nas-ip:5005/share)"
            }
            if (trimmed.startsWith("smb://", ignoreCase = true) || trimmed.startsWith("\\\\")) {
                throw IllegalArgumentException(
                    "Direct smb:// shares are not supported over HTTP. Enable WebDAV on your NAS and enter its HTTP/WebDAV URL (e.g. http://nas-ip:5005/share), or use Android's SAF folder picker with an SMB provider."
                )
            }
            require(
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true)
            ) {
                "NAS share URL must start with http:// or https:// (e.g. http://nas-ip:5005/share)"
            }
            require(trimmed.toHttpUrlOrNull() != null) {
                "Invalid NAS share URL: $trimmed"
            }
            return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        }

        fun sanitizeRemoteFileName(rawName: String, fallback: String): String {
            val leaf = rawName.substringAfterLast('/').substringAfterLast('\\').trim()
            val cleaned = leaf.replace(Regex("[\\r\\n\\u0000]"), "").trimStart('.')
            return cleaned.ifBlank { fallback }
        }

        private fun resolveChildUrl(normalizedBaseWithSlash: String, vararg segments: String): HttpUrl {
            val base = normalizedBaseWithSlash.trimEnd('/').toHttpUrl()
            val builder = base.newBuilder()
            for (seg in segments) {
                if (seg.isNotEmpty()) {
                    builder.addPathSegment(seg)
                }
            }
            return builder.build()
        }

        private fun formatByteSize(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
            return String.format(Locale.US, "%.2f GB", mb / 1024.0)
        }
    }
}
