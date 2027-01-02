package com.example

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.app.SearchManager
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.UpdateStage
import com.example.data.tv.TvHomeChannelPublisher
import com.example.di.AppContainer
import com.example.i18n.LocalVortixI18n
import com.example.i18n.VortixI18n
import com.example.i18n.tr
import com.example.player.ExternalPlayerLauncher
import com.example.player.VortixDrmEngine
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.VortixAtmosphericCanvas
import com.example.ui.screens.AddSourceDialog
import com.example.ui.screens.CinemaCatalogScreen
import com.example.ui.screens.CinemaDetailsScreen
import com.example.ui.screens.DvrAndCatchUpScreen
import com.example.ui.screens.FullscreenPlayerScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveEpgScreen
import com.example.ui.screens.MultiViewScreen
import com.example.ui.screens.OledAmbientScreensaver
import com.example.ui.screens.PersistentMiniPlayerOverlay
import com.example.ui.screens.ProfileSwitcherDialog
import com.example.ui.screens.ProgramReminderAlertBanner
import com.example.ui.screens.QrRemoteSetupDialog
import com.example.ui.screens.RadioVisualizerScreen
import com.example.ui.screens.resolveSidebarDestinations
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixTVTheme
import com.example.ui.viewmodel.VortixDestination
import com.example.ui.viewmodel.VortixViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_PIP_CONTROL = "com.rusty24h.vortixtv.PIP_CONTROL"
        const val EXTRA_PIP_COMMAND = "pip_command"
    }

    private lateinit var appContainer: AppContainer
    private lateinit var viewModel: VortixViewModel
    private var isInPipModeState by mutableStateOf(false)
    private var pipReceiverRegistered = false

    private val pipControlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_PIP_CONTROL) return
            val cmd = intent.getStringExtra(EXTRA_PIP_COMMAND) ?: return
            if (::viewModel.isInitialized) {
                viewModel.emitRemoteKey(cmd)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        com.example.data.util.ExperienceMetrics.milestone("ACTIVITY")
        appContainer = (application as? VortixApplication)?.appContainer ?: AppContainer(applicationContext)
        viewModel = ViewModelProvider(this, VortixViewModel.Factory(appContainer))[VortixViewModel::class.java]

        com.example.data.util.ExperienceMetrics.milestone("VIEW_MODEL")
        ContextCompat.registerReceiver(
            this,
            pipControlReceiver,
            IntentFilter(ACTION_PIP_CONTROL),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        pipReceiverRegistered = true

        handleIncomingIntent(intent)

        val pipSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

        setContent {
            androidx.compose.runtime.LaunchedEffect(Unit) { com.example.data.util.ExperienceMetrics.milestone("COMPOSE") }
            val activePlayback by viewModel.playbackSession.collectAsStateWithLifecycle()
            LaunchedEffect(activePlayback != null, pipSupported) {
                if (pipSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        setPictureInPictureParams(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(16, 9))
                                .setActions(buildPipActions())
                                .setAutoEnterEnabled(activePlayback != null)
                                .setSeamlessResizeEnabled(true)
                                .build()
                        )
                    }
                }
            }
            VortixTVRoot(
                viewModel = viewModel,
                isInPipMode = isInPipModeState,
                canEnterPip = pipSupported,
                onEnterPip = ::tryEnterPictureInPicture
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        if (pipReceiverRegistered) {
            runCatching { unregisterReceiver(pipControlReceiver) }
            pipReceiverRegistered = false
        }
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (!::viewModel.isInitialized || intent == null) return
        val streamId = TvHomeChannelPublisher.parseStreamIdFromDeepLink(intent.data)
        if (streamId != null) {
            viewModel.playStreamById(streamId)
            return
        }
        if (intent.action == Intent.ACTION_SEARCH) {
            val query = intent.getStringExtra(SearchManager.QUERY)?.trim().orEmpty()
            if (query.isNotEmpty()) {
                viewModel.openGlobalSearchWithQuery(query)
            }
        }
    }

    private fun buildPipActions(): List<RemoteAction> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptyList()
        fun action(reqCode: Int, cmd: String, iconRes: Int, title: String): RemoteAction {
            val intent = Intent(ACTION_PIP_CONTROL)
                .setPackage(packageName)
                .putExtra(EXTRA_PIP_COMMAND, cmd)
            val pi = PendingIntent.getBroadcast(
                this,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return RemoteAction(AndroidIcon.createWithResource(this, iconRes), title, title, pi)
        }
        return listOf(
            action(101, "ch_down", android.R.drawable.ic_media_previous, VortixI18n.t("qa_recall_prev")),
            action(102, "playpause", android.R.drawable.ic_media_play, VortixI18n.t("qa_play")),
            action(103, "ch_up", android.R.drawable.ic_media_next, VortixI18n.t("and_act_next_ch"))
        )
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (::viewModel.isInitialized && viewModel.playbackSession.value != null && !isInPipModeState) {
            tryEnterPictureInPicture()
        }
    }

    @Deprecated("Deprecated in Android 13+")
    @Suppress("DEPRECATION")
    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode)
        isInPipModeState = isInPictureInPictureMode
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
    }

    fun tryEnterPictureInPicture() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        runCatching {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .setActions(buildPipActions())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(true)
                builder.setSeamlessResizeEnabled(true)
            }
            enterPictureInPictureMode(builder.build())
        }
    }
}

