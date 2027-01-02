package com.example.ui.screens

import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ContentType
import com.example.data.model.EpgProgramEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.SyncProgress
import com.example.data.model.UserProfileEntity
import com.example.data.model.effectiveTitle
import com.example.data.parser.XmltvEpgParser
import com.example.i18n.tr
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.components.VortixWordmark
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.VortixDestination
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private fun homeKeyCodeToDigitChar(keyCode: Int): Char? = when (keyCode) {
    KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> '0'
    KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> '1'
    KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> '2'
    KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> '3'
    KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> '4'
    KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> '5'
    KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> '6'
    KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> '7'
    KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> '8'
    KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> '9'
    else -> null
}

// TV's default pivot scrolls even a fully visible Play button toward the top,
// cutting the header off on entry. Only scroll when focus leaves the viewport.
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CinemaFeed(
    isTelevision: Boolean,
    modifier: Modifier = Modifier.fillMaxSize(),
    padding: PaddingValues = PaddingValues(bottom = 28.dp),
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    val spec = if (isTelevision) remember { object : BringIntoViewSpec {} } else LocalBringIntoViewSpec.current
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
        LazyColumn(
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = modifier,
            content = content
        )
    }
}

@Composable
fun HomeScreen(
    providers: List<ProviderEntity>,
    activeProfile: UserProfileEntity,
    continueWatching: List<StreamItemEntity>,
    watchlist: List<StreamItemEntity> = emptyList(),
    history: List<StreamItemEntity> = emptyList(),
    layoutCsv: String = "",
    onLayoutChange: (String) -> Unit = {},
    onEnrich: (StreamItemEntity) -> Unit = {},
    onRepairPoster: (StreamItemEntity) -> Unit = {},
    favorites: List<StreamItemEntity>,
    drmChannels: List<StreamItemEntity>,
    liveChannels: List<StreamItemEntity>,
    vodItems: List<StreamItemEntity>,
    seriesItems: List<StreamItemEntity>,
    totalLiveCount: Int = liveChannels.size,
    totalVodCount: Int = vodItems.size,
    totalSeriesCount: Int = seriesItems.size,
    syncProgress: SyncProgress,
    isWideLayout: Boolean,
    isTelevision: Boolean = false,
    hasLoadedLibrary: Boolean = true,
    sourceDialogOpen: Boolean = false,
    onAddSource: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onNavigate: (VortixDestination) -> Unit,
    onPlayStream: (StreamItemEntity) -> Unit,
    onOpenCinema: (StreamItemEntity) -> Unit,
    epgPrograms: List<EpgProgramEntity> = emptyList(),
    use24HourClock: Boolean = true,
    epgOffsetMinutes: Int = 0,
    showChannelNumbers: Boolean = true,
    onJumpToChannelNumber: (Int) -> Unit = { num ->
        val target = liveChannels.firstOrNull { it.channelNumber == num }
            ?: liveChannels.getOrNull(num - 1)
        if (target != null) onPlayStream(target)
    }
) {
    val colors = LocalVortixColors.current
    val shelfPad = if (isWideLayout) 24.dp else 16.dp
    // Sized cleanly with non-overlapping SpaceBetween Column so Hero Spotlight never collides with the top VORTIX header
    val heroHeight = if (isWideLayout) 312.dp else 320.dp

    val primaryFocus = remember { FocusRequester() }
    val inputMode = LocalInputModeManager.current
    var needsInitialFocus by remember { mutableStateOf(isTelevision) }
    var numericBuffer by remember { mutableStateOf("") }
    fun commitNumericJump() {
        val num = numericBuffer.toIntOrNull()
        numericBuffer = ""
        if (num != null && num > 0) {
            onJumpToChannelNumber(num)
        }
    }
    LaunchedEffect(numericBuffer) {
        if (numericBuffer.isEmpty()) return@LaunchedEffect
        delay(1_800L)
        commitNumericJump()
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val clock = remember(use24HourClock) {
        SimpleDateFormat(if (use24HourClock) "HH:mm" else "h:mm a", Locale.getDefault())
    }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(60_000L - nowMs % 60_000L)
        }
    }

    val layout = remember(layoutCsv) { HomeLayout.decode(layoutCsv) }
    var editing by remember { mutableStateOf(false) }
    val editFocus = remember { FocusRequester() }
    var restoreEditorFocus by remember { mutableStateOf(false) }
    if (editing) {
        HomeEditor(layout, {
            editing = false
            restoreEditorFocus = true
        }) { csv ->
            onLayoutChange(csv)
            editing = false
            restoreEditorFocus = true
        }
    }
    val recent = remember(history) { history.filter { it.contentType == ContentType.LIVE }.take(12) }
    val inProgress = remember(continueWatching) {
        continueWatching.filter { (it.contentType == ContentType.VOD || it.contentType == ContentType.SERIES) &&
            !it.finished() && it.resumePositionMs > 5000L }
    }
    val discover by produceState(Discoveries(), vodItems, seriesItems, history, favorites, colors.lowRamMode) {
        val limit = if (colors.lowRamMode) 120 else 600
        value = withContext(Dispatchers.Default) {
            discoveries(vodItems.asSequence().take(limit) + seriesItems.asSequence().take(limit), history, favorites)
        }
    }
    val sportsSpotlight by produceState(emptyList<SportsSpotlightEntry>(), liveChannels, epgPrograms,
        nowMs / 60_000L, layout.hidden) {
        value = if (HomeRow.SPORTS in layout.hidden) emptyList() else withContext(Dispatchers.Default) {
            buildSportsSpotlightEntries(liveChannels, epgPrograms, nowMs)
        }
    }
    val featured = inProgress.firstOrNull() ?: recent.firstOrNull()
        ?: vodItems.firstOrNull { !it.finished() } ?: seriesItems.firstOrNull() ?: liveChannels.firstOrNull()
        ?: vodItems.firstOrNull() ?: favorites.firstOrNull()
    val offset = ((featured?.epgOffsetMinutes ?: 0) + epgOffsetMinutes) * 60_000L
    val liveProgram by produceState<EpgProgramEntity?>(null, featured, epgPrograms, nowMs / 60_000L, offset) {
        value = if (featured?.contentType == ContentType.LIVE) {
            withContext(Dispatchers.Default) {
                val id = featured.customEpgChannelId.ifBlank { featured.epgChannelId }
                val shifted = nowMs - offset
                epgPrograms.firstOrNull { id.isNotBlank() && it.epgChannelId == id && shifted in it.startTimeMs until it.endTimeMs }
            }
        } else null
    }
    LaunchedEffect(featured?.id) {
        if (featured != null && featured.contentType in listOf(ContentType.VOD, ContentType.SERIES) &&
            (featured.backdropUrl.isBlank() || featured.plot.isBlank())) onEnrich(featured)
    }
    PreloadPosters(vodItems.take(4) + seriesItems.take(2), colors.lowRamMode)
    // Counts, sources and shelves arrive through separate Room queries. Avoid
    // briefly showing onboarding or consuming focus before the first row arrives.
    var settledEmpty by remember { mutableStateOf(false) }
    LaunchedEffect(hasLoadedLibrary, featured == null, providers.size, syncProgress.isSyncing) {
        settledEmpty = false
        if (hasLoadedLibrary && featured == null && !syncProgress.isSyncing) {
            delay(750)
            settledEmpty = true
        }
    }
    val loading = featured == null && !settledEmpty

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                val code = native.keyCode
                val digit = homeKeyCodeToDigitChar(code)
                if (native.action == KeyEvent.ACTION_UP) {
                    return@onPreviewKeyEvent digit != null && numericBuffer.isNotEmpty()
                }
                if (native.action != KeyEvent.ACTION_DOWN || native.repeatCount > 0) {
                    return@onPreviewKeyEvent false
                }
                if (digit != null) {
                    if (numericBuffer.length < 5) {
                        numericBuffer += digit
                    }
                    return@onPreviewKeyEvent true
                }
                if (numericBuffer.isNotEmpty()) {
                    when (code) {
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER,
                        KeyEvent.KEYCODE_DPAD_CENTER -> {
                            commitNumericJump()
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_DEL -> {
                            numericBuffer = numericBuffer.dropLast(1)
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.KEYCODE_BACK -> {
                            numericBuffer = ""
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                false
            }
    ) {
        CinemaFeed(isTelevision) {
        // Full-Bleed Netflix-Style Cinema Hero
        item(key = "home_hero") {
            // Wait for a real action to be in the lazy layout. The avatar is composed first.
            val ready = featured != null || !loading
            LaunchedEffect(isTelevision, ready, featured != null, sourceDialogOpen) {
                if (sourceDialogOpen) {
                    needsInitialFocus = isTelevision
                    return@LaunchedEffect
                }
                if (!ready) return@LaunchedEffect
                // After using the pointer or IME to add a source, Android TV can stay
                // in touch mode. Enter D-pad mode before asking the hero for focus.
                if (needsInitialFocus && inputMode.inputMode == InputMode.Touch) {
                    inputMode.requestInputMode(InputMode.Keyboard)
                }
                androidx.compose.runtime.withFrameNanos { }
                if (needsInitialFocus) {
                    if (!primaryFocus.requestFocus()) {
                        androidx.compose.runtime.withFrameNanos { }
                        if (!primaryFocus.requestFocus()) return@LaunchedEffect
                    }
                    if (featured != null) needsInitialFocus = false
                }
                com.example.data.util.ExperienceMetrics.homeReady()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = heroHeight)
            ) {
                // Cache the artwork and gradients separately from focus animations on TV.
                val artwork = if (isTelevision && !colors.lowRamMode) Modifier.graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                } else Modifier
                Box(Modifier.matchParentSize().then(artwork)) {
                    CinemaArtwork(featured, Modifier.matchParentSize(), hero = true, showNumbers = showChannelNumbers)
                    Box(Modifier.matchParentSize().background(artworkShade(colors.canvasBackground)))
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to colors.canvasBackground.copy(alpha = 0.58f),
                                        0.32f to Color.Transparent,
                                        0.68f to colors.canvasBackground.copy(alpha = 0.50f),
                                        1.0f to colors.canvasBackground
                                    )
                                )
                            )
                    )
                }

                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = heroHeight)
                ) {
                    // Compact Top Header overlaid on Hero (no duplicate nav links on TV since sidebar handles navigation)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = shelfPad, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isTelevision) {
                                Text(clock.format(Date(nowMs)), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                    color = Color.White)
                                Text(remember(nowMs) {
                                    val locale = Locale.getDefault()
                                    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEMMMd")
                                    SimpleDateFormat(pattern, locale).format(Date(nowMs))
                                }, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.8f))
                            } else {
                                VortixWordmark(markSize = 26.dp)
                            }
                            if (isWideLayout && !isTelevision && providers.isNotEmpty()) {
                                val totalLive = maxOf(totalLiveCount, liveChannels.size)
                                val totalVod = maxOf(totalVodCount, vodItems.size) + maxOf(totalSeriesCount, seriesItems.size)
                                val livePart = if (totalLive > 0) tr("and_n_live", "n" to totalLive) else ""
                                val cinemaPart = if (totalVod > 0) tr("and_n_cinema", "n" to totalVod) else ""
                                val summary = listOf(livePart, cinemaPart).filter { it.isNotEmpty() }.joinToString(" • ")
                                if (summary.isNotEmpty()) {
                                    VortixStatusBadge(summary, colors.accentGlow)
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (activeProfile.isKidsMode) {
                                VortixStatusBadge(tr("and_kids_badge"), CatchUpSky)
                            }
                            if (providers.isNotEmpty()) {
                                LaunchedEffect(restoreEditorFocus) {
                                    if (restoreEditorFocus && isTelevision) {
                                        androidx.compose.runtime.withFrameNanos { }
                                        editFocus.requestFocus()
                                        restoreEditorFocus = false
                                    }
                                }
                                VortixTvIconButton(
                                    icon = Icons.Default.Tune, contentDescription = tr("and_edit"),
                                    onClick = { editing = true }, size = 40.dp,
                                    modifier = Modifier.focusRequester(editFocus).testTag("home_edit")
                                )
                            }
                            var isProfileFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isProfileFocused) 2.5.dp else 1.dp,
                                        color = if (isProfileFocused) Color.White else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    )
                                    .onFocusChanged { isProfileFocused = it.isFocused }
                                    .clickable(onClick = onOpenProfileSwitcher)
                                    .testTag("home_profile_button")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeProfile.avatarColorHex))
                                ) {
                                    Text(
                                        text = activeProfile.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            if (providers.isNotEmpty() || loading) {
                                VortixTvButton(
                                    label = if (isWideLayout) tr("and_add_source") else tr("and_add_short"),
                                    leadingIcon = Icons.Default.Add, compact = true, onClick = onAddSource,
                                    modifier = Modifier.testTag("home_add_source_button")
                                )
                            }
                        }
                    }

                    // Hero Foreground Spotlight
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth(if (isWideLayout) 0.64f else 0.94f)
                            .padding(start = shelfPad, end = shelfPad, top = 8.dp, bottom = 14.dp)
                    ) {
                        if (featured != null) {
                            val live = featured.contentType == ContentType.LIVE
                            val program = liveProgram
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (live) VortixLiveDotBadge()
                                VortixDrmBadge(featured.drmScheme)
                                if (featured.year.isNotBlank()) {
                                    Text(featured.year, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                }
                                LibraryRating(featured.rating)
                                val identity = when {
                                    live && program != null -> featured.effectiveTitle()
                                    else -> featured.categoryName
                                }
                                if (identity.isNotBlank()) {
                                    Text(identity, style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = program?.title?.takeIf { it.isNotBlank() } ?: featured.libraryTitle(),
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = if (isWideLayout) 38.sp else 26.sp,
                                        lineHeight = if (isWideLayout) 43.sp else 32.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (program != null) {
                                ProgramTiming(program, nowMs, offset, clock, Modifier.fillMaxWidth(0.88f))
                            } else {
                                if (featured.plot.isNotBlank()) {
                                    Text(featured.plot, style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White.copy(alpha = 0.86f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                if (!live && featured.resumePositionMs > 5000L && !featured.finished() && featured.durationMs > 0) {
                                    Row(Modifier.fillMaxWidth(0.88f), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        ViewingProgress(watchedFraction(featured.resumePositionMs, featured.durationMs), Modifier.weight(1f))
                                        Text(formatResumeTimestamp(featured.resumePositionMs) + " / " + formatResumeTimestamp(featured.durationMs),
                                            style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                VortixTvButton(
                                    label = when {
                                        live -> tr("help_watch")
                                        featured.contentType == ContentType.SERIES -> tr("and_details")
                                        featured.resumePositionMs > 5000L && !featured.finished() -> tr("resume_btn_continue")
                                        else -> tr("help_play")
                                    },
                                    leadingIcon = if (featured.contentType == ContentType.SERIES) Icons.Default.Info else Icons.Default.PlayArrow,
                                    primary = true,
                                    onClick = {
                                        if (featured.contentType == ContentType.SERIES) onOpenCinema(featured)
                                        else onPlayStream(featured)
                                    },
                                    modifier = Modifier.focusRequester(primaryFocus).testTag("hero_play_button")
                                )

                                VortixTvButton(
                                    label = when (featured.contentType) {
                                        ContentType.SERIES -> tr("mode_series")
                                        ContentType.VOD -> tr("and_details")
                                        else -> tr("and_tv_guide")
                                    },
                                    leadingIcon = if (featured.contentType == ContentType.VOD) Icons.Default.Info else Icons.Default.LiveTv,
                                    onClick = {
                                        when (featured.contentType) {
                                            ContentType.SERIES -> onNavigate(VortixDestination.SERIES)
                                            ContentType.VOD -> onOpenCinema(featured)
                                            else -> onNavigate(VortixDestination.LIVE_EPG)
                                        }
                                    },
                                    modifier = Modifier.testTag("hero_secondary_button")
                                )
                            }
                        } else if (loading) {
                            for (fraction in listOf(0.27f, 0.78f, 0.52f, 0.36f)) {
                                Spacer(Modifier.fillMaxWidth(fraction).height(if (fraction == 0.78f) 36.dp else 16.dp)
                                    .background(colors.glassSurfaceElevated, RoundedCornerShape(6.dp)))
                            }
                        } else {
                            if (isTelevision) VortixWordmark(markSize = 44.dp)
                            Text(tr("and_no_playlists_connected"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text("M3U   ·   Xtream Codes   ·   Stalker", color = colors.textMuted, style = MaterialTheme.typography.bodyLarge)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                VortixTvButton(
                                    label = tr("and_add_source"),
                                    leadingIcon = Icons.Default.Add,
                                    primary = true,
                                    onClick = onAddSource,
                                    modifier = Modifier.focusRequester(primaryFocus).testTag("empty_add_source_button")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Phone Quick-Access Strip for destinations outside the 5 bottom tabs
        if (!isWideLayout) {
            item(key = "home_phone_quick") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = shelfPad, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "quick_series") {
                        VortixPillChip(
                            label = tr("mode_series"),
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.Tv,
                            onClick = { onNavigate(VortixDestination.SERIES) },
                            modifier = Modifier.testTag("phone_quick_series")
                        )
                    }
                    item(key = "quick_multiview") {
                        VortixPillChip(
                            label = tr("qa_multiview"),
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.GridView,
                            onClick = { onNavigate(VortixDestination.MULTIVIEW) },
                            modifier = Modifier.testTag("phone_quick_multiview")
                        )
                    }
                    item(key = "quick_dvr") {
                        VortixPillChip(
                            label = tr("and_nav_dvr_short"),
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.FiberManualRecord,
                            onClick = { onNavigate(VortixDestination.DVR_CATCHUP) },
                            modifier = Modifier.testTag("phone_quick_dvr")
                        )
                    }
                    item(key = "quick_radio") {
                        VortixPillChip(
                            label = tr("and_nav_radio"),
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.Radio,
                            onClick = { onNavigate(VortixDestination.RADIO) },
                            modifier = Modifier.testTag("phone_quick_radio")
                        )
                    }
                }
            }
        }

        // Sync Progress Indicator (only shown while syncing)
        if (syncProgress.isSyncing) {
            item(key = "home_sync_progress") {
                VortixGlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = shelfPad)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(syncProgress.stage, style = MaterialTheme.typography.titleSmall)
                            Text("${(syncProgress.progress * 100).toInt()}%", style = VortixMonoStyle, color = colors.accentGlow)
                        }
                        LinearProgressIndicator(
                            progress = { syncProgress.progress.coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        if (!loading) for (row in layout.order) {
            if (row in layout.hidden) continue
            if (row == HomeRow.GENRES) {
                discover.genres.forEach { (genre, catalog) ->
                    item(key = "genre_$genre") {
                        PosterShelfSection(genre, catalog, shelfPad, null, onOpenCinema, onRepairPoster)
                    }
                }
                continue
            }
            val shelf = when (row) {
                HomeRow.CONTINUE -> inProgress
                HomeRow.RECENT -> recent
                HomeRow.HISTORY -> history
                HomeRow.FAVORITES -> favorites
                HomeRow.PICKS -> discover.picks
                HomeRow.SPORTS -> sportsSpotlight.map { it.channel }
                HomeRow.LIST -> watchlist
                HomeRow.LIVE -> liveChannels
                HomeRow.MOVIES -> vodItems
                HomeRow.SERIES -> seriesItems
                HomeRow.DRM -> drmChannels
                HomeRow.GENRES -> emptyList()
            }
            if (shelf.isEmpty()) continue
            item(key = "home_${row.name}") {
                val destination = when (row) {
                    HomeRow.LIVE, HomeRow.SPORTS -> VortixDestination.LIVE_EPG
                    HomeRow.MOVIES -> VortixDestination.MOVIES
                    HomeRow.SERIES -> VortixDestination.SERIES
                    else -> null
                }
                val seeAll: (() -> Unit)? = destination?.let { { onNavigate(it) } }
                val open: (StreamItemEntity) -> Unit = {
                    if (it.contentType == ContentType.VOD || it.contentType == ContentType.SERIES) onOpenCinema(it)
                    else onPlayStream(it)
                }
                when (row) {
                    HomeRow.SPORTS -> SportsSpotlightShelfSection(sportsSpotlight, nowMs, shelfPad,
                        isWideLayout, { onNavigate(VortixDestination.LIVE_EPG) }, onPlayStream, showChannelNumbers)
                    HomeRow.MOVIES, HomeRow.SERIES, HomeRow.PICKS, HomeRow.LIST ->
                        PosterShelfSection(tr(row.label), shelf.take(24), shelfPad, seeAll, open, onRepairPoster)
                    else -> LandscapeShelfSection(tr(row.label), if (destination == null) shelf else shelf.take(24),
                        shelfPad, seeAll, open, showChannelNumbers)
                }
            }
        }
        }

        if (numericBuffer.isNotEmpty()) {
            val matchedChannel = remember(numericBuffer, liveChannels) {
                val num = numericBuffer.toIntOrNull()
                if (num == null || num <= 0) null
                else liveChannels.firstOrNull { it.channelNumber == num }
                    ?: liveChannels.getOrNull(num - 1)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 14.dp, end = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xEB0A0E17))
                    .border(1.5.dp, colors.accentGlow.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("home_channel_number_osd")
            ) {
                Text(
                    text = "# $numericBuffer",
                    style = VortixMonoStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                if (matchedChannel != null) {
                    Text(
                        text = matchedChannel.effectiveTitle(),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfHeaderRow(
    title: String,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onSeeAll: (() -> Unit)? = null
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        if (onSeeAll != null) {
            VortixTvButton(
                label = tr("and_see_all"),
                compact = true,
                onClick = onSeeAll
            )
        }
    }
}

private data class SportsSpotlightEntry(
    val channel: StreamItemEntity,
    val cleanedTitle: String,
    val sportTag: String,
    val currentProgram: EpgProgramEntity?,
    val tier: Int
)

private val SPORTS_SUBSTRING_TERMS = listOf(
    "sports",
    "espn",
    "bein",
    "sky sports",
    "dazn",
    "eurosport",
    "star sports",
    "premier",
    "champions",
    "formula",
    "cricket",
    "football",
    "soccer",
    "tennis"
)

private val SPORTS_WORD_REGEX = Regex(
    """(?:\bsport\b|\btsn\d*\b|\bten\s|\bf1\b|\bufc\b|\bnba\b|\bnfl\b|\bvs\.?\s)""",
    RegexOption.IGNORE_CASE
)
private val SPORT_TAG_F1_RE = Regex("""\bf1\b""")
private val SPORT_TAG_UFC_RE = Regex("""\bufc\b""")
private val SPORT_TAG_NBA_RE = Regex("""\bnba\b""")
private val SPORT_TAG_NFL_RE = Regex("""\bnfl\b""")

private fun matchesSportsKeyword(text: String?): Boolean {
    if (text.isNullOrBlank()) return false
    val lower = text.lowercase(Locale.US)
    if (SPORTS_SUBSTRING_TERMS.any { lower.contains(it) }) return true
    return SPORTS_WORD_REGEX.containsMatchIn(lower)
}

private fun deriveSportSpotlightTag(
    channel: StreamItemEntity,
    currentProgram: EpgProgramEntity?
): String {
    val combined = listOfNotNull(
        currentProgram?.title,
        currentProgram?.category,
        channel.title,
        channel.categoryName
    ).joinToString(" ").lowercase(Locale.US)

    return when {
        combined.contains("formula") || SPORT_TAG_F1_RE.containsMatchIn(combined) -> "Formula 1"
        SPORT_TAG_UFC_RE.containsMatchIn(combined) -> "UFC"
        SPORT_TAG_NBA_RE.containsMatchIn(combined) -> "NBA"
        SPORT_TAG_NFL_RE.containsMatchIn(combined) -> "NFL"
        combined.contains("champions") -> "Champions"
        combined.contains("premier") -> "Premier"
        combined.contains("cricket") -> "Cricket"
        combined.contains("tennis") -> "Tennis"
        combined.contains("football") || combined.contains("soccer") -> "Football"
        !currentProgram?.category.isNullOrBlank() ->
            currentProgram.category.trim().take(16)
        channel.categoryName.isNotBlank() ->
            XmltvEpgParser.stripChannelNameForEpgLookup(channel.categoryName)
                .ifBlank { channel.categoryName }
                .trim()
                .take(16)
        else -> "Sports"
    }
}

private fun buildSportsSpotlightEntries(
    liveChannels: List<StreamItemEntity>,
    epgPrograms: List<EpgProgramEntity>,
    nowMs: Long
): List<SportsSpotlightEntry> {
    if (liveChannels.isEmpty()) return emptyList()

    val airingByChannel = if (epgPrograms.isNotEmpty()) {
        epgPrograms
            .filter { it.startTimeMs <= nowMs && it.endTimeMs > nowMs }
            .groupBy { it.epgChannelId }
    } else {
        emptyMap()
    }
    val runtimeAliases = if (airingByChannel.isNotEmpty()) {
        XmltvEpgParser.buildRuntimeAliasMap(airingByChannel, emptyMap())
    } else {
        emptyMap()
    }

    val seenChannelIds = HashSet<Long>(32)
    val matched = ArrayList<SportsSpotlightEntry>(24)

    for (channel in liveChannels) {
        if (channel.contentType != ContentType.LIVE || channel.isHidden) continue
        if (!seenChannelIds.add(channel.id)) continue

        val currentProgram = if (airingByChannel.isNotEmpty()) {
            XmltvEpgParser.resolveChannelPrograms(channel, airingByChannel, runtimeAliases).firstOrNull()
        } else {
            null
        }

        val epgMatches = currentProgram != null && (
            matchesSportsKeyword(currentProgram.title) ||
                matchesSportsKeyword(currentProgram.category)
            )
        val channelMatches = matchesSportsKeyword(channel.title) ||
            matchesSportsKeyword(channel.categoryName)

        if (!epgMatches && !channelMatches) continue

        val tier = when {
            epgMatches -> 0
            currentProgram != null -> 1
            else -> 2
        }
        val cleanedTitle = if (channel.customTitle.isNotBlank()) {
            channel.effectiveTitle()
        } else {
            XmltvEpgParser.stripChannelNameForEpgLookup(channel.title)
                .ifBlank { channel.title }
        }

        matched.add(
            SportsSpotlightEntry(
                channel = channel,
                cleanedTitle = cleanedTitle,
                sportTag = deriveSportSpotlightTag(channel, currentProgram),
                currentProgram = currentProgram,
                tier = tier
            )
        )
    }

    if (matched.isEmpty()) return emptyList()
    return matched.sortedBy { it.tier }.take(12)
}

@Composable
private fun SportsSpotlightShelfSection(
    entries: List<SportsSpotlightEntry>,
    nowMs: Long,
    horizontalPad: androidx.compose.ui.unit.Dp,
    isWideLayout: Boolean = true,
    onSeeAll: () -> Unit,
    onClickChannel: (StreamItemEntity) -> Unit,
    showChannelNumbers: Boolean
) {
    val colors = LocalVortixColors.current
    val cardWidth = if (isWideLayout) 208.dp else 192.dp
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("home_sports_spotlight_shelf")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(LiveRed)
                )
                Text(
                    text = tr("home_sports_shelf_title"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.semantics { heading() }
                )
                VortixStatusBadge(
                    text = "${entries.size} ${tr("home_sports_live_now")}",
                    tint = LiveRed
                )
            }
            VortixTvButton(
                label = tr("and_see_all"),
                compact = true,
                onClick = onSeeAll
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(entries, key = { "sports_${it.channel.id}" }) { entry ->
                val channel = entry.channel
                val program = entry.currentProgram
                VortixGlassCard(
                    onClick = { onClickChannel(channel) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .width(cardWidth)
                        .testTag("sports_spotlight_${channel.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(colors.canvasBackground)
                        ) {
                            SignalArtwork(channel, Modifier.fillMaxSize(), showNumbers = showChannelNumbers)

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                VortixLiveDotBadge()
                                VortixDrmBadge(channel.drmScheme)
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .widthIn(max = 116.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xD90A0E17))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = entry.sportTag,
                                    style = VortixMonoStyle.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (program != null && program.endTimeMs > program.startTimeMs) {
                                val pct = ((nowMs - program.startTimeMs).toFloat() /
                                    (program.endTimeMs - program.startTimeMs).toFloat()).coerceIn(0.03f, 1f)
                                LinearProgressIndicator(
                                    progress = { pct },
                                    color = colors.accent,
                                    trackColor = Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(colors.glassBorder)
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = entry.cleanedTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (program != null) {
                                val minsLeft = ((program.endTimeMs - nowMs).coerceAtLeast(0L) / 60_000L).toInt()
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = program.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accentGlow.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (minsLeft > 0) {
                                        Text(
                                            text = tr("home_sports_min_left", "n" to minsLeft),
                                            style = VortixMonoStyle.copy(fontSize = 10.sp),
                                            color = colors.textMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = channel.categoryName.ifBlank { tr("home_sports_live_broadcast") },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeShelfSection(
    title: String,
    items: List<StreamItemEntity>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onSeeAll: (() -> Unit)? = null,
    onClickItem: (StreamItemEntity) -> Unit,
    showChannelNumbers: Boolean
) {
    val colors = LocalVortixColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShelfHeaderRow(title = title, horizontalPad = horizontalPad, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items, key = { "${title}_${it.id}" }) { item ->
                VortixGlassCard(
                    onClick = { onClickItem(item) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .width(206.dp)
                        .testTag("shelf_item_${item.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(colors.canvasBackground)
                        ) {
                            CinemaArtwork(item, Modifier.fillMaxSize(), showNumbers = showChannelNumbers)

                            VortixDrmBadge(item.drmScheme, Modifier.align(Alignment.TopStart).padding(8.dp))

                            if (item.isFavorite) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = tr("help_favorite"),
                                    tint = RatingGold,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(16.dp)
                                )
                            }

                            if (item.contentType != ContentType.LIVE && item.durationMs > 0 && item.resumePositionMs > 0) {
                                ViewingProgress(watchedFraction(item.resumePositionMs, item.durationMs),
                                    Modifier.align(Alignment.BottomCenter).fillMaxWidth())
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = item.libraryTitle(),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.categoryName.isNotBlank()) {
                                Text(
                                    text = item.categoryName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterShelfSection(
    title: String,
    items: List<StreamItemEntity>,
    horizontalPad: androidx.compose.ui.unit.Dp,
    onSeeAll: (() -> Unit)?,
    onClickItem: (StreamItemEntity) -> Unit,
    onRepairPoster: (StreamItemEntity) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ShelfHeaderRow(title = title, horizontalPad = horizontalPad, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items, key = { "${title}_${it.id}" }) { item ->
                LibraryPoster(item, Modifier.width(148.dp).testTag("poster_item_" + item.id),
                    onMissing = onRepairPoster, onClick = { onClickItem(item) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSourceDialog(
    onDismiss: () -> Unit,
    onOpenQrSetup: () -> Unit,
    onLoadDemo: () -> Unit = {},
    onSubmit: (
        name: String,
        type: ProviderType,
        url: String,
        username: String,
        password: String,
        mac: String,
        stbModel: StbModel,
        epgUrl: String,
        localUri: Uri?
    ) -> Unit
) {
    var selectedType by remember { mutableStateOf(ProviderType.M3U) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("00:1A:79:") }
    var stbModel by remember { mutableStateOf(StbModel.MAG254) }
    var epgUrl by remember { mutableStateOf("") }
    var localUri by remember { mutableStateOf<Uri?>(null) }
    var showFilePickerError by remember { mutableStateOf(false) }
    val localPlaylistDefaultName = tr("and_local_playlist")

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            localUri = uri
            showFilePickerError = false
            if (url.isBlank()) url = uri.toString()
            if (name.isBlank()) name = localPlaylistDefaultName
        }
    }

    val canSubmit = when (selectedType) {
        ProviderType.M3U -> url.isNotBlank() || localUri != null
        ProviderType.XTREAM -> url.isNotBlank() && username.isNotBlank() && password.isNotBlank()
        ProviderType.STALKER -> url.isNotBlank() && mac.isNotBlank()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth(0.92f),
        containerColor = LocalVortixColors.current.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr("and_add_source"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(end = 8.dp)
                )
                ProviderType.entries.forEach { type ->
                    VortixPillChip(
                        label = when (type) {
                            ProviderType.M3U -> "M3U"
                            ProviderType.XTREAM -> "Xtream"
                            ProviderType.STALKER -> "Stalker"
                        },
                        selected = selectedType == type,
                        compact = true,
                        onClick = { selectedType = type },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .testTag("source_type_${type.name}")
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Quick TV shortcuts row: Phone QR Setup + Open-Stream Lab
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VortixTvButton(
                        label = tr("and_setup_phone_qr"),
                        leadingIcon = Icons.Default.QrCode2,
                        compact = true,
                        onClick = onOpenQrSetup,
                        modifier = Modifier.weight(1f).testTag("source_open_qr_button")
                    )
                    VortixTvButton(
                        label = tr("and_open_stream_demo"),
                        leadingIcon = Icons.Default.Science,
                        compact = true,
                        onClick = onLoadDemo,
                        modifier = Modifier.weight(1f).testTag("source_load_demo_button")
                    )
                }

                // Side-by-side Name & URL so the entire form fits on 540dp 1080p TV without vertical clipping
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(tr("and_source_name")) },
                        singleLine = true,
                        modifier = Modifier.weight(0.42f).testTag("source_name_input")
                    )

                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            localUri = null
                        },
                        label = {
                            Text(
                                when (selectedType) {
                                    ProviderType.M3U -> tr("and_playlist_url_short")
                                    ProviderType.XTREAM -> tr("and_server_url_short")
                                    ProviderType.STALKER -> tr("and_portal_url_short")
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(0.58f).testTag("source_url_input")
                    )
                }

                when (selectedType) {
                    ProviderType.M3U -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = epgUrl,
                                    onValueChange = { epgUrl = it },
                                    label = { Text(tr("and_epg_url_opt")) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                VortixTvButton(
                                    label = if (localUri != null) tr("and_file_picked") else tr("and_local_file"),
                                    leadingIcon = Icons.Default.FolderOpen,
                                    compact = true,
                                    onClick = {
                                        showFilePickerError = false
                                        runCatching { filePicker.launch(arrayOf("*/*")) }
                                            .onFailure {
                                                showFilePickerError = true
                                            }
                                    },
                                    modifier = Modifier.testTag("pick_local_m3u_button")
                                )
                            }
                            if (showFilePickerError) {
                                Text(
                                    text = tr("and_no_file_picker"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFF5252)
                                )
                            }
                        }
                    }

                    ProviderType.XTREAM -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text(tr("username")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("xtream_user_input")
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text(tr("password")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.weight(1f).testTag("xtream_pass_input")
                            )
                        }
                    }

                    ProviderType.STALKER -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = mac,
                                onValueChange = { mac = it },
                                label = { Text(tr("and_mac_address")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("stalker_mac_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StbModel.entries.forEach { model ->
                                    VortixPillChip(
                                        label = model.label,
                                        selected = stbModel == model,
                                        compact = true,
                                        onClick = { stbModel = model }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(
                label = tr("and_connect"),
                primary = true,
                compact = true,
                enabled = canSubmit,
                onClick = {
                    onSubmit(name, selectedType, url, username, password, mac, stbModel, epgUrl, localUri)
                },
                modifier = Modifier.testTag("source_submit_button")
            )
        },
        dismissButton = {
            VortixTvButton(
                label = tr("btn_cancel"),
                compact = true,
                onClick = onDismiss
            )
        }
    )
}
