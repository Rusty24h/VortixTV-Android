package com.example.ui.viewmodel

import com.example.data.local.PreferencesRepository
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.TraktDeviceCode
import com.example.data.remote.TraktPollResult
import com.example.data.remote.TraktSyncClient
import com.example.data.repository.VortixRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class TraktController(
    private val scope: CoroutineScope,
    private val preferencesRepository: PreferencesRepository,
    private val settings: StateFlow<VortixSettings>,
    private val repository: VortixRepository,
    private val traktSyncClient: TraktSyncClient?,
    private val showStatus: (String) -> Unit
) {
    private val _traktDeviceCode = MutableStateFlow<TraktDeviceCode?>(null)
    val traktDeviceCode: StateFlow<TraktDeviceCode?> = _traktDeviceCode.asStateFlow()

    private val _isTraktSyncing = MutableStateFlow(false)
    val isTraktSyncing: StateFlow<Boolean> = _isTraktSyncing.asStateFlow()

    private val _traktStatusText = MutableStateFlow("")
    val traktStatusText: StateFlow<String> = _traktStatusText.asStateFlow()

    private var traktPollJob: Job? = null

    fun setTraktAutoScrobble(enabled: Boolean) = scope.launch {
        preferencesRepository.update { it.copy(traktAutoScrobble = enabled) }
    }

    fun saveTraktCredentials(clientId: String, clientSecret: String) = scope.launch {
        preferencesRepository.update {
            it.copy(
                traktClientId = clientId.trim(),
                traktClientSecret = clientSecret.trim()
            )
        }
        showStatus("Saved Trakt API credentials")
    }

    fun startTraktDeviceLogin(clientIdInput: String, clientSecretInput: String) {
        val client = traktSyncClient ?: return
        val cid = clientIdInput.trim().ifBlank { settings.value.traktClientId.trim() }
        val csec = clientSecretInput.trim().ifBlank { settings.value.traktClientSecret.trim() }
        if (cid.isEmpty()) {
            _traktStatusText.value = "Enter Trakt Client ID first"
            showStatus("Enter Trakt Client ID first")
            return
        }
        traktPollJob?.cancel()
        traktPollJob = scope.launch {
            preferencesRepository.update { it.copy(traktClientId = cid, traktClientSecret = csec) }
            _traktStatusText.value = "Requesting Trakt activation code…"
            val codeRes = client.requestDeviceCode(cid)
            val deviceCode = codeRes.getOrElse { err ->
                _traktStatusText.value = err.message ?: "Trakt connection failed"
                return@launch
            }
            _traktDeviceCode.value = deviceCode
            _traktStatusText.value = "Open ${deviceCode.verificationUrl} and enter ${deviceCode.userCode}"

            var intervalMs = deviceCode.intervalSec * 1000L
            val deadlineMs = System.currentTimeMillis() + deviceCode.expiresInSec * 1000L
            while (System.currentTimeMillis() < deadlineMs) {
                delay(intervalMs)
                when (val poll = client.pollDeviceToken(cid, csec, deviceCode.deviceCode)) {
                    TraktPollResult.Pending -> Unit
                    TraktPollResult.SlowDown -> intervalMs += 2000L
                    TraktPollResult.Expired -> {
                        _traktDeviceCode.value = null
                        _traktStatusText.value = "Activation code expired — try again"
                        return@launch
                    }
                    TraktPollResult.Denied -> {
                        _traktDeviceCode.value = null
                        _traktStatusText.value = "Authorization denied"
                        return@launch
                    }
                    is TraktPollResult.Authorized -> {
                        _traktDeviceCode.value = null
                        preferencesRepository.update {
                            it.copy(
                                traktAccessToken = poll.accessToken,
                                traktRefreshToken = poll.refreshToken,
                                traktUsername = poll.username.ifBlank { "Connected" }
                            )
                        }
                        _traktStatusText.value = "Connected as ${poll.username.ifBlank { "Trakt User" }}"
                        showStatus("Connected to Trakt.tv (${poll.username.ifBlank { "OK" }})")
                        syncTraktNow()
                        return@launch
                    }
                    is TraktPollResult.Error -> {
                        _traktStatusText.value = poll.message
                    }
                }
            }
            _traktDeviceCode.value = null
            _traktStatusText.value = "Activation timed out"
        }
    }

    fun cancelTraktDeviceLogin() {
        traktPollJob?.cancel()
        _traktDeviceCode.value = null
        _traktStatusText.value = ""
    }

    fun disconnectTrakt() {
        traktPollJob?.cancel()
        _traktDeviceCode.value = null
        scope.launch {
            preferencesRepository.update {
                it.copy(traktAccessToken = "", traktRefreshToken = "", traktUsername = "")
            }
            _traktStatusText.value = "Disconnected"
            showStatus("Disconnected from Trakt.tv")
        }
    }

    fun syncTraktNow() {
        val client = traktSyncClient ?: return
        val cfg = settings.value
        if (cfg.traktClientId.isBlank() || cfg.traktAccessToken.isBlank()) {
            showStatus("Connect your Trakt.tv account first")
            return
        }
        scope.launch {
            _isTraktSyncing.value = true
            _traktStatusText.value = "Syncing watched history & watchlist…"
            val watched = repository.getWatchedCinemaItems()
            val list = repository.getWatchlistItems()
            client.syncWatchedAndWatchlist(cfg.traktClientId, cfg.traktAccessToken, watched, list)
                .onSuccess { res ->
                    val localUpdated = repository.applyTraktRemoteStates(res.remoteWatchedTitles, res.remoteWatchlistTitles)
                    _traktStatusText.value = "Synced • Pushed ${res.pushedWatchedCount + res.pushedWatchlistCount}, Updated $localUpdated locally"
                    showStatus("Trakt sync complete ($localUpdated updated)")
                }
                .onFailure { err ->
                    _traktStatusText.value = "Sync failed: ${err.message}"
                    showStatus("Trakt sync failed: ${err.message}")
                }
            _isTraktSyncing.value = false
        }
    }

    fun scrobbleTraktIfEnabled(item: StreamItemEntity, action: String, progressPct: Float) {
        val client = traktSyncClient ?: return
        val cfg = settings.value
        if (!cfg.traktAutoScrobble || cfg.traktClientId.isBlank() || cfg.traktAccessToken.isBlank()) return
        scope.launch {
            client.scrobble(cfg.traktClientId, cfg.traktAccessToken, action, item, progressPct)
        }
    }
}
