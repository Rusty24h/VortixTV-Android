package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.local.PreferencesRepository
import com.example.data.model.AccentTheme
import com.example.data.model.CategoryEntity
import com.example.data.model.CinemaSortMode
import com.example.data.model.ContentType
import com.example.data.model.CustomGroupEntity
import com.example.data.model.DvrRecordingEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.LiveSortMode
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.ProgramReminderEntity
import com.example.data.model.ProgramWatchHistoryEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.ScheduledDvrEntity
import com.example.data.model.SeriesLinkRuleEntity
import com.example.data.model.StartupBehavior
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SurfaceStyle
import com.example.data.model.SyncProgress
import com.example.data.model.TvGuideActionTarget
import com.example.data.model.TvGuideButtonKey
import com.example.data.model.TvGuideKeyBindings
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import com.example.data.model.effectiveTitle
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.AppUpdateState
import com.example.data.remote.CloudSyncClient
import com.example.data.remote.CompanionChannelEntry
import com.example.data.remote.CompanionDvrEntry
import com.example.data.remote.CompanionNowPlaying
import com.example.data.remote.LanPortalState
import com.example.data.remote.LanRemoteCommand
import com.example.data.remote.LanRemoteSetupServer
import com.example.data.remote.NasShareClient
import com.example.data.remote.OnlineSubtitleClient
import com.example.data.remote.OnlineSubtitleResult
import com.example.data.remote.RemoteSourcePayload
import com.example.data.remote.SpeedDiagnosticReport
import com.example.data.remote.SpeedDiagnosticsClient
import com.example.data.remote.TmdbMetadataClient
import com.example.data.remote.TraktSyncClient
import com.example.data.repository.VortixRepository
import com.example.data.sync.VortixSyncScheduler
import com.example.data.sync.Vtx1SyncCodec
import com.example.data.tv.TvHomeChannelPublisher
import com.example.data.util.DiagnosticLogExporter
import com.example.data.util.ExperienceMetrics
import com.example.di.AppContainer
import com.example.i18n.VortixI18n
import com.example.i18n.VortixI18nState
import com.example.player.ActiveRecordingState
import com.example.player.DeviceDrmCapabilities
import com.example.player.DvrRecorderManager
import com.example.player.OfflineDownloadManager
import com.example.player.RefreshedStreamCredentials
import com.example.player.VortixDrmEngine
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class VortixViewModel(
    private val repository: VortixRepository,
    private val preferencesRepository: PreferencesRepository,
    val dvrRecorderManager: DvrRecorderManager,
    val offlineDownloadManager: OfflineDownloadManager,
    private val backupManager: BackupManager,
    private val appUpdateManager: AppUpdateManager? = null,
    private val onlineSubtitleClient: OnlineSubtitleClient? = null,
    private val appContext: Context? = null,
    private val tmdbMetadataClient: TmdbMetadataClient? = null,
    private val traktSyncClient: TraktSyncClient? = null,
    private val cloudSyncClient: CloudSyncClient? = null,
    private val nasShareClient: NasShareClient? = null
) : ViewModel() {

    internal val settingsActions = SettingsActions(viewModelScope, preferencesRepository)
    val okHttpClient = repository.okHttpClient

    val i18nState: StateFlow<VortixI18nState> = VortixI18n.state

    private val fallbackUpdateState = MutableStateFlow(AppUpdateState())
    val appUpdateState: StateFlow<AppUpdateState> = appUpdateManager?.state ?: fallbackUpdateState.asStateFlow()

    private val _deviceDrmCapabilities = MutableStateFlow(DeviceDrmCapabilities())
    val deviceDrmCapabilities: StateFlow<DeviceDrmCapabilities> = _deviceDrmCapabilities.asStateFlow()

    private val _remoteKeyEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val remoteKeyEvents: SharedFlow<String> = _remoteKeyEvents.asSharedFlow()

    private val _titleLogos = MutableStateFlow<Map<Long, String>>(emptyMap())
    val titleLogos = _titleLogos.asStateFlow()
    private val metadataRequests = mutableSetOf<Long>()
    private val _isEnrichingMetadata = MutableStateFlow(false)
    val isEnrichingMetadata: StateFlow<Boolean> = _isEnrichingMetadata.asStateFlow()

    private val _selectedCustomGroup = MutableStateFlow("")
    val selectedCustomGroup: StateFlow<String> = _selectedCustomGroup.asStateFlow()

    private val _selectedCustomGroupId = MutableStateFlow<Long?>(null)
    val selectedCustomGroupId: StateFlow<Long?> = _selectedCustomGroupId.asStateFlow()

    private val _unlockedCustomGroupIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _pendingPinCustomGroup = MutableStateFlow<CustomGroupEntity?>(null)
    val pendingPinCustomGroup: StateFlow<CustomGroupEntity?> = _pendingPinCustomGroup.asStateFlow()

    private val _previousChannel = MutableStateFlow<StreamItemEntity?>(null)
    val previousChannel: StateFlow<StreamItemEntity?> = _previousChannel.asStateFlow()

    private val _externalPlayerLaunchEvent = MutableSharedFlow<PlaybackSession>(extraBufferCapacity = 4)
    val externalPlayerLaunchEvent: SharedFlow<PlaybackSession> = _externalPlayerLaunchEvent.asSharedFlow()

    private val _hasLoadedLibrary = MutableStateFlow(false)
    val hasLoadedLibrary: StateFlow<Boolean> = _hasLoadedLibrary.asStateFlow()

    private val _cinemaSortMode = MutableStateFlow(CinemaSortMode.DEFAULT)
    val cinemaSortMode: StateFlow<CinemaSortMode> = _cinemaSortMode.asStateFlow()

    private val _activeReminderAlert = MutableStateFlow<ProgramReminderEntity?>(null)
    val activeReminderAlert: StateFlow<ProgramReminderEntity?> = _activeReminderAlert.asStateFlow()

    private val speedDiagnosticsClient = SpeedDiagnosticsClient(okHttpClient)

    private val _speedDiagnosticReport = MutableStateFlow<SpeedDiagnosticReport?>(null)
    val speedDiagnosticReport: StateFlow<SpeedDiagnosticReport?> = _speedDiagnosticReport.asStateFlow()

    private val _isRunningSpeedTest = MutableStateFlow(false)
    val isRunningSpeedTest: StateFlow<Boolean> = _isRunningSpeedTest.asStateFlow()

    private val _vtx1GeneratedCode = MutableStateFlow("")
    val vtx1GeneratedCode: StateFlow<String> = _vtx1GeneratedCode.asStateFlow()

    private val _nasStatusText = MutableStateFlow("")
    val nasStatusText: StateFlow<String> = _nasStatusText.asStateFlow()

    private val effectiveNasClient: NasShareClient by lazy {
        nasShareClient ?: NasShareClient(okHttpClient)
    }

    val seriesLinkRules: StateFlow<List<SeriesLinkRuleEntity>> = repository.observeSeriesLinkRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setCinemaSortMode(mode: CinemaSortMode) {
        _cinemaSortMode.value = mode
    }

    fun emitRemoteKey(key: String) {
        _remoteKeyEvents.tryEmit(key)
    }

    private val lanSetupServer = LanRemoteSetupServer(
        onSourceReceived = { payload -> handleLanRemotePayload(payload) },
        onRemoteCommand = { cmd -> handleLanRemoteCommand(cmd) },
        onExportBackupJson = { runBlocking { backupManager.exportToJson(includeViewing = false) } },
        onRestoreBackupJson = { rawJson ->
            runCatching {
                val summary = runBlocking { backupManager.importFromJson(rawJson) }
                viewModelScope.launch {
                    showStatus("Phone Restore: ${summary.providersCount} sources & settings restored")
                }
                true to "Restored ${summary.providersCount} sources & settings"
            }.getOrElse { err ->
                false to (err.message ?: "Invalid backup JSON")
            }
        },
        onGetNowPlaying = {
            val active = _playbackSession.value ?: _miniPlayerSession.value
            if (active != null) {
                CompanionNowPlaying(
                    title = active.stream.effectiveTitle(),
                    subtitle = active.subtitleTitle.ifBlank { active.stream.categoryName },
                    channelId = active.stream.id,
                    isPlaying = true
                )
            } else {
                CompanionNowPlaying()
            }
        },
        onGetLiveChannels = { query ->
            val q = query.trim()
            val matches = if (q.length >= 2) {
                runCatching {
                    runBlocking {
                        repository.database.streamDao()
                            .searchAllContent(q, limit = 160)
                            .filter { it.contentType == ContentType.LIVE }
                    }
                }.getOrDefault(emptyList())
            } else {
                val qLower = q.lowercase(Locale.US)
                val pool = allLiveChannelsUnfiltered.value.ifEmpty { liveChannels.value }
                pool.filter { ch ->
                    qLower.isEmpty() ||
                        ch.effectiveTitle().lowercase(Locale.US).contains(qLower) ||
                        ch.categoryName.lowercase(Locale.US).contains(qLower) ||
                        ch.channelNumber.toString() == qLower
                }
            }
            matches.take(80).map { ch ->
                CompanionChannelEntry(
                    id = ch.id,
                    number = ch.channelNumber,
                    title = ch.effectiveTitle(),
                    category = ch.categoryName
                )
            }
        },
        onSwitchChannelId = { channelId ->
            val pool = allLiveChannelsUnfiltered.value.ifEmpty { liveChannels.value }
            val match = pool.firstOrNull { it.id == channelId }
                ?: runCatching { runBlocking { repository.getStreamById(channelId) } }.getOrNull()
            if (match != null) {
                viewModelScope.launch { playStream(match, pool) }
                true to "Switched to ${match.effectiveTitle()}"
            } else {
                false to "Channel not found"
            }
        },
        onUploadSubtitle = { fileName, contentBytes ->
            attachUploadedSubtitleBytes(fileName, contentBytes)
        },
        onPushSyncConfig = { vtx1Code, tmdbKey, openSubKey ->
            val actions = ArrayList<String>()
            if (vtx1Code.isNotBlank()) {
                importVtx1SyncCode(vtx1Code)
                actions.add("VTX1 sync queued")
            }
            if (tmdbKey.isNotBlank()) {
                settingsActions.setTmdbApiKey(tmdbKey)
                actions.add("TMDB key saved")
            }
            if (openSubKey.isNotBlank()) {
                viewModelScope.launch {
                    preferencesRepository.update { it.copy(openSubtitlesApiKey = openSubKey.trim()) }
                }
                actions.add("OpenSubtitles key saved")
            }
            if (actions.isEmpty()) {
                false to "Provide at least one VTX1 code or API key"
            } else {
                viewModelScope.launch { showStatus("Companion: ${actions.joinToString(" • ")}") }
                true to actions.joinToString(" • ")
            }
        },
        onGetDvrRecordings = {
            dvrRecordings.value
                .filter { it.status == com.example.data.model.DvrStatus.COMPLETED && it.filePath.isNotBlank() }
                .map { rec ->
                    CompanionDvrEntry(
                        id = rec.id,
                        title = rec.programTitle.ifBlank { rec.channelTitle },
                        filePath = rec.filePath,
                        fileSizeBytes = rec.fileSizeBytes
                    )
                }
        }
    )
    val lanPortalState: StateFlow<LanPortalState> = lanSetupServer.state

    init {
        viewModelScope.launch {
            dvrRecorderManager.onRecordingCompleted = { recording ->
                val cfg = settings.value
                if (cfg.nasAutoUploadDvr && cfg.nasShareUrl.isNotBlank() && recording.filePath.isNotBlank()) {
                    val file = File(recording.filePath)
                    if (file.exists() && file.length() > 0L) {
                        effectiveNasClient.uploadDvrRecording(
                            shareUrl = cfg.nasShareUrl,
                            username = cfg.nasShareUsername,
                            password = cfg.nasSharePassword,
                            file = file
                        ).onSuccess { msg ->
                            _nasStatusText.value = msg
                            showStatus("NAS DVR Upload: $msg")
                        }.onFailure { err ->
                            _nasStatusText.value = "NAS DVR upload failed: ${err.message}"
                        }
                    }
                }
            }
            repository.ensureDefaultProfile()
            val cfg = preferencesRepository.getCurrent()
            VortixI18n.setLanguage(cfg.appLanguage)
            launch {
                var lastAppliedLang = cfg.appLanguage
                preferencesRepository.settingsFlow.collect { latest ->
                    if (latest.appLanguage != lastAppliedLang) {
                        lastAppliedLang = latest.appLanguage
                        VortixI18n.setLanguage(latest.appLanguage)
                    }
                }
            }

            // Apply configured Startup destination / Last Played Channel
            when (cfg.startupBehavior) {
                StartupBehavior.HOME -> Unit
                StartupBehavior.LIVE_GUIDE -> _currentDestination.value = VortixDestination.LIVE_EPG
                StartupBehavior.MOVIES -> _currentDestination.value = VortixDestination.MOVIES
                StartupBehavior.SERIES -> _currentDestination.value = VortixDestination.SERIES
                StartupBehavior.MULTIVIEW -> _currentDestination.value = VortixDestination.MULTIVIEW
                StartupBehavior.GLOBAL_SEARCH -> _currentDestination.value = VortixDestination.SEARCH
                StartupBehavior.LAST_CHANNEL -> {
                    val lastCh = if (cfg.lastPlayedChannelId > 0L) {
                        repository.getStreamById(cfg.lastPlayedChannelId)
                    } else null
                    if (lastCh != null) {
                        _currentDestination.value = VortixDestination.LIVE_EPG
                        val bootPool = runCatching {
                            repository.observeStreams(ContentType.LIVE).first().take(200)
                        }.getOrDefault(emptyList())
                        playStream(lastCh, bootPool)
                    } else {
                        _currentDestination.value = VortixDestination.LIVE_EPG
                    }
                }
            }

            ExperienceMetrics.milestone("LIBRARY")
            _hasLoadedLibrary.value = true

            // Yield startup I/O to the first library queries.
            launch(Dispatchers.IO) {
                delay(3000L)
                appContext?.let { ctx -> VortixSyncScheduler.schedulePeriodicEpgSync(ctx, cfg.epgUpdateHours) }
                runCatching { repository.reconcileProviderCounts() }
            }

            // Hydrate persisted Recent Live Channels across app restarts
            launch {
                val persistedRecent = runCatching {
                    repository.observeRecentLiveChannels(25).first()
                }.getOrDefault(emptyList())
                if (persistedRecent.isNotEmpty() && _recentChannels.value.isEmpty()) {
                    val limit = cfg.recentChannelsCount.coerceIn(1, 30)
                    _recentChannels.value = persistedRecent.take(limit)
                    if (_previousChannel.value == null && persistedRecent.size >= 2) {
                        _previousChannel.value = persistedRecent[1]
                    }
                }
            }

            // Optional quiet EPG refresh on startup
            if (cfg.syncPlaylistsOnStartup) {
                launch { runCatching { repository.refreshAllEpg() } }
            }

            // Optional quiet WebDAV Cloud Sync pull & restore on startup
            val syncClient = cloudSyncClient
            if (cfg.webdavAutoSyncEnabled && cfg.webdavUrl.isNotBlank() && syncClient != null) {
                launch {
                    runCatching {
                        val rawJson = syncClient.pullBackupJson(
                            cfg.webdavUrl,
                            cfg.webdavUsername,
                            cfg.webdavPassword
                        ).getOrThrow()
                        backupManager.importFromJson(rawJson)
                        preferencesRepository.update {
                            it.copy(
                                webdavUrl = cfg.webdavUrl,
                                webdavUsername = cfg.webdavUsername,
                                webdavPassword = cfg.webdavPassword,
                                webdavLastSyncMs = System.currentTimeMillis()
                            )
                        }
                    }
                }
            }

            // Silent 24h update check on startup
            val updater = appUpdateManager
            if (updater != null && cfg.autoCheckUpdates) {
                val now = System.currentTimeMillis()
                if (now - cfg.lastUpdateCheckMs >= UPDATE_CHECK_INTERVAL_MS) {
                    launch {
                        runCatching { updater.checkForUpdates() }
                        preferencesRepository.update { it.copy(lastUpdateCheckMs = System.currentTimeMillis()) }
                    }
                }
            }
        }

        // Lightweight EPG Program Reminder monitor (checks every 15s for programs starting within 60s)
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                if (_activeReminderAlert.value == null) {
                    val due = runCatching {
                        repository.getDueReminders(System.currentTimeMillis() + 60_000L).firstOrNull()
                    }.getOrNull()
                    if (due != null) {
                        runCatching { repository.markReminderTriggered(due.id) }
                        _activeReminderAlert.value = due
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        lanSetupServer.destroy()
    }

    fun runHardwareDrmProbe() {
        viewModelScope.launch {
            val probed = withContext(Dispatchers.IO) {
                VortixDrmEngine.detectDeviceDrmCapabilities()
            }
            _deviceDrmCapabilities.value = probed
            showStatus(
                "Widevine ${probed.widevineSecurityLevel} • ClearKey ${if (probed.clearKeySupported) "Ready" else "Off"}"
            )
        }
    }

    suspend fun resolvePlayableUrl(item: StreamItemEntity): String {
        return repository.resolvePlayableUrl(item, settings.value.preferredStreamFormat)
    }

    suspend fun refreshStreamCredentials(
        item: StreamItemEntity,
        forcePlaylistFetch: Boolean = true
    ): Pair<StreamItemEntity, String> {
        return repository.refreshStreamCredentials(
            item = item,
            preferredFormat = settings.value.preferredStreamFormat,
            forcePlaylistFetch = forcePlaylistFetch
        )
    }

    fun refreshStreamCredentialsForMiniOrPreview(stream: StreamItemEntity): RefreshedStreamCredentials? {
        return runCatching {
            runBlocking(Dispatchers.IO) {
                val (freshEntity, freshUrl) = refreshStreamCredentials(stream, forcePlaylistFetch = true)
                val freshHeaders = VortixDrmEngine.parseJsonMap(freshEntity.httpHeadersJson)
                val freshCookie = freshHeaders.entries
                    .firstOrNull { it.key.equals("Cookie", ignoreCase = true) }?.value.orEmpty()
                val freshAuthQ = VortixDrmEngine.extractAuthQueryFromUrl(freshUrl)
                val exp = listOf(
                    VortixDrmEngine.parseTokenExpiryEpochSec(freshUrl),
                    VortixDrmEngine.parseTokenExpiryEpochSec(freshCookie)
                ).filter { it > 0L }.minOrNull() ?: 0L
                RefreshedStreamCredentials(
                    streamUrl = freshUrl,
                    cookieHeader = freshCookie,
                    authQuery = freshAuthQ,
                    expiryEpochSec = exp
                )
            }
        }.getOrNull()
    }

    private val _selectedProviderFilter = MutableStateFlow(0L)
    val selectedProviderFilter: StateFlow<Long> = _selectedProviderFilter.asStateFlow()

    private val _selectedVodProviderFilter = MutableStateFlow(0L)
    val selectedVodProviderFilter: StateFlow<Long> = _selectedVodProviderFilter.asStateFlow()

    private val _selectedSeriesProviderFilter = MutableStateFlow(0L)
    val selectedSeriesProviderFilter: StateFlow<Long> = _selectedSeriesProviderFilter.asStateFlow()

    private val _isHydratingCategory = MutableStateFlow(false)
    val isHydratingCategory: StateFlow<Boolean> = _isHydratingCategory.asStateFlow()

    private val _recentChannels = MutableStateFlow<List<StreamItemEntity>>(emptyList())
    val recentChannels: StateFlow<List<StreamItemEntity>> = _recentChannels.asStateFlow()

    fun selectProviderFilter(providerId: Long) {
        _selectedProviderFilter.value = providerId
        _selectedLiveCategory.value = ""
    }

    fun selectVodProviderFilter(providerId: Long) {
        _selectedVodProviderFilter.value = providerId
        _selectedVodCategory.value = ""
    }

    fun selectSeriesProviderFilter(providerId: Long) {
        _selectedSeriesProviderFilter.value = providerId
        _selectedSeriesCategory.value = ""
    }

    private val _currentDestination = MutableStateFlow(VortixDestination.HOME)
    val currentDestination: StateFlow<VortixDestination> = _currentDestination.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val debouncedSearchQuery = _searchQuery
        .debounce { if (it.isEmpty()) 0L else 150L }
        .distinctUntilChanged()

    private val _selectedLiveCategory = MutableStateFlow("")
    val selectedLiveCategory: StateFlow<String> = _selectedLiveCategory.asStateFlow()

    private val _selectedVodCategory = MutableStateFlow("")
    val selectedVodCategory: StateFlow<String> = _selectedVodCategory.asStateFlow()

    private val _selectedSeriesCategory = MutableStateFlow("")
    val selectedSeriesCategory: StateFlow<String> = _selectedSeriesCategory.asStateFlow()

    private val _selectedCinemaItem = MutableStateFlow<StreamItemEntity?>(null)
    val selectedCinemaItem: StateFlow<StreamItemEntity?> = _selectedCinemaItem.asStateFlow()

    private val _playbackSession = MutableStateFlow<PlaybackSession?>(null)
    val playbackSession: StateFlow<PlaybackSession?> = _playbackSession.asStateFlow()

    private val _miniPlayerSession = MutableStateFlow<PlaybackSession?>(null)
    val miniPlayerSession: StateFlow<PlaybackSession?> = _miniPlayerSession.asStateFlow()

    private val _showAddSourceSheet = MutableStateFlow(false)
    val showAddSourceSheet: StateFlow<Boolean> = _showAddSourceSheet.asStateFlow()

    private val _showProfileSwitcher = MutableStateFlow(false)
    val showProfileSwitcher: StateFlow<Boolean> = _showProfileSwitcher.asStateFlow()

    private val _showQrRemoteSetup = MutableStateFlow(false)
    val showQrRemoteSetup: StateFlow<Boolean> = _showQrRemoteSetup.asStateFlow()

    private val _pendingProfilePinTarget = MutableStateFlow<UserProfileEntity?>(null)
    val pendingProfilePinTarget: StateFlow<UserProfileEntity?> = _pendingProfilePinTarget.asStateFlow()

    private val _showOledScreensaver = MutableStateFlow(false)
    val showOledScreensaver: StateFlow<Boolean> = _showOledScreensaver.asStateFlow()

    private val _unlockedCategoryIds = MutableStateFlow<Set<Long>>(emptySet())
    val unlockedCategoryIds: StateFlow<Set<Long>> = _unlockedCategoryIds.asStateFlow()

    private val _pendingPinCategory = MutableStateFlow<CategoryEntity?>(null)
    val pendingPinCategory: StateFlow<CategoryEntity?> = _pendingPinCategory.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Multi-View State (1 to 4 simultaneous players)
    private val _multiViewLayoutCount = MutableStateFlow(2)
    val multiViewLayoutCount: StateFlow<Int> = _multiViewLayoutCount.asStateFlow()

    private val _multiViewSlots = MutableStateFlow<List<StreamItemEntity?>>(listOf(null, null, null, null))
    val multiViewSlots: StateFlow<List<StreamItemEntity?>> = _multiViewSlots.asStateFlow()

    private val _activeMultiViewSlot = MutableStateFlow(0)
    val activeMultiViewSlot: StateFlow<Int> = _activeMultiViewSlot.asStateFlow()

    // Reactive Flows
    val settings: StateFlow<VortixSettings> = preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, VortixSettings())

    val profiles: StateFlow<List<UserProfileEntity>> = repository.profilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeProfile: StateFlow<UserProfileEntity> = combine(profiles, settings) { list, cfg ->
        list.firstOrNull { it.id == cfg.activeProfileId }
            ?: list.firstOrNull()
            ?: UserProfileEntity(id = 1L, name = "Main", avatarColorHex = 0xFF3B82F6L)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserProfileEntity(id = 1L, name = "Main", avatarColorHex = 0xFF3B82F6L)
    )

    val isKidsModeActive: StateFlow<Boolean> = activeProfile
        .map { it.isKidsMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val search = GlobalSearchController(viewModelScope, repository, isKidsModeActive, settings)
    val globalSearchQuery = search.globalSearchQuery
    val globalSearchResults = search.globalSearchResults

    private val subtitles = PlaybackSubtitles(
        scope = viewModelScope,
        preferencesRepository = preferencesRepository,
        settings = settings,
        appContext = appContext,
        onlineSubtitleClient = onlineSubtitleClient,
        activeSession = _playbackSession,
        showStatus = ::showStatus
    )
    val onlineSubtitleResults = subtitles.onlineSubtitleResults
    val isSearchingOnlineSubtitles = subtitles.isSearchingOnlineSubtitles
    val onlineSubtitleStatus = subtitles.onlineSubtitleStatus

    private val trakt = TraktController(
        scope = viewModelScope,
        preferencesRepository = preferencesRepository,
        settings = settings,
        repository = repository,
        traktSyncClient = traktSyncClient,
        showStatus = ::showStatus
    )
    val traktDeviceCode = trakt.traktDeviceCode
    val isTraktSyncing = trakt.isTraktSyncing
    val traktStatusText = trakt.traktStatusText

    private val webDav = WebDavSyncController(
        scope = viewModelScope,
        preferencesRepository = preferencesRepository,
        settings = settings,
        backupManager = backupManager,
        cloudSyncClient = cloudSyncClient,
        showStatus = ::showStatus
    )
    val isCloudSyncing = webDav.isCloudSyncing
    val cloudSyncStatusText = webDav.cloudSyncStatusText

    val offlineDownloads: StateFlow<List<OfflineDownloadEntity>> = repository.offlineDownloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncProgress: StateFlow<SyncProgress> = repository.syncProgress
    val activeRecordings: StateFlow<Map<Long, ActiveRecordingState>> = dvrRecorderManager.activeRecordings

    val providers: StateFlow<List<ProviderEntity>> = repository.providersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<StreamItemEntity>> = activeProfile
        .map { it.id }
        .distinctUntilChanged()
        .flatMapLatest { pid ->
            if (pid == 1L) {
                combine(repository.observeFavoritesForProfile(pid), repository.favoritesFlow) { scoped, legacy ->
                    if (scoped.isNotEmpty()) scoped else legacy
                }
            } else {
                repository.observeFavoritesForProfile(pid)
            }
        }
        .combine(isKidsModeActive) { list, kids -> filterKidsStreams(list, kids) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchHistory: StateFlow<List<StreamItemEntity>> = activeProfile
        .flatMapLatest { profile ->
            val scoped = repository.observeContinueWatchingForProfile(profile.id)
            val items = if (profile.id == 1L) {
                combine(scoped, repository.continueWatchingFlow) { current, legacy ->
                    (current + legacy).distinctBy { it.id }.sortedByDescending { it.lastWatchedAt }.take(60)
                }
            } else scoped
            items.map { filterKidsStreams(it, profile.isKidsMode) }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching = watchHistory.map { items ->
        items.filterNot { it.isWatched || (it.contentType == ContentType.VOD &&
            it.durationMs > 0 && it.resumePositionMs >= it.durationMs * 0.9) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveHomeLayout(csv: String) {
        viewModelScope.launch { preferencesRepository.update { it.copy(homeLayoutCsv = csv) } }
    }

    val watchlist: StateFlow<List<StreamItemEntity>> = combine(
        repository.watchlistFlow,
        isKidsModeActive
    ) { list, kids ->
        filterKidsStreams(list, kids)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfileFavoriteIds: StateFlow<Set<Long>> = favorites
        .map { list -> list.mapTo(HashSet(list.size)) { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val drmChannels: StateFlow<List<StreamItemEntity>> = combine(
        repository.drmChannelsFlow,
        isKidsModeActive,
        activeProfileFavoriteIds
    ) { list, kids, favIds ->
        applyProfileFavorites(filterKidsStreams(list, kids), favIds)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val groupsSortModeFlow = settings
        .map { it.groupsSortMode }
        .distinctUntilChanged()

    // A channel change writes lastPlayedChannelId. Only redo list preparation when
    // a preference actually changes the ordering or cleaned title.
    private val channelOrderSettings = settings.distinctUntilChanged { old, new ->
        old.channelsSortMode == new.channelsSortMode &&
            old.channelNameEditorEnabled == new.channelNameEditorEnabled &&
            old.channelPrefixesToRemove == new.channelPrefixesToRemove &&
            old.channelSuffixesToRemove == new.channelSuffixesToRemove
    }

    val liveCategories: StateFlow<List<CategoryEntity>> = combine(
        repository.observeCategories(ContentType.LIVE).conflate(),
        isKidsModeActive,
        _selectedProviderFilter,
        groupsSortModeFlow
    ) { cats, kids, providerFilter, sortMode ->
        val filtered = if (providerFilter > 0L) cats.filter { it.providerId == providerFilter } else cats
        applyCategorySort(filterKidsCategories(filtered, kids), sortMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vodCategories: StateFlow<List<CategoryEntity>> = combine(
        repository.observeCategories(ContentType.VOD).conflate(),
        isKidsModeActive,
        _selectedVodProviderFilter,
        groupsSortModeFlow
    ) { cats, kids, providerFilter, sortMode ->
        val filtered = if (providerFilter > 0L) cats.filter { it.providerId == providerFilter } else cats
        applyCategorySort(filterKidsCategories(filtered, kids), sortMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesCategories: StateFlow<List<CategoryEntity>> = combine(
        repository.observeCategories(ContentType.SERIES).conflate(),
        isKidsModeActive,
        _selectedSeriesProviderFilter,
        groupsSortModeFlow
    ) { cats, kids, providerFilter, sortMode ->
        val filtered = if (providerFilter > 0L) cats.filter { it.providerId == providerFilter } else cats
        applyCategorySort(filterKidsCategories(filtered, kids), sortMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCustomGroups: StateFlow<List<CustomGroupEntity>> = combine(
        repository.observeCustomGroups().conflate(),
        groupsSortModeFlow
    ) { groups, sortMode ->
        applyCustomGroupSort(groups, sortMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroups: StateFlow<List<CustomGroupEntity>> = combine(
        allCustomGroups,
        isKidsModeActive,
        _selectedProviderFilter
    ) { groups, kids, providerFilter ->
        groups.filter { g ->
            !g.isHidden &&
                (!kids || (!g.isLocked && !isAdultTitle(g.name))) &&
                (providerFilter == 0L || g.providerId == 0L || g.providerId == providerFilter)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroupCounts: StateFlow<Map<Long, Int>> = repository.observeCustomGroupCounts()
        .conflate()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val programWatchHistory: StateFlow<List<ProgramWatchHistoryEntity>> = settings
        .map { it.historyRetentionDays }
        .distinctUntilChanged()
        .flatMapLatest { days ->
            repository.observeProgramWatchHistory(retentionDays = days, limit = 100).conflate()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.observeAllCategories()
        .conflate()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCategoryCounts: StateFlow<Map<String, Int>> = repository.observeCategoryCounts(ContentType.LIVE)
        .conflate()
        .map { rows -> rows.associate { it.categoryExternalId to it.count } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val vodCategoryCounts: StateFlow<Map<String, Int>> = repository.observeCategoryCounts(ContentType.VOD)
        .conflate()
        .map { rows -> rows.associate { it.categoryExternalId to it.count } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val seriesCategoryCounts: StateFlow<Map<String, Int>> = repository.observeCategoryCounts(ContentType.SERIES)
        .conflate()
        .map { rows -> rows.associate { it.categoryExternalId to it.count } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val hideSeparatorFlow = settings
        .map { it.hideSeparatorChannels }
        .distinctUntilChanged()

    val liveChannels: StateFlow<List<StreamItemEntity>> = combine(
        _selectedLiveCategory,
        debouncedSearchQuery,
        isKidsModeActive,
        _selectedProviderFilter,
        hideSeparatorFlow
    ) { cat, q, kids, providerFilter, hideSep ->
        LiveFilterKey(cat, q, kids, providerFilter, hideSep)
    }.flatMapLatest { key ->
        combine(
            repository.observeStreams(ContentType.LIVE, key.category, key.query, key.providerId).conflate(),
            activeProfileFavoriteIds,
            channelOrderSettings
        ) { list, favIds, cfg ->
            val cleaned = if (key.hideSeparators) list.filterNot { isSeparatorBanner(it.title) } else list
            val hydrated = applyProfileFavorites(filterKidsStreams(cleaned, key.kidsMode), favIds)
            applyLiveChannelSort(hydrated, cfg.channelsSortMode, cfg)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLiveChannelsUnfiltered: StateFlow<List<StreamItemEntity>> = combine(
        repository.observeStreams(ContentType.LIVE).conflate(),
        isKidsModeActive,
        hideSeparatorFlow,
        activeProfileFavoriteIds,
        channelOrderSettings
    ) { list, kids, hideSep, favIds, cfg ->
        val cleaned = if (hideSep) list.filterNot { isSeparatorBanner(it.title) } else list
        val hydrated = applyProfileFavorites(filterKidsStreams(cleaned, kids), favIds)
        applyLiveChannelSort(hydrated, cfg.channelsSortMode, cfg).take(400)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vodItems: StateFlow<List<StreamItemEntity>> = combine(
        _selectedVodCategory,
        debouncedSearchQuery,
        isKidsModeActive,
        _selectedVodProviderFilter
    ) { cat, q, kids, providerFilter ->
        LiveFilterKey(cat, q, kids, providerFilter, false)
    }.flatMapLatest { key ->
        combine(
            repository.observeStreams(ContentType.VOD, key.category, key.query, key.providerId).conflate(),
            activeProfileFavoriteIds,
            _cinemaSortMode, activeProfile, watchHistory
        ) { list, favIds, sortMode, profile, history ->
            val visible = applyProfileFavorites(filterKidsStreams(list, key.kidsMode), favIds)
            val scoped = if (profile.id == 1L) visible else {
                val viewing = history.associateBy { it.id }
                visible.map { item ->
                    val state = viewing[item.id]
                    if (state == null && item.lastWatchedAt == 0L && !item.isWatched) item
                    else item.copy(
                        resumePositionMs = state?.resumePositionMs ?: 0L,
                        durationMs = state?.durationMs ?: 0L,
                        lastWatchedAt = state?.lastWatchedAt ?: 0L,
                        isWatched = state?.isWatched == true
                    )
                }
            }
            applyCinemaSort(scoped, sortMode)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesItems: StateFlow<List<StreamItemEntity>> = combine(
        _selectedSeriesCategory,
        debouncedSearchQuery,
        isKidsModeActive,
        _selectedSeriesProviderFilter
    ) { cat, q, kids, providerFilter ->
        LiveFilterKey(cat, q, kids, providerFilter, false)
    }.flatMapLatest { key ->
        combine(
            repository.observeStreams(ContentType.SERIES, key.category, key.query, key.providerId).conflate(),
            activeProfileFavoriteIds,
            _cinemaSortMode
        ) { list, favIds, sortMode ->
            applyCinemaSort(applyProfileFavorites(filterKidsStreams(list, key.kidsMode), favIds), sortMode)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val radioStations: StateFlow<List<StreamItemEntity>> = combine(debouncedSearchQuery, isKidsModeActive) { q, kids -> q to kids }
        .flatMapLatest { (q, kids) ->
            combine(repository.observeStreams(ContentType.RADIO, "", q), activeProfileFavoriteIds) { list, favIds ->
                applyProfileFavorites(filterKidsStreams(list, kids), favIds)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dvrRecordings: StateFlow<List<DvrRecordingEntity>> = repository.dvrRecordingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledDvrRecordings: StateFlow<List<ScheduledDvrEntity>> = repository.scheduledDvrFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingReminders: StateFlow<List<ProgramReminderEntity>> = repository.observeUpcomingReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val epgSources: StateFlow<List<EpgSourceEntity>> = repository.observeEpgSources()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenChannels: StateFlow<List<StreamItemEntity>> = repository.hiddenChannelsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroupNames: StateFlow<List<String>> = combine(
        customGroups,
        repository.customGroupNamesFlow
    ) { entityGroups, legacyNames ->
        val merged = LinkedHashSet<String>()
        entityGroups.forEach { if (it.name.isNotBlank()) merged.add(it.name) }
        legacyNames.forEach { if (it.isNotBlank()) merged.add(it) }
        merged.toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroupChannels: StateFlow<List<StreamItemEntity>> = combine(
        _selectedCustomGroupId,
        _selectedCustomGroup
    ) { groupId, groupName -> groupId to groupName }
        .flatMapLatest { (groupId, name) ->
            val sourceFlow = when {
                groupId != null && groupId > 0L -> repository.observeCustomGroupStreams(groupId).conflate()
                name.isNotBlank() -> {
                    val matched = allCustomGroups.value.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    if (matched != null) repository.observeCustomGroupStreams(matched.id).conflate()
                    else repository.observeStreamsByCustomGroup(name).conflate()
                }
                else -> flowOf(emptyList())
            }
            combine(sourceFlow, isKidsModeActive, hideSeparatorFlow, activeProfileFavoriteIds, settings) { list, kids, hideSep, favIds, cfg ->
                val cleaned = if (hideSep) list.filterNot { isSeparatorBanner(it.title) } else list
                val hydrated = applyProfileFavorites(filterKidsStreams(cleaned, kids), favIds)
                applyLiveChannelSort(hydrated, cfg.channelsSortMode, cfg)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Sliding 15-minute EPG window ticker so long TV sessions never freeze on stale timestamps
    private val epgWindowTicker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(15L * 60_000L)
        }
    }

    val epgPrograms: StateFlow<List<EpgProgramEntity>> = epgWindowTicker
        .flatMapLatest { now ->
            repository.observeEpgWindow(
                windowStartMs = now - 3L * 3_600_000L,
                windowEndMs = now + 8L * 3_600_000L
            ).conflate()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val epgAliases: StateFlow<Map<String, String>> = repository.observeEpgAliases()
        .conflate()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val catchUpPrograms: StateFlow<List<EpgProgramEntity>> = repository.observeCatchUpPrograms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedSeriesEpisodes: StateFlow<List<EpisodeEntity>> = _selectedCinemaItem
        .flatMapLatest { item ->
            if (item != null && item.contentType == ContentType.SERIES) {
                repository.observeEpisodes(item.providerId, item.externalId)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCount = repository.observeCount(ContentType.LIVE).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val vodCount = repository.observeCount(ContentType.VOD).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val seriesCount = repository.observeCount(ContentType.SERIES).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Profiles
    fun openProfileSwitcher(open: Boolean) {
        _showProfileSwitcher.value = open
    }

    fun requestSwitchProfile(target: UserProfileEntity) {
        val current = activeProfile.value
        val needsTargetPin = target.pin.length == 4
        val needsExitKidsPin = current.isKidsMode && !target.isKidsMode && settings.value.parentalPin.length == 4
        if (needsTargetPin || needsExitKidsPin) {
            _pendingProfilePinTarget.value = target
            _showProfileSwitcher.value = false
        } else {
            applyActiveProfile(target)
            _showProfileSwitcher.value = false
        }
    }

    fun confirmPendingProfilePin() {
        val target = _pendingProfilePinTarget.value ?: return
        _pendingProfilePinTarget.value = null
        applyActiveProfile(target)
    }

    fun dismissPendingProfilePin() {
        _pendingProfilePinTarget.value = null
    }

    private fun applyActiveProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(activeProfileId = profile.id) }
            _selectedLiveCategory.value = ""
            _selectedVodCategory.value = ""
            _selectedSeriesCategory.value = ""
            showStatus("Profile: ${profile.name}")
        }
    }

    fun createProfile(name: String, colorHex: Long, pin: String, isKidsMode: Boolean) {
        if (activeProfile.value.isKidsMode && !isKidsMode) {
            showStatus("Switch out of Kids Mode to manage profiles")
            return
        }
        val cleanPin = pin.trim()
        if (pin.isNotEmpty() && (cleanPin.length != 4 || !cleanPin.all { it.isDigit() })) {
            showStatus("PIN must be 4 digits or empty")
            return
        }
        viewModelScope.launch {
            val created = repository.createProfile(name, colorHex, cleanPin, isKidsMode)
            applyActiveProfile(created)
            _showProfileSwitcher.value = false
        }
    }

    fun deleteProfile(profileId: Long) {
        if (activeProfile.value.isKidsMode) {
            showStatus("Switch out of Kids Mode to manage profiles")
            return
        }
        if (profileId == 1L) {
            showStatus("Default profile cannot be deleted")
            return
        }
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            if (activeProfile.value.id == profileId) {
                preferencesRepository.update { it.copy(activeProfileId = 1L) }
            }
            showStatus("Profile removed")
        }
    }

    // Phone-to-TV Wi-Fi QR Remote Setup
    fun openQrRemoteSetup(open: Boolean) {
        _showQrRemoteSetup.value = open
        if (open) {
            _showAddSourceSheet.value = false
            if (!lanSetupServer.state.value.isRunning) {
                lanSetupServer.start()
            }
        }
    }

    fun stopLanCompanionServer() {
        lanSetupServer.stop()
        openQrRemoteSetup(false)
        showStatus("Phone Companion server stopped")
    }

    private fun handleLanRemotePayload(payload: RemoteSourcePayload) {
        viewModelScope.launch {
            if (payload.type == ProviderType.M3U && payload.rawM3uContent.isNotBlank()) {
                repository.addAndSyncRawM3uText(payload.name, payload.rawM3uContent, payload.epgUrl)
                    .onSuccess {
                        showStatus("Synced ${it.name}: ${it.channelCount} live, ${it.vodCount} movies")
                        openQrRemoteSetup(false)
                    }
                    .onFailure { showStatus("Import failed: ${it.message}") }
            } else {
                addProvider(
                    name = payload.name,
                    type = payload.type,
                    url = payload.url,
                    username = payload.username,
                    password = payload.password,
                    macAddress = payload.macAddress,
                    stbModel = payload.stbModel,
                    epgUrl = payload.epgUrl
                )
                openQrRemoteSetup(false)
            }
        }
    }

    private fun handleLanRemoteCommand(command: LanRemoteCommand) {
        viewModelScope.launch {
            when (command) {
                is LanRemoteCommand.SearchText -> {
                    openQrRemoteSetup(false)
                    openGlobalSearchWithQuery(command.query)
                    showStatus("Phone Search: \"${command.query}\"")
                }

                is LanRemoteCommand.KeyPress -> {
                    when (command.key) {
                        "home" -> {
                            openQrRemoteSetup(false)
                            closePlayback()
                            navigateTo(VortixDestination.HOME)
                        }
                        "live", "epg" -> {
                            openQrRemoteSetup(false)
                            closePlayback()
                            navigateTo(VortixDestination.LIVE_EPG)
                        }
                        "movies" -> {
                            openQrRemoteSetup(false)
                            closePlayback()
                            navigateTo(VortixDestination.MOVIES)
                        }
                        "series" -> {
                            openQrRemoteSetup(false)
                            closePlayback()
                            navigateTo(VortixDestination.SERIES)
                        }
                        "search" -> {
                            openQrRemoteSetup(false)
                            closePlayback()
                            navigateTo(VortixDestination.SEARCH)
                        }
                        "settings" -> {
                            openQrRemoteSetup(false)
                            closePlayback()
                            navigateTo(VortixDestination.SETTINGS)
                        }
                        else -> _remoteKeyEvents.tryEmit(command.key)
                    }
                }
            }
        }
    }

    // Unified Global Search
    fun openGlobalSearchWithQuery(query: String) {
        _selectedCinemaItem.value = null
        subtitles.clearSidecarSubtitleCache()
        _playbackSession.value = null
        _currentDestination.value = VortixDestination.SEARCH
        updateGlobalSearchQuery(query)
    }

    fun updateGlobalSearchQuery(query: String) = search.updateQuery(query)

    fun runRemoteGlobalSearch() = search.searchRemote()

    fun openCategoryFromGlobalSearch(category: CategoryEntity) {
        _selectedCinemaItem.value = null
        when (category.contentType) {
            ContentType.LIVE -> {
                navigateTo(VortixDestination.LIVE_EPG)
                selectLiveCategory(category)
            }
            ContentType.VOD -> {
                navigateTo(VortixDestination.MOVIES)
                selectVodCategory(category)
            }
            ContentType.SERIES -> {
                navigateTo(VortixDestination.SERIES)
                selectSeriesCategory(category)
            }
            ContentType.RADIO -> navigateTo(VortixDestination.RADIO)
        }
    }

    fun clearOnlineSubtitleState() = subtitles.clearOnlineSubtitleState()

    fun searchOnlineSubtitles(customQuery: String = "", languageOverride: String? = null) =
        subtitles.searchOnlineSubtitles(customQuery, languageOverride)

    fun downloadAndAttachOnlineSubtitle(result: OnlineSubtitleResult) =
        subtitles.downloadAndAttachOnlineSubtitle(result)

    fun effectiveUserAgentFor(stream: StreamItemEntity): String {
        val provUa = providers.value.firstOrNull { it.id == stream.providerId }?.customUserAgent?.trim().orEmpty()
        return provUa.ifBlank { settings.value.userAgentPreset.headerValue }
    }

    // Offline VOD & Episode Downloads
    fun downloadMovie(item: StreamItemEntity) {
        viewModelScope.launch {
            val resolved = repository.resolvePlayableUrl(item, settings.value.preferredStreamFormat)
            offlineDownloadManager.startOrResumeDownload(
                streamId = item.id,
                episodeId = 0L,
                title = item.title,
                subtitle = item.year.ifBlank { item.categoryName },
                posterUrl = item.logoUrl,
                sourceUrl = resolved,
                containerExt = item.containerExt.ifBlank { "mp4" },
                httpHeadersJson = item.httpHeadersJson
            )
            showStatus("Downloading ${item.title}")
        }
    }

    fun downloadEpisode(series: StreamItemEntity, episode: EpisodeEntity) {
        viewModelScope.launch {
            val resolved = repository.resolveEpisodePlayableUrl(series, episode)
            offlineDownloadManager.startOrResumeDownload(
                streamId = series.id,
                episodeId = episode.id,
                title = "${series.title} • S${episode.seasonNumber}E${episode.episodeNumber}",
                subtitle = episode.title,
                posterUrl = series.logoUrl,
                sourceUrl = resolved,
                containerExt = episode.containerExt.ifBlank { "mp4" },
                httpHeadersJson = series.httpHeadersJson
            )
            showStatus("Downloading S${episode.seasonNumber}E${episode.episodeNumber}")
        }
    }

    fun pauseDownload(downloadId: Long) = offlineDownloadManager.pauseDownload(downloadId)
    fun resumeDownload(downloadId: Long) = offlineDownloadManager.resumeById(downloadId)
    fun deleteDownload(entity: OfflineDownloadEntity) = offlineDownloadManager.deleteDownload(entity)

    fun playOfflineDownload(entity: OfflineDownloadEntity) {
        val file = File(entity.filePath)
        if (!file.exists()) {
            showStatus("Offline file missing")
            return
        }
        clearOnlineSubtitleState()
        subtitles.clearSidecarSubtitleCache()
        _miniPlayerSession.value = null
        val synthetic = StreamItemEntity(
            id = -10_000L - entity.id,
            providerId = 0,
            externalId = "offline_${entity.id}",
            categoryExternalId = "offline",
            categoryName = "Downloads",
            contentType = ContentType.VOD,
            title = entity.title,
            streamUrl = Uri.fromFile(file).toString(),
            containerExt = file.extension.ifBlank { "mp4" }
        )
        pendingTune?.cancel()
        _playbackSession.value = PlaybackSession(
            stream = synthetic,
            resolvedUrl = synthetic.streamUrl,
            subtitleTitle = entity.subtitle.ifBlank { "Offline Download" },
            isLocalRecording = true
        )
    }

    fun attachUploadedSubtitleBytes(fileName: String, bytes: ByteArray): Pair<Boolean, String> =
        subtitles.attachUploadedSubtitleBytes(fileName, bytes)

    fun attachLocalSubtitle(uri: Uri) = subtitles.attachLocalSubtitle(uri)

    fun loadOpenStreamDemo() {
        viewModelScope.launch {
            _showAddSourceSheet.value = false
            runCatching {
                repository.loadPublicOpenStreamDemo()
            }.onSuccess {
                showStatus("Loaded Open-Stream Lab (Widevine, ClearKey, HLS, DASH, VOD & EPG)")
            }.onFailure { err ->
                showStatus("Demo load failed: ${err.message}")
            }
        }
    }

    fun navigateTo(destination: VortixDestination) {
        if (_currentDestination.value != destination) {
            _searchQuery.value = ""
        }
        _currentDestination.value = destination
        _selectedCinemaItem.value = null
    }

    fun discoverByTag(tag: String, contentType: ContentType) {
        val targetDest = if (contentType == ContentType.SERIES) VortixDestination.SERIES else VortixDestination.MOVIES
        _currentDestination.value = targetDest
        _selectedCinemaItem.value = null
        _searchQuery.value = tag
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectLiveCategory(category: CategoryEntity?) {
        if (category != null && category.isLocked && settings.value.parentalLockEnabled && !_unlockedCategoryIds.value.contains(category.id)) {
            _pendingPinCategory.value = category
            return
        }
        _selectedCustomGroup.value = ""
        _selectedCustomGroupId.value = null
        _selectedLiveCategory.value = category?.externalId.orEmpty()
    }

    fun selectCustomGroup(groupName: String) {
        val clean = groupName.trim()
        val matched = allCustomGroups.value.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        if (matched != null && matched.isLocked && settings.value.parentalLockEnabled && !_unlockedCustomGroupIds.value.contains(matched.id)) {
            _pendingPinCustomGroup.value = matched
            return
        }
        _selectedLiveCategory.value = ""
        _selectedCustomGroup.value = clean
        _selectedCustomGroupId.value = matched?.id
    }

    fun selectCustomGroupById(groupId: Long?) {
        if (groupId == null || groupId <= 0L) {
            _selectedCustomGroupId.value = null
            _selectedCustomGroup.value = ""
            return
        }
        val group = allCustomGroups.value.firstOrNull { it.id == groupId }
        if (group != null && group.isLocked && settings.value.parentalLockEnabled && !_unlockedCustomGroupIds.value.contains(group.id)) {
            _pendingPinCustomGroup.value = group
            return
        }
        _selectedLiveCategory.value = ""
        _selectedCustomGroupId.value = groupId
        _selectedCustomGroup.value = group?.name.orEmpty()
    }

    fun unlockPendingCustomGroup() {
        val group = _pendingPinCustomGroup.value ?: return
        _unlockedCustomGroupIds.value = _unlockedCustomGroupIds.value + group.id
        _pendingPinCustomGroup.value = null
        _selectedLiveCategory.value = ""
        _selectedCustomGroupId.value = group.id
        _selectedCustomGroup.value = group.name
    }

    fun dismissCustomGroupPinGate() {
        _pendingPinCustomGroup.value = null
    }

    suspend fun createCustomGroup(name: String, providerId: Long = 0L): Long {
        val clean = name.trim()
        if (clean.isBlank()) return 0L
        val id = repository.createCustomGroup(clean, providerId)
        if (id > 0L) {
            showStatus("Created group \"$clean\"")
        }
        return id
    }

    fun deleteCustomGroup(groupId: Long) {
        viewModelScope.launch {
            val existing = allCustomGroups.value.firstOrNull { it.id == groupId }
            if (_selectedCustomGroupId.value == groupId) {
                _selectedCustomGroupId.value = null
                _selectedCustomGroup.value = ""
            }
            repository.deleteCustomGroup(groupId)
            showStatus("Deleted group${existing?.let { " \"${it.name}\"" }.orEmpty()}")
        }
    }

    fun toggleCustomGroupHidden(group: CustomGroupEntity) {
        viewModelScope.launch {
            val next = !group.isHidden
            repository.setCustomGroupHidden(group.id, next)
            showStatus(if (next) "Hidden group \"${group.name}\"" else "Restored group \"${group.name}\"")
        }
    }

    fun toggleCustomGroupLocked(group: CustomGroupEntity) {
        viewModelScope.launch {
            val next = !group.isLocked
            repository.setCustomGroupLocked(group.id, next)
            showStatus(if (next) "Locked group \"${group.name}\"" else "Unlocked group \"${group.name}\"")
        }
    }

    fun bulkCopyOrMoveToCustomGroup(
        streamIds: List<Long>,
        targetGroupId: Long,
        moveFromSourceGroupId: Long? = null
    ) {
        if (streamIds.isEmpty() || targetGroupId <= 0L) return
        viewModelScope.launch {
            repository.bulkCopyOrMoveChannelsToCustomGroup(streamIds, targetGroupId, moveFromSourceGroupId)
            val targetName = allCustomGroups.value.firstOrNull { it.id == targetGroupId }?.name ?: "custom group"
            val verb = if (moveFromSourceGroupId != null && moveFromSourceGroupId > 0L) "Moved" else "Added"
            showStatus("$verb ${streamIds.size} channels to \"$targetName\"")
        }
    }

    fun removeChannelFromCustomGroup(groupId: Long, streamId: Long) {
        viewModelScope.launch {
            repository.removeChannelFromCustomGroup(groupId, streamId)
        }
    }

    fun bulkSetFavorites(streamIds: List<Long>, favorite: Boolean) {
        if (streamIds.isEmpty()) return
        val pid = activeProfile.value.id
        viewModelScope.launch {
            repository.setFavoritesBulk(streamIds, favorite, pid)
            showStatus(
                if (favorite) "Added ${streamIds.size} channels to Favorites"
                else "Removed ${streamIds.size} channels from Favorites"
            )
            delay(250L)
            syncAndroidTvHomeChannels()
        }
    }

    fun reorderCategory(category: CategoryEntity, moveUp: Boolean) {
        val list = when (category.contentType) {
            ContentType.LIVE -> liveCategories.value
            ContentType.VOD -> vodCategories.value
            ContentType.SERIES -> seriesCategories.value
            ContentType.RADIO -> allCategories.value.filter { it.contentType == ContentType.RADIO }
        }.toMutableList()
        val idx = list.indexOfFirst { it.id == category.id }
        if (idx < 0) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in list.indices) return
        val moved = list.removeAt(idx)
        list.add(swapIdx, moved)
        viewModelScope.launch {
            repository.reorderCategories(list.map { it.id })
            if (settings.value.groupsSortMode == LiveSortMode.ALPHABETICAL) {
                preferencesRepository.update { it.copy(groupsSortMode = LiveSortMode.MANUAL) }
            }
        }
    }

    fun reorderCustomGroup(group: CustomGroupEntity, moveUp: Boolean) {
        val list = customGroups.value.toMutableList()
        val idx = list.indexOfFirst { it.id == group.id }
        if (idx < 0) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in list.indices) return
        val moved = list.removeAt(idx)
        list.add(swapIdx, moved)
        viewModelScope.launch {
            repository.reorderCustomGroups(list.map { it.id })
            if (settings.value.groupsSortMode == LiveSortMode.ALPHABETICAL) {
                preferencesRepository.update { it.copy(groupsSortMode = LiveSortMode.MANUAL) }
            }
        }
    }

    fun reorderChannelInCurrentList(
        channel: StreamItemEntity,
        currentList: List<StreamItemEntity>,
        moveUp: Boolean
    ) {
        val reordered = currentList.toMutableList()
        val idx = reordered.indexOfFirst { it.id == channel.id }
        if (idx < 0) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in reordered.indices) return
        val moved = reordered.removeAt(idx)
        reordered.add(swapIdx, moved)
        val activeCustomGroup = _selectedCustomGroupId.value
        viewModelScope.launch {
            if (activeCustomGroup != null && activeCustomGroup > 0L) {
                repository.reorderCustomGroupMembers(activeCustomGroup, reordered.map { it.id })
            } else {
                repository.reorderChannels(reordered.map { it.id })
            }
            if (settings.value.channelsSortMode == LiveSortMode.ALPHABETICAL) {
                preferencesRepository.update { it.copy(channelsSortMode = LiveSortMode.MANUAL) }
            }
        }
    }

    fun switchToPreviousChannel() {
        val currentLiveId = _playbackSession.value?.stream
            ?.takeIf { it.contentType == ContentType.LIVE }
            ?.id ?: 0L
        val target = _previousChannel.value?.takeIf { it.id != currentLiveId }
            ?: _recentChannels.value.firstOrNull { it.id != currentLiveId }
            ?: _recentChannels.value.firstOrNull()
        if (target == null) {
            showStatus("No previous channel yet")
            return
        }
        val pool = _playbackSession.value?.channelList?.takeIf { it.isNotEmpty() }
            ?: liveChannels.value.ifEmpty { allLiveChannelsUnfiltered.value }
        playStream(target, pool)
    }

    fun returnToLiveFromCatchUp() {
        val current = _playbackSession.value ?: return
        if (!current.isCatchUp) return
        val pool = current.channelList.ifEmpty { liveChannels.value.ifEmpty { allLiveChannelsUnfiltered.value } }
        playStream(current.stream, pool, forceInternalPlayer = true)
    }

    fun recordProgramWatch(channel: StreamItemEntity, program: EpgProgramEntity, watchedSeconds: Int) {
        val cfg = settings.value
        if (watchedSeconds < cfg.historyMinWatchSeconds.coerceAtLeast(1)) return
        if (channel.contentType != ContentType.LIVE || channel.id <= 0L) return
        viewModelScope.launch {
            val hasCatchUp = program.hasArchive ||
                channel.catchupDays > 0 ||
                channel.catchupType.isNotBlank() ||
                channel.catchupSource.isNotBlank()
            val catchUpUrl = if (hasCatchUp) {
                runCatching { repository.buildCatchUpUrl(channel, program) }.getOrDefault("")
            } else {
                ""
            }
            repository.recordProgramWatch(
                channel = channel,
                programTitle = program.title,
                programDescription = program.description,
                startTimeMs = program.startTimeMs,
                endTimeMs = program.endTimeMs,
                hasCatchUp = hasCatchUp,
                catchUpUrl = catchUpUrl,
                retentionDays = cfg.historyRetentionDays
            )
        }
    }

    fun playHistoryItem(item: ProgramWatchHistoryEntity) {
        viewModelScope.launch {
            val channel = if (item.channelId > 0L) repository.getStreamById(item.channelId) else null
            val syntheticProgram = EpgProgramEntity(
                providerId = channel?.providerId ?: 0L,
                epgChannelId = channel?.epgChannelId.orEmpty(),
                title = item.programTitle,
                description = item.programDescription,
                startTimeMs = item.startTimeMs,
                endTimeMs = item.endTimeMs,
                hasArchive = item.hasCatchUp
            )
            if (channel != null) {
                if (item.hasCatchUp) {
                    val resolvedCatchUp = item.catchUpUrl.ifBlank {
                        repository.buildCatchUpUrl(channel, syntheticProgram)
                    }
                    clearOnlineSubtitleState()
                    subtitles.clearSidecarSubtitleCache()
                    _miniPlayerSession.value = null
                    val session = PlaybackSession(
                        stream = channel,
                        resolvedUrl = resolvedCatchUp,
                        channelList = liveChannels.value.ifEmpty { allLiveChannelsUnfiltered.value },
                        subtitleTitle = "Catch-Up: ${item.programTitle}",
                        isCatchUp = true
                    )
                    if (shouldUseExternalPlayer(channel.contentType, settings.value.externalPlayerMode)) {
                        _externalPlayerLaunchEvent.tryEmit(session)
                    } else {
                        _playbackSession.value = session
                    }
                } else {
                    playStream(channel, liveChannels.value.ifEmpty { allLiveChannelsUnfiltered.value })
                }
            } else if (item.catchUpUrl.isNotBlank()) {
                clearOnlineSubtitleState()
                subtitles.clearSidecarSubtitleCache()
                _miniPlayerSession.value = null
                val fallbackStream = StreamItemEntity(
                    id = -20_000L - item.id,
                    providerId = 0L,
                    externalId = "history_${item.id}",
                    categoryExternalId = "history",
                    categoryName = "Watch History",
                    contentType = ContentType.LIVE,
                    title = item.channelTitle,
                    streamUrl = item.catchUpUrl,
                    logoUrl = item.channelLogo
                )
                val session = PlaybackSession(
                    stream = fallbackStream,
                    resolvedUrl = item.catchUpUrl,
                    subtitleTitle = "Catch-Up: ${item.programTitle}",
                    isCatchUp = item.hasCatchUp
                )
                if (shouldUseExternalPlayer(ContentType.LIVE, settings.value.externalPlayerMode)) {
                    _externalPlayerLaunchEvent.tryEmit(session)
                } else {
                    _playbackSession.value = session
                }
            } else {
                showStatus("Channel is no longer in your playlist")
            }
        }
    }

    fun clearProgramHistory() {
        viewModelScope.launch {
            repository.clearProgramWatchHistory()
            showStatus("Cleared watch history")
        }
    }

    fun deleteProgramHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteProgramWatchHistoryEntry(id)
        }
    }

    suspend fun loadChannelCatchUpDays(channel: StreamItemEntity, daysBack: Int = 7): List<EpgProgramEntity> {
        return repository.getChannelEpgForDays(channel, daysBack = daysBack)
    }

    fun hideChannel(channel: StreamItemEntity) {
        viewModelScope.launch {
            repository.setChannelHidden(channel.id, true)
            showStatus("Hidden ${channel.title} (unhide in Settings → Parental & Groups)")
        }
    }

    fun unhideChannel(channel: StreamItemEntity) {
        viewModelScope.launch {
            repository.setChannelHidden(channel.id, false)
            showStatus("Restored ${channel.title}")
        }
    }

    fun unhideAllChannels() {
        viewModelScope.launch {
            repository.unhideAllChannels()
            showStatus("Restored all hidden channels")
        }
    }

    fun setChannelCustomEpgId(channel: StreamItemEntity, epgChannelId: String) {
        viewModelScope.launch {
            repository.setCustomEpgChannelId(channel.id, epgChannelId)
            showStatus(
                if (epgChannelId.isBlank()) "Cleared custom EPG ID for ${channel.title}"
                else "Assigned EPG ID \"$epgChannelId\" to ${channel.title}"
            )
        }
    }

    fun setChannelCustomGroup(channel: StreamItemEntity, customGroup: String) {
        val clean = customGroup.trim()
        viewModelScope.launch {
            repository.setCustomGroupName(channel.id, clean)
            if (clean.isNotBlank()) {
                val gid = repository.createCustomGroup(clean, providerId = 0L)
                if (gid > 0L) {
                    repository.bulkCopyOrMoveChannelsToCustomGroup(listOf(channel.id), gid)
                }
            } else {
                val prevName = channel.customGroupName.trim()
                if (prevName.isNotBlank()) {
                    allCustomGroups.value.firstOrNull { it.name.equals(prevName, ignoreCase = true) }?.let {
                        repository.removeChannelFromCustomGroup(it.id, channel.id)
                    }
                }
            }
            showStatus(
                if (clean.isBlank()) "Removed ${channel.title} from custom group"
                else "Added ${channel.title} to \"$clean\""
            )
        }
    }

    fun setChannelCustomLogoUrl(channel: StreamItemEntity, logoUrl: String) {
        viewModelScope.launch {
            repository.setCustomLogoUrl(channel.id, logoUrl)
            showStatus(
                if (logoUrl.isBlank()) "Cleared custom logo for ${channel.title}"
                else "Updated logo for ${channel.title}"
            )
        }
    }

    fun toggleWatchlist(item: StreamItemEntity) {
        val next = !item.isInWatchlist
        viewModelScope.launch {
            repository.setInWatchlist(item.id, next)
            if (_selectedCinemaItem.value?.id == item.id) {
                _selectedCinemaItem.value = _selectedCinemaItem.value?.copy(isInWatchlist = next)
            }
            showStatus(if (next) "Added ${item.title} to My List" else "Removed ${item.title} from My List")
        }
    }

    fun toggleWatched(item: StreamItemEntity) {
        val next = !item.isWatched
        viewModelScope.launch {
            repository.setWatched(item.id, next)
            if (_selectedCinemaItem.value?.id == item.id) {
                _selectedCinemaItem.value = _selectedCinemaItem.value?.copy(isWatched = next, resumePositionMs = if (next) 0L else item.resumePositionMs)
            }
            showStatus(if (next) "Marked ${item.title} as Watched" else "Marked ${item.title} as Unwatched")
        }
    }

    fun toggleEpisodeWatched(episode: EpisodeEntity) {
        val next = !episode.isCompleted
        viewModelScope.launch {
            repository.setEpisodeCompleted(episode.id, next)
            showStatus(if (next) "Marked S${episode.seasonNumber}E${episode.episodeNumber} watched" else "Marked unwatched")
        }
    }

    fun moveFavoriteChannel(channel: StreamItemEntity, moveUp: Boolean) {
        val liveFavs = favorites.value.filter { it.contentType == channel.contentType }
        val idx = liveFavs.indexOfFirst { it.id == channel.id }
        if (idx < 0) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in liveFavs.indices) return
        val reordered = liveFavs.toMutableList()
        val removed = reordered.removeAt(idx)
        reordered.add(swapIdx, removed)
        viewModelScope.launch {
            repository.reorderFavorites(reordered.map { it.id })
            syncAndroidTvHomeChannels()
        }
    }

    fun scheduleDvrRecording(channel: StreamItemEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            repository.scheduleDvrRecording(channel, program)
            showStatus("Scheduled DVR: ${program.title} on ${channel.title}")
        }
    }

    fun cancelScheduledDvr(scheduled: ScheduledDvrEntity) {
        viewModelScope.launch {
            repository.cancelScheduledDvr(scheduled)
            showStatus("Cancelled scheduled DVR: ${scheduled.programTitle}")
        }
    }

    fun playStreamById(streamId: Long) {
        if (streamId <= 0L) return
        viewModelScope.launch {
            val item = repository.getStreamById(streamId)
            if (item != null) {
                if (item.contentType == ContentType.SERIES) {
                    openCinemaDetails(item)
                } else {
                    playStream(item, liveChannels.value)
                }
            }
        }
    }

    fun syncAndroidTvHomeChannels(showFeedback: Boolean = false) {
        val ctx = appContext ?: return
        viewModelScope.launch {
            val pool = favorites.value.ifEmpty { liveChannels.value.take(12) }
            if (pool.isEmpty()) {
                if (showFeedback) showStatus("Add a playlist or favorite channels first")
                return@launch
            }
            val published = TvHomeChannelPublisher.publishFavoritesChannel(ctx, pool)
            if (showFeedback) {
                showStatus(
                    if (published) "Synced ${pool.size.coerceAtMost(20)} channels to Android TV Home"
                    else if (!TvHomeChannelPublisher.isAndroidTvDevice(ctx)) "Android TV Home Channels apply on Android TV devices"
                    else "Android TV Home sync unavailable on this launcher"
                )
            }
        }
    }

    private val repairedPosters = mutableSetOf<Long>()

    fun repairPoster(item: StreamItemEntity) {
        if (settings.value.lowRamMode || !settings.value.tmdbEnrichmentEnabled ||
            repairedPosters.size >= 24 || !repairedPosters.add(item.id)) return
        enrichCinemaItem(item, repair = true)
    }

    fun enrichCinemaItem(item: StreamItemEntity, force: Boolean = false, repair: Boolean = false) {
        val client = tmdbMetadataClient ?: return
        if (!force && !settings.value.tmdbEnrichmentEnabled) return
        val needsEnrich = repair || force || item.logoUrl.isBlank() || item.backdropUrl.isBlank() || item.plot.isBlank()
        if (!needsEnrich && (_selectedCinemaItem.value?.id != item.id || item.id in _titleLogos.value)) return
        if (!metadataRequests.add(item.id)) return
        viewModelScope.launch {
            _isEnrichingMetadata.value = true
            client.fetchMetadata(
                rawTitle = item.title,
                yearHint = item.year,
                isSeries = item.contentType == ContentType.SERIES,
                apiKey = settings.value.tmdbApiKey
            ).onSuccess { meta ->
                if (meta != null) {
                    _titleLogos.value = (_titleLogos.value.toList().takeLast(63) + (item.id to meta.titleLogoUrl)).toMap()
                    val updated = repository.enrichStreamMetadata(item, meta, refreshPoster = repair || force)
                    if (_selectedCinemaItem.value?.id == updated.id) {
                        _selectedCinemaItem.value = _selectedCinemaItem.value?.copy(
                            logoUrl = updated.logoUrl, backdropUrl = updated.backdropUrl, genres = updated.genres,
                            director = updated.director, cast = updated.cast, trailerUrl = updated.trailerUrl,
                            plot = updated.plot, year = updated.year, rating = updated.rating
                        )
                    }
                    if (force) showStatus("Updated artwork & metadata for ${item.title}")
                } else if (force) {
                    showStatus("No metadata match found for ${item.title}")
                }
            }.onFailure { err ->
                if (force) showStatus("Metadata lookup failed: ${err.message}")
            }
        }.invokeOnCompletion {
            metadataRequests.remove(item.id)
            _isEnrichingMetadata.value = metadataRequests.isNotEmpty()
        }
    }

    fun unlockPendingCategory() {
        val cat = _pendingPinCategory.value ?: return
        _unlockedCategoryIds.value = _unlockedCategoryIds.value + cat.id
        _pendingPinCategory.value = null
        when (cat.contentType) {
            ContentType.LIVE -> _selectedLiveCategory.value = cat.externalId
            ContentType.VOD -> _selectedVodCategory.value = cat.externalId
            ContentType.SERIES -> _selectedSeriesCategory.value = cat.externalId
            ContentType.RADIO -> Unit
        }
    }

    fun dismissPinGate() {
        _pendingPinCategory.value = null
    }

    fun selectVodCategory(category: CategoryEntity?) {
        if (category != null && category.isLocked && settings.value.parentalLockEnabled && !_unlockedCategoryIds.value.contains(category.id)) {
            _pendingPinCategory.value = category
            return
        }
        _selectedVodCategory.value = category?.externalId.orEmpty()
        if (category != null) {
            hydrateCategoryAsync(ContentType.VOD, category)
        }
    }

    fun selectSeriesCategory(category: CategoryEntity?) {
        if (category != null && category.isLocked && settings.value.parentalLockEnabled && !_unlockedCategoryIds.value.contains(category.id)) {
            _pendingPinCategory.value = category
            return
        }
        _selectedSeriesCategory.value = category?.externalId.orEmpty()
        if (category != null) {
            hydrateCategoryAsync(ContentType.SERIES, category)
        }
    }

    private fun hydrateCategoryAsync(type: ContentType, category: CategoryEntity) {
        viewModelScope.launch {
            _isHydratingCategory.value = true
            try {
                repository.hydrateCategoryIfNeeded(type, category)
            } finally {
                _isHydratingCategory.value = false
            }
        }
    }

    fun hydrateChannelShortEpg(channel: StreamItemEntity) {
        viewModelScope.launch {
            repository.hydrateChannelShortEpg(channel)
        }
    }

    fun refreshAllEpg() {
        viewModelScope.launch {
            showStatus("Refreshing EPG Guide…")
            val count = repository.refreshAllEpg()
            val autoScheduled = applySeriesLinkAutoSchedulingInternal()
            val suffix = if (autoScheduled > 0) " • $autoScheduled Series-Link DVRs scheduled" else ""
            showStatus(if (count > 0) "Updated $count EPG programs$suffix" else "EPG is up to date$suffix")
        }
    }

    fun renameChannel(channel: StreamItemEntity, newTitle: String) {
        viewModelScope.launch {
            repository.renameChannel(channel.id, newTitle)
            val label = newTitle.trim()
            showStatus(if (label.isBlank()) "Restored original channel name" else "Renamed channel to \"$label\"")
        }
    }

    fun setChannelEpgOffset(channel: StreamItemEntity, offsetMinutes: Int) {
        viewModelScope.launch {
            val clamped = offsetMinutes.coerceIn(-720, 720)
            repository.setChannelEpgOffset(channel.id, clamped)
            val hrs = clamped / 60f
            val label = if (clamped == 0) "0m (Default)" else String.format(Locale.US, "%+.1fh", hrs)
            showStatus("EPG offset for ${channel.effectiveTitle()}: $label")
        }
    }

    fun saveChannelTrackPrefs(streamId: Long, audioLang: String, subtitleLang: String, aspectMode: String) {
        if (streamId <= 0L) return
        viewModelScope.launch {
            repository.saveChannelTrackPreferences(streamId, audioLang, subtitleLang, aspectMode)
        }
    }

    fun renameCategory(category: CategoryEntity, newName: String) {
        viewModelScope.launch {
            repository.renameCategory(category.id, newName)
            val clean = newName.trim()
            showStatus(if (clean.isBlank()) "Restored group name \"${category.name}\"" else "Renamed group to \"$clean\"")
        }
    }

    fun renameCustomGroup(group: CustomGroupEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.renameCustomGroup(group.id, clean)
            showStatus("Renamed custom group to \"$clean\"")
        }
    }

    fun createSeriesLinkRule(titleQuery: String, channel: StreamItemEntity? = null) {
        val clean = titleQuery.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.addSeriesLinkRule(
                titleQuery = clean,
                channelId = channel?.id ?: 0L,
                channelTitle = channel?.effectiveTitle().orEmpty(),
                providerId = channel?.providerId ?: 0L
            )
            val scheduled = applySeriesLinkAutoSchedulingInternal()
            val extra = if (scheduled > 0) " ($scheduled upcoming scheduled)" else ""
            showStatus("Series-Link added for \"$clean\"$extra")
        }
    }

    fun toggleSeriesLinkRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setSeriesLinkEnabled(ruleId, enabled)
            if (enabled) {
                val scheduled = applySeriesLinkAutoSchedulingInternal()
                if (scheduled > 0) showStatus("Series-Link enabled ($scheduled upcoming scheduled)")
            }
        }
    }

    fun deleteSeriesLinkRule(ruleId: Long) {
        viewModelScope.launch {
            repository.deleteSeriesLinkRule(ruleId)
            showStatus("Removed Series-Link rule")
        }
    }

    private suspend fun applySeriesLinkAutoSchedulingInternal(): Int {
        val matches = runCatching { repository.findUpcomingSeriesLinkMatches() }.getOrDefault(emptyList())
        if (matches.isEmpty()) return 0
        val existing = scheduledDvrRecordings.value
            .mapTo(HashSet()) { "${it.channelId}|${it.startTimeMs}|${it.programTitle.lowercase(Locale.US)}" }
        var scheduledCount = 0
        for ((ch, prog) in matches) {
            val key = "${ch.id}|${prog.startTimeMs}|${prog.title.lowercase(Locale.US)}"
            if (existing.add(key)) {
                runCatching { repository.scheduleDvrRecording(ch, prog) }
                    .onSuccess { scheduledCount++ }
            }
        }
        return scheduledCount
    }

    fun clearEpgCache() {
        viewModelScope.launch {
            repository.clearEpgCache()
            showStatus("Cleared EPG cache")
        }
    }

    private var pendingNumberLookup: Job? = null

    fun playChannelByNumber(channelNumber: Int) {
        if (channelNumber <= 0) return
        val requestedAt = android.os.SystemClock.elapsedRealtime()
        pendingNumberLookup?.cancel()
        pendingNumberLookup = viewModelScope.launch {
            val found = liveChannels.value.firstOrNull { it.channelNumber == channelNumber }
                ?: repository.findChannelByNumber(channelNumber)
            if (found != null) {
                playStream(found, liveChannels.value, requestedAtMs = requestedAt)
            } else {
                showStatus("Channel #$channelNumber not found")
            }
        }
    }

    fun openCinemaDetails(item: StreamItemEntity) {
        val scoped = watchHistory.value.firstOrNull { it.id == item.id }
        val current = scoped ?: if (activeProfile.value.id != 1L) item.copy(resumePositionMs = 0, isWatched = false) else item
        _selectedCinemaItem.value = current
        if (item.contentType == ContentType.SERIES) {
            viewModelScope.launch { repository.hydrateSeriesEpisodes(item) }
        }
        enrichCinemaItem(current, force = false)
    }

    fun closeCinemaDetails() {
        _selectedCinemaItem.value = null
    }

    fun openAddSourceSheet(open: Boolean) {
        _showAddSourceSheet.value = open
    }

    fun setOledScreensaver(active: Boolean) {
        _showOledScreensaver.value = active
    }

    fun showStatus(message: String) {
        _statusBanner.value = message
    }

    fun clearStatus() {
        _statusBanner.value = null
    }

    private var pendingTune: Job? = null
    private val renderedTune = MutableStateFlow<Long?>(null)

    fun notifyTuneRendered(requestedAtMs: Long) {
        if (_playbackSession.value?.requestedAtMs == requestedAtMs) renderedTune.value = requestedAtMs
    }

    fun playStream(
        item: StreamItemEntity,
        channelList: List<StreamItemEntity> = liveChannels.value,
        forceInternalPlayer: Boolean = false,
        requestedAtMs: Long = android.os.SystemClock.elapsedRealtime()
    ) {
        val pid = activeProfile.value.id
        if (item.contentType == ContentType.LIVE) {
            val limit = settings.value.recentChannelsCount.coerceIn(1, 30)
            val prevLive = _playbackSession.value?.stream?.takeIf { it.contentType == ContentType.LIVE && it.id != item.id }
                ?: _recentChannels.value.firstOrNull { it.id != item.id }
            if (prevLive != null) {
                _previousChannel.value = prevLive
            }
            _recentChannels.value = (listOf(item) + _recentChannels.value.filterNot { it.id == item.id }).take(limit)
        }
        clearOnlineSubtitleState()
        subtitles.clearSidecarSubtitleCache()
        _miniPlayerSession.value = null
        val nextVod = if (item.contentType == ContentType.VOD) {
            val pool = channelList.ifEmpty { vodItems.value }.filter { it.contentType == ContentType.VOD }
            val idx = pool.indexOfFirst { it.id == item.id }
            if (idx >= 0 && idx + 1 < pool.size) pool[idx + 1] else pool.firstOrNull { it.id != item.id }
        } else null
        pendingTune?.cancel()
        pendingTune = viewModelScope.launch {
            val effectiveItem: StreamItemEntity
            val resolved: String
            if (VortixDrmEngine.isTokenExpiredOrExpiringSoon(item.streamUrl, item.httpHeadersJson, leadSeconds = 120L)) {
                val (refreshedItem, refreshedUrl) = repository.refreshStreamCredentials(
                    item = item,
                    preferredFormat = settings.value.preferredStreamFormat,
                    forcePlaylistFetch = false
                )
                effectiveItem = refreshedItem
                resolved = refreshedUrl
            } else {
                effectiveItem = item
                resolved = repository.resolvePlayableUrl(item, settings.value.preferredStreamFormat)
            }
            ensureActive()
            val session = PlaybackSession(
                requestedAtMs = requestedAtMs,
                channelChange = effectiveItem.contentType == ContentType.LIVE &&
                    _playbackSession.value?.stream?.contentType == ContentType.LIVE,
                stream = effectiveItem,
                resolvedUrl = resolved,
                channelList = if (effectiveItem.contentType == ContentType.LIVE || effectiveItem.contentType == ContentType.RADIO) channelList else emptyList(),
                startPositionMs = if (effectiveItem.contentType == ContentType.VOD) effectiveItem.resumePositionMs else 0L,
                nextStream = nextVod
            )
            if (!forceInternalPlayer && shouldUseExternalPlayer(effectiveItem.contentType, settings.value.externalPlayerMode)) {
                _externalPlayerLaunchEvent.tryEmit(session)
            } else {
                _playbackSession.value = session
                if (session.channelChange) {
                    // A history write invalidates every observed stream list. Give video
                    // priority during a switch, with a fallback for audio-only channels.
                    kotlinx.coroutines.withTimeoutOrNull(2500L) {
                        renderedTune.first { it == requestedAtMs }
                    }
                    ensureActive()
                }
            }
            repository.recordWatchProgress(effectiveItem.id, effectiveItem.resumePositionMs, effectiveItem.durationMs, pid)
            if (effectiveItem.contentType == ContentType.LIVE) {
                if (effectiveItem.id > 0L) preferencesRepository.update { it.copy(lastPlayedChannelId = effectiveItem.id) }
                repository.hydrateChannelShortEpg(effectiveItem)
            } else if (effectiveItem.contentType == ContentType.VOD) {
                trakt.scrobbleTraktIfEnabled(effectiveItem, "start", 0f)
            }
        }
    }

    fun playEpisode(
        series: StreamItemEntity,
        episode: EpisodeEntity,
        allEpisodes: List<EpisodeEntity>,
        forceInternalPlayer: Boolean = false
    ) {
        val pid = activeProfile.value.id
        val sortedEpisodes = allEpisodes.sortedWith(compareBy<EpisodeEntity> { it.seasonNumber }.thenBy { it.episodeNumber })
        val currentIdx = sortedEpisodes.indexOfFirst { it.id == episode.id }
        val nextEp = if (currentIdx >= 0 && currentIdx + 1 < sortedEpisodes.size) sortedEpisodes[currentIdx + 1] else null
        clearOnlineSubtitleState()
        subtitles.clearSidecarSubtitleCache()
        _miniPlayerSession.value = null
        pendingTune?.cancel()
        val started = android.os.SystemClock.elapsedRealtime()
        pendingTune = viewModelScope.launch {
            val resolved = repository.resolveEpisodePlayableUrl(series, episode)
            val epStream = series.copy(
                title = "${series.title} • S${episode.seasonNumber}E${episode.episodeNumber} ${episode.title}",
                streamUrl = resolved,
                containerExt = episode.containerExt
            )
            ensureActive()
            val session = PlaybackSession(
                requestedAtMs = started,
                stream = epStream,
                resolvedUrl = resolved,
                subtitleTitle = "Season ${episode.seasonNumber}, Episode ${episode.episodeNumber}",
                startPositionMs = episode.resumePositionMs,
                nextEpisode = nextEp,
                activeEpisode = episode,
                episodeList = sortedEpisodes
            )
            if (!forceInternalPlayer && shouldUseExternalPlayer(ContentType.SERIES, settings.value.externalPlayerMode)) {
                _externalPlayerLaunchEvent.tryEmit(session)
            } else {
                _playbackSession.value = session
            }
            repository.recordWatchProgress(series.id, episode.resumePositionMs, episode.durationSec * 1000L, pid)
        }
    }

    fun playStreamFromStart(
        item: StreamItemEntity,
        channelList: List<StreamItemEntity> = vodItems.value,
        forceInternalPlayer: Boolean = false
    ) {
        playStream(item.copy(resumePositionMs = 0L), channelList, forceInternalPlayer)
    }

    fun playNextInSession() {
        val current = _playbackSession.value ?: return
        val nextEp = current.nextEpisode
        if (nextEp != null) {
            val parentSeries = _selectedCinemaItem.value ?: current.stream
            val pool = current.episodeList.ifEmpty { selectedSeriesEpisodes.value }
            playEpisode(parentSeries, nextEp, pool)
            return
        }
        val nextVod = current.nextStream
        if (nextVod != null) {
            playStream(nextVod, vodItems.value)
        }
    }

    fun playEpisodeInSession(episode: EpisodeEntity) {
        val current = _playbackSession.value ?: return
        val parentSeries = _selectedCinemaItem.value ?: current.stream
        val pool = current.episodeList.ifEmpty { selectedSeriesEpisodes.value }
        playEpisode(parentSeries, episode, pool)
    }

    fun playCatchUp(
        channel: StreamItemEntity,
        program: EpgProgramEntity,
        forceInternalPlayer: Boolean = false
    ) {
        clearOnlineSubtitleState()
        subtitles.clearSidecarSubtitleCache()
        _miniPlayerSession.value = null
        pendingTune?.cancel()
        val started = android.os.SystemClock.elapsedRealtime()
        pendingTune = viewModelScope.launch {
            val catchUpUrl = repository.buildCatchUpUrl(channel, program)
            ensureActive()
            val session = PlaybackSession(
                requestedAtMs = started,
                stream = channel,
                resolvedUrl = catchUpUrl,
                channelList = liveChannels.value.ifEmpty { allLiveChannelsUnfiltered.value },
                subtitleTitle = "Catch-Up: ${program.title}",
                isCatchUp = true
            )
            if (!forceInternalPlayer && shouldUseExternalPlayer(channel.contentType, settings.value.externalPlayerMode)) {
                _externalPlayerLaunchEvent.tryEmit(session)
            } else {
                _playbackSession.value = session
            }
        }
    }

    fun playCatchUpByProgram(program: EpgProgramEntity) {
        viewModelScope.launch {
            val targetEpgId = program.epgChannelId.trim()
            if (targetEpgId.isEmpty()) {
                showStatus("No matching live channel found for ${program.title}")
                return@launch
            }
            val kidsMode = isKidsModeActive.value
            val cachedAliases = epgAliases.value
            val fallbackLive = allLiveChannelsUnfiltered.value.ifEmpty { liveChannels.value }

            val matched = withContext(Dispatchers.IO) {
                val direct = runCatching {
                    repository.database.streamDao().findLiveByEpgChannelIds(listOf(targetEpgId))
                }.getOrDefault(emptyList())
                val filteredDirect = filterKidsStreams(direct.filterNot { it.isHidden }, kidsMode)
                if (filteredDirect.isNotEmpty()) {
                    return@withContext filteredDirect.firstOrNull {
                        it.catchupDays > 0 || it.catchupSource.isNotBlank() || it.catchupType.isNotBlank()
                    } ?: filteredDirect.first()
                }

                val allLiveRaw = runCatching {
                    repository.database.streamDao().getByType(ContentType.LIVE, limit = 5000)
                }.getOrDefault(emptyList()).ifEmpty { fallbackLive }
                val allLive = filterKidsStreams(allLiveRaw.filterNot { it.isHidden }, kidsMode)
                if (allLive.isEmpty()) return@withContext null

                allLive.firstOrNull { it.customEpgChannelId.trim().equals(targetEpgId, ignoreCase = true) }
                    ?.let { return@withContext it }

                allLive.firstOrNull { it.epgChannelId.trim().equals(targetEpgId, ignoreCase = true) }
                    ?.let { return@withContext it }

                val aliasMap = HashMap<String, String>(cachedAliases.size + 16)
                for (tok in XmltvEpgParser.buildXmltvLookupTokens(targetEpgId, isChannelId = true)) {
                    aliasMap.putIfAbsent(tok, targetEpgId)
                }
                val dbAliases = runCatching { repository.database.epgAliasDao().getAll() }.getOrDefault(emptyList())
                for (row in dbAliases) {
                    aliasMap[row.aliasKey] = row.epgChannelId
                }
                for ((k, v) in cachedAliases) {
                    aliasMap[k] = v
                }

                fun matchesViaAlias(raw: String, isChannelId: Boolean): Boolean {
                    if (raw.isBlank()) return false
                    for (tok in XmltvEpgParser.buildXmltvLookupTokens(raw, isChannelId = isChannelId)) {
                        val mapped = aliasMap[tok]
                        if (mapped != null && mapped.equals(targetEpgId, ignoreCase = true)) {
                            return true
                        }
                    }
                    return false
                }

                allLive.firstOrNull { matchesViaAlias(it.customEpgChannelId, isChannelId = true) }
                    ?: allLive.firstOrNull { matchesViaAlias(it.epgChannelId, isChannelId = true) }
                    ?: allLive.firstOrNull { matchesViaAlias(it.title, isChannelId = false) }
            }

            if (matched != null) {
                playCatchUp(matched, program)
            } else {
                showStatus("No matching live channel found for ${program.title}")
            }
        }
    }

    fun playDvrRecording(recording: DvrRecordingEntity) {
        clearOnlineSubtitleState()
        subtitles.clearSidecarSubtitleCache()
        _miniPlayerSession.value = null
        val playableUrl = if (
            recording.filePath.startsWith("content://", ignoreCase = true) ||
            recording.filePath.startsWith("file://", ignoreCase = true)
        ) {
            recording.filePath
        } else {
            Uri.fromFile(File(recording.filePath)).toString()
        }
        val synthetic = StreamItemEntity(
            id = -recording.id,
            providerId = 0,
            externalId = "dvr_${recording.id}",
            categoryExternalId = "dvr",
            categoryName = "DVR Recordings",
            contentType = ContentType.VOD,
            title = "${recording.programTitle} (DVR)",
            streamUrl = playableUrl,
            containerExt = "ts"
        )
        _playbackSession.value = PlaybackSession(
            stream = synthetic,
            resolvedUrl = synthetic.streamUrl,
            subtitleTitle = "Recorded from ${recording.channelTitle}",
            isLocalRecording = true
        )
    }

    fun closePlayback(lastPositionMs: Long = 0L, durationMs: Long = 0L) {
        pendingNumberLookup?.cancel()
        pendingTune?.cancel()
        val current = _playbackSession.value
        val pid = activeProfile.value.id
        subtitles.clearSidecarSubtitleCache()
        _playbackSession.value = null
        if (current != null && !current.isLocalRecording && current.stream.id > 0L) {
            // Back from a failed prepare must not erase the previous resume point.
            if (lastPositionMs <= 0L && durationMs <= 0L && current.startPositionMs > 0L) return
            viewModelScope.launch {
                val pct = if (durationMs > 0L) ((lastPositionMs.toFloat() / durationMs.toFloat()) * 100f).coerceIn(0f, 100f) else 0f
                val completed = durationMs > 0L && lastPositionMs >= (durationMs * 0.9f).toLong()
                repository.recordWatchProgress(current.stream.id, lastPositionMs, durationMs, pid)
                _selectedCinemaItem.value?.takeIf { it.id == current.stream.id }?.let { selected ->
                    _selectedCinemaItem.value = selected.copy(
                        resumePositionMs = if (completed) 0L else lastPositionMs,
                        durationMs = durationMs, isWatched = selected.isWatched || (completed && selected.contentType == ContentType.VOD)
                    )
                }
                if (completed && pid == 1L && current.stream.contentType == ContentType.VOD) {
                    repository.setWatched(current.stream.id, true)
                }
                if (current.stream.contentType == ContentType.VOD || current.stream.contentType == ContentType.SERIES) {
                    trakt.scrobbleTraktIfEnabled(current.stream, "stop", pct)
                }
                appContext?.let { ctx ->
                    TvHomeChannelPublisher.publishWatchNext(ctx, current.stream, lastPositionMs, durationMs)
                }
                current.activeEpisode?.let { ep ->
                    repository.updateEpisodeProgress(ep.id, lastPositionMs, completed)
                }
            }
        }
    }

    // Persistent Mini-Player
    fun minimizeToMiniPlayer(positionMs: Long = 0L, durationMs: Long = 0L) {
        val current = _playbackSession.value ?: return
        _miniPlayerSession.value = current.copy(startPositionMs = positionMs.coerceAtLeast(0L))
        _playbackSession.value = null
    }

    fun expandMiniPlayer(positionMs: Long = 0L) {
        val current = _miniPlayerSession.value ?: return
        _playbackSession.value = current.copy(
            startPositionMs = if (positionMs > 0L) positionMs else current.startPositionMs
        )
        _miniPlayerSession.value = null
    }

    fun closeMiniPlayer(positionMs: Long = 0L, durationMs: Long = 0L) {
        val current = _miniPlayerSession.value
        val pid = activeProfile.value.id
        if (_playbackSession.value == null) {
            subtitles.clearSidecarSubtitleCache()
        }
        _miniPlayerSession.value = null
        if (current != null && !current.isLocalRecording && current.stream.id > 0L && positionMs > 0L) {
            if (current.stream.contentType == ContentType.VOD || current.stream.contentType == ContentType.SERIES) {
                viewModelScope.launch {
                    val effectiveDuration = if (durationMs > 0L) durationMs else current.stream.durationMs
                    val pct = if (effectiveDuration > 0L) ((positionMs.toFloat() / effectiveDuration.toFloat()) * 100f).coerceIn(0f, 100f) else 0f
                    val completed = effectiveDuration > 0L && positionMs >= (effectiveDuration * 0.9f).toLong()
                    repository.recordWatchProgress(current.stream.id, positionMs, effectiveDuration, pid)
                    if (completed && pid == 1L && current.stream.contentType == ContentType.VOD) {
                        repository.setWatched(current.stream.id, true)
                    }
                    trakt.scrobbleTraktIfEnabled(current.stream, "stop", pct)
                    appContext?.let { ctx ->
                        TvHomeChannelPublisher.publishWatchNext(ctx, current.stream, positionMs, effectiveDuration)
                    }
                    current.activeEpisode?.let { ep ->
                        repository.updateEpisodeProgress(ep.id, positionMs, completed)
                    }
                }
            }
        }
    }

    // Remote Button Remapping
    fun setRemoteKeyBinding(key: RemoteButtonKey, target: RemoteActionTarget) {
        viewModelScope.launch {
            preferencesRepository.update { cfg ->
                val map = RemoteKeyBindings.parse(cfg.remoteKeyBindingsJson).toMutableMap()
                if (target == RemoteActionTarget.DEFAULT) {
                    map.remove(key)
                } else {
                    map[key] = target
                }
                cfg.copy(remoteKeyBindingsJson = RemoteKeyBindings.encode(map))
            }
            showStatus("${key.label} → ${target.label}")
        }
    }

    fun resetRemoteKeyBindings() {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(remoteKeyBindingsJson = "") }
            showStatus("Remote buttons reset to defaults")
        }
    }

    // TV Guide Remote Button Remapping
    fun setTvGuideKeyBinding(key: TvGuideButtonKey, target: TvGuideActionTarget) {
        viewModelScope.launch {
            preferencesRepository.update { cfg ->
                val map = TvGuideKeyBindings.parse(cfg.tvGuideKeyBindingsJson).toMutableMap()
                if (target == TvGuideActionTarget.DEFAULT) {
                    map.remove(key)
                } else {
                    map[key] = target
                }
                cfg.copy(tvGuideKeyBindingsJson = TvGuideKeyBindings.encode(map))
            }
            showStatus("TV Guide: ${key.label} → ${target.label}")
        }
    }

    fun resetTvGuideKeyBindings() {
        viewModelScope.launch {
            preferencesRepository.update { it.copy(tvGuideKeyBindingsJson = "") }
            showStatus("TV Guide buttons reset to defaults")
        }
    }

    // EPG Program Reminders
    fun scheduleProgramReminder(channel: StreamItemEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            repository.scheduleProgramReminder(channel, program)
            showStatus("Reminder set: ${program.title}")
        }
    }

    fun cancelProgramReminder(reminder: ProgramReminderEntity) {
        viewModelScope.launch {
            repository.cancelProgramReminder(reminder.id)
            showStatus("Cancelled reminder: ${reminder.programTitle}")
        }
    }

    fun dismissActiveReminderAlert() {
        _activeReminderAlert.value = null
    }

    fun tuneActiveReminderAlert() {
        val rem = _activeReminderAlert.value ?: return
        _activeReminderAlert.value = null
        playStreamById(rem.channelId)
    }

    // Multi-Source XMLTV EPG Manager
    fun addEpgSource(name: String, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            showStatus("Enter a valid http:// or https:// XMLTV URL")
            return
        }
        viewModelScope.launch {
            val saved = repository.addEpgSource(name, cleanUrl)
            showStatus("Syncing EPG: ${saved.name}…")
            val count = repository.syncEpgSource(saved)
            showStatus(
                if (count > 0) "Synced ${saved.name}: $count programs"
                else "Added ${saved.name} (0 programs loaded)"
            )
        }
    }

    fun toggleEpgSourceEnabled(source: EpgSourceEntity) {
        val nextEnabled = !source.isEnabled
        viewModelScope.launch {
            repository.updateEpgSource(source.copy(isEnabled = nextEnabled))
            showStatus(if (nextEnabled) "Enabled EPG: ${source.name}" else "Disabled EPG: ${source.name}")
        }
    }

    fun moveEpgSourcePriority(source: EpgSourceEntity, moveUp: Boolean) {
        val list = epgSources.value.toMutableList()
        val idx = list.indexOfFirst { it.id == source.id }
        if (idx < 0) return
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in list.indices) return
        val moved = list.removeAt(idx)
        list.add(swapIdx, moved)
        viewModelScope.launch {
            list.forEachIndexed { newPriority, item ->
                if (item.priority != newPriority) {
                    repository.updateEpgSource(item.copy(priority = newPriority))
                }
            }
        }
    }

    fun refreshEpgSource(source: EpgSourceEntity) {
        viewModelScope.launch {
            showStatus("Syncing EPG: ${source.name}…")
            val count = repository.syncEpgSource(source)
            showStatus(
                if (count > 0) "Updated ${source.name}: $count programs"
                else "EPG sync finished for ${source.name}"
            )
        }
    }

    fun deleteEpgSource(source: EpgSourceEntity) {
        viewModelScope.launch {
            repository.deleteEpgSource(source)
            showStatus("Removed EPG source: ${source.name}")
        }
    }

    fun setWebDavAutoSyncEnabled(enabled: Boolean) = webDav.setWebDavAutoSyncEnabled(enabled)

    fun testWebDavConnection(url: String, username: String, password: String) =
        webDav.testWebDavConnection(url, username, password)

    fun pushCloudSyncNow(url: String, username: String, password: String) =
        webDav.pushCloudSyncNow(url, username, password)

    fun pullCloudSyncNow(url: String, username: String, password: String) =
        webDav.pullCloudSyncNow(url, username, password)

    fun toggleFavorite(item: StreamItemEntity) {
        val pid = activeProfile.value.id
        val selected = _selectedCinemaItem.value
        if (selected != null && selected.id == item.id) {
            _selectedCinemaItem.value = selected.copy(isFavorite = !selected.isFavorite)
        }
        viewModelScope.launch {
            repository.toggleFavorite(item, pid)
            delay(250L)
            syncAndroidTvHomeChannels()
        }
    }

    fun startOrToggleDvr(channel: StreamItemEntity, programTitle: String = "") {
        if (dvrRecorderManager.isRecordingChannel(channel.id)) {
            dvrRecorderManager.stopRecordingByChannel(channel.id)
            showStatus("Stopped recording ${channel.title}")
        } else {
            viewModelScope.launch {
                val cfg = settings.value
                val url = repository.resolvePlayableUrl(channel, cfg.preferredStreamFormat)
                dvrRecorderManager.startRecording(
                    channel = channel,
                    resolvedUrl = url,
                    programTitle = programTitle.ifBlank { channel.title },
                    customFolderTreeUri = cfg.dvrFolderTreeUri
                )
                showStatus("Recording ${channel.title} to DVR…")
            }
        }
    }

    // Multi-View Controls
    fun setMultiViewLayout(count: Int) {
        _multiViewLayoutCount.value = count.coerceIn(2, 4)
        if (_activeMultiViewSlot.value >= count) _activeMultiViewSlot.value = 0
    }

    fun assignMultiViewSlot(slotIndex: Int, channel: StreamItemEntity?) {
        val updated = _multiViewSlots.value.toMutableList()
        if (slotIndex in updated.indices) {
            updated[slotIndex] = channel
            _multiViewSlots.value = updated
        }
    }

    fun addChannelToMultiView(channel: StreamItemEntity) {
        val slots = _multiViewSlots.value.toMutableList()
        val limit = _multiViewLayoutCount.value
        val emptyIdx = (0 until limit).firstOrNull { slots[it] == null } ?: (limit - 1)
        slots[emptyIdx] = channel
        _multiViewSlots.value = slots
        _activeMultiViewSlot.value = emptyIdx
        showStatus("Added ${channel.title} to Multi-View Tile ${emptyIdx + 1}")
    }

    fun focusMultiViewSlot(slotIndex: Int) {
        _activeMultiViewSlot.value = slotIndex
    }

    // Source CRUD & Sync
    fun addProvider(
        name: String,
        type: ProviderType,
        url: String,
        username: String = "",
        password: String = "",
        macAddress: String = "",
        stbModel: StbModel = StbModel.MAG254,
        epgUrl: String = "",
        localM3uUri: Uri? = null
    ) {
        viewModelScope.launch {
            val provider = ProviderEntity(
                name = name.ifBlank { type.label },
                type = type,
                url = url.trim(),
                username = username.trim(),
                password = password.trim(),
                macAddress = macAddress.trim().uppercase(),
                stbModel = stbModel,
                epgUrl = epgUrl.trim()
            )
            _showAddSourceSheet.value = false
            val res = repository.addAndSyncProvider(provider, localM3uUri, settings.value.preferredStreamFormat)
            res.onSuccess {
                showStatus("Synced ${it.name}: ${it.channelCount} live, ${it.vodCount} movies, ${it.seriesCount} series")
            }.onFailure { err ->
                showStatus("Sync error: ${err.message}")
            }
        }
    }

    fun updateProvider(provider: ProviderEntity, resyncAfterSave: Boolean = false) {
        viewModelScope.launch {
            repository.updateProvider(provider, resyncAfterSave, settings.value.preferredStreamFormat)
                .onSuccess {
                    showStatus(if (resyncAfterSave) "Saved & refreshed ${it.name}" else "Updated ${it.name}")
                }
                .onFailure { showStatus("Update failed: ${it.message}") }
        }
    }

    fun resyncProvider(provider: ProviderEntity) {
        viewModelScope.launch {
            repository.resyncProvider(provider, settings.value.preferredStreamFormat)
                .onSuccess { showStatus("Refreshed ${it.name}") }
                .onFailure { showStatus("Refresh failed: ${it.message}") }
        }
    }

    fun deleteProvider(provider: ProviderEntity) {
        viewModelScope.launch {
            repository.deleteProvider(provider.id)
            showStatus("Removed ${provider.name}")
        }
    }

    // Category Organization
    fun toggleCategoryPin(cat: CategoryEntity) {
        viewModelScope.launch { repository.setCategoryPinned(cat.id, !cat.isPinned) }
    }

    fun toggleCategoryHidden(cat: CategoryEntity) {
        viewModelScope.launch { repository.setCategoryHidden(cat.id, !cat.isHidden) }
    }

    fun toggleCategoryLocked(cat: CategoryEntity) {
        viewModelScope.launch { repository.setCategoryLocked(cat.id, !cat.isLocked) }
    }

    fun bulkSetCategoriesHidden(categoryIds: List<Long>, hidden: Boolean, prefixLabel: String = "") {
        if (categoryIds.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                categoryIds.forEach { id ->
                    repository.setCategoryHidden(id, hidden)
                }
            }
            val action = if (hidden) "Hidden" else "Restored"
            val scope = if (prefixLabel.isNotBlank()) " in $prefixLabel" else ""
            showStatus("$action ${categoryIds.size} groups$scope")
        }
    }

    fun runSpeedDiagnostics() {
        if (_isRunningSpeedTest.value) return
        viewModelScope.launch {
            _isRunningSpeedTest.value = true
            val result = speedDiagnosticsClient.runDiagnostics()
            _isRunningSpeedTest.value = false
            result.onSuccess { report ->
                _speedDiagnosticReport.value = report
                showStatus("Speed Test: ${String.format(Locale.US, "%.1f", report.downloadMbps)} Mbps • ${report.latencyMs}ms — ${report.ratingLabel}")
            }.onFailure { err ->
                showStatus("Speed test failed: ${err.message ?: "Network unreachable"}")
            }
        }
    }

    fun applyRecommendedBuffer() {
        val report = _speedDiagnosticReport.value ?: return
        settingsActions.setBufferProfile(report.recommendedBuffer)
        showStatus("Applied recommended buffer: ${report.recommendedBuffer.displayName}")
    }

    fun generateVtx1SyncCode(): String {
        val payload = Vtx1SyncCodec.fromEntities(
            providers = providers.value,
            favorites = favorites.value,
            settings = settings.value
        )
        val encoded = Vtx1SyncCodec.encode(payload)
        _vtx1GeneratedCode.value = encoded
        showStatus("Generated VTX1 sync code (${payload.providers.size} sources, ${payload.favoriteTitles.size} favorites)")
        return encoded
    }

    fun importVtx1SyncCode(rawCode: String) {
        val trimmed = rawCode.trim()
        if (trimmed.isBlank()) {
            showStatus("Paste a VTX1: sync code first")
            return
        }
        viewModelScope.launch {
            val decoded = Vtx1SyncCodec.decode(trimmed)
            decoded.onFailure { err ->
                showStatus("Invalid VTX1 code: ${err.message ?: "Could not decode"}")
                return@launch
            }
            val payload = decoded.getOrThrow()
            var importedProviders = 0
            var skippedDuplicates = 0
            val existing = providers.value
            val format = settings.value.preferredStreamFormat
            payload.providers.forEach { entry ->
                val pType = when (entry.type.uppercase(Locale.US)) {
                    "XTREAM", "XTREAM_CODES" -> ProviderType.XTREAM
                    "STALKER", "STALKER_MAG", "MAG" -> ProviderType.STALKER
                    else -> ProviderType.M3U
                }
                val isDuplicate = existing.any {
                    it.type == pType &&
                        it.url.equals(entry.url.trim(), ignoreCase = true) &&
                        it.username.equals(entry.username.trim(), ignoreCase = true) &&
                        it.macAddress.equals(entry.macAddress.trim(), ignoreCase = true)
                }
                if (isDuplicate) {
                    skippedDuplicates++
                } else {
                    val stb = StbModel.entries.firstOrNull { it.name.equals(entry.stbModel, ignoreCase = true) }
                        ?: StbModel.MAG254
                    val entity = ProviderEntity(
                        name = entry.name.ifBlank { pType.label },
                        type = pType,
                        url = entry.url.trim(),
                        username = entry.username.trim(),
                        password = entry.password,
                        macAddress = entry.macAddress.trim().uppercase(Locale.US),
                        stbModel = stb,
                        epgUrl = entry.epgUrl.trim()
                    )
                    val res = repository.addAndSyncProvider(entity, null, format)
                    if (res.isSuccess) importedProviders++
                }
            }
            // Restore cross-platform theme/language preferences if recognized
            val targetAccent = AccentTheme.entries.firstOrNull { it.name.equals(payload.accentTheme, ignoreCase = true) }
            val targetSurface = SurfaceStyle.entries.firstOrNull { it.name.equals(payload.surfaceStyle, ignoreCase = true) }
            val targetLang = payload.appLanguage.trim().takeIf { it.isNotBlank() }
            if (targetAccent != null || targetSurface != null || targetLang != null) {
                preferencesRepository.update { cur ->
                    cur.copy(
                        accentTheme = targetAccent ?: cur.accentTheme,
                        surfaceStyle = targetSurface ?: cur.surfaceStyle,
                        appLanguage = targetLang ?: cur.appLanguage
                    )
                }
            }
            val dupNote = if (skippedDuplicates > 0) " ($skippedDuplicates already present)" else ""
            showStatus("Imported VTX1 (${payload.sourcePlatform}): $importedProviders new sources synced$dupNote")
        }
    }

    // Settings
    fun setLowRamMode(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(lowRamMode = enabled) }
        appContext?.let { com.example.VortixApplication.persistLowRamFlag(it, enabled) }
        showStatus(
            if (enabled) "Low-RAM mode enabled (animations & EPG preview disabled)"
            else "Low-RAM mode disabled"
        )
    }

    fun saveNasShareConfig(
        url: String,
        username: String,
        password: String,
        autoUploadDvr: Boolean,
        autoUploadBackup: Boolean
    ) = viewModelScope.launch {
        preferencesRepository.update {
            it.copy(
                nasShareUrl = url.trim(),
                nasShareUsername = username.trim(),
                nasSharePassword = password,
                nasAutoUploadDvr = autoUploadDvr,
                nasAutoUploadBackup = autoUploadBackup
            )
        }
        showStatus("NAS share settings saved")
    }

    fun testNasShareConnection(url: String, username: String, password: String) = viewModelScope.launch {
        _nasStatusText.value = "Testing NAS share…"
        effectiveNasClient.testShareConnection(url, username, password)
            .onSuccess { msg ->
                _nasStatusText.value = msg
                showStatus(msg)
            }
            .onFailure { err ->
                val msg = err.message ?: "NAS share unreachable"
                _nasStatusText.value = msg
                showStatus(msg)
            }
    }

    fun uploadBackupToNasNow(url: String, username: String, password: String) = viewModelScope.launch {
        _nasStatusText.value = "Uploading backup to NAS…"
        val json = runCatching { backupManager.exportToJson() }.getOrElse { err ->
            val msg = "Backup export failed: ${err.message}"
            _nasStatusText.value = msg
            showStatus(msg)
            return@launch
        }
        effectiveNasClient.uploadBackupJson(url, username, password, json)
            .onSuccess { msg ->
                _nasStatusText.value = msg
                showStatus(msg)
            }
            .onFailure { err ->
                val msg = err.message ?: "NAS upload failed"
                _nasStatusText.value = msg
                showStatus(msg)
            }
    }

    fun exportDebugReport(uri: Uri) = viewModelScope.launch {
        val ctx = appContext ?: return@launch
        val report = DiagnosticLogExporter.buildSanitizedReport(
            context = ctx,
            settings = settings.value,
            providers = providers.value,
            drmCapabilities = deviceDrmCapabilities.value,
            includeLogcat = true
        )
        DiagnosticLogExporter.exportReportToUri(ctx, uri, report)
            .onSuccess { bytes ->
                showStatus("Exported sanitized debug report (${bytes / 1024} KB)")
            }
            .onFailure { err ->
                showStatus("Debug export failed: ${err.message}")
            }
    }

    fun setSubtitleEncoding(enc: SubtitleEncoding) = subtitles.setSubtitleEncoding(enc)

    fun setSubtitleFontSize(sp: Int) = subtitles.setSubtitleFontSize(sp)

    fun setSubtitleOffsetMs(offsetMs: Long) = subtitles.setSubtitleOffsetMs(offsetMs)

    fun setSubtitleBgOpacity(opacity: Float) = subtitles.setSubtitleBgOpacity(opacity)

    fun setParentalPin(pin: String, enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(parentalPin = pin, parentalLockEnabled = enabled) }
        showStatus(if (enabled) "Parental PIN enabled" else "Parental lock disabled")
    }

    fun setEpgUpdateHours(hours: Int) = viewModelScope.launch {
        val clamped = hours.coerceIn(0, 72)
        preferencesRepository.update { it.copy(epgUpdateHours = clamped) }
        appContext?.let { VortixSyncScheduler.schedulePeriodicEpgSync(it, clamped) }
    }

    fun setStartupBehavior(behavior: StartupBehavior) = viewModelScope.launch {
        preferencesRepository.update { it.copy(startupBehavior = behavior) }
        showStatus("Startup screen: ${behavior.label}")
    }

    fun setAppLanguage(langSetting: String) = viewModelScope.launch {
        val next = VortixI18n.setLanguage(langSetting)
        preferencesRepository.update { it.copy(appLanguage = next.selectedSetting) }
        val label = if (next.isSystemDefault) {
            "${VortixI18n.t("and_lang_system")} (${next.language.nativeName})"
        } else {
            next.language.nativeName
        }
        showStatus(VortixI18n.t("lang_changed_toast", "lang" to label))
    }

    fun testOnlineSubtitleSearch(freeEnabled: Boolean, apiKeyInput: String) = viewModelScope.launch {
        val client = onlineSubtitleClient ?: return@launch
        val key = apiKeyInput.trim().ifBlank { settings.value.openSubtitlesApiKey.trim() }
        if (!freeEnabled && key.isBlank()) {
            showStatus("Enable Free Online Search or enter an OpenSubtitles API key")
            return@launch
        }
        showStatus("Testing online subtitle search…")
        client.testSubtitleSearch(
            freeProvidersEnabled = freeEnabled,
            openSubtitlesApiKey = key,
            languageCode = settings.value.preferredSubtitleLanguage.ifBlank { "en" }
        ).onSuccess { (provider, count) ->
            if (count > 0) {
                showStatus("Subtitles OK ✓ Found $count tracks via $provider")
            } else {
                showStatus("Connected to $provider — no tracks returned for test query")
            }
        }.onFailure { err ->
            showStatus("Subtitle test failed: ${err.message ?: "Network error"}")
        }
    }

    fun testTmdbConnection(apiKeyInput: String = "") = viewModelScope.launch {
        val client = tmdbMetadataClient ?: return@launch
        val key = apiKeyInput.trim().ifBlank { settings.value.tmdbApiKey.trim() }
        if (key.isBlank()) {
            showStatus("Enter a TMDB API key first (or using free Cinemeta fallback)")
            return@launch
        }
        showStatus("Testing TMDB API key…")
        client.fetchMetadata(
            rawTitle = "Inception",
            yearHint = "2010",
            isSeries = false,
            apiKey = key
        ).onSuccess { meta ->
            if (meta != null && meta.posterUrl.contains("tmdb.org")) {
                showStatus("TMDB Connected ✓ Inception (${meta.year.ifBlank { "2010" }}) ★ ${meta.rating}")
            } else {
                showStatus("TMDB key rejected — fell back to Cinemeta")
            }
        }.onFailure { err ->
            showStatus("TMDB test failed: ${err.message}")
        }
    }

    fun setTimeshiftBufferMinutes(minutes: Int) = viewModelScope.launch {
        val clamped = minutes.coerceIn(0, 30)
        preferencesRepository.update { it.copy(timeshiftBufferMinutes = clamped) }
    }

    fun setTraktAutoScrobble(enabled: Boolean) = trakt.setTraktAutoScrobble(enabled)

    fun saveTraktCredentials(clientId: String, clientSecret: String) =
        trakt.saveTraktCredentials(clientId, clientSecret)

    fun startTraktDeviceLogin(clientIdInput: String, clientSecretInput: String) =
        trakt.startTraktDeviceLogin(clientIdInput, clientSecretInput)

    fun cancelTraktDeviceLogin() = trakt.cancelTraktDeviceLogin()

    fun disconnectTrakt() = trakt.disconnectTrakt()

    fun syncTraktNow() = trakt.syncTraktNow()

    fun syncAllNow() {
        viewModelScope.launch {
            showStatus("Refreshing EPG & playlists…")
            val count = repository.refreshAllEpg()
            showStatus(if (count > 0) "Synced $count EPG programs" else "EPG is up to date")
        }
    }

    fun setRecentChannelsCount(count: Int) = viewModelScope.launch {
        val clamped = count.coerceIn(1, 30)
        preferencesRepository.update { it.copy(recentChannelsCount = clamped) }
        _recentChannels.value = _recentChannels.value.take(clamped)
    }

    companion object {
        private const val UPDATE_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
        private val separatorBannerRegex = Regex("""^[#=*|\-~_•●◆■]{3,}.*[#=*|\-~_•●◆■]{3,}$""")

        fun isSeparatorBanner(title: String): Boolean {
            val t = title.trim()
            if (t.isEmpty()) return false
            return separatorBannerRegex.matches(t) ||
                t.startsWith("#####") ||
                t.startsWith("=====") ||
                t.startsWith("*****")
        }
    }

    fun checkForAppUpdates() {
        val updater = appUpdateManager ?: return
        viewModelScope.launch {
            updater.checkForUpdates()
        }
    }

    fun downloadAndInstallAppUpdate() {
        val updater = appUpdateManager ?: return
        val release = updater.state.value.latestRelease ?: return
        viewModelScope.launch {
            updater.downloadUpdate(release)
                .onSuccess { file ->
                    val launched = updater.launchApkInstaller(apkPath = file.absolutePath)
                    if (!launched) {
                        showStatus("Allow \"Install unknown apps\" for VortixTV, then press Install Downloaded APK")
                    }
                }
                .onFailure { err ->
                    showStatus("Update download failed: ${err.message}")
                }
        }
    }

    fun installDownloadedAppUpdate() {
        val updater = appUpdateManager ?: return
        val launched = updater.launchApkInstaller()
        if (!launched && updater.state.value.stage == com.example.data.remote.UpdateStage.PERMISSION_REQUIRED) {
            showStatus("Enable \"Install unknown apps\" for VortixTV, then return and tap Install")
        }
    }

    fun openUnknownSourcesSettings() {
        appUpdateManager?.openUnknownSourcesPermissionSettings()
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.exportToUri(uri)
                .onSuccess {
                    showStatus("Backup exported (${it.providersCount} sources, ${it.favoritesCount} favorites)")
                    val cfg = settings.value
                    if (cfg.nasAutoUploadBackup && cfg.nasShareUrl.isNotBlank()) {
                        uploadBackupToNasNow(cfg.nasShareUrl, cfg.nasShareUsername, cfg.nasSharePassword)
                    }
                }
                .onFailure { showStatus("Backup failed: ${it.message}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.importFromUri(uri)
                .onSuccess { showStatus("Restored ${it.providersCount} sources and settings") }
                .onFailure { showStatus("Restore failed: ${it.message}") }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VortixViewModel(
                repository = container.repository,
                preferencesRepository = container.preferencesRepository,
                dvrRecorderManager = container.dvrRecorderManager,
                offlineDownloadManager = container.offlineDownloadManager,
                backupManager = container.backupManager,
                appUpdateManager = container.appUpdateManager,
                onlineSubtitleClient = container.onlineSubtitleClient,
                appContext = container.appContext,
                tmdbMetadataClient = container.tmdbMetadataClient,
                traktSyncClient = container.traktSyncClient,
                cloudSyncClient = container.cloudSyncClient,
                nasShareClient = container.nasShareClient
            ) as T
        }
    }
}
