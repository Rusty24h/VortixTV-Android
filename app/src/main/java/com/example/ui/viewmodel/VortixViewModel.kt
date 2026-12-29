package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.local.PreferencesRepository
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.DvrRecordingEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.ScheduledDvrEntity
import com.example.data.model.StartupBehavior
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SurfaceStyle
import com.example.data.model.SyncProgress
import com.example.data.model.UserAgentPreset
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.AppUpdateState
import com.example.data.remote.LanPortalState
import com.example.data.remote.LanRemoteCommand
import com.example.data.remote.LanRemoteSetupServer
import com.example.data.remote.OnlineSubtitleClient
import com.example.data.remote.OnlineSubtitleResult
import com.example.data.remote.RemoteSourcePayload
import com.example.data.remote.TmdbMetadataClient
import com.example.data.repository.GlobalSearchResults
import com.example.data.repository.VortixRepository
import com.example.data.sync.VortixSyncScheduler
import com.example.data.tv.TvHomeChannelPublisher
import com.example.di.AppContainer
import com.example.player.ActiveRecordingState
import com.example.player.DeviceDrmCapabilities
import com.example.player.DvrRecorderManager
import com.example.player.OfflineDownloadManager
import com.example.player.VortixDrmEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File

enum class VortixDestination(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIVE_EPG("Live TV"),
    MULTIVIEW("Multi-View"),
    MOVIES("Movies"),
    SERIES("Series"),
    DVR_CATCHUP("DVR"),
    RADIO("Radio"),
    SETTINGS("Settings")
}

private data class LiveFilterKey(
    val category: String,
    val query: String,
    val kidsMode: Boolean,
    val providerId: Long,
    val hideSeparators: Boolean
)

