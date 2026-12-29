package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.SyncProgress
import com.example.data.model.UserProfileEntity
import com.example.data.remote.ChannelLogoResolver
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.formatRatingBadge
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.VortixDestination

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
    onOpenCinema: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_cinema_hero_1798483784778) else null
    val shelfPad = if (isWideLayout) 24.dp else 16.dp
    // Sized cleanly with non-overlapping SpaceBetween Column so Hero Spotlight never collides with the top VORTIX header
    val heroHeight = if (isWideLayout) 300.dp else 310.dp

    val featured = remember(continueWatching, vodItems, seriesItems, liveChannels) {
        continueWatching.firstOrNull()
            ?: vodItems.firstOrNull { it.backdropUrl.isNotBlank() || it.logoUrl.isNotBlank() }
            ?: seriesItems.firstOrNull { it.backdropUrl.isNotBlank() || it.logoUrl.isNotBlank() }
            ?: liveChannels.firstOrNull()
    }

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
                    featured == null -> R.drawable.img_cinema_hero_1798483784778
                    featured.backdropUrl.isNotBlank() -> featured.backdropUrl
                    featured.contentType != ContentType.LIVE && featured.logoUrl.isNotBlank() -> featured.logoUrl
                    else -> R.drawable.img_cinema_hero_1798483784778
                }

                AsyncImage(
                    model = heroArtwork,
                    contentDescription = featured?.title ?: "VortixTV",
                    placeholder = previewPainter,
                    error = painterResource(R.drawable.img_cinema_hero_1798483784778),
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
                            Text(
                                text = "VORTIX",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 2.6.sp
                                ),
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            if (isWideLayout && providers.isNotEmpty()) {
                                val totalLive = maxOf(totalLiveCount, liveChannels.size)
                                val totalVod = maxOf(totalVodCount, vodItems.size) + maxOf(totalSeriesCount, seriesItems.size)
                                val summary = buildString {
                                    if (totalLive > 0) append("$totalLive Live")
                                    if (totalVod > 0) {
                                        if (isNotEmpty()) append(" • ")
                                        append("$totalVod Cinema")
                                    }
                                }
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
                                VortixStatusBadge("KIDS", CatchUpSky)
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
                                label = if (isWideLayout) "Add Source" else "Add",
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
                                    text = featured.title,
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
                                    label = "Play",
                                    leadingIcon = Icons.Default.PlayArrow,
                                    primary = true,
                                    onClick = {
                                        if (featured.contentType == ContentType.SERIES) onOpenCinema(featured)
                                        else onPlayStream(featured)
                                    },
                                    modifier = Modifier.testTag("hero_play_button")
                                )

                                VortixTvButton(
                                    label = if (featured.contentType == ContentType.LIVE) "TV Guide" else "Details",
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
                            Text(
                                text = "VortixTV",
                                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                VortixTvButton(
                                    label = "Add Source",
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
                            label = "Series",
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.Tv,
                            onClick = { onNavigate(VortixDestination.SERIES) },
                            modifier = Modifier.testTag("phone_quick_series")
                        )
                    }
                    item(key = "quick_multiview") {
                        VortixPillChip(
                            label = "Multi-View",
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.GridView,
                            onClick = { onNavigate(VortixDestination.MULTIVIEW) },
                            modifier = Modifier.testTag("phone_quick_multiview")
                        )
                    }
                    item(key = "quick_dvr") {
                        VortixPillChip(
                            label = "DVR",
                            selected = false,
                            compact = true,
                            leadingIcon = Icons.Default.FiberManualRecord,
                            onClick = { onNavigate(VortixDestination.DVR_CATCHUP) },
                            modifier = Modifier.testTag("phone_quick_dvr")
                        )
                    }
                    item(key = "quick_radio") {
                        VortixPillChip(
                            label = "Radio",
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
                    title = "Continue Watching",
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

        // My List / Watchlist Poster Shelf
        if (watchlist.isNotEmpty()) {
            item(key = "home_watchlist") {
                PosterShelfSection(
                    title = "My List",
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
                    title = "Live TV",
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
                    title = "Movies",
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
                    title = "Series",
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
                    title = "Protected Channels",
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
                    title = "Favorites",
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
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        if (onSeeAll != null) {
            VortixTvButton(
                label = "See All",
                compact = true,
                onClick = onSeeAll
            )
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
                                    error = painterResource(R.drawable.img_cinema_hero_1798483784778),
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
                                    contentDescription = "Favorite",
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
                                text = item.title,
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
                                    error = painterResource(R.drawable.img_cinema_hero_1798483784778),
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
                                        contentDescription = "Watched",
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
    var filePickerError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            localUri = uri
            filePickerError = null
            if (url.isBlank()) url = uri.toString()
            if (name.isBlank()) name = "Local Playlist"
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
                    text = "Add Source",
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
                        label = "Setup via Phone (QR)",
                        leadingIcon = Icons.Default.QrCode2,
                        compact = true,
                        onClick = onOpenQrSetup,
                        modifier = Modifier.weight(1f).testTag("source_open_qr_button")
                    )
                    VortixTvButton(
                        label = "Open-Stream Demo",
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
                        label = { Text("Name") },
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
                                    ProviderType.M3U -> "Playlist URL"
                                    ProviderType.XTREAM -> "Server URL"
                                    ProviderType.STALKER -> "Portal URL"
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
                                    label = { Text("EPG URL (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                VortixTvButton(
                                    label = if (localUri != null) "File Picked" else "Local File",
                                    leadingIcon = Icons.Default.FolderOpen,
                                    compact = true,
                                    onClick = {
                                        filePickerError = null
                                        runCatching { filePicker.launch(arrayOf("*/*")) }
                                            .onFailure {
                                                filePickerError = "No file picker available on this device. Use Phone QR Setup or enter a URL."
                                            }
                                    },
                                    modifier = Modifier.testTag("pick_local_m3u_button")
                                )
                            }
                            if (filePickerError != null) {
                                Text(
                                    text = filePickerError!!,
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
                                label = { Text("Username") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("xtream_user_input")
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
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
                                label = { Text("MAC Address") },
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
                label = "Connect",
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
                label = "Cancel",
                compact = true,
                onClick = onDismiss
            )
        }
    )
}
