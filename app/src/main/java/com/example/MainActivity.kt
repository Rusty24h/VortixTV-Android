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
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UserProfileEntity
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
import com.example.ui.components.VortixBrandMark
import com.example.ui.components.VortixWordmark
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
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.resolveSidebarDestinations
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixTVTheme
import com.example.ui.viewmodel.VortixDestination
import com.example.ui.viewmodel.VortixViewModel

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

        appContainer = (application as? VortixApplication)?.appContainer ?: AppContainer(applicationContext)
        viewModel = ViewModelProvider(this, VortixViewModel.Factory(appContainer))[VortixViewModel::class.java]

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
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val offlineDownloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val activeProfileFavoriteIds by viewModel.activeProfileFavoriteIds.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val cinemaSortMode by viewModel.cinemaSortMode.collectAsStateWithLifecycle()
    val traktDeviceCode by viewModel.traktDeviceCode.collectAsStateWithLifecycle()
    val isTraktSyncing by viewModel.isTraktSyncing.collectAsStateWithLifecycle()
    val traktStatusText by viewModel.traktStatusText.collectAsStateWithLifecycle()
    val drmChannels by viewModel.drmChannels.collectAsStateWithLifecycle()
    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val vodCategories by viewModel.vodCategories.collectAsStateWithLifecycle()
    val seriesCategories by viewModel.seriesCategories.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val liveCategoryCounts by viewModel.liveCategoryCounts.collectAsStateWithLifecycle()
    val vodCategoryCounts by viewModel.vodCategoryCounts.collectAsStateWithLifecycle()
    val seriesCategoryCounts by viewModel.seriesCategoryCounts.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val allLiveChannelsUnfiltered by viewModel.allLiveChannelsUnfiltered.collectAsStateWithLifecycle()
    val vodItems by viewModel.vodItems.collectAsStateWithLifecycle()
    val seriesItems by viewModel.seriesItems.collectAsStateWithLifecycle()
    val liveCount by viewModel.liveCount.collectAsStateWithLifecycle()
    val vodCount by viewModel.vodCount.collectAsStateWithLifecycle()
    val seriesCount by viewModel.seriesCount.collectAsStateWithLifecycle()
    val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
    val selectedProviderFilter by viewModel.selectedProviderFilter.collectAsStateWithLifecycle()
    val selectedVodProviderFilter by viewModel.selectedVodProviderFilter.collectAsStateWithLifecycle()
    val selectedSeriesProviderFilter by viewModel.selectedSeriesProviderFilter.collectAsStateWithLifecycle()
    val isHydratingCategory by viewModel.isHydratingCategory.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val epgPrograms by viewModel.epgPrograms.collectAsStateWithLifecycle()
    val epgAliases by viewModel.epgAliases.collectAsStateWithLifecycle()
    val globalSearchQuery by viewModel.globalSearchQuery.collectAsStateWithLifecycle()
    val globalSearchResults by viewModel.globalSearchResults.collectAsStateWithLifecycle()
    val onlineSubtitleResults by viewModel.onlineSubtitleResults.collectAsStateWithLifecycle()
    val isSearchingOnlineSubtitles by viewModel.isSearchingOnlineSubtitles.collectAsStateWithLifecycle()
    val onlineSubtitleStatus by viewModel.onlineSubtitleStatus.collectAsStateWithLifecycle()
    val catchUpPrograms by viewModel.catchUpPrograms.collectAsStateWithLifecycle()
    val dvrRecordings by viewModel.dvrRecordings.collectAsStateWithLifecycle()
    val scheduledDvrRecordings by viewModel.scheduledDvrRecordings.collectAsStateWithLifecycle()
    val hiddenChannels by viewModel.hiddenChannels.collectAsStateWithLifecycle()
    val customGroupNames by viewModel.customGroupNames.collectAsStateWithLifecycle()
    val customGroups by viewModel.customGroups.collectAsStateWithLifecycle()
    val allCustomGroups by viewModel.allCustomGroups.collectAsStateWithLifecycle()
    val customGroupCounts by viewModel.customGroupCounts.collectAsStateWithLifecycle()
    val selectedCustomGroup by viewModel.selectedCustomGroup.collectAsStateWithLifecycle()
    val selectedCustomGroupId by viewModel.selectedCustomGroupId.collectAsStateWithLifecycle()
    val customGroupChannels by viewModel.customGroupChannels.collectAsStateWithLifecycle()
    val pendingPinCustomGroup by viewModel.pendingPinCustomGroup.collectAsStateWithLifecycle()
    val programWatchHistory by viewModel.programWatchHistory.collectAsStateWithLifecycle()
    val isEnrichingMetadata by viewModel.isEnrichingMetadata.collectAsStateWithLifecycle()
    val hasLoadedLibrary by viewModel.hasLoadedLibrary.collectAsStateWithLifecycle()
    val activeRecordings by viewModel.activeRecordings.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedLiveCat by viewModel.selectedLiveCategory.collectAsStateWithLifecycle()
    val selectedVodCat by viewModel.selectedVodCategory.collectAsStateWithLifecycle()
    val selectedSeriesCat by viewModel.selectedSeriesCategory.collectAsStateWithLifecycle()
    val selectedCinemaItem by viewModel.selectedCinemaItem.collectAsStateWithLifecycle()
    val selectedSeriesEpisodes by viewModel.selectedSeriesEpisodes.collectAsStateWithLifecycle()
    val playbackSession by viewModel.playbackSession.collectAsStateWithLifecycle()
    val miniPlayerSession by viewModel.miniPlayerSession.collectAsStateWithLifecycle()
    val upcomingReminders by viewModel.upcomingReminders.collectAsStateWithLifecycle()
    val seriesLinkRules by viewModel.seriesLinkRules.collectAsStateWithLifecycle()
    val activeReminderAlert by viewModel.activeReminderAlert.collectAsStateWithLifecycle()
    val epgSources by viewModel.epgSources.collectAsStateWithLifecycle()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val cloudSyncStatusText by viewModel.cloudSyncStatusText.collectAsStateWithLifecycle()
    val speedDiagnosticReport by viewModel.speedDiagnosticReport.collectAsStateWithLifecycle()
    val isRunningSpeedTest by viewModel.isRunningSpeedTest.collectAsStateWithLifecycle()
    val vtx1GeneratedCode by viewModel.vtx1GeneratedCode.collectAsStateWithLifecycle()
    val nasStatusText by viewModel.nasStatusText.collectAsStateWithLifecycle()
    val showAddSource by viewModel.showAddSourceSheet.collectAsStateWithLifecycle()
    val showProfileSwitcher by viewModel.showProfileSwitcher.collectAsStateWithLifecycle()
    val showQrRemoteSetup by viewModel.showQrRemoteSetup.collectAsStateWithLifecycle()
    val lanPortalState by viewModel.lanPortalState.collectAsStateWithLifecycle()
    val pendingProfilePinTarget by viewModel.pendingProfilePinTarget.collectAsStateWithLifecycle()
    val showOledScreensaver by viewModel.showOledScreensaver.collectAsStateWithLifecycle()
    val pendingPinCategory by viewModel.pendingPinCategory.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val multiViewCount by viewModel.multiViewLayoutCount.collectAsStateWithLifecycle()
    val multiViewSlots by viewModel.multiViewSlots.collectAsStateWithLifecycle()
    val activeMultiViewSlot by viewModel.activeMultiViewSlot.collectAsStateWithLifecycle()
    val drmCapabilities by viewModel.deviceDrmCapabilities.collectAsStateWithLifecycle()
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
                    categories = liveCategories,
                    selectedCategoryExtId = selectedLiveCat,
                    liveChannelPool = liveChannels,
                    recentChannels = recentChannels,
                    epgPrograms = epgPrograms,
                    epgAliases = epgAliases,
                    okHttpClient = viewModel.okHttpClient,
                    isFavorite = activeProfileFavoriteIds.contains(activeSession.stream.id),
                    isRecordingActive = activeRecordings.values.any { it.channelId == activeSession.stream.id },
                    resolvePlayableUrl = viewModel::resolvePlayableUrl,
                    onRefreshStream = { ch -> viewModel.refreshStreamCredentials(ch, forcePlaylistFetch = true) },
                    effectiveUserAgentFor = viewModel::effectiveUserAgentFor,
                    onlineSubtitleResults = onlineSubtitleResults,
                    isSearchingOnlineSubtitles = isSearchingOnlineSubtitles,
                    onlineSubtitleStatus = onlineSubtitleStatus,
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
                    onUpdateAudioSyncOffset = viewModel::setAudioSyncOffsetMs,
                    onAttachLocalSubtitle = viewModel::attachLocalSubtitle,
                    onMinimizeToMiniPlayer = { pos, dur -> viewModel.minimizeToMiniPlayer(pos, dur) },
                    programWatchHistory = programWatchHistory,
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
                val similar = remember(cinemaItem.id, pool) {
                    pool.filter { it.id != cinemaItem.id }.take(10)
                }
                CinemaDetailsScreen(
                    item = cinemaItem,
                    episodes = selectedSeriesEpisodes,
                    downloads = offlineDownloads,
                    moreLikeThis = similar,
                    isEnrichingMetadata = isEnrichingMetadata,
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
                            if (useSideRail && isTelevision) {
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
                                            providers = providers,
                                            activeProfile = activeProfile,
                                            continueWatching = continueWatching,
                                            watchlist = watchlist,
                                            favorites = favorites,
                                            drmChannels = drmChannels,
                                            liveChannels = liveChannels,
                                            vodItems = vodItems,
                                            seriesItems = seriesItems,
                                            totalLiveCount = liveCount,
                                            totalVodCount = vodCount,
                                            totalSeriesCount = seriesCount,
                                            syncProgress = syncProgress,
                                            isWideLayout = useSideRail,
                                            hasLoadedLibrary = hasLoadedLibrary,
                                            onAddSource = { viewModel.openAddSourceSheet(true) },
                                            onOpenProfileSwitcher = { viewModel.openProfileSwitcher(true) },
                                            onNavigate = navigateWithPinGuard,
                                            onPlayStream = { viewModel.playStream(it, liveChannels) },
                                            onOpenCinema = viewModel::openCinemaDetails,
                                            epgPrograms = epgPrograms,
                                            onJumpToChannelNumber = viewModel::playChannelByNumber
                                        )

                                        VortixDestination.SEARCH -> GlobalSearchScreen(
                                            query = globalSearchQuery,
                                            results = globalSearchResults,
                                            settings = settings,
                                            onQueryChange = viewModel::updateGlobalSearchQuery,
                                            onScanRemoteCatalog = viewModel::runRemoteGlobalSearch,
                                            onPlayLive = { ch -> viewModel.playStream(ch, liveChannels) },
                                            onOpenCinema = viewModel::openCinemaDetails,
                                            onOpenCategory = viewModel::openCategoryFromGlobalSearch
                                        )

                                        VortixDestination.LIVE_EPG -> LiveEpgScreen(
                                            categories = liveCategories,
                                            categoryCounts = liveCategoryCounts,
                                            selectedCategoryExtId = selectedLiveCat,
                                            channels = liveChannels,
                                            totalLiveCount = liveCount,
                                            favoriteChannels = favorites,
                                            recentChannels = recentChannels,
                                            customGroupNames = customGroupNames,
                                            selectedCustomGroup = selectedCustomGroup,
                                            customGroupChannels = customGroupChannels,
                                            providers = providers,
                                            selectedProviderFilter = selectedProviderFilter,
                                            epgPrograms = epgPrograms,
                                            epgAliases = epgAliases,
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
                                            customGroups = customGroups,
                                            customGroupCounts = customGroupCounts,
                                            selectedCustomGroupId = selectedCustomGroupId,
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
                                            onSetGroupsSortMode = viewModel::setGroupsSortMode,
                                            onSetChannelsSortMode = viewModel::setChannelsSortMode,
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

                                        VortixDestination.MULTIVIEW -> MultiViewScreen(
                                            layoutCount = multiViewCount,
                                            slots = multiViewSlots,
                                            activeSlotIndex = activeMultiViewSlot,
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
                                            categories = vodCategories,
                                            categoryCounts = vodCategoryCounts,
                                            selectedCategoryExtId = selectedVodCat,
                                            items = vodItems,
                                            providers = providers.filter { it.vodCount > 0 },
                                            selectedProviderFilter = selectedVodProviderFilter,
                                            sortMode = cinemaSortMode,
                                            isHydratingCategory = isHydratingCategory,
                                            searchQuery = searchQuery,
                                            onSelectProviderFilter = viewModel::selectVodProviderFilter,
                                            onSelectSortMode = viewModel::setCinemaSortMode,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onSelectCategory = viewModel::selectVodCategory,
                                            onOpenDetails = viewModel::openCinemaDetails,
                                            onAddSource = { viewModel.openAddSourceSheet(true) }
                                        )

                                        VortixDestination.SERIES -> CinemaCatalogScreen(
                                            title = tr("mode_series"),
                                            categories = seriesCategories,
                                            categoryCounts = seriesCategoryCounts,
                                            selectedCategoryExtId = selectedSeriesCat,
                                            items = seriesItems,
                                            providers = providers.filter { it.seriesCount > 0 },
                                            selectedProviderFilter = selectedSeriesProviderFilter,
                                            sortMode = cinemaSortMode,
                                            isHydratingCategory = isHydratingCategory,
                                            searchQuery = searchQuery,
                                            onSelectProviderFilter = viewModel::selectSeriesProviderFilter,
                                            onSelectSortMode = viewModel::setCinemaSortMode,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onSelectCategory = viewModel::selectSeriesCategory,
                                            onOpenDetails = viewModel::openCinemaDetails,
                                            onAddSource = { viewModel.openAddSourceSheet(true) }
                                        )

                                        VortixDestination.DVR_CATCHUP -> DvrAndCatchUpScreen(
                                            activeRecordings = activeRecordings,
                                            recordings = dvrRecordings,
                                            scheduledRecordings = scheduledDvrRecordings,
                                            reminders = upcomingReminders,
                                            offlineDownloads = offlineDownloads,
                                            catchUpPrograms = catchUpPrograms,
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
                                            programWatchHistory = programWatchHistory,
                                            onPlayHistoryItem = viewModel::playHistoryItem,
                                            onDeleteHistoryItem = viewModel::deleteProgramHistoryItem,
                                            onClearProgramHistory = viewModel::clearProgramHistory,
                                            seriesLinkRules = seriesLinkRules,
                                            onToggleSeriesLinkRule = viewModel::toggleSeriesLinkRule,
                                            onDeleteSeriesLinkRule = viewModel::deleteSeriesLinkRule
                                        )

                                        VortixDestination.RADIO -> RadioVisualizerScreen(
                                            stations = radioStations,
                                            onPlayStation = { viewModel.playStream(it, radioStations) }
                                        )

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
                    profiles = profiles,
                    activeProfileId = activeProfile.id,
                    onDismiss = { viewModel.openProfileSwitcher(false) },
                    onSelectProfile = viewModel::requestSwitchProfile,
                    onCreateProfile = viewModel::createProfile,
                    onDeleteProfile = viewModel::deleteProfile
                )
            }

            if (showQrRemoteSetup) {
                QrRemoteSetupDialog(
                    portalState = lanPortalState,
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

@Composable
private fun VortixCollapsibleSidebar(
    current: VortixDestination,
    destinations: List<VortixDestination> = VortixDestination.entries,
    activeProfile: UserProfileEntity,
    isTelevision: Boolean,
    hasUpdateAvailable: Boolean = false,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (VortixDestination) -> Unit,
    onOpenProfiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val focusedFg = if (colors.focusedBorder.luminance() > 0.32f) Color.Black else Color.White
    val inputModeManager = LocalInputModeManager.current
    val isKeyboardOrTvInput = isTelevision || inputModeManager.inputMode == InputMode.Keyboard
    var hasDpadFocus by remember { mutableStateOf(false) }
    var manualExpanded by remember { mutableStateOf(false) }
    var collapsedBySelection by remember { mutableStateOf(false) }
    val expanded = (hasDpadFocus && isKeyboardOrTvInput && !collapsedBySelection) || manualExpanded

    LaunchedEffect(expanded) {
        onExpandedChange(expanded)
    }

    val sidebarWidth by animateDpAsState(
        targetValue = if (expanded) 208.dp else 64.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebar_width"
    )

    val bgBrush = Brush.horizontalGradient(
        colors = if (expanded) {
            listOf(Color(0xFF060910), Color(0xFF0A0F1A), Color(0xFF0B111E))
        } else {
            listOf(Color(0xF506080D), Color(0xEB080C14))
        }
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .width(sidebarWidth)
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .onFocusChanged { state ->
                val nowHasFocus = state.hasFocus
                if (!nowHasFocus) {
                    collapsedBySelection = false
                } else if (!hasDpadFocus) {
                    collapsedBySelection = false
                }
                hasDpadFocus = nowHasFocus
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_DPAD_UP || code == android.view.KeyEvent.KEYCODE_DPAD_DOWN) {
                        collapsedBySelection = false
                    }
                }
                false
            }
            .testTag("vortix_collapsible_sidebar")
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 8.dp)
        ) {
            // Compact Brand Header (non-focusable on TV so DPAD_LEFT always lands on nav destinations)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 8.dp)
            ) {
                IconButton(
                    onClick = { manualExpanded = !manualExpanded },
                    modifier = Modifier
                        .size(40.dp)
                        .then(if (isTelevision) Modifier.focusProperties { canFocus = false } else Modifier)
                        .testTag("sidebar_toggle_button")
                ) {
                    VortixBrandMark(size = 24.dp)
                }
                AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "VORTIX",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.8.sp
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color(0xFF3B82F6))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "TV",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // Navigation Items — sized cleanly so all 8 destinations + Profile fit on 540dp 1080p TV without clipping
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp)
            ) {
                destinations.forEach { dest ->
                    val isSelected = current == dest
                    var isItemFocused by remember { mutableStateOf(false) }

                    val rowBg = when {
                        isItemFocused -> colors.focusedBorder
                        isSelected -> colors.accent.copy(alpha = 0.24f)
                        else -> Color.Transparent
                    }
                    val contentTint = when {
                        isItemFocused -> focusedFg
                        isSelected -> Color.White
                        else -> colors.textMuted
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(rowBg)
                            .onFocusChanged { isItemFocused = it.isFocused }
                            .clickable {
                                manualExpanded = false
                                collapsedBySelection = true
                                onSelect(dest)
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("nav_rail_${dest.name}")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (isSelected && !isItemFocused) colors.accent else Color.Transparent
                                )
                        )
                        Spacer(Modifier.width(7.dp))
                        Box {
                            Icon(
                                imageVector = dest.icon(),
                                contentDescription = dest.localizedLabel(),
                                tint = contentTint,
                                modifier = Modifier.size(19.dp)
                            )
                            if (dest == VortixDestination.SETTINGS && hasUpdateAvailable) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(DrmEmerald)
                                        .testTag("sidebar_update_badge")
                                )
                            }
                        }
                        AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                            Row {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = dest.localizedLabel(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected || isItemFocused) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = contentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Profile Avatar Switcher with crisp TV focus highlight
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            var isProfileFocused by remember { mutableStateOf(false) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isProfileFocused) colors.focusedBorder else Color.Transparent)
                    .border(
                        width = if (isProfileFocused) 2.dp else 0.dp,
                        color = if (isProfileFocused) colors.focusedBorder else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .onFocusChanged { isProfileFocused = it.isFocused }
                    .clickable {
                        manualExpanded = false
                        collapsedBySelection = true
                        onOpenProfiles()
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("sidebar_profile_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(activeProfile.avatarColorHex))
                ) {
                    Text(
                        text = activeProfile.name.take(1).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                    Row {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = activeProfile.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isProfileFocused) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isProfileFocused) focusedFg else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Specular right border edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(Color.White.copy(alpha = if (expanded) 0.14f else 0.06f))
        )
    }
}

