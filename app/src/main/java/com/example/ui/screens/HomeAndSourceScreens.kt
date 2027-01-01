package com.example.ui.screens

import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ContentType
import com.example.data.model.DrmScheme
import com.example.data.model.EpgProgramEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.SyncProgress
import com.example.data.model.UserProfileEntity
import com.example.data.model.effectiveTitle
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.ChannelLogoResolver
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixWordmark
import com.example.ui.components.formatRatingBadge
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.VortixDestination
import java.util.Locale
import kotlinx.coroutines.delay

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

@Composable
fun HomeScreen(
    providers: List<ProviderEntity>,
    activeProfile: UserProfileEntity,
    continueWatching: List<StreamItemEntity>,
    watchlist: List<StreamItemEntity> = emptyList(),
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
    hasLoadedLibrary: Boolean = true,
    onAddSource: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onNavigate: (VortixDestination) -> Unit,
    onPlayStream: (StreamItemEntity) -> Unit,
    onOpenCinema: (StreamItemEntity) -> Unit,
    epgPrograms: List<EpgProgramEntity> = emptyList(),
    onJumpToChannelNumber: (Int) -> Unit = { num ->
        val target = liveChannels.firstOrNull { it.channelNumber == num }
            ?: liveChannels.getOrNull(num - 1)
        if (target != null) onPlayStream(target)
    }
) {
    val colors = LocalVortixColors.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.vortix_studio_backdrop) else null
    val shelfPad = if (isWideLayout) 24.dp else 16.dp
    // Sized cleanly with non-overlapping SpaceBetween Column so Hero Spotlight never collides with the top VORTIX header
    val heroHeight = if (isWideLayout) 300.dp else 310.dp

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
    LaunchedEffect(epgPrograms.isNotEmpty()) {
        if (epgPrograms.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(60_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val sportsSpotlight = remember(liveChannels, epgPrograms, nowMs / 60_000L) {
        buildSportsSpotlightEntries(
            liveChannels = liveChannels,
            epgPrograms = epgPrograms,
            nowMs = nowMs
        )
    }

    val featured = remember(continueWatching, vodItems, seriesItems, liveChannels) {
        continueWatching.firstOrNull()
            ?: vodItems.firstOrNull { it.backdropUrl.isNotBlank() || it.logoUrl.isNotBlank() }
            ?: seriesItems.firstOrNull { it.backdropUrl.isNotBlank() || it.logoUrl.isNotBlank() }
            ?: liveChannels.firstOrNull()
    }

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
        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
        // Full-Bleed Netflix-Style Cinema Hero
        item(key = "home_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = heroHeight)
            ) {
                // Never stretch a low-res Live TV channel logo across the 1920px hero backdrop
                val heroArtwork: Any = when {
                    featured == null -> R.drawable.vortix_studio_backdrop
                    featured.backdropUrl.isNotBlank() -> featured.backdropUrl
                    featured.contentType != ContentType.LIVE && featured.logoUrl.isNotBlank() -> featured.logoUrl
                    else -> R.drawable.vortix_studio_backdrop
                }

                AsyncImage(
                    model = heroArtwork,
                    contentDescription = featured?.title ?: "VortixTV",
                    placeholder = previewPainter,
                    error = painterResource(R.drawable.vortix_studio_backdrop),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )

                // Top + Left + Bottom Obsidian Vignettes
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to colors.canvasBackground.copy(alpha = 0.96f),
                                    0.46f to colors.canvasBackground.copy(alpha = 0.62f),
                                    1.0f to Color.Transparent
                                )
                            )
                        )
                )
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
                            VortixWordmark(markSize = 26.dp)
                            if (isWideLayout && providers.isNotEmpty()) {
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (activeProfile.isKidsMode) {
                                VortixStatusBadge(tr("and_kids_badge"), CatchUpSky)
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
                            VortixTvButton(
                                label = if (isWideLayout) tr("and_add_source") else tr("and_add_short"),
                                leadingIcon = Icons.Default.Add,
                                compact = true,
                                onClick = onAddSource,
                                modifier = Modifier.testTag("home_add_source_button")
                            )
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (featured.contentType == ContentType.LIVE) {
                                    VortixLiveDotBadge()
                                }
                                VortixDrmBadge(featured.drmScheme)
                                if (featured.year.isNotBlank()) {
                                    Text(featured.year, style = VortixMonoStyle, color = Color.White.copy(alpha = 0.85f))
                                }
                                val formattedHeroRating = formatRatingBadge(featured.rating)
                                if (formattedHeroRating.isNotEmpty()) {
                                    Text("★ $formattedHeroRating", style = VortixMonoStyle, color = RatingGold)
                                }
                                if (featured.categoryName.isNotBlank()) {
                                    Text(
                                        text = featured.categoryName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val resolvedFeaturedLogo = remember(featured.id, featured.customLogoUrl, featured.logoUrl) {
                                    ChannelLogoResolver.resolveLogoUrl(featured)
                                }
                                if (featured.contentType == ContentType.LIVE && resolvedFeaturedLogo.isNotBlank()) {
                                    VortixChannelLogoBox(
                                        logoUrl = resolvedFeaturedLogo,
                                        title = featured.title,
                                        fallbackIcon = Icons.Default.LiveTv,
                                        compact = true,
                                        modifier = Modifier
                                            .size(width = 62.dp, height = 40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Text(
                                    text = featured.effectiveTitle(),
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = if (isWideLayout) 30.sp else 26.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (featured.plot.isNotBlank()) {
                                Text(
                                    text = featured.plot,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                VortixTvButton(
                                    label = tr("help_play"),
                                    leadingIcon = Icons.Default.PlayArrow,
                                    primary = true,
                                    onClick = {
                                        if (featured.contentType == ContentType.SERIES) onOpenCinema(featured)
                                        else onPlayStream(featured)
                                    },
                                    modifier = Modifier.testTag("hero_play_button")
                                )

                                VortixTvButton(
                                    label = if (featured.contentType == ContentType.LIVE) tr("and_tv_guide") else tr("and_details"),
                                    leadingIcon = if (featured.contentType == ContentType.LIVE) Icons.Default.LiveTv else Icons.Default.Info,
                                    onClick = {
                                        if (featured.contentType == ContentType.VOD || featured.contentType == ContentType.SERIES) {
                                            onOpenCinema(featured)
                                        } else {
                                            onNavigate(VortixDestination.LIVE_EPG)
                                        }
                                    },
                                    modifier = Modifier.testTag("hero_secondary_button")
                                )
                            }
                        } else if (hasLoadedLibrary) {
                            // Clean First-Launch Hero (only shown once Room finishes loading with 0 sources)
                            VortixWordmark(markSize = 44.dp)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                VortixTvButton(
                                    label = tr("and_add_source"),
                                    leadingIcon = Icons.Default.Add,
                                    primary = true,
                                    onClick = onAddSource,
                                    modifier = Modifier.testTag("empty_add_source_button")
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

        // Continue Watching Row
        if (continueWatching.isNotEmpty()) {
            item(key = "home_continue_watching") {
                LandscapeShelfSection(
                    title = tr("vcat_continue_watching"),
                    items = continueWatching,
                    horizontalPad = shelfPad,
                    onClickItem = { item ->
                        if (item.contentType == ContentType.VOD || item.contentType == ContentType.SERIES) {
                            onOpenCinema(item)
                        } else {
                            onPlayStream(item)
                        }
                    }
                )
            }
        }

        // Live Sports & Events Spotlight Shelf
        if (sportsSpotlight.isNotEmpty()) {
            item(key = "home_sports_spotlight") {
                SportsSpotlightShelfSection(
                    entries = sportsSpotlight,
                    nowMs = nowMs,
                    horizontalPad = shelfPad,
                    isWideLayout = isWideLayout,
                    onSeeAll = { onNavigate(VortixDestination.LIVE_EPG) },
                    onClickChannel = onPlayStream
                )
            }
        }

        // My List / Watchlist Poster Shelf
        if (watchlist.isNotEmpty()) {
            item(key = "home_watchlist") {
                PosterShelfSection(
                    title = tr("and_my_list"),
                    items = watchlist.take(24),
                    horizontalPad = shelfPad,
                    onSeeAll = null,
                    onClickItem = { item ->
                        if (item.contentType == ContentType.VOD || item.contentType == ContentType.SERIES) {
                            onOpenCinema(item)
                        } else {
                            onPlayStream(item)
                        }
                    }
                )
            }
        }

        // Live Channels Row
        if (liveChannels.isNotEmpty()) {
            item(key = "home_live") {
                LandscapeShelfSection(
                    title = tr("mode_live"),
                    items = liveChannels.take(24),
                    horizontalPad = shelfPad,
                    onSeeAll = { onNavigate(VortixDestination.LIVE_EPG) },
                    onClickItem = onPlayStream
                )
            }
        }

        // Movies Poster Shelf
        if (vodItems.isNotEmpty()) {
            item(key = "home_movies") {
                PosterShelfSection(
                    title = tr("mode_vod"),
                    items = vodItems.take(24),
                    horizontalPad = shelfPad,
                    onSeeAll = { onNavigate(VortixDestination.MOVIES) },
                    onClickItem = onOpenCinema
                )
            }
        }

        // Series Poster Shelf
        if (seriesItems.isNotEmpty()) {
            item(key = "home_series") {
                PosterShelfSection(
                    title = tr("mode_series"),
                    items = seriesItems.take(24),
                    horizontalPad = shelfPad,
                    onSeeAll = { onNavigate(VortixDestination.SERIES) },
                    onClickItem = onOpenCinema
                )
            }
        }

        // DRM Channels Shelf (if present)
        if (drmChannels.isNotEmpty()) {
            item(key = "home_drm") {
                LandscapeShelfSection(
                    title = tr("and_protected_channels"),
                    items = drmChannels.take(20),
                    horizontalPad = shelfPad,
                    onClickItem = onPlayStream
                )
            }
        }

        // Favorites Shelf
        if (favorites.isNotEmpty()) {
            item(key = "home_favorites") {
                LandscapeShelfSection(
                    title = tr("vcat_favorites"),
                    items = favorites,
                    horizontalPad = shelfPad,
                    onClickItem = { item ->
                        if (item.contentType == ContentType.VOD || item.contentType == ContentType.SERIES) {
                            onOpenCinema(item)
                        } else {
                            onPlayStream(item)
                        }
                    }
                )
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.semantics { heading() }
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
        combined.contains("formula") || SPORT_TAG_F1_RE.containsMatchIn(combined) -> "FORMULA 1"
        SPORT_TAG_UFC_RE.containsMatchIn(combined) -> "UFC"
        SPORT_TAG_NBA_RE.containsMatchIn(combined) -> "NBA"
        SPORT_TAG_NFL_RE.containsMatchIn(combined) -> "NFL"
        combined.contains("champions") -> "CHAMPIONS"
        combined.contains("premier") -> "PREMIER"
        combined.contains("cricket") -> "CRICKET"
        combined.contains("tennis") -> "TENNIS"
        combined.contains("football") || combined.contains("soccer") -> "FOOTBALL"
        !currentProgram?.category.isNullOrBlank() ->
            currentProgram!!.category.trim().take(16).uppercase(Locale.US)
        channel.categoryName.isNotBlank() ->
            XmltvEpgParser.stripChannelNameForEpgLookup(channel.categoryName)
                .ifBlank { channel.categoryName }
                .trim()
                .take(16)
                .uppercase(Locale.US)
        else -> "SPORTS"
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
    onClickChannel: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    val cardWidth = if (isWideLayout) 248.dp else 220.dp
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(entries, key = { "sports_${it.channel.id}" }) { entry ->
                val channel = entry.channel
                val program = entry.currentProgram
                val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl, channel.backdropUrl) {
                    ChannelLogoResolver.resolveLogoUrl(channel).ifBlank { channel.backdropUrl }
                }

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
                            VortixChannelLogoBox(
                                logoUrl = resolvedLogo,
                                title = entry.cleanedTitle,
                                fallbackIcon = Icons.Default.LiveTv,
                                modifier = Modifier.fillMaxSize()
                            )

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
    onClickItem: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShelfHeaderRow(title = title, horizontalPad = horizontalPad, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items, key = { "${title}_${it.id}" }) { item ->
                VortixGlassCard(
                    onClick = { onClickItem(item) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .width(236.dp)
                        .testTag("shelf_item_${item.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(colors.canvasBackground)
                        ) {
                            if (item.contentType == ContentType.LIVE || item.contentType == ContentType.RADIO) {
                                val resolvedLogo = remember(item.id, item.customLogoUrl, item.logoUrl, item.backdropUrl) {
                                    ChannelLogoResolver.resolveLogoUrl(item).ifBlank { item.backdropUrl }
                                }
                                VortixChannelLogoBox(
                                    logoUrl = resolvedLogo,
                                    title = item.title,
                                    fallbackIcon = Icons.Default.LiveTv,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (item.backdropUrl.isNotBlank() || item.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = item.backdropUrl.ifBlank { item.logoUrl },
                                    contentDescription = item.title,
                                    error = painterResource(R.drawable.vortix_studio_backdrop),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(colors.glassSurfaceElevated, colors.canvasBackground)
                                            )
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Movie,
                                        contentDescription = null,
                                        tint = colors.textMuted.copy(alpha = 0.5f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            // Essential badges only (LIVE / DRM)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                if (item.contentType == ContentType.LIVE) VortixLiveDotBadge()
                                VortixDrmBadge(item.drmScheme)
                            }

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

                            if (item.durationMs > 0 && item.resumePositionMs > 0) {
                                LinearProgressIndicator(
                                    progress = { (item.resumePositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = item.effectiveTitle(),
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
    onClickItem: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShelfHeaderRow(title = title, horizontalPad = horizontalPad, onSeeAll = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items, key = { "${title}_${it.id}" }) { item ->
                VortixGlassCard(
                    onClick = { onClickItem(item) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .width(152.dp)
                        .testTag("poster_item_${item.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .background(colors.canvasBackground)
                        ) {
                            if (item.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = item.logoUrl,
                                    contentDescription = item.title,
                                    error = painterResource(R.drawable.vortix_studio_backdrop),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(colors.glassSurfaceElevated, colors.canvasBackground)
                                            )
                                        )
                                ) {
                                    Icon(Icons.Default.Movie, contentDescription = null, tint = colors.textMuted.copy(alpha = 0.5f), modifier = Modifier.size(36.dp))
                                }
                            }
                            if (item.drmScheme != DrmScheme.NONE) {
                                VortixDrmBadge(
                                    scheme = item.drmScheme,
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                )
                            }
                            if (item.isWatched) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.74f))
                                        .padding(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = tr("pill_watched"),
                                        tint = DrmEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Quick TV shortcuts row: Phone QR Setup + Open-Stream Lab
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
