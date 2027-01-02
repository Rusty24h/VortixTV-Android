package com.example.ui.viewmodel

import com.example.data.backup.BackupManager
import com.example.data.local.PreferencesRepository
import com.example.data.model.VortixSettings
import com.example.data.remote.CloudSyncClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class WebDavSyncController(
    private val scope: CoroutineScope,
    private val preferencesRepository: PreferencesRepository,
    private val settings: StateFlow<VortixSettings>,
    private val backupManager: BackupManager,
    private val cloudSyncClient: CloudSyncClient?,
    private val showStatus: (String) -> Unit
) {
    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _cloudSyncStatusText = MutableStateFlow("")
    val cloudSyncStatusText: StateFlow<String> = _cloudSyncStatusText.asStateFlow()

    // Cross-Device WebDAV Cloud Sync
    fun setWebDavAutoSyncEnabled(enabled: Boolean) = scope.launch {
        preferencesRepository.update { it.copy(webdavAutoSyncEnabled = enabled) }
    }

    fun testWebDavConnection(url: String, username: String, password: String) {
        val client = cloudSyncClient ?: return
        val cleanUrl = url.trim().ifBlank { settings.value.webdavUrl.trim() }
        if (cleanUrl.isBlank()) {
            _cloudSyncStatusText.value = "Enter a WebDAV server URL first"
            showStatus("Enter a WebDAV server URL first")
            return
        }
        val cleanUser = username.trim()
        scope.launch {
            _isCloudSyncing.value = true
            _cloudSyncStatusText.value = "Testing WebDAV connection…"
            preferencesRepository.update {
                it.copy(
                    webdavUrl = cleanUrl,
                    webdavUsername = cleanUser,
                    webdavPassword = password
                )
            }
            client.testConnection(cleanUrl, cleanUser, password)
                .onSuccess { msg ->
                    _cloudSyncStatusText.value = msg
                    showStatus("WebDAV: $msg")
                }
                .onFailure { err ->
                    val msg = err.message ?: "Connection failed"
                    _cloudSyncStatusText.value = msg
                    showStatus("WebDAV failed: $msg")
                }
            _isCloudSyncing.value = false
        }
    }

    fun pushCloudSyncNow(url: String, username: String, password: String) {
        val client = cloudSyncClient ?: return
        val cleanUrl = url.trim().ifBlank { settings.value.webdavUrl.trim() }
        if (cleanUrl.isBlank()) {
            _cloudSyncStatusText.value = "Enter a WebDAV server URL first"
            showStatus("Enter a WebDAV server URL first")
            return
        }
        val cleanUser = username.trim()
        scope.launch {
            _isCloudSyncing.value = true
            _cloudSyncStatusText.value = "Uploading backup to WebDAV…"
            preferencesRepository.update {
                it.copy(
                    webdavUrl = cleanUrl,
                    webdavUsername = cleanUser,
                    webdavPassword = password
                )
            }
            runCatching {
                val json = backupManager.exportToJson()
                client.pushBackupJson(cleanUrl, cleanUser, password, json).getOrThrow()
            }.onSuccess { msg ->
                preferencesRepository.update { it.copy(webdavLastSyncMs = System.currentTimeMillis()) }
                _cloudSyncStatusText.value = msg
                showStatus("Cloud Sync: $msg")
            }.onFailure { err ->
                val msg = err.message ?: "Upload failed"
                _cloudSyncStatusText.value = "Push failed: $msg"
                showStatus("Cloud Sync failed: $msg")
            }
            _isCloudSyncing.value = false
        }
    }

    fun pullCloudSyncNow(url: String, username: String, password: String) {
        val client = cloudSyncClient ?: return
        val cleanUrl = url.trim().ifBlank { settings.value.webdavUrl.trim() }
        if (cleanUrl.isBlank()) {
            _cloudSyncStatusText.value = "Enter a WebDAV server URL first"
            showStatus("Enter a WebDAV server URL first")
            return
        }
        val cleanUser = username.trim()
        scope.launch {
            _isCloudSyncing.value = true
            _cloudSyncStatusText.value = "Downloading backup from WebDAV…"
            preferencesRepository.update {
                it.copy(
                    webdavUrl = cleanUrl,
                    webdavUsername = cleanUser,
                    webdavPassword = password
                )
            }
            runCatching {
                val rawJson = client.pullBackupJson(cleanUrl, cleanUser, password).getOrThrow()
                backupManager.importFromJson(rawJson)
            }.onSuccess { summary ->
                preferencesRepository.update {
                    it.copy(
                        webdavUrl = cleanUrl,
                        webdavUsername = cleanUser,
                        webdavPassword = password,
                        webdavLastSyncMs = System.currentTimeMillis()
                    )
                }
                val msg = "Restored ${summary.providersCount} sources, ${summary.favoritesCount} favorites & settings"
                _cloudSyncStatusText.value = msg
                showStatus("Cloud Sync: $msg")
            }.onFailure { err ->
                val msg = err.message ?: "Download failed"
                _cloudSyncStatusText.value = "Pull failed: $msg"
                showStatus("Cloud Sync failed: $msg")
            }
            _isCloudSyncing.value = false
        }
    }
}