@Composable
fun VortixTVRoot(
    viewModel: VortixViewModel,
    isInPipMode: Boolean = false,
    canEnterPip: Boolean = false,
    onEnterPip: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val i18nState by viewModel.i18nState.collectAsStateWithLifecycle()
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val activeProfileFavoriteIds by viewModel.activeProfileFavoriteIds.collectAsStateWithLifecycle()
    val cinemaSortMode by viewModel.cinemaSortMode.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val allLiveChannelsUnfiltered = if (destination == VortixDestination.MULTIVIEW ||
        (destination == VortixDestination.LIVE_EPG && liveChannels.isEmpty())) {
        viewModel.allLiveChannelsUnfiltered.collectAsStateWithLifecycle().value
    } else emptyList()
    val playbackSession by viewModel.playbackSession.collectAsStateWithLifecycle()
    val selectedCinemaItem by viewModel.selectedCinemaItem.collectAsStateWithLifecycle()
    val browsingHome = playbackSession == null && destination == VortixDestination.HOME
    val vodItems = if (browsingHome || selectedCinemaItem != null ||
        (playbackSession == null && destination == VortixDestination.MOVIES)) {
        viewModel.vodItems.collectAsStateWithLifecycle().value
    } else emptyList()
    val seriesItems = if (browsingHome || selectedCinemaItem != null ||
        (playbackSession == null && destination == VortixDestination.SERIES)) {
        viewModel.seriesItems.collectAsStateWithLifecycle().value
    } else emptyList()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val selectedProviderFilter by viewModel.selectedProviderFilter.collectAsStateWithLifecycle()
    val isHydratingCategory by viewModel.isHydratingCategory.collectAsStateWithLifecycle()
    val epgPrograms by viewModel.epgPrograms.collectAsStateWithLifecycle()
    val pendingPinCustomGroup by viewModel.pendingPinCustomGroup.collectAsStateWithLifecycle()
    val hasLoadedLibrary by viewModel.hasLoadedLibrary.collectAsStateWithLifecycle()
    val activeRecordings by viewModel.activeRecordings.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedLiveCat by viewModel.selectedLiveCategory.collectAsStateWithLifecycle()
    val miniPlayerSession by viewModel.miniPlayerSession.collectAsStateWithLifecycle()
    val activeReminderAlert by viewModel.activeReminderAlert.collectAsStateWithLifecycle()
    val showAddSource by viewModel.showAddSourceSheet.collectAsStateWithLifecycle()
    val showProfileSwitcher by viewModel.showProfileSwitcher.collectAsStateWithLifecycle()
    val showQrRemoteSetup by viewModel.showQrRemoteSetup.collectAsStateWithLifecycle()
    val pendingProfilePinTarget by viewModel.pendingProfilePinTarget.collectAsStateWithLifecycle()
    val showOledScreensaver by viewModel.showOledScreensaver.collectAsStateWithLifecycle()
    val pendingPinCategory by viewModel.pendingPinCategory.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val multiViewSlots by viewModel.multiViewSlots.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner!!)
            viewModel.clearStatus()
        }
    }

    if (destination != VortixDestination.HOME && selectedCinemaItem == null && playbackSession == null && !showOledScreensaver) {
        BackHandler { viewModel.navigateTo(VortixDestination.HOME) }
    }

    val context = LocalContext.current
    val isTelevision = remember(context) {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
    val guideState = rememberSaveableStateHolder()
    val useSideRailLayout = LocalConfiguration.current.screenWidthDp >= 720 || isTelevision

    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    val activity = remember(context) { context as? ComponentActivity }
    if (destination == VortixDestination.HOME && settings.confirmBackToExit && selectedCinemaItem == null && playbackSession == null && !showOledScreensaver) {
        BackHandler {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs < 2000L) {
                activity?.finish()
            } else {
                lastBackPressMs = now
                viewModel.showStatus(VortixI18n.t("and_press_back_exit"))
            }
        }
    }

    val lastInteractionMs = remember { java.util.concurrent.atomic.AtomicLong(System.currentTimeMillis()) }

    var settingsPinUnlocked by remember { mutableStateOf(false) }
    var pendingSettingsNavigation by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    LaunchedEffect(settings.parentalLockEnabled, settings.parentalPin) {
        settingsPinUnlocked = false
    }

    val navigateWithPinGuard: (VortixDestination) -> Unit = { target ->
        val needsSettingsPin = target == VortixDestination.SETTINGS &&
            settings.parentalLockEnabled &&
            settings.parentalPin.length == 4 &&
            settings.requirePinForSettings &&
            !settingsPinUnlocked
        if (needsSettingsPin) {
            pendingSettingsNavigation = true
        } else {
            viewModel.navigateTo(target)
        }
    }

    val orderedSidebarDestinations = remember(settings.sidebarOrderCsv) {
        resolveSidebarDestinations(settings.sidebarOrderCsv)
    }

    LaunchedEffect(viewModel.externalPlayerLaunchEvent) {
        viewModel.externalPlayerLaunchEvent.collect { session ->
            val rawUrl = session.resolvedUrl.ifBlank { session.stream.streamUrl }
            val headers = VortixDrmEngine.parseJsonMap(session.stream.httpHeadersJson).toMutableMap()
            if (headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
                headers["User-Agent"] = viewModel.effectiveUserAgentFor(session.stream)
            }
            val opened = ExternalPlayerLauncher.openInExternalPlayer(
                context = context,
                streamUrl = rawUrl,
                title = session.stream.title,
                headers = headers,
                positionMs = session.startPositionMs
            )
            if (!opened) {
                viewModel.showStatus(VortixI18n.t("and_no_external_player"))
            }
        }
    }

    // Trigger OLED Ambient Screensaver automatically after configured idle minutes on menus
    LaunchedEffect(settings.oledIdleMinutes, playbackSession, miniPlayerSession, showOledScreensaver, destination, multiViewSlots) {
        val idleMins = settings.oledIdleMinutes
        val isMultiViewPlaying = destination == VortixDestination.MULTIVIEW && multiViewSlots.any { it != null }
        if (idleMins > 0 && playbackSession == null && miniPlayerSession == null && !showOledScreensaver && !isMultiViewPlaying) {
            val waitMs = idleMins * 60_000L
            while (true) {
                val elapsed = System.currentTimeMillis() - lastInteractionMs.get()
                val remaining = waitMs - elapsed
                if (remaining <= 500L) {
                    viewModel.setOledScreensaver(true)
                    break
                }
                delay(remaining.coerceAtLeast(1000L))
            }
        }
    }

    CompositionLocalProvider(
        LocalVortixI18n provides i18nState,
        LocalLayoutDirection provides if (i18nState.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
    VortixTVTheme(
        accentTheme = settings.accentTheme,
        surfaceStyle = settings.surfaceStyle,
        focusHighlightColorHex = settings.focusHighlightColorHex,
        uiFontScale = settings.uiFontScale,
        overlayTransparency = settings.overlayTransparency,
        lowRamMode = settings.lowRamMode
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { keyEvent ->
                    lastInteractionMs.set(System.currentTimeMillis())
                    if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN &&
                        keyEvent.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_SEARCH &&
                        playbackSession == null
                    ) {
                        viewModel.navigateTo(VortixDestination.SEARCH)
                        return@onPreviewKeyEvent true
                    }
                    false
                }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            lastInteractionMs.set(System.currentTimeMillis())
                        }
                    }
                }
        ) {
            val activeSession = playbackSession
            if (activeSession != null) {
                FullscreenPlayerScreen(
                    session = activeSession,
                    settings = settings,
                    categories = viewModel.liveCategories.collectAsStateWithLifecycle().value,
                    selectedCategoryExtId = selectedLiveCat,
                    liveChannelPool = liveChannels,
                    recentChannels = recentChannels,
                    epgPrograms = epgPrograms,
                    epgAliases = viewModel.epgAliases.collectAsStateWithLifecycle().value,
                    okHttpClient = viewModel.okHttpClient,
                    isFavorite = activeProfileFavoriteIds.contains(activeSession.stream.id),
                    isRecordingActive = activeRecordings.values.any { it.channelId == activeSession.stream.id },
                    resolvePlayableUrl = viewModel::resolvePlayableUrl,
                    onRefreshStream = { ch -> viewModel.refreshStreamCredentials(ch, forcePlaylistFetch = true) },
                    effectiveUserAgentFor = viewModel::effectiveUserAgentFor,
                    onlineSubtitleResults = viewModel.onlineSubtitleResults.collectAsStateWithLifecycle().value,
                    isSearchingOnlineSubtitles = viewModel.isSearchingOnlineSubtitles.collectAsStateWithLifecycle().value,
                    onlineSubtitleStatus = viewModel.onlineSubtitleStatus.collectAsStateWithLifecycle().value,
                    onSearchOnlineSubtitles = { q -> viewModel.searchOnlineSubtitles(q) },
                    onSelectOnlineSubtitle = viewModel::downloadAndAttachOnlineSubtitle,
                    isInPipMode = isInPipMode,
                    canEnterPip = canEnterPip,
                    onEnterPip = onEnterPip,
                    remoteKeyEvents = viewModel.remoteKeyEvents,
                    onSelectCategory = viewModel::selectLiveCategory,
                    onJumpToChannelNumber = viewModel::playChannelByNumber,
                    onClose = { pos, dur -> viewModel.closePlayback(pos, dur) },
                    onSwitchChannel = { ch -> viewModel.playStream(ch, liveChannels.ifEmpty { activeSession.channelList }) },
                    onTuneRendered = viewModel::notifyTuneRendered,
                    onRemoteZap = { ch, at ->
                        viewModel.playStream(ch, liveChannels.ifEmpty { activeSession.channelList }, requestedAtMs = at)
                    },
                    onPlayNextEpisode = viewModel::playNextInSession,
                    onPlayEpisode = viewModel::playEpisodeInSession,
                    onSaveChannelTrackPrefs = viewModel::saveChannelTrackPrefs,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onToggleRecord = { ch -> viewModel.startOrToggleDvr(ch) },
                    onToggleRecordWithTitle = { ch, progTitle -> viewModel.startOrToggleDvr(ch, progTitle) },
                    onAddToMultiView = { ch ->
                        viewModel.addChannelToMultiView(ch)
                        viewModel.closePlayback()
                        viewModel.navigateTo(VortixDestination.MULTIVIEW)
                    },
                    onHideDeadChannel = viewModel::hideChannel,
                    onUpdateSubtitleEncoding = viewModel::setSubtitleEncoding,
                    onUpdateSubtitleSize = viewModel::setSubtitleFontSize,
                    onUpdateSubtitleOffset = viewModel::setSubtitleOffsetMs,
                    onUpdateAudioSyncOffset = viewModel.settingsActions::setAudioSyncOffsetMs,
                    onAttachLocalSubtitle = viewModel::attachLocalSubtitle,
                    onMinimizeToMiniPlayer = { pos, dur -> viewModel.minimizeToMiniPlayer(pos, dur) },
                    programWatchHistory = viewModel.programWatchHistory.collectAsStateWithLifecycle().value,
                    onSwitchToPreviousChannel = viewModel::switchToPreviousChannel,
                    onReturnToLiveFromCatchUp = viewModel::returnToLiveFromCatchUp,
                    onRecordProgramWatch = viewModel::recordProgramWatch,
                    onPlayHistoryItem = viewModel::playHistoryItem,
                    onLoadChannelCatchUpDays = { ch -> viewModel.loadChannelCatchUpDays(ch) },
                    onPlayCatchUpProgram = viewModel::playCatchUp,
                    onOpenGlobalSearch = {
                        viewModel.closePlayback()
                        viewModel.navigateTo(VortixDestination.SEARCH)
                    },
                    onOpenLiveEpg = {
                        viewModel.closePlayback()
                        viewModel.navigateTo(VortixDestination.LIVE_EPG)
                    }
                )
            } else if (selectedCinemaItem != null) {
                val cinemaItem = selectedCinemaItem!!
                val pool = if (cinemaItem.contentType == com.example.data.model.ContentType.SERIES) seriesItems else vodItems
                val similar = remember(cinemaItem.id, cinemaItem.genres, pool) {
                    val catalog = pool.asSequence().filter { it.id != cinemaItem.id }.take(400)
                    val ranked = com.example.ui.screens.discoveries(catalog, listOf(cinemaItem), emptyList())
                    (ranked.picks + catalog.take(10)).distinctBy { it.id }.take(10)
                }
                CinemaDetailsScreen(
                    item = cinemaItem,
                    titleLogo = viewModel.titleLogos.collectAsStateWithLifecycle().value[cinemaItem.id].orEmpty(),
                    isTelevision = isTelevision,
                    episodes = viewModel.selectedSeriesEpisodes.collectAsStateWithLifecycle().value,
                    downloads = viewModel.offlineDownloads.collectAsStateWithLifecycle().value,
                    moreLikeThis = similar,
                    isEnrichingMetadata = viewModel.isEnrichingMetadata.collectAsStateWithLifecycle().value,
                    isFavoriteOverride = activeProfileFavoriteIds.contains(cinemaItem.id),
                    onBack = viewModel::closeCinemaDetails,
                    onPlayMovie = { viewModel.playStream(it, vodItems) },
                    onPlayMovieFromStart = { viewModel.playStreamFromStart(it, vodItems) },
                    onPlayEpisode = viewModel::playEpisode,
                    onDownloadMovie = viewModel::downloadMovie,
                    onDownloadEpisode = viewModel::downloadEpisode,
                    onPlayOffline = viewModel::playOfflineDownload,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onToggleWatched = viewModel::toggleWatched,
                    onToggleEpisodeWatched = viewModel::toggleEpisodeWatched,
                    onRefreshArtwork = { viewModel.enrichCinemaItem(it, force = true) },
                    onSelectSimilar = viewModel::openCinemaDetails,
                    onDiscoverChip = { tag ->
                        viewModel.discoverByTag(tag, cinemaItem.contentType)
                    },
                    onDiscoverQuery = { tag ->
                        viewModel.discoverByTag(tag, cinemaItem.contentType)
                    }
                )
            } else {
                VortixAtmosphericCanvas {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useSideRail = maxWidth >= 720.dp || isTelevision
                        val overscanHorizontal = if (isTelevision) 24.dp else 18.dp
                        val overscanVertical = if (isTelevision) 14.dp else 12.dp
                        val isHomeFullBleed = destination == VortixDestination.HOME
                        val contentFocusRequester = remember { FocusRequester() }
                        val focusManager = LocalFocusManager.current
                        var sidebarExpanded by remember { mutableStateOf(false) }

                        // Handle phone companion remote navigation when browsing menus
                        LaunchedEffect(viewModel.remoteKeyEvents, playbackSession) {
                            if (playbackSession == null) {
                                viewModel.remoteKeyEvents.collect { key ->
                                    when (key) {
                                        "up" -> focusManager.moveFocus(FocusDirection.Up)
                                        "down" -> focusManager.moveFocus(FocusDirection.Down)
                                        "left" -> focusManager.moveFocus(FocusDirection.Left)
                                        "right" -> focusManager.moveFocus(FocusDirection.Right)
                                        "back" -> if (destination != VortixDestination.HOME) viewModel.navigateTo(VortixDestination.HOME)
                                    }
                                }
                            }
                        }

                        // Move initial focus into main content pane on TV so sidebar starts collapsed cleanly
                        LaunchedEffect(useSideRail, destination) {
                            val managesEntryFocus = destination == VortixDestination.LIVE_EPG ||
                                destination == VortixDestination.HOME || destination == VortixDestination.DVR_CATCHUP
                            if (useSideRail && isTelevision && !managesEntryFocus) {
                                delay(80L)
                                runCatching { contentFocusRequester.requestFocus() }
                            }
                        }

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentColor = Color.White,
                            contentWindowInsets = if (isHomeFullBleed && useSideRail) WindowInsets(0) else WindowInsets.safeDrawing,
                            snackbarHost = {
                                SnackbarHost(snackbarHostState) { data ->
                                    val c = LocalVortixColors.current
                                    Snackbar(
                                        containerColor = c.glassSurfaceElevated,
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .padding(horizontal = 20.dp, vertical = 12.dp)
                                            .border(BorderStroke(1.dp, c.accent.copy(alpha = 0.55f)), RoundedCornerShape(12.dp))
                                    ) {
                                        Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    }
                                }
                            },
                            bottomBar = {
                                if (!useSideRail) {
                                    CompactBottomNav(
                                        current = destination,
                                        hasUpdateAvailable = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE,
                                        onSelect = navigateWithPinGuard
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                val contentStartPad = if (useSideRail) 64.dp else 0.dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = contentStartPad)
                                        .focusRequester(contentFocusRequester)
                                        .then(
                                            if (isHomeFullBleed) Modifier
                                            else Modifier.padding(horizontal = overscanHorizontal, vertical = overscanVertical)
                                        )
                                ) {
                                    when (destination) {
                                        VortixDestination.HOME -> HomeScreen(
                                            sourceDialogOpen = showAddSource,
                                            use24HourClock = settings.use24HourClock,
                                            epgOffsetMinutes = settings.epgOffsetMinutes,
                                            showChannelNumbers = settings.showChannelNumbers,
                                            isTelevision = isTelevision,
                                            providers = providers,
                                            activeProfile = activeProfile,
                                            continueWatching = viewModel.continueWatching.collectAsStateWithLifecycle().value,
                                            history = viewModel.watchHistory.collectAsStateWithLifecycle().value,
                                            layoutCsv = settings.homeLayoutCsv,
                                            onLayoutChange = viewModel::saveHomeLayout,
                                            onEnrich = { viewModel.enrichCinemaItem(it) },
                                            onRepairPoster = viewModel::repairPoster,
                                            watchlist = viewModel.watchlist.collectAsStateWithLifecycle().value,
                                            favorites = favorites,
                                            drmChannels = viewModel.drmChannels.collectAsStateWithLifecycle().value,
                                            liveChannels = liveChannels,
                                            vodItems = vodItems,
                                            seriesItems = seriesItems,
                                            totalLiveCount = if (isTelevision) 0 else viewModel.liveCount.collectAsStateWithLifecycle().value,
                                            totalVodCount = if (isTelevision) 0 else viewModel.vodCount.collectAsStateWithLifecycle().value,
                                            totalSeriesCount = if (isTelevision) 0 else viewModel.seriesCount.collectAsStateWithLifecycle().value,
                                            syncProgress = syncProgress,
                                            isWideLayout = useSideRail,
                                            hasLoadedLibrary = hasLoadedLibrary,
                                            onAddSource = { viewModel.openAddSourceSheet(true) },
                                            onOpenProfileSwitcher = { viewModel.openProfileSwitcher(true) },
                                            onNavigate = navigateWithPinGuard,
                                            onPlayStream = { viewModel.playStream(it, if (it.contentType == com.example.data.model.ContentType.VOD) vodItems else liveChannels) },
                                            onOpenCinema = viewModel::openCinemaDetails,
                                            epgPrograms = epgPrograms,
                                            onJumpToChannelNumber = viewModel::playChannelByNumber
                                        )

                                        VortixDestination.SEARCH -> GlobalSearchScreen(
                                            query = viewModel.globalSearchQuery.collectAsStateWithLifecycle().value,
                                            results = viewModel.globalSearchResults.collectAsStateWithLifecycle().value,
                                            settings = settings,
                                            onQueryChange = viewModel::updateGlobalSearchQuery,
                                            onScanRemoteCatalog = viewModel::runRemoteGlobalSearch,
                                            onPlayLive = { ch -> viewModel.playStream(ch, liveChannels) },
                                            onOpenCinema = viewModel::openCinemaDetails,
                                            onOpenCategory = viewModel::openCategoryFromGlobalSearch
                                        )

                                        VortixDestination.LIVE_EPG -> guideState.SaveableStateProvider(activeProfile.id) {
                                            LiveEpgScreen(
                                                isTelevision = isTelevision,
                                                categories = viewModel.liveCategories.collectAsStateWithLifecycle().value,
                                                categoryCounts = viewModel.liveCategoryCounts.collectAsStateWithLifecycle().value,
                                                selectedCategoryExtId = selectedLiveCat,
                                                channels = liveChannels,
                                                totalLiveCount = viewModel.liveCount.collectAsStateWithLifecycle().value,
                                                favoriteChannels = favorites,
                                                recentChannels = recentChannels,
                                                customGroupNames = viewModel.customGroupNames.collectAsStateWithLifecycle().value,
                                                selectedCustomGroup = viewModel.selectedCustomGroup.collectAsStateWithLifecycle().value,
                                                customGroupChannels = viewModel.customGroupChannels.collectAsStateWithLifecycle().value,
                                                providers = providers,
                                                selectedProviderFilter = selectedProviderFilter,
                                                epgPrograms = epgPrograms,
                                                epgAliases = viewModel.epgAliases.collectAsStateWithLifecycle().value,
                                                activeRecordings = activeRecordings,
                                                settings = settings,
                                                isMiniPlayerActive = miniPlayerSession != null,
                                                searchQuery = searchQuery,
                                                okHttpClient = viewModel.okHttpClient,
                                                resolvePlayableUrl = viewModel::resolvePlayableUrl,
                                                effectiveUserAgentFor = viewModel::effectiveUserAgentFor,
                                                onHydrateShortEpg = viewModel::hydrateChannelShortEpg,
                                                onSelectProviderFilter = viewModel::selectProviderFilter,
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onSelectCategory = viewModel::selectLiveCategory,
                                                onSelectCustomGroup = viewModel::selectCustomGroup,
                                                onPlayChannel = { ch, list -> viewModel.playStream(ch, list) },
                                                onPlayCatchUp = viewModel::playCatchUp,
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onAddToMultiView = {
                                                    viewModel.addChannelToMultiView(it)
                                                    viewModel.navigateTo(VortixDestination.MULTIVIEW)
                                                },
                                                onToggleRecord = viewModel::startOrToggleDvr,
                                                onHideChannel = viewModel::hideChannel,
                                                onSetCustomEpgId = viewModel::setChannelCustomEpgId,
                                                onSetCustomGroup = viewModel::setChannelCustomGroup,
                                                onSetCustomLogoUrl = viewModel::setChannelCustomLogoUrl,
                                                onMoveFavorite = viewModel::moveFavoriteChannel,
                                                onScheduleDvr = viewModel::scheduleDvrRecording,
                                                onScheduleReminder = viewModel::scheduleProgramReminder,
                                                onAddSource = { viewModel.openAddSourceSheet(true) },
                                                customGroups = viewModel.customGroups.collectAsStateWithLifecycle().value,
                                                customGroupCounts = viewModel.customGroupCounts.collectAsStateWithLifecycle().value,
                                                selectedCustomGroupId = viewModel.selectedCustomGroupId.collectAsStateWithLifecycle().value,
                                                onSelectCustomGroupById = viewModel::selectCustomGroupById,
                                                onCreateCustomGroup = { name, provId -> viewModel.createCustomGroup(name, provId) },
                                                onDeleteCustomGroup = viewModel::deleteCustomGroup,
                                                onToggleCustomGroupHidden = viewModel::toggleCustomGroupHidden,
                                                onToggleCustomGroupLocked = viewModel::toggleCustomGroupLocked,
                                                onToggleCategoryHidden = viewModel::toggleCategoryHidden,
                                                onToggleCategoryLocked = viewModel::toggleCategoryLocked,
                                                onReorderCategory = viewModel::reorderCategory,
                                                onReorderCustomGroup = viewModel::reorderCustomGroup,
                                                onReorderChannel = viewModel::reorderChannelInCurrentList,
                                                onBulkCopyOrMoveToCustomGroup = viewModel::bulkCopyOrMoveToCustomGroup,
                                                onBulkSetFavorites = viewModel::bulkSetFavorites,
                                                onLoadChannelCatchUpDays = { ch -> viewModel.loadChannelCatchUpDays(ch) },
                                                onRefreshCredentials = viewModel::refreshStreamCredentialsForMiniOrPreview,
                                                onOpenGlobalSearch = { viewModel.navigateTo(VortixDestination.SEARCH) },
                                                onReturnToPlayer = {
                                                    if (miniPlayerSession != null) {
                                                        viewModel.expandMiniPlayer()
                                                    } else if (settings.lastPlayedChannelId > 0L) {
                                                        viewModel.playStreamById(settings.lastPlayedChannelId)
                                                    } else {
                                                        recentChannels.firstOrNull()?.let { ch ->
                                                            viewModel.playStream(ch, liveChannels.ifEmpty { allLiveChannelsUnfiltered })
                                                        }
                                                    }
                                                },
                                                onSetGroupsSortMode = viewModel.settingsActions::setGroupsSortMode,
                                                onSetChannelsSortMode = viewModel.settingsActions::setChannelsSortMode,
                                                onRenameChannel = viewModel::renameChannel,
                                                onSetChannelEpgOffset = viewModel::setChannelEpgOffset,
                                                onRenameCategory = viewModel::renameCategory,
                                                onRenameCustomGroup = viewModel::renameCustomGroup,
                                                onCreateSeriesLinkRule = viewModel::createSeriesLinkRule,
                                                onVerifyParentalPin = { title, onUnlocked ->
                                                    if (settings.parentalLockEnabled && settings.parentalPin.length == 4) {
                                                        pendingPinAction = title to onUnlocked
                                                    } else {
                                                        onUnlocked()
                                                    }
                                                }
                                            )
                                        }

                                        VortixDestination.MULTIVIEW -> MultiViewScreen(
                                            layoutCount = viewModel.multiViewLayoutCount.collectAsStateWithLifecycle().value,
                                            slots = multiViewSlots,
                                            activeSlotIndex = viewModel.activeMultiViewSlot.collectAsStateWithLifecycle().value,
                                            availableChannels = allLiveChannelsUnfiltered.ifEmpty { liveChannels },
                                            providers = providers,
                                            okHttpClient = viewModel.okHttpClient,
                                            resolvePlayableUrl = viewModel::resolvePlayableUrl,
                                            effectiveUserAgentFor = viewModel::effectiveUserAgentFor,
                                            preferHardwareDecoding = settings.preferHardwareDecoding,
                                            onSetLayoutCount = viewModel::setMultiViewLayout,
                                            onAssignSlot = viewModel::assignMultiViewSlot,
                                            onFocusSlot = viewModel::focusMultiViewSlot,
                                            onExpandFullscreen = { viewModel.playStream(it, allLiveChannelsUnfiltered.ifEmpty { liveChannels }) }
                                        )

                                        VortixDestination.MOVIES -> CinemaCatalogScreen(
                                            title = tr("mode_vod"),
                                            categories = viewModel.vodCategories.collectAsStateWithLifecycle().value,
                                            categoryCounts = viewModel.vodCategoryCounts.collectAsStateWithLifecycle().value,
                                            selectedCategoryExtId = viewModel.selectedVodCategory.collectAsStateWithLifecycle().value,
                                            items = vodItems,
                                            providers = providers.filter { it.vodCount > 0 },
                                            selectedProviderFilter = viewModel.selectedVodProviderFilter.collectAsStateWithLifecycle().value,
                                            sortMode = cinemaSortMode,
                                            isHydratingCategory = isHydratingCategory,
                                            searchQuery = searchQuery,
                                            onSelectProviderFilter = viewModel::selectVodProviderFilter,
                                            onSelectSortMode = viewModel::setCinemaSortMode,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onSelectCategory = viewModel::selectVodCategory,
                                            onOpenDetails = viewModel::openCinemaDetails,
                                            onRepairPoster = viewModel::repairPoster,
                                            onAddSource = { viewModel.openAddSourceSheet(true) }
                                        )

                                        VortixDestination.SERIES -> CinemaCatalogScreen(
                                            title = tr("mode_series"),
                                            categories = viewModel.seriesCategories.collectAsStateWithLifecycle().value,
                                            categoryCounts = viewModel.seriesCategoryCounts.collectAsStateWithLifecycle().value,
                                            selectedCategoryExtId = viewModel.selectedSeriesCategory.collectAsStateWithLifecycle().value,
                                            items = seriesItems,
                                            providers = providers.filter { it.seriesCount > 0 },
                                            selectedProviderFilter = viewModel.selectedSeriesProviderFilter.collectAsStateWithLifecycle().value,
                                            sortMode = cinemaSortMode,
                                            isHydratingCategory = isHydratingCategory,
                                            searchQuery = searchQuery,
                                            onSelectProviderFilter = viewModel::selectSeriesProviderFilter,
                                            onSelectSortMode = viewModel::setCinemaSortMode,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onSelectCategory = viewModel::selectSeriesCategory,
                                            onOpenDetails = viewModel::openCinemaDetails,
                                            onRepairPoster = viewModel::repairPoster,
                                            onAddSource = { viewModel.openAddSourceSheet(true) }
                                        )

                                        VortixDestination.DVR_CATCHUP -> DvrAndCatchUpScreen(
                                            isTelevision = isTelevision,
                                            use24HourClock = settings.use24HourClock,
                                            activeRecordings = activeRecordings,
                                            recordings = viewModel.dvrRecordings.collectAsStateWithLifecycle().value,
                                            scheduledRecordings = viewModel.scheduledDvrRecordings.collectAsStateWithLifecycle().value,
                                            reminders = viewModel.upcomingReminders.collectAsStateWithLifecycle().value,
                                            offlineDownloads = viewModel.offlineDownloads.collectAsStateWithLifecycle().value,
                                            catchUpPrograms = viewModel.catchUpPrograms.collectAsStateWithLifecycle().value,
                                            liveChannels = liveChannels,
                                            onStopRecording = viewModel.dvrRecorderManager::stopRecording,
                                            onPlayRecording = viewModel::playDvrRecording,
                                            onDeleteRecording = viewModel.dvrRecorderManager::deleteRecording,
                                            onCancelScheduledDvr = viewModel::cancelScheduledDvr,
                                            onCancelReminder = viewModel::cancelProgramReminder,
                                            onPauseDownload = viewModel::pauseDownload,
                                            onResumeDownload = viewModel::resumeDownload,
                                            onPlayOfflineDownload = viewModel::playOfflineDownload,
                                            onDeleteOfflineDownload = viewModel::deleteDownload,
                                            onPlayCatchUp = viewModel::playCatchUp,
                                            onPlayCatchUpProgram = viewModel::playCatchUpByProgram,
                                            programWatchHistory = viewModel.programWatchHistory.collectAsStateWithLifecycle().value,
                                            onPlayHistoryItem = viewModel::playHistoryItem,
                                            onDeleteHistoryItem = viewModel::deleteProgramHistoryItem,
                                            onClearProgramHistory = viewModel::clearProgramHistory,
                                            seriesLinkRules = viewModel.seriesLinkRules.collectAsStateWithLifecycle().value,
                                            onToggleSeriesLinkRule = viewModel::toggleSeriesLinkRule,
                                            onDeleteSeriesLinkRule = viewModel::deleteSeriesLinkRule
                                        )

                                        VortixDestination.RADIO -> {
                                            val stations by viewModel.radioStations.collectAsStateWithLifecycle()
                                            RadioVisualizerScreen(
                                                stations = stations,
                                                onPlayStation = { viewModel.playStream(it, stations) }
                                            )
                                        }

                                        VortixDestination.SETTINGS -> VortixSettingsRoute(
                                            viewModel = viewModel,
                                            settings = settings,
                                            activeProfile = activeProfile,
                                            i18nState = i18nState
                                        )
                                    }
                                }

                                if (useSideRail) {
                                    // Dim underlying screen while sidebar is expanded so labels never visually collide
                                    AnimatedVisibility(
                                        visible = sidebarExpanded,
                                        enter = fadeIn(),
                                        exit = fadeOut(),
                                        modifier = Modifier.fillMaxSize().zIndex(9f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.62f))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    sidebarExpanded = false
                                                    focusManager.clearFocus()
                                                }
                                        )
                                    }

                                    VortixCollapsibleSidebar(
                                        current = destination,
                                        destinations = orderedSidebarDestinations,
                                        activeProfile = activeProfile,
                                        isTelevision = isTelevision,
                                        hasUpdateAvailable = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE,
                                        onExpandedChange = { sidebarExpanded = it },
                                        onSelect = { dest ->
                                            navigateWithPinGuard(dest)
                                            sidebarExpanded = false
                                            if (isTelevision) {
                                                focusManager.clearFocus(force = true)
                                            }
                                        },
                                        onOpenProfiles = {
                                            sidebarExpanded = false
                                            viewModel.openProfileSwitcher(true)
                                        },
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .zIndex(10f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val activeMiniPlayer = miniPlayerSession
            if (activeSession == null && activeMiniPlayer != null && !showOledScreensaver) {
                PersistentMiniPlayerOverlay(
                    session = activeMiniPlayer,
                    settings = settings,
                    okHttpClient = viewModel.okHttpClient,
                    effectiveUserAgentFor = viewModel::effectiveUserAgentFor,
                    onExpandFullscreen = { pos -> viewModel.expandMiniPlayer(pos) },
                    onClose = { pos, dur -> viewModel.closeMiniPlayer(pos, dur) },
                    onRefreshCredentials = viewModel::refreshStreamCredentialsForMiniOrPreview,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = if (useSideRailLayout) 20.dp else 94.dp)
                        .zIndex(15f)
                )
            }

            val reminderAlert = activeReminderAlert
            if (reminderAlert != null) {
                ProgramReminderAlertBanner(
                    reminder = reminderAlert,
                    autoTuneEnabled = settings.autoTuneReminders,
                    onSwitchNow = viewModel::tuneActiveReminderAlert,
                    onDismiss = viewModel::dismissActiveReminderAlert,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 18.dp, end = 20.dp)
                        .zIndex(25f)
                )
            }

            if (showOledScreensaver) {
                OledAmbientScreensaver(
                    onExit = {
                        lastInteractionMs.set(System.currentTimeMillis())
                        viewModel.setOledScreensaver(false)
                    }
                )
            }

            if (showAddSource) {
                AddSourceDialog(
                    onDismiss = { viewModel.openAddSourceSheet(false) },
                    onOpenQrSetup = { viewModel.openQrRemoteSetup(true) },
                    onLoadDemo = viewModel::loadOpenStreamDemo,
                    onSubmit = { name, type, url, user, pass, mac, stb, epg, uri ->
                        viewModel.addProvider(name, type, url, user, pass, mac, stb, epg, uri)
                    }
                )
            }

            if (showProfileSwitcher) {
                ProfileSwitcherDialog(
                    profiles = viewModel.profiles.collectAsStateWithLifecycle().value,
                    activeProfileId = activeProfile.id,
                    onDismiss = { viewModel.openProfileSwitcher(false) },
                    onSelectProfile = viewModel::requestSwitchProfile,
                    onCreateProfile = viewModel::createProfile,
                    onDeleteProfile = viewModel::deleteProfile
                )
            }

            if (showQrRemoteSetup) {
                QrRemoteSetupDialog(
                    portalState = viewModel.lanPortalState.collectAsStateWithLifecycle().value,
                    onDismiss = { viewModel.openQrRemoteSetup(false) },
                    onStopServer = viewModel::stopLanCompanionServer
                )
            }

            if (pendingProfilePinTarget != null) {
                val target = pendingProfilePinTarget!!
                val expected = target.pin.ifBlank { settings.parentalPin }.ifBlank { null }
                ParentalPinDialog(
                    title = tr("and_enter_pin"),
                    subtitle = target.name,
                    expectedPin = expected,
                    onDismiss = viewModel::dismissPendingProfilePin,
                    onPinConfirmed = { viewModel.confirmPendingProfilePin() }
                )
            }

            if (pendingPinCategory != null) {
                ParentalPinDialog(
                    title = tr("and_locked_category"),
                    subtitle = pendingPinCategory!!.name,
                    expectedPin = settings.parentalPin.ifBlank { null },
                    onDismiss = viewModel::dismissPinGate,
                    onPinConfirmed = { viewModel.unlockPendingCategory() }
                )
            }

            if (pendingPinCustomGroup != null) {
                ParentalPinDialog(
                    title = tr("and_locked_category"),
                    subtitle = pendingPinCustomGroup!!.name,
                    expectedPin = settings.parentalPin.ifBlank { null },
                    onDismiss = viewModel::dismissCustomGroupPinGate,
                    onPinConfirmed = { viewModel.unlockPendingCustomGroup() }
                )
            }

            if (pendingSettingsNavigation) {
                ParentalPinDialog(
                    title = tr("and_enter_pin"),
                    subtitle = tr("settings_title"),
                    expectedPin = settings.parentalPin.ifBlank { null },
                    onDismiss = { pendingSettingsNavigation = false },
                    onPinConfirmed = {
                        settingsPinUnlocked = true
                        pendingSettingsNavigation = false
                        viewModel.navigateTo(VortixDestination.SETTINGS)
                    }
                )
            }

            val pinAction = pendingPinAction
            if (pinAction != null) {
                ParentalPinDialog(
                    title = tr("and_enter_pin"),
                    subtitle = pinAction.first,
                    expectedPin = settings.parentalPin.ifBlank { null },
                    onDismiss = { pendingPinAction = null },
                    onPinConfirmed = {
                        pendingPinAction = null
                        pinAction.second()
                    }
                )
            }
        }
    }
    }
}