data class PlaybackSession(
    val stream: StreamItemEntity,
    val resolvedUrl: String,
    val channelList: List<StreamItemEntity> = emptyList(),
    val subtitleTitle: String = "",
    val isCatchUp: Boolean = false,
    val startPositionMs: Long = 0L,
    val nextEpisode: EpisodeEntity? = null,
    val activeEpisode: EpisodeEntity? = null,
    val episodeList: List<EpisodeEntity> = emptyList(),
    val nextStream: StreamItemEntity? = null,
    val isLocalRecording: Boolean = false,
    val localSubtitleUri: Uri? = null,
    val localSubtitleLabel: String = ""
)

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
    private val tmdbMetadataClient: TmdbMetadataClient? = null
) : ViewModel() {

    val okHttpClient = repository.okHttpClient

    private val fallbackUpdateState = MutableStateFlow(AppUpdateState())
    val appUpdateState: StateFlow<AppUpdateState> = appUpdateManager?.state ?: fallbackUpdateState.asStateFlow()

    private val _deviceDrmCapabilities = MutableStateFlow(DeviceDrmCapabilities())
    val deviceDrmCapabilities: StateFlow<DeviceDrmCapabilities> = _deviceDrmCapabilities.asStateFlow()

    private val _remoteKeyEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val remoteKeyEvents: SharedFlow<String> = _remoteKeyEvents.asSharedFlow()

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    private val _globalSearchResults = MutableStateFlow(GlobalSearchResults())
    val globalSearchResults: StateFlow<GlobalSearchResults> = _globalSearchResults.asStateFlow()
    private var globalSearchJob: Job? = null

    private val _onlineSubtitleResults = MutableStateFlow<List<OnlineSubtitleResult>>(emptyList())
    val onlineSubtitleResults: StateFlow<List<OnlineSubtitleResult>> = _onlineSubtitleResults.asStateFlow()

    private val _isSearchingOnlineSubtitles = MutableStateFlow(false)
    val isSearchingOnlineSubtitles: StateFlow<Boolean> = _isSearchingOnlineSubtitles.asStateFlow()

    private val _onlineSubtitleStatus = MutableStateFlow("")
    val onlineSubtitleStatus: StateFlow<String> = _onlineSubtitleStatus.asStateFlow()

    private val _isEnrichingMetadata = MutableStateFlow(false)
    val isEnrichingMetadata: StateFlow<Boolean> = _isEnrichingMetadata.asStateFlow()

    private val _selectedCustomGroup = MutableStateFlow("")
    val selectedCustomGroup: StateFlow<String> = _selectedCustomGroup.asStateFlow()

    private val _hasLoadedLibrary = MutableStateFlow(false)
    val hasLoadedLibrary: StateFlow<Boolean> = _hasLoadedLibrary.asStateFlow()

    fun emitRemoteKey(key: String) {
        _remoteKeyEvents.tryEmit(key)
    }

    private val lanSetupServer = LanRemoteSetupServer(
        onSourceReceived = { payload -> handleLanRemotePayload(payload) },
        onRemoteCommand = { cmd -> handleLanRemoteCommand(cmd) },
        onExportBackupJson = { runBlocking { backupManager.exportToJson() } },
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
        }
    )
    val lanPortalState: StateFlow<LanPortalState> = lanSetupServer.state

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile()
            // Heal any partial sync provider counts asynchronously without blocking startup routing
            launch { runCatching { repository.reconcileProviderCounts() } }
            val cfg = preferencesRepository.getCurrent()

            // Schedule periodic WorkManager background EPG sync
            appContext?.let { ctx ->
                VortixSyncScheduler.schedulePeriodicEpgSync(ctx, cfg.epgUpdateHours)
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
                        playStream(lastCh)
                    } else {
                        _currentDestination.value = VortixDestination.LIVE_EPG
                    }
                }
            }

            _hasLoadedLibrary.value = true

            // Optional quiet EPG refresh on startup
            if (cfg.syncPlaylistsOnStartup) {
                launch { runCatching { repository.refreshAllEpg() } }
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
    }

    override fun onCleared() {
        super.onCleared()
        lanSetupServer.stop()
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

    private val _selectedProviderFilter = MutableStateFlow(0L)
    val selectedProviderFilter: StateFlow<Long> = _selectedProviderFilter.asStateFlow()

    private val _isHydratingCategory = MutableStateFlow(false)
    val isHydratingCategory: StateFlow<Boolean> = _isHydratingCategory.asStateFlow()

    private val _recentChannels = MutableStateFlow<List<StreamItemEntity>>(emptyList())
    val recentChannels: StateFlow<List<StreamItemEntity>> = _recentChannels.asStateFlow()

    fun selectProviderFilter(providerId: Long) {
        _selectedProviderFilter.value = providerId
        _selectedLiveCategory.value = ""
        _selectedVodCategory.value = ""
        _selectedSeriesCategory.value = ""
    }

    private val _currentDestination = MutableStateFlow(VortixDestination.HOME)
    val currentDestination: StateFlow<VortixDestination> = _currentDestination.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val debouncedSearchQuery = _searchQuery
        .debounce(250L)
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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VortixSettings())

    val profiles: StateFlow<List<UserProfileEntity>> = repository.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<StreamItemEntity>> = activeProfile
        .map { it.id }
        .distinctUntilChanged()
        .flatMapLatest { pid ->
            if (pid == 1L) {
                combine(repository.observeContinueWatchingForProfile(pid), repository.continueWatchingFlow) { scoped, legacy ->
                    if (scoped.isNotEmpty()) scoped else legacy
                }
            } else {
                repository.observeContinueWatchingForProfile(pid)
            }
        }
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

    val liveCategories: StateFlow<List<CategoryEntity>> = combine(
        repository.observeCategories(ContentType.LIVE).conflate(),
        isKidsModeActive,
        _selectedProviderFilter
    ) { cats, kids, providerFilter ->
        val filtered = if (providerFilter > 0L) cats.filter { it.providerId == providerFilter } else cats
        filterKidsCategories(filtered, kids)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vodCategories: StateFlow<List<CategoryEntity>> = combine(
        repository.observeCategories(ContentType.VOD).conflate(),
        isKidsModeActive
    ) { cats, kids ->
        filterKidsCategories(cats, kids)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesCategories: StateFlow<List<CategoryEntity>> = combine(
        repository.observeCategories(ContentType.SERIES).conflate(),
        isKidsModeActive
    ) { cats, kids ->
        filterKidsCategories(cats, kids)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.observeAllCategories()
        .conflate()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveCategoryCounts: StateFlow<Map<String, Int>> = repository.observeCategoryCounts(ContentType.LIVE)
        .conflate()
        .map { rows -> rows.associate { it.categoryExternalId to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val vodCategoryCounts: StateFlow<Map<String, Int>> = repository.observeCategoryCounts(ContentType.VOD)
        .conflate()
        .map { rows -> rows.associate { it.categoryExternalId to it.count } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val seriesCategoryCounts: StateFlow<Map<String, Int>> = repository.observeCategoryCounts(ContentType.SERIES)
        .conflate()
        .map { rows -> rows.associate { it.categoryExternalId to it.count } }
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
            activeProfileFavoriteIds
        ) { list, favIds ->
            val cleaned = if (key.hideSeparators) list.filterNot { isSeparatorBanner(it.title) } else list
            applyProfileFavorites(filterKidsStreams(cleaned, key.kidsMode), favIds)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vodItems: StateFlow<List<StreamItemEntity>> = combine(
        _selectedVodCategory,
        debouncedSearchQuery,
        isKidsModeActive
    ) { cat, q, kids ->
        LiveFilterKey(cat, q, kids, 0L, false)
    }.flatMapLatest { key ->
        combine(
            repository.observeStreams(ContentType.VOD, key.category, key.query, 0L).conflate(),
            activeProfileFavoriteIds
        ) { list, favIds ->
            applyProfileFavorites(filterKidsStreams(list, key.kidsMode), favIds)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesItems: StateFlow<List<StreamItemEntity>> = combine(
        _selectedSeriesCategory,
        debouncedSearchQuery,
        isKidsModeActive
    ) { cat, q, kids ->
        LiveFilterKey(cat, q, kids, 0L, false)
    }.flatMapLatest { key ->
        combine(
            repository.observeStreams(ContentType.SERIES, key.category, key.query, 0L).conflate(),
            activeProfileFavoriteIds
        ) { list, favIds ->
            applyProfileFavorites(filterKidsStreams(list, key.kidsMode), favIds)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val radioStations: StateFlow<List<StreamItemEntity>> = combine(debouncedSearchQuery, isKidsModeActive) { q, kids -> q to kids }
        .flatMapLatest { (q, kids) ->
            combine(repository.observeStreams(ContentType.RADIO, "", q), activeProfileFavoriteIds) { list, favIds ->
                applyProfileFavorites(filterKidsStreams(list, kids), favIds)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dvrRecordings: StateFlow<List<DvrRecordingEntity>> = repository.dvrRecordingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledDvrRecordings: StateFlow<List<ScheduledDvrEntity>> = repository.scheduledDvrFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hiddenChannels: StateFlow<List<StreamItemEntity>> = repository.hiddenChannelsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroupNames: StateFlow<List<String>> = repository.customGroupNamesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customGroupChannels: StateFlow<List<StreamItemEntity>> = _selectedCustomGroup
        .flatMapLatest { name ->
            if (name.isBlank()) flowOf(emptyList())
            else repository.observeStreamsByCustomGroup(name).conflate()
        }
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

    private fun filterKidsCategories(list: List<CategoryEntity>, kidsMode: Boolean): List<CategoryEntity> {
        if (!kidsMode) return list
        return list.filterNot { it.isLocked || isAdultTitle(it.name) }
    }

    private fun filterKidsStreams(list: List<StreamItemEntity>, kidsMode: Boolean): List<StreamItemEntity> {
        if (!kidsMode) return list
        return list.filterNot { isAdultTitle(it.categoryName) || isAdultTitle(it.title) }
    }

    private fun applyProfileFavorites(list: List<StreamItemEntity>, favIds: Set<Long>): List<StreamItemEntity> {
        if (list.isEmpty()) return list
        return list.map { item ->
            val shouldBeFav = favIds.contains(item.id)
            if (item.isFavorite == shouldBeFav) item else item.copy(isFavorite = shouldBeFav)
        }
    }

    private fun isAdultTitle(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("adult") || lower.contains("xxx") || lower.contains("18+") || lower.contains("nsfw") || lower.contains("porn")
    }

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
        viewModelScope.launch {
            val created = repository.createProfile(name, colorHex, pin, isKidsMode)
            applyActiveProfile(created)
            _showProfileSwitcher.value = false
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            showStatus("Profile removed")
        }
    }

    // Phone-to-TV Wi-Fi QR Remote Setup
    fun openQrRemoteSetup(open: Boolean) {
        _showQrRemoteSetup.value = open
        if (open) {
            _showAddSourceSheet.value = false
            lanSetupServer.start()
        } else {
            lanSetupServer.stop()
        }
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
        _playbackSession.value = null
        _currentDestination.value = VortixDestination.SEARCH
        updateGlobalSearchQuery(query)
    }

    fun updateGlobalSearchQuery(query: String) {
        _globalSearchQuery.value = query
        globalSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _globalSearchResults.value = GlobalSearchResults(query = trimmed)
            return
        }
        _globalSearchResults.value = _globalSearchResults.value.copy(query = trimmed, isSearching = true, remoteStatus = "")
        globalSearchJob = viewModelScope.launch {
            delay(220L)
            val res = repository.searchLocalCatalog(
                rawQuery = trimmed,
                kidsMode = isKidsModeActive.value,
                epgOffsetMinutes = settings.value.epgOffsetMinutes
            )
            _globalSearchResults.value = res
        }
    }

    fun runRemoteGlobalSearch() {
        val q = _globalSearchQuery.value.trim()
        if (q.length < 2) return
        viewModelScope.launch {
            _globalSearchResults.value = _globalSearchResults.value.copy(
                isSearchingRemote = true,
                remoteStatus = "Scanning remote Xtream / Stalker categories…"
            )
            val hydrated = repository.hydrateRemoteSearchCandidates(q, maxCategories = 4)
            val refreshed = repository.searchLocalCatalog(
                rawQuery = q,
                kidsMode = isKidsModeActive.value,
                epgOffsetMinutes = settings.value.epgOffsetMinutes
            )
            _globalSearchResults.value = refreshed.copy(
                isSearchingRemote = false,
                remoteStatus = if (hydrated > 0) "Hydrated $hydrated remote categories" else "All matching categories already indexed"
            )
        }
    }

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

    // Online Subtitles Search & Download
    fun clearOnlineSubtitleState() {
        _onlineSubtitleResults.value = emptyList()
        _onlineSubtitleStatus.value = ""
        _isSearchingOnlineSubtitles.value = false
    }

    fun searchOnlineSubtitles(customQuery: String = "", languageOverride: String? = null) {
        val client = onlineSubtitleClient ?: return
        val session = _playbackSession.value ?: return
        val queryTitle = customQuery.trim().ifBlank { session.stream.title }
        val lang = languageOverride ?: settings.value.preferredSubtitleLanguage
        viewModelScope.launch {
            _isSearchingOnlineSubtitles.value = true
            _onlineSubtitleStatus.value = "Searching online subtitles…"
            client.searchSubtitles(
                rawTitle = queryTitle,
                languageCode = lang,
                year = session.stream.year,
                season = session.activeEpisode?.seasonNumber,
                episode = session.activeEpisode?.episodeNumber
            ).onSuccess { list ->
                _onlineSubtitleResults.value = list
                _onlineSubtitleStatus.value = if (list.isEmpty()) "No matching online subtitles found" else "Found ${list.size} subtitles"
            }.onFailure { err ->
                _onlineSubtitleResults.value = emptyList()
                _onlineSubtitleStatus.value = "Search failed: ${err.message ?: "Network error"}"
            }
            _isSearchingOnlineSubtitles.value = false
        }
    }

    fun downloadAndAttachOnlineSubtitle(result: OnlineSubtitleResult) {
        val client = onlineSubtitleClient ?: return
        viewModelScope.launch {
            _onlineSubtitleStatus.value = "Downloading ${result.languageName} (${result.format.uppercase()})…"
            client.downloadSubtitle(result, settings.value.subtitleEncoding)
                .onSuccess { uri ->
                    val current = _playbackSession.value ?: return@onSuccess
                    _playbackSession.value = current.copy(
                        localSubtitleUri = uri,
                        localSubtitleLabel = "${result.languageName} • ${result.title.take(24)}"
                    )
                    _onlineSubtitleStatus.value = "Loaded: ${result.languageName}"
                    showStatus("Subtitle attached: ${result.languageName}")
                }
                .onFailure { err ->
                    _onlineSubtitleStatus.value = "Download failed: ${err.message}"
                    showStatus("Subtitle download failed")
                }
        }
    }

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
        _playbackSession.value = PlaybackSession(
            stream = synthetic,
            resolvedUrl = synthetic.streamUrl,
            subtitleTitle = entity.subtitle.ifBlank { "Offline Download" },
            isLocalRecording = true
        )
    }

    // Local sidecar subtitle attachment during playback
    fun attachLocalSubtitle(uri: Uri) {
        val current = _playbackSession.value ?: return
        val label = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Local Subtitle" } ?: "Local Subtitle"
        _playbackSession.value = current.copy(localSubtitleUri = uri, localSubtitleLabel = label)
        showStatus("Loaded subtitle: $label")
    }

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
        _selectedLiveCategory.value = category?.externalId.orEmpty()
    }

    fun selectCustomGroup(groupName: String) {
        _selectedLiveCategory.value = ""
        _selectedCustomGroup.value = groupName.trim()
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
        viewModelScope.launch {
            repository.setCustomGroupName(channel.id, customGroup)
            showStatus(
                if (customGroup.isBlank()) "Removed ${channel.title} from custom group"
                else "Added ${channel.title} to \"$customGroup\""
            )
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

    fun enrichCinemaItem(item: StreamItemEntity, force: Boolean = false) {
        val client = tmdbMetadataClient ?: return
        if (!force && !settings.value.tmdbEnrichmentEnabled) return
        val needsEnrich = force || item.logoUrl.isBlank() || item.backdropUrl.isBlank() || item.plot.isBlank()
        if (!needsEnrich) return
        viewModelScope.launch {
            _isEnrichingMetadata.value = true
            client.fetchMetadata(
                rawTitle = item.title,
                yearHint = item.year,
                isSeries = item.contentType == ContentType.SERIES,
                apiKey = settings.value.tmdbApiKey
            ).onSuccess { meta ->
                if (meta != null) {
                    val updated = repository.enrichStreamMetadata(item, meta)
                    if (_selectedCinemaItem.value?.id == updated.id) {
                        _selectedCinemaItem.value = updated
                    }
                    if (force) showStatus("Updated artwork & metadata for ${item.title}")
                } else if (force) {
                    showStatus("No metadata match found for ${item.title}")
                }
            }.onFailure { err ->
                if (force) showStatus("Metadata lookup failed: ${err.message}")
            }
            _isEnrichingMetadata.value = false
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
            showStatus(if (count > 0) "Updated $count EPG programs" else "EPG is up to date")
        }
    }

    fun clearEpgCache() {
        viewModelScope.launch {
            repository.clearEpgCache()
            showStatus("Cleared EPG cache")
        }
    }

    fun playChannelByNumber(channelNumber: Int) {
        if (channelNumber <= 0) return
        viewModelScope.launch {
            val found = liveChannels.value.firstOrNull { it.channelNumber == channelNumber }
                ?: repository.findChannelByNumber(channelNumber)
            if (found != null) {
                playStream(found, liveChannels.value)
            } else {
                showStatus("Channel #$channelNumber not found")
            }
        }
    }

    fun openCinemaDetails(item: StreamItemEntity) {
        _selectedCinemaItem.value = item
        if (item.contentType == ContentType.SERIES) {
            viewModelScope.launch { repository.hydrateSeriesEpisodes(item) }
        }
        enrichCinemaItem(item, force = false)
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

    fun playStream(item: StreamItemEntity, channelList: List<StreamItemEntity> = liveChannels.value) {
        val pid = activeProfile.value.id
        if (item.contentType == ContentType.LIVE) {
            _recentChannels.value = (listOf(item) + _recentChannels.value.filterNot { it.id == item.id }).take(12)
        }
        clearOnlineSubtitleState()
        val nextVod = if (item.contentType == ContentType.VOD) {
            val pool = channelList.ifEmpty { vodItems.value }.filter { it.contentType == ContentType.VOD }
            val idx = pool.indexOfFirst { it.id == item.id }
            if (idx >= 0 && idx + 1 < pool.size) pool[idx + 1] else pool.firstOrNull { it.id != item.id }
        } else null
        viewModelScope.launch {
            val resolved = repository.resolvePlayableUrl(item, settings.value.preferredStreamFormat)
            repository.recordWatchProgress(item.id, item.resumePositionMs, item.durationMs, pid)
            if (item.contentType == ContentType.LIVE && item.id > 0L) {
                preferencesRepository.update { it.copy(lastPlayedChannelId = item.id) }
            }
            _playbackSession.value = PlaybackSession(
                stream = item,
                resolvedUrl = resolved,
                channelList = if (item.contentType == ContentType.LIVE || item.contentType == ContentType.RADIO) channelList else emptyList(),
                startPositionMs = if (item.contentType == ContentType.VOD) item.resumePositionMs else 0L,
                nextStream = nextVod
            )
            if (item.contentType == ContentType.LIVE) {
                repository.hydrateChannelShortEpg(item)
            }
        }
    }

    fun playEpisode(series: StreamItemEntity, episode: EpisodeEntity, allEpisodes: List<EpisodeEntity>) {
        val pid = activeProfile.value.id
        val sortedEpisodes = allEpisodes.sortedWith(compareBy<EpisodeEntity> { it.seasonNumber }.thenBy { it.episodeNumber })
        val currentIdx = sortedEpisodes.indexOfFirst { it.id == episode.id }
        val nextEp = if (currentIdx >= 0 && currentIdx + 1 < sortedEpisodes.size) sortedEpisodes[currentIdx + 1] else null
        clearOnlineSubtitleState()
        viewModelScope.launch {
            val resolved = repository.resolveEpisodePlayableUrl(series, episode)
            val epStream = series.copy(
                title = "${series.title} • S${episode.seasonNumber}E${episode.episodeNumber} ${episode.title}",
                streamUrl = resolved,
                containerExt = episode.containerExt
            )
            repository.recordWatchProgress(series.id, episode.resumePositionMs, episode.durationSec * 1000L, pid)
            _playbackSession.value = PlaybackSession(
                stream = epStream,
                resolvedUrl = resolved,
                subtitleTitle = "Season ${episode.seasonNumber}, Episode ${episode.episodeNumber}",
                startPositionMs = episode.resumePositionMs,
                nextEpisode = nextEp,
                activeEpisode = episode,
                episodeList = sortedEpisodes
            )
        }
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

    fun playCatchUp(channel: StreamItemEntity, program: EpgProgramEntity) {
        viewModelScope.launch {
            val catchUpUrl = repository.buildCatchUpUrl(channel, program)
            _playbackSession.value = PlaybackSession(
                stream = channel,
                resolvedUrl = catchUpUrl,
                channelList = liveChannels.value,
                subtitleTitle = "Catch-Up: ${program.title}",
                isCatchUp = true
            )
        }
    }

    fun playDvrRecording(recording: DvrRecordingEntity) {
        val synthetic = StreamItemEntity(
            id = -recording.id,
            providerId = 0,
            externalId = "dvr_${recording.id}",
            categoryExternalId = "dvr",
            categoryName = "DVR Recordings",
            contentType = ContentType.VOD,
            title = "${recording.programTitle} (DVR)",
            streamUrl = Uri.fromFile(File(recording.filePath)).toString(),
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
        val current = _playbackSession.value
        val pid = activeProfile.value.id
        _playbackSession.value = null
        if (current != null && !current.isLocalRecording && current.stream.id > 0L) {
            viewModelScope.launch {
                repository.recordWatchProgress(current.stream.id, lastPositionMs, durationMs, pid)
                appContext?.let { ctx ->
                    TvHomeChannelPublisher.publishWatchNext(ctx, current.stream, lastPositionMs, durationMs)
                }
                current.activeEpisode?.let { ep ->
                    val completed = durationMs > 0 && lastPositionMs >= (durationMs * 0.9f).toLong()
                    repository.updateEpisodeProgress(ep.id, lastPositionMs, completed)
                }
            }
        }
    }

    fun toggleFavorite(item: StreamItemEntity) {
        val pid = activeProfile.value.id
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
                val url = repository.resolvePlayableUrl(channel, settings.value.preferredStreamFormat)
                dvrRecorderManager.startRecording(channel, url, programTitle.ifBlank { channel.title })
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

    // Settings
    fun setAccentTheme(theme: AccentTheme) = viewModelScope.launch {
        preferencesRepository.update { it.copy(accentTheme = theme) }
    }

    fun setSurfaceStyle(style: SurfaceStyle) = viewModelScope.launch {
        preferencesRepository.update { it.copy(surfaceStyle = style) }
    }

    fun setBufferProfile(profile: BufferProfile) = viewModelScope.launch {
        preferencesRepository.update { it.copy(bufferProfile = profile) }
    }

    fun setZapDebounceMs(ms: Int) = viewModelScope.launch {
        preferencesRepository.update { it.copy(zapDebounceMs = ms) }
    }

    fun setAutoFrameRate(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(autoFrameRateEnabled = enabled) }
    }

    fun setPreferHardwareDecoding(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(preferHardwareDecoding = enabled) }
    }

    fun setSkipIntroSeconds(seconds: Int) = viewModelScope.launch {
        preferencesRepository.update { it.copy(skipIntroSeconds = seconds.coerceIn(15, 180)) }
    }

    fun setOledIdleMinutes(minutes: Int) = viewModelScope.launch {
        preferencesRepository.update { it.copy(oledIdleMinutes = minutes.coerceIn(0, 30)) }
    }

    fun setSubtitleEncoding(enc: SubtitleEncoding) = viewModelScope.launch {
        preferencesRepository.update { it.copy(subtitleEncoding = enc) }
    }

    fun setSubtitleFontSize(sp: Int) = viewModelScope.launch {
        preferencesRepository.update { it.copy(subtitleFontSizeSp = sp.coerceIn(12, 32)) }
    }

    fun setSubtitleOffsetMs(offsetMs: Long) = viewModelScope.launch {
        preferencesRepository.update { it.copy(subtitleOffsetMs = offsetMs.coerceIn(-5000L, 5000L)) }
    }

    fun setSubtitleBgOpacity(opacity: Float) = viewModelScope.launch {
        preferencesRepository.update { it.copy(subtitleBgOpacity = opacity.coerceIn(0f, 1f)) }
    }

    fun setParentalPin(pin: String, enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(parentalPin = pin, parentalLockEnabled = enabled) }
        showStatus(if (enabled) "Parental PIN enabled" else "Parental lock disabled")
    }

    fun setAutoPlayNext(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(autoPlayNextEpisode = enabled) }
    }

    fun setPreferredStreamFormat(format: StreamOutputFormat) = viewModelScope.launch {
        preferencesRepository.update { it.copy(preferredStreamFormat = format) }
    }

    fun setUserAgentPreset(preset: UserAgentPreset) = viewModelScope.launch {
        preferencesRepository.update { it.copy(userAgentPreset = preset) }
    }

    fun setDefaultAspectMode(modeName: String) = viewModelScope.launch {
        preferencesRepository.update { it.copy(defaultAspectModeName = modeName) }
    }

    fun setEpgOffsetMinutes(minutes: Int) = viewModelScope.launch {
        preferencesRepository.update { it.copy(epgOffsetMinutes = minutes.coerceIn(-720, 720)) }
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

    fun setAutoStartOnBoot(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(autoStartOnBoot = enabled) }
    }

    fun setSyncPlaylistsOnStartup(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(syncPlaylistsOnStartup = enabled) }
    }

    fun setPreferredAudioLanguage(langCode: String) = viewModelScope.launch {
        preferencesRepository.update { it.copy(preferredAudioLanguage = langCode.trim().lowercase()) }
    }

    fun setPreferredSubtitleLanguage(langCode: String) = viewModelScope.launch {
        preferencesRepository.update { it.copy(preferredSubtitleLanguage = langCode.trim().lowercase()) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(autoCheckUpdates = enabled) }
    }

    fun setAutoRotatePlayerLandscape(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(autoRotatePlayerLandscape = enabled) }
    }

    fun setAudioSyncOffsetMs(offsetMs: Long) = viewModelScope.launch {
        preferencesRepository.update { it.copy(audioSyncOffsetMs = offsetMs.coerceIn(-500L, 500L)) }
    }

    fun setTmdbApiKey(apiKey: String) = viewModelScope.launch {
        preferencesRepository.update { it.copy(tmdbApiKey = apiKey.trim()) }
    }

    fun setTmdbEnrichmentEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(tmdbEnrichmentEnabled = enabled) }
    }

    fun syncAllNow() {
        viewModelScope.launch {
            showStatus("Refreshing EPG & playlists…")
            val count = repository.refreshAllEpg()
            showStatus(if (count > 0) "Synced $count EPG programs" else "EPG is up to date")
        }
    }

    fun setOsdTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        preferencesRepository.update { it.copy(osdTimeoutSeconds = seconds.coerceIn(3, 15)) }
    }

    fun setShowChannelNumbers(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(showChannelNumbers = enabled) }
    }

    fun setShowEpgPreview(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(showEpgPreview = enabled) }
    }

    fun setHideSeparatorChannels(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(hideSeparatorChannels = enabled) }
    }

    fun setUse24HourClock(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(use24HourClock = enabled) }
    }

    fun setShowPlayerClock(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(showPlayerClock = enabled) }
    }

    fun setAutoReconnectStream(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(autoReconnectStream = enabled) }
    }

    fun setConfirmBackToExit(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.update { it.copy(confirmBackToExit = enabled) }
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
                .onSuccess { showStatus("Backup exported (${it.providersCount} sources, ${it.favoritesCount} favorites)") }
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
                tmdbMetadataClient = container.tmdbMetadataClient
            ) as T
        }
    }
}