@Composable
private fun CompactBottomNav(
    current: VortixDestination,
    hasUpdateAvailable: Boolean = false,
    onSelect: (VortixDestination) -> Unit
) {
    val colors = LocalVortixColors.current
    val compactTabs = listOf(
        VortixDestination.HOME,
        VortixDestination.SEARCH,
        VortixDestination.LIVE_EPG,
        VortixDestination.MOVIES,
        VortixDestination.SETTINGS
    )
    NavigationBar(
        containerColor = Color(0xF0080B12),
        tonalElevation = 0.dp,
        modifier = Modifier.navigationBarsPadding()
    ) {
        compactTabs.forEach { dest ->
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = {
                    Box {
                        Icon(dest.icon(), contentDescription = dest.localizedLabel(), modifier = Modifier.size(22.dp))
                        if (dest == VortixDestination.SETTINGS && hasUpdateAvailable) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(DrmEmerald)
                            )
                        }
                    }
                },
                label = { Text(dest.localizedShortLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    indicatorColor = colors.accent.copy(alpha = 0.25f),
                    unselectedIconColor = colors.textMuted,
                    unselectedTextColor = colors.textMuted
                ),
                modifier = Modifier.testTag("nav_bar_${dest.name}")
            )
        }
    }
}

private fun VortixDestination.icon(): ImageVector = when (this) {
    VortixDestination.HOME -> Icons.Default.Home
    VortixDestination.SEARCH -> Icons.Default.Search
    VortixDestination.LIVE_EPG -> Icons.Default.LiveTv
    VortixDestination.MULTIVIEW -> Icons.Default.GridView
    VortixDestination.MOVIES -> Icons.Default.Movie
    VortixDestination.SERIES -> Icons.Default.Tv
    VortixDestination.DVR_CATCHUP -> Icons.Default.FiberManualRecord
    VortixDestination.RADIO -> Icons.Default.Radio
    VortixDestination.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun VortixDestination.localizedLabel(): String = when (this) {
    VortixDestination.HOME -> tr("mode_home")
    VortixDestination.SEARCH -> tr("mode_search")
    VortixDestination.LIVE_EPG -> tr("mode_live")
    VortixDestination.MULTIVIEW -> tr("qa_multiview")
    VortixDestination.MOVIES -> tr("mode_vod")
    VortixDestination.SERIES -> tr("mode_series")
    VortixDestination.DVR_CATCHUP -> tr("and_nav_dvr_short")
    VortixDestination.RADIO -> tr("and_nav_radio")
    VortixDestination.SETTINGS -> tr("mode_settings")
}

@Composable
private fun VortixDestination.localizedShortLabel(): String = when (this) {
    VortixDestination.HOME -> tr("mode_home")
    VortixDestination.SEARCH -> tr("mode_search")
    VortixDestination.LIVE_EPG -> tr("and_nav_live_short")
    VortixDestination.MULTIVIEW -> tr("and_nav_multi_short")
    VortixDestination.MOVIES -> tr("mode_vod")
    VortixDestination.SERIES -> tr("mode_series")
    VortixDestination.DVR_CATCHUP -> tr("and_nav_dvr_short")
    VortixDestination.RADIO -> tr("and_nav_radio")
    VortixDestination.SETTINGS -> tr("mode_settings")
}

@Composable
private fun VortixSettingsRoute(
    viewModel: VortixViewModel,
    settings: com.example.data.model.VortixSettings,
    activeProfile: UserProfileEntity,
    i18nState: com.example.i18n.VortixI18nState
) {
    val context = LocalContext.current
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val allCustomGroups by viewModel.allCustomGroups.collectAsStateWithLifecycle()
    val hiddenChannels by viewModel.hiddenChannels.collectAsStateWithLifecycle()
    val offlineDownloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val dvrRecordings by viewModel.dvrRecordings.collectAsStateWithLifecycle()
    val drmCapabilities by viewModel.deviceDrmCapabilities.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val traktDeviceCode by viewModel.traktDeviceCode.collectAsStateWithLifecycle()
    val isTraktSyncing by viewModel.isTraktSyncing.collectAsStateWithLifecycle()
    val traktStatusText by viewModel.traktStatusText.collectAsStateWithLifecycle()
    val epgSources by viewModel.epgSources.collectAsStateWithLifecycle()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()
    val cloudSyncStatusText by viewModel.cloudSyncStatusText.collectAsStateWithLifecycle()
    val speedDiagnosticReport by viewModel.speedDiagnosticReport.collectAsStateWithLifecycle()
    val isRunningSpeedTest by viewModel.isRunningSpeedTest.collectAsStateWithLifecycle()
    val vtx1GeneratedCode by viewModel.vtx1GeneratedCode.collectAsStateWithLifecycle()
    val nasStatusText by viewModel.nasStatusText.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        activeProfile = activeProfile,
        providers = providers,
        categories = allCategories,
        hiddenChannels = hiddenChannels,
        offlineStorageMb = offlineDownloads.sumOf { it.bytesDownloaded } / 1_048_576f,
        dvrStorageMb = dvrRecordings.sumOf { it.fileSizeBytes } / 1_048_576f,
        drmCapabilities = drmCapabilities,
        appUpdateState = appUpdateState,
        traktDeviceCode = traktDeviceCode,
        isTraktSyncing = isTraktSyncing,
        traktStatusText = traktStatusText,
        onAddSource = { viewModel.openAddSourceSheet(true) },
        onOpenQrSetup = { viewModel.openQrRemoteSetup(true) },
        onOpenProfileSwitcher = { viewModel.openProfileSwitcher(true) },
        onUpdateProvider = viewModel::updateProvider,
        onResyncProvider = viewModel::resyncProvider,
        onDeleteProvider = viewModel::deleteProvider,
        onSetStartupBehavior = viewModel::setStartupBehavior,
        onSetAutoStartOnBoot = viewModel::setAutoStartOnBoot,
        onSetSyncPlaylistsOnStartup = viewModel::setSyncPlaylistsOnStartup,
        onSetPreferredAudioLanguage = viewModel::setPreferredAudioLanguage,
        onSetPreferredSubtitleLanguage = viewModel::setPreferredSubtitleLanguage,
        onSetAutoCheckUpdates = viewModel::setAutoCheckUpdates,
        onSetAutoRotatePlayerLandscape = viewModel::setAutoRotatePlayerLandscape,
        onSetAudioSyncOffsetMs = viewModel::setAudioSyncOffsetMs,
        onSetTimeshiftBufferMinutes = viewModel::setTimeshiftBufferMinutes,
        onSetTraktAutoScrobble = viewModel::setTraktAutoScrobble,
        onStartTraktLogin = viewModel::startTraktDeviceLogin,
        onCancelTraktLogin = viewModel::cancelTraktDeviceLogin,
        onSyncTraktNow = viewModel::syncTraktNow,
        onDisconnectTrakt = viewModel::disconnectTrakt,
        onSetTmdbApiKey = {
            viewModel.setTmdbApiKey(it)
            viewModel.showStatus(
                if (it.isBlank()) "TMDB key cleared (using Cinemeta fallback)"
                else "TMDB API key saved"
            )
        },
        onTestTmdbConnection = viewModel::testTmdbConnection,
        onTestOnlineSubtitles = viewModel::testOnlineSubtitleSearch,
        onSetTmdbEnrichmentEnabled = viewModel::setTmdbEnrichmentEnabled,
        onSyncTvHomeChannels = { viewModel.syncAndroidTvHomeChannels(showFeedback = true) },
        onUnhideChannel = viewModel::unhideChannel,
        onUnhideAllChannels = viewModel::unhideAllChannels,
        onSetAccentTheme = viewModel::setAccentTheme,
        onSetSurfaceStyle = viewModel::setSurfaceStyle,
        onSetBufferProfile = viewModel::setBufferProfile,
        onSetPreferredStreamFormat = viewModel::setPreferredStreamFormat,
        onSetUserAgentPreset = viewModel::setUserAgentPreset,
        onSetDefaultAspectMode = viewModel::setDefaultAspectMode,
        onSetAutoReconnect = viewModel::setAutoReconnectStream,
        onSetZapDebounce = viewModel::setZapDebounceMs,
        onSetOsdTimeoutSeconds = viewModel::setOsdTimeoutSeconds,
        onSetShowChannelNumbers = viewModel::setShowChannelNumbers,
        onSetShowEpgPreview = viewModel::setShowEpgPreview,
        onSetHideSeparatorChannels = viewModel::setHideSeparatorChannels,
        onSetUse24HourClock = viewModel::setUse24HourClock,
        onSetShowPlayerClock = viewModel::setShowPlayerClock,
        onSetConfirmBackToExit = viewModel::setConfirmBackToExit,
        onSetEpgOffsetMinutes = viewModel::setEpgOffsetMinutes,
        onSetEpgUpdateHours = viewModel::setEpgUpdateHours,
        onRefreshAllEpg = viewModel::refreshAllEpg,
        onClearEpgCache = viewModel::clearEpgCache,
        onSetPreferHardwareDecoding = viewModel::setPreferHardwareDecoding,
        onSetAutoFrameRate = viewModel::setAutoFrameRate,
        onSetAutoPlayNext = viewModel::setAutoPlayNext,
        onSetSkipIntroSeconds = viewModel::setSkipIntroSeconds,
        onSetOledIdleMinutes = viewModel::setOledIdleMinutes,
        onSetSubtitleEncoding = viewModel::setSubtitleEncoding,
        onSetSubtitleFontSize = viewModel::setSubtitleFontSize,
        onSetSubtitleOffsetMs = viewModel::setSubtitleOffsetMs,
        onSetSubtitleBgOpacity = viewModel::setSubtitleBgOpacity,
        onSetParentalPin = viewModel::setParentalPin,
        onToggleCatPin = viewModel::toggleCategoryPin,
        onToggleCatHide = viewModel::toggleCategoryHidden,
        onToggleCatLock = viewModel::toggleCategoryLocked,
        onExportBackup = viewModel::exportBackup,
        onImportBackup = viewModel::importBackup,
        onLaunchOledScreensaver = { viewModel.setOledScreensaver(true) },
        onProbeHardwareDrm = viewModel::runHardwareDrmProbe,
        onCheckForUpdates = viewModel::checkForAppUpdates,
        onDownloadAndInstallUpdate = viewModel::downloadAndInstallAppUpdate,
        onInstallDownloadedUpdate = viewModel::installDownloadedAppUpdate,
        onOpenUnknownSourcesSettings = viewModel::openUnknownSourcesSettings,
        onOpenExternalUrl = { url ->
            val opened = runCatching {
                val intent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(url)
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (!opened) {
                viewModel.showStatus("Scan the QR code on your phone to open: $url")
            }
        },
        epgSources = epgSources,
        isCloudSyncing = isCloudSyncing,
        cloudSyncStatusText = cloudSyncStatusText,
        onSetMinimizeToMiniPlayerOnBack = viewModel::setMinimizeToMiniPlayerOnBack,
        onSetRemoteKeyBinding = viewModel::setRemoteKeyBinding,
        onResetRemoteKeyBindings = viewModel::resetRemoteKeyBindings,
        onAddEpgSource = viewModel::addEpgSource,
        onToggleEpgSourceEnabled = viewModel::toggleEpgSourceEnabled,
        onMoveEpgSourcePriority = viewModel::moveEpgSourcePriority,
        onRefreshEpgSource = viewModel::refreshEpgSource,
        onDeleteEpgSource = viewModel::deleteEpgSource,
        onSetWebDavAutoSync = viewModel::setWebDavAutoSyncEnabled,
        onTestWebDavConnection = viewModel::testWebDavConnection,
        onPushCloudSync = viewModel::pushCloudSyncNow,
        onPullCloudSync = viewModel::pullCloudSyncNow,
        i18nState = i18nState,
        onSetAppLanguage = viewModel::setAppLanguage,
        customGroups = allCustomGroups,
        onSetFocusHighlightColorHex = viewModel::setFocusHighlightColorHex,
        onSetUiFontScale = viewModel::setUiFontScale,
        onSetOverlayTransparency = viewModel::setOverlayTransparency,
        onSetSidebarOrderCsv = viewModel::setSidebarOrderCsv,
        onSetShowAllPlaylistsCategory = viewModel::setShowAllPlaylistsCategory,
        onSetShowFavoritesCategory = viewModel::setShowFavoritesCategory,
        onSetShowAllChannelsCategory = viewModel::setShowAllChannelsCategory,
        onSetGroupsSortMode = viewModel::setGroupsSortMode,
        onSetChannelsSortMode = viewModel::setChannelsSortMode,
        onSetChannelNameEditorEnabled = viewModel::setChannelNameEditorEnabled,
        onSetChannelPrefixesToRemove = viewModel::setChannelPrefixesToRemove,
        onSetChannelSuffixesToRemove = viewModel::setChannelSuffixesToRemove,
        onSetUpdateEpgOnPlaylistChange = viewModel::setUpdateEpgOnPlaylistChange,
        onSetRecentChannelsCount = viewModel::setRecentChannelsCount,
        onSetHistoryRetentionDays = viewModel::setHistoryRetentionDays,
        onSetHistoryMinWatchSeconds = viewModel::setHistoryMinWatchSeconds,
        onSetAudioPassthroughEnabled = viewModel::setAudioPassthroughEnabled,
        onSetExternalPlayerMode = viewModel::setExternalPlayerMode,
        onSetDvrFolderTreeUri = viewModel::setDvrFolderTreeUri,
        onSetDvrStartPaddingMinutes = viewModel::setDvrStartPaddingMinutes,
        onSetDvrEndPaddingMinutes = viewModel::setDvrEndPaddingMinutes,
        onSetRequirePinForSettings = viewModel::setRequirePinForSettings,
        onSetRequirePinForChannelOptions = viewModel::setRequirePinForChannelOptions,
        onToggleCustomGroupHidden = viewModel::toggleCustomGroupHidden,
        onToggleCustomGroupLocked = viewModel::toggleCustomGroupLocked,
        onDeleteCustomGroup = viewModel::deleteCustomGroup,
        onReorderCategory = viewModel::reorderCategory,
        onReorderCustomGroup = viewModel::reorderCustomGroup,
        onSetTvGuideKeyBinding = viewModel::setTvGuideKeyBinding,
        onResetTvGuideKeyBindings = viewModel::resetTvGuideKeyBindings,
        speedDiagnosticReport = speedDiagnosticReport,
        isRunningSpeedTest = isRunningSpeedTest,
        onRunSpeedDiagnostics = viewModel::runSpeedDiagnostics,
        onApplyRecommendedBuffer = viewModel::applyRecommendedBuffer,
        onBulkSetCategoriesHidden = viewModel::bulkSetCategoriesHidden,
        vtx1GeneratedCode = vtx1GeneratedCode,
        onGenerateVtx1SyncCode = { viewModel.generateVtx1SyncCode() },
        onImportVtx1SyncCode = viewModel::importVtx1SyncCode,
        onSetNonSeamlessAutoFrameRate = viewModel::setNonSeamlessAutoFrameRate,
        onSetAutoTuneReminders = viewModel::setAutoTuneReminders,
        onSetLowRamMode = viewModel::setLowRamMode,
        onSaveNasShareConfig = viewModel::saveNasShareConfig,
        onTestNasShareConnection = viewModel::testNasShareConnection,
        onUploadBackupToNasNow = viewModel::uploadBackupToNasNow,
        nasStatusText = nasStatusText,
        onExportDebugReport = viewModel::exportDebugReport,
        onShowStatus = viewModel::showStatus
    )
}
