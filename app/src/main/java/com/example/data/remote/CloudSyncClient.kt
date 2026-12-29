package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Lightweight, zero-dependency WebDAV Cross-Device Sync client (Nextcloud, OwnCloud,
 * Synology NAS, Koofr, pCloud, Box, InfiniCLOUD, or self-hosted WebDAV).
 * Syncs VortixTV Schema v6 JSON backups seamlessly across TVs and phones.
 */
class CloudSyncClient(
    private val okHttpClient: OkHttpClient
) {
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(
        serverUrl: String,
        username: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeFolderUrl(serverUrl)
            val req = Request.Builder()
                .url(base)
                .method("PROPFIND", null)
                .header("Depth", "0")
                .applyBasicAuth(username, password)
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    in 200..299 -> "Connected (HTTP ${resp.code})"
                    401, 403 -> error("Authentication failed (HTTP ${resp.code})")
                    405 -> {
                        // Some WebDAV hosts reject PROPFIND on root but allow OPTIONS/GET
                        val optReq = Request.Builder().url(base).method("OPTIONS", null).applyBasicAuth(username, password).build()
                        okHttpClient.newCall(optReq).execute().use { optResp ->
                            if (optResp.isSuccessful) "Connected (HTTP ${optResp.code})"
                            else error("WebDAV server error (HTTP ${optResp.code})")
                        }
                    }
                    else -> error("Server responded HTTP ${resp.code}")
                }
            }
        }
    }

    suspend fun pushBackupJson(
        serverUrl: String,
        username: String,
        password: String,
        backupJson: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileUrl = resolveBackupFileUrl(serverUrl)
            val req = Request.Builder()
                .url(fileUrl)
                .put(backupJson.toByteArray(Charsets.UTF_8).toRequestBody(jsonType))
                .applyBasicAuth(username, password)
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Upload failed (HTTP ${resp.code})")
                "Uploaded ${backupJson.length / 1024} KB to Cloud Sync"
            }
        }
    }

    suspend fun pullBackupJson(
        serverUrl: String,
        username: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileUrl = resolveBackupFileUrl(serverUrl)
            val req = Request.Builder()
                .url(fileUrl)
                .get()
                .applyBasicAuth(username, password)
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (resp.code == 404) error("No cloud backup found yet — Push Backup first")
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val text = resp.body?.string().orEmpty()
                if (!text.trimStart().startsWith("{")) error("Remote file is not a valid VortixTV backup JSON")
                text
            }
        }
    }

    private fun Request.Builder.applyBasicAuth(username: String, password: String): Request.Builder {
        if (username.isNotBlank() || password.isNotBlank()) {
            header("Authorization", Credentials.basic(username.trim(), password))
        }
        return this
    }

    companion object {
        const val DEFAULT_SYNC_FILENAME = "vortixtv-sync.vortix.json"

        fun normalizeFolderUrl(raw: String): String {
            val trimmed = raw.trim()
            require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                "Enter a valid http:// or https:// WebDAV URL"
            }
            return if (trimmed.endsWith(".json", ignoreCase = true)) {
                trimmed.substringBeforeLast('/') + "/"
            } else if (trimmed.endsWith("/")) {
                trimmed
            } else {
                "$trimmed/"
            }
        }

        fun resolveBackupFileUrl(raw: String): String {
            val trimmed = raw.trim()
            require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                "Enter a valid http:// or https:// WebDAV URL"
            }
            return if (trimmed.endsWith(".json", ignoreCase = true)) {
                trimmed
            } else {
                normalizeFolderUrl(trimmed) + DEFAULT_SYNC_FILENAME
            }
        }
    }
}
