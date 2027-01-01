package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CategoryEntity
import com.example.data.model.CinemaSortMode
import com.example.data.model.ContentType
import com.example.data.model.DownloadStatus
import com.example.data.model.EpisodeEntity
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.effectiveName
import com.example.data.remote.OnlineSubtitleClient
import com.example.i18n.localizedLabel
import com.example.i18n.tr
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.components.formatRatingBadge
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.net.URLEncoder
import java.util.Locale

@Composable
fun CinemaCatalogScreen(
    title: String,
    categories: List<CategoryEntity>,
    categoryCounts: Map<String, Int>,
    selectedCategoryExtId: String,
    items: List<StreamItemEntity>,
    providers: List<ProviderEntity> = emptyList(),
    selectedProviderFilter: Long = 0L,
    sortMode: CinemaSortMode = CinemaSortMode.DEFAULT,
    isHydratingCategory: Boolean,
    searchQuery: String,
    onSelectProviderFilter: (Long) -> Unit = {},
    onSelectSortMode: (CinemaSortMode) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSelectCategory: (CategoryEntity?) -> Unit,
    onOpenDetails: (StreamItemEntity) -> Unit,
    onAddSource: () -> Unit
) {
    val colors = LocalVortixColors.current
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotBlank()) }
    var showCategoriesPane by remember { mutableStateOf(true) }
    var categoryFilter by remember { mutableStateOf("") }
    var categoryFilterExpanded by remember { mutableStateOf(false) }

    val filteredCategories = remember(categories, categoryFilter) {
        val q = categoryFilter.trim().lowercase()
        if (q.isEmpty()) categories else categories.filter {
            it.effectiveName().lowercase().contains(q) || it.name.lowercase().contains(q)
        }
    }

    val activeCatName = remember(selectedCategoryExtId, categories, title) {
        if (selectedCategoryExtId.isEmpty()) title
        else categories.firstOrNull { it.externalId == selectedCategoryExtId }?.effectiveName() ?: title
    }

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 620

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isWideScreen && categories.isNotEmpty()) {
                val categoriesLabel = tr("categories")
                VortixTvButton(
                    label = if (showCategoriesPane) categoriesLabel else "$categoriesLabel ▸",
                    leadingIcon = Icons.AutoMirrored.Filled.List,
                    compact = true,
                    onClick = { showCategoriesPane = !showCategoriesPane }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = activeCatName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                if (items.isNotEmpty()) {
                    VortixStatusBadge("${items.size}", colors.accentGlow)
                }
                if (categories.size > 1) {
                    Text(tr("and_n_groups", "n" to categories.size), style = VortixMonoStyle, color = colors.textMuted)
                }
            }
            if (searchExpanded || searchQuery.isNotBlank()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("${tr("mode_search")} $title") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        VortixTvIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = tr("btn_clear"),
                            onClick = {
                                onSearchChange("")
                                searchExpanded = false
                            },
                            size = 32.dp,
                            iconSize = 16.dp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.width(230.dp).testTag("cinema_search_input")
                )
            } else {
                VortixTvButton(
                    label = tr("mode_search"),
                    leadingIcon = Icons.Default.Search,
                    compact = true,
                    onClick = { searchExpanded = true }
                )
            }
        }

        // Playlist Filter + Sort Controls Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (providers.size > 1) {
                item(key = "cinema_prov_all") {
                    VortixPillChip(
                        label = tr("and_all_playlists"),
                        selected = selectedProviderFilter == 0L,
                        compact = true,
                        onClick = { onSelectProviderFilter(0L) },
                        modifier = Modifier.testTag("cinema_provider_all")
                    )
                }
                items(providers, key = { "cinema_prov_${it.id}" }) { p ->
                    VortixPillChip(
                        label = p.name,
                        selected = selectedProviderFilter == p.id,
                        compact = true,
                        onClick = { onSelectProviderFilter(p.id) },
                        modifier = Modifier.testTag("cinema_provider_${p.id}")
                    )
                }
            }
            items(CinemaSortMode.entries, key = { "sort_${it.name}" }) { mode ->
                VortixPillChip(
                    label = mode.localizedLabel(),
                    selected = sortMode == mode,
                    compact = true,
                    leadingIcon = if (mode == CinemaSortMode.DEFAULT) Icons.AutoMirrored.Filled.Sort else null,
                    onClick = { onSelectSortMode(mode) },
                    modifier = Modifier.testTag("cinema_sort_${mode.name}")
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val useVerticalSidebar = maxWidth >= 620.dp && categories.isNotEmpty()

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (useVerticalSidebar && showCategoriesPane) {
                    VortixGlassPanel(
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(8.dp),
                        modifier = Modifier
                            .width(204.dp)
                            .fillMaxHeight()
                            .testTag("cinema_categories_sidebar")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (categories.size > 12) {
                                if (categoryFilterExpanded || categoryFilter.isNotEmpty()) {
                                    OutlinedTextField(
                                        value = categoryFilter,
                                        onValueChange = { categoryFilter = it },
                                        placeholder = { Text(tr("and_filter_groups_ph"), maxLines = 1) },
                                        singleLine = true,
                                        trailingIcon = {
                                            VortixTvIconButton(
                                                icon = Icons.Default.Close,
                                                contentDescription = tr("btn_clear"),
                                                onClick = {
                                                    categoryFilter = ""
                                                    categoryFilterExpanded = false
                                                },
                                                size = 28.dp,
                                                iconSize = 14.dp
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    VortixTvButton(
                                        label = tr("and_filter_groups_ph"),
                                        leadingIcon = Icons.Default.Search,
                                        compact = true,
                                        onClick = { categoryFilterExpanded = true },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            val allSectionLabel = when (title) {
                                tr("mode_vod") -> tr("vcat_all_movies")
                                tr("mode_series") -> tr("vcat_all_series")
                                else -> "${tr("scope_all")} $title"
                            }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                contentPadding = PaddingValues(bottom = 12.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                item(key = "cat_all_cinema") {
                                    CinemaCategoryRow(
                                        label = allSectionLabel,
                                        count = null,
                                        selected = selectedCategoryExtId.isEmpty(),
                                        isLocked = false,
                                        onClick = { onSelectCategory(null) }
                                    )
                                }
                                items(filteredCategories, key = { it.id }) { cat ->
                                    CinemaCategoryRow(
                                        label = cat.effectiveName(),
                                        count = categoryCounts[cat.externalId],
                                        selected = selectedCategoryExtId == cat.externalId,
                                        isLocked = cat.isLocked,
                                        onClick = { onSelectCategory(cat) }
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    if (!useVerticalSidebar && categories.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                VortixPillChip(
                                    label = tr("scope_all"),
                                    selected = selectedCategoryExtId.isEmpty(),
                                    compact = true,
                                    onClick = { onSelectCategory(null) }
                                )
                            }
                            items(categories.take(60), key = { it.id }) { cat ->
                                VortixPillChip(
                                    label = cat.effectiveName(),
                                    selected = selectedCategoryExtId == cat.externalId,
                                    compact = true,
                                    onClick = { onSelectCategory(cat) },
                                    leadingIcon = if (cat.isLocked) Icons.Default.Lock else null
                                )
                            }
                        }
                    }

                    if (isHydratingCategory && items.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = colors.accentGlow)
                                Text(tr("and_loading_name", "name" to activeCatName), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                            }
                        }
                    } else if (items.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (selectedProviderFilter > 0L) tr("and_no_items_in_playlist", "title" to title) else tr("and_no_items_section", "title" to title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textMuted
                                )
                                if (selectedProviderFilter > 0L) {
                                    VortixTvButton(
                                        label = tr("and_show_all_playlists"),
                                        primary = true,
                                        onClick = { onSelectProviderFilter(0L) }
                                    )
                                } else if (categories.isEmpty()) {
                                    VortixTvButton(
                                        label = tr("and_add_source"),
                                        leadingIcon = Icons.Default.Add,
                                        primary = true,
                                        onClick = onAddSource
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 148.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(top = 12.dp, start = 8.dp, end = 8.dp, bottom = 32.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            items(items, key = { it.id }) { item ->
                                VortixGlassCard(
                                    onClick = { onOpenDetails(item) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.testTag("cinema_card_${item.id}")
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
                                                    Icon(Icons.Default.Movie, contentDescription = null, tint = colors.textMuted.copy(alpha = 0.5f), modifier = Modifier.size(38.dp))
                                                }
                                            }
                                            VortixDrmBadge(
                                                scheme = item.drmScheme,
                                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                            )
                                            val formattedRating = formatRatingBadge(item.rating)
                                            if (formattedRating.isNotEmpty()) {
                                                Text(
                                                    text = "★ $formattedRating",
                                                    style = VortixMonoStyle,
                                                    color = RatingGold,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color.Black.copy(alpha = 0.72f))
                                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (item.isWatched || item.isInWatchlist) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    if (item.isInWatchlist) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(Color.Black.copy(alpha = 0.74f))
                                                                .padding(3.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Bookmark,
                                                                contentDescription = tr("and_in_my_list"),
                                                                tint = colors.accentGlow,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                    if (item.isWatched) {
                                                        Box(
                                                            modifier = Modifier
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
                                            }
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.year.isNotBlank()) {
                                                Text(
                                                    text = item.year,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaCategoryRow(
    label: String,
    count: Int?,
    selected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> Color.White
        selected -> colors.accent.copy(alpha = 0.28f)
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> Color.Black
        selected -> Color.White
        else -> colors.textMuted
    }
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(
                width = if (isFocused) 2.dp else if (selected) 1.dp else 0.dp,
                color = if (isFocused) Color.White else if (selected) colors.accent else Color.Transparent,
                shape = shape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp)
    ) {
        if (isLocked) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (count != null && count > 0) {
            Text(
                text = count.toString(),
                style = VortixMonoStyle,
                color = if (isFocused) Color.Black.copy(alpha = 0.72f) else colors.textMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinemaDetailsScreen(
    item: StreamItemEntity,
    episodes: List<EpisodeEntity>,
    downloads: List<OfflineDownloadEntity>,
    moreLikeThis: List<StreamItemEntity>,
    isEnrichingMetadata: Boolean = false,
    isFavoriteOverride: Boolean? = null,
    onBack: () -> Unit,
    onPlayMovie: (StreamItemEntity) -> Unit,
    onPlayEpisode: (StreamItemEntity, EpisodeEntity, List<EpisodeEntity>) -> Unit,
    onDownloadMovie: (StreamItemEntity) -> Unit,
    onDownloadEpisode: (StreamItemEntity, EpisodeEntity) -> Unit,
    onPlayOffline: (OfflineDownloadEntity) -> Unit,
    onToggleFavorite: (StreamItemEntity) -> Unit,
    onToggleWatchlist: (StreamItemEntity) -> Unit = {},
    onToggleWatched: (StreamItemEntity) -> Unit = {},
    onToggleEpisodeWatched: (EpisodeEntity) -> Unit = {},
    onRefreshArtwork: (StreamItemEntity) -> Unit = {},
    onSelectSimilar: (StreamItemEntity) -> Unit,
    onDiscoverChip: (String) -> Unit = {},
    onDiscoverQuery: (String) -> Unit = onDiscoverChip,
    onPlayMovieFromStart: (StreamItemEntity) -> Unit = { onPlayMovie(it.copy(resumePositionMs = 0L)) }
) {
    BackHandler(onBack = onBack)
    val colors = LocalVortixColors.current
    val context = LocalContext.current
    val isCompactPortrait = LocalConfiguration.current.screenWidthDp < 600
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.vortix_studio_backdrop) else null
    val isFav = isFavoriteOverride ?: item.isFavorite

    var showResumeDialog by remember(item.id) { mutableStateOf(false) }
    var embeddedTrailerTarget by remember(item.id) { mutableStateOf<Pair<String, String?>?>(null) }
    val isMovieCompleted = item.isWatched ||
        (item.durationMs > 0L && item.resumePositionMs >= (item.durationMs * 0.95f).toLong())
    val hasMeaningfulMovieResume = item.contentType == ContentType.VOD &&
        item.resumePositionMs > 30_000L &&
        !isMovieCompleted

    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted()
    }
    val seasonProgressMap = remember(episodes) {
        episodes.groupBy { it.seasonNumber }.mapValues { (_, eps) ->
            eps.count { it.isCompleted } to eps.size
        }
    }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }
    }

    val genreChips = remember(item.id, item.genres) {
        parseDiscoveryTokens(item.genres)
    }
    val directorChips = remember(item.id, item.director) {
        parseDiscoveryTokens(item.director)
    }
    val castChips = remember(item.id, item.cast) {
        parseDiscoveryTokens(item.cast, maxCount = 6)
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.canvasBackground)) {
        AsyncImage(
            model = item.backdropUrl.ifBlank { item.logoUrl.ifBlank { R.drawable.vortix_studio_backdrop } },
            contentDescription = item.title,
            placeholder = previewPainter,
            error = painterResource(R.drawable.vortix_studio_backdrop),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(360.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.42f), colors.canvasBackground)
                    )
                )
        )

        LazyColumn(
            contentPadding = PaddingValues(if (isCompactPortrait) 16.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize().safeDrawingPadding()
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VortixTvIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("and_back"),
                        onClick = onBack,
                        modifier = Modifier.testTag("cinema_details_back")
                    )
                    VortixTvIconButton(
                        icon = if (isFav) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = tr("help_favorite"),
                        tint = if (isFav) RatingGold else Color.White,
                        selected = isFav,
                        onClick = { onToggleFavorite(item) }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VortixDrmBadge(item.drmScheme)
                        if (item.year.isNotBlank()) Text(item.year, style = VortixMonoStyle, color = colors.textMuted)
                        val formattedDetailRating = formatRatingBadge(item.rating)
                        if (formattedDetailRating.isNotEmpty()) Text("★ $formattedDetailRating", style = VortixMonoStyle, color = RatingGold)
                    }
                    Text(
                        text = item.title,
                        style = if (isCompactPortrait) {
                            MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
                        } else {
                            MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold)
                        },
                        modifier = Modifier.semantics { heading() }
                    )
                    if (item.plot.isNotBlank()) {
                        Text(item.plot, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        val isSeriesWithoutEpisodes = item.contentType == ContentType.SERIES && episodes.isEmpty()
                        VortixTvButton(
                            label = when {
                                isSeriesWithoutEpisodes -> if (isEnrichingMetadata) tr("and_loading_episodes") else tr("and_no_episodes")
                                item.contentType == ContentType.SERIES -> "${tr("help_play")} S${episodes.first().seasonNumber}E${episodes.first().episodeNumber}"
                                hasMeaningfulMovieResume -> "${tr("resume_btn_continue")} • ${formatResumeTimestamp(item.resumePositionMs)}"
                                item.resumePositionMs > 5000L && !isMovieCompleted -> tr("resume_btn_continue")
                                else -> tr("help_play")
                            },
                            leadingIcon = Icons.Default.PlayArrow,
                            primary = true,
                            compact = isCompactPortrait,
                            enabled = !isSeriesWithoutEpisodes,
                            onClick = {
                                if (item.contentType == ContentType.SERIES) {
                                    episodes.firstOrNull()?.let { ep -> onPlayEpisode(item, ep, episodes) }
                                } else if (hasMeaningfulMovieResume) {
                                    showResumeDialog = true
                                } else {
                                    onPlayMovie(item)
                                }
                            },
                            modifier = Modifier.testTag("cinema_play_primary")
                        )

                        VortixTvButton(
                            label = "Watch Trailer",
                            leadingIcon = Icons.Rounded.OndemandVideo,
                            compact = isCompactPortrait,
                            onClick = {
                                val (webUrl, videoId) = buildTrailerLaunchTarget(item)
                                val launchedNative = tryLaunchNativeYoutubeApp(context, webUrl, videoId)
                                if (!launchedNative) {
                                    embeddedTrailerTarget = webUrl to videoId
                                }
                            },
                            modifier = Modifier.testTag("cinema_watch_trailer")
                        )

                        if (item.contentType == ContentType.VOD) {
                            val movieDl = downloads.firstOrNull { it.streamId == item.id && it.episodeId == 0L }
                            VortixTvButton(
                                label = when (movieDl?.status) {
                                    DownloadStatus.COMPLETED -> tr("and_play_offline")
                                    DownloadStatus.DOWNLOADING -> {
                                        val pct = if (movieDl.totalBytes > 0L) ((movieDl.bytesDownloaded * 100L) / movieDl.totalBytes).toInt() else 0
                                        tr("and_downloading_pct", "pct" to pct)
                                    }
                                    DownloadStatus.PAUSED -> tr("and_resume_download")
                                    else -> tr("and_download")
                                },
                                leadingIcon = if (movieDl?.status == DownloadStatus.COMPLETED) Icons.Default.DownloadDone else Icons.Default.Download,
                                compact = isCompactPortrait,
                                onClick = {
                                    if (movieDl != null && movieDl.status == DownloadStatus.COMPLETED) {
                                        onPlayOffline(movieDl)
                                    } else {
                                        onDownloadMovie(item)
                                    }
                                },
                                modifier = Modifier.testTag("cinema_download_movie_button")
                            )
                        }

                        VortixTvButton(
                            label = if (item.isInWatchlist) tr("and_in_my_list") else tr("and_my_list"),
                            leadingIcon = if (item.isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            compact = isCompactPortrait,
                            onClick = { onToggleWatchlist(item) },
                            modifier = Modifier.testTag("cinema_watchlist_button")
                        )

                        VortixTvButton(
                            label = if (item.isWatched) tr("pill_watched") else tr("qa_mark_watched"),
                            leadingIcon = if (item.isWatched) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                            compact = isCompactPortrait,
                            onClick = { onToggleWatched(item) },
                            modifier = Modifier.testTag("cinema_watched_button")
                        )

                        VortixTvButton(
                            label = if (isEnrichingMetadata) tr("and_enriching") else tr("and_refresh_artwork"),
                            leadingIcon = Icons.Default.Refresh,
                            compact = isCompactPortrait,
                            enabled = !isEnrichingMetadata,
                            onClick = { onRefreshArtwork(item) },
                            modifier = Modifier.testTag("cinema_refresh_artwork_button")
                        )
                    }
                }
            }

            if (genreChips.isNotEmpty() || directorChips.isNotEmpty() || castChips.isNotEmpty()) {
                item(key = "cinema_discovery_chips") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = colors.glassBorder)
                        if (genreChips.isNotEmpty()) {
                            DiscoveryChipGroup(
                                heading = tr("vod_details_genres"),
                                tokens = genreChips,
                                leadingIcon = null,
                                tagPrefix = "cinema_discover_genre",
                                onChipClick = onDiscoverQuery
                            )
                        }
                        if (directorChips.isNotEmpty()) {
                            DiscoveryChipGroup(
                                heading = tr("pill_director"),
                                tokens = directorChips,
                                leadingIcon = Icons.Default.Theaters,
                                tagPrefix = "cinema_discover_director",
                                onChipClick = onDiscoverQuery
                            )
                        }
                        if (castChips.isNotEmpty()) {
                            DiscoveryChipGroup(
                                heading = tr("pill_cast"),
                                tokens = castChips,
                                leadingIcon = Icons.Default.Person,
                                tagPrefix = "cinema_discover_cast",
                                onChipClick = onDiscoverQuery
                            )
                        }
                    }
                }
            }

            if (item.contentType == ContentType.SERIES) {
                item {
                    val (selCompleted, selTotal) = seasonProgressMap[selectedSeason] ?: (0 to 0)
                    val selComplete = selTotal > 0 && selCompleted >= selTotal
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr("osd_qa_episodes"),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (selTotal > 0) {
                                VortixStatusBadge(
                                    text = if (selComplete) "$selCompleted/$selTotal ✓" else "$selCompleted/$selTotal watched",
                                    tint = if (selComplete) DrmEmerald else colors.textMuted
                                )
                            }
                        }
                        if (seasons.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(seasons, key = { "season_$it" }) { seasonNum ->
                                    val (completedCount, totalCount) = seasonProgressMap[seasonNum] ?: (0 to 0)
                                    val isSeasonComplete = totalCount > 0 && completedCount >= totalCount
                                    val seasonBase = "${tr("vod_type_season")} $seasonNum"
                                    val seasonLabel = when {
                                        isSeasonComplete -> "$seasonBase ✓"
                                        totalCount > 0 -> "$seasonBase • $completedCount/$totalCount"
                                        else -> seasonBase
                                    }
                                    VortixPillChip(
                                        label = seasonLabel,
                                        selected = selectedSeason == seasonNum,
                                        onClick = { selectedSeason = seasonNum },
                                        modifier = Modifier.testTag("cinema_season_chip_$seasonNum")
                                    )
                                }
                            }
                        }
                    }
                }

                items(seasonEpisodes, key = { it.id }) { ep ->
                    val epDl = downloads.firstOrNull { it.streamId == item.id && it.episodeId == ep.id }
                    VortixGlassCard(
                        onClick = { onPlayEpisode(item, ep, episodes) },
                        modifier = Modifier.fillMaxWidth().testTag("episode_card_${ep.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "${tr("help_play")} ${tr("vod_type_episode", "n" to ep.episodeNumber)}",
                                tint = Color.White
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("E${ep.episodeNumber} • ${ep.title}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                if (ep.plot.isNotBlank()) {
                                    Text(ep.plot, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (ep.durationSec > 0) {
                                Text(tr("and_n_minutes", "n" to (ep.durationSec / 60)), style = VortixMonoStyle, color = colors.textMuted)
                            }
                            VortixTvIconButton(
                                icon = if (ep.isCompleted) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                                contentDescription = if (ep.isCompleted) tr("qa_mark_unwatched") else tr("qa_mark_watched"),
                                tint = if (ep.isCompleted) DrmEmerald else colors.textMuted,
                                onClick = { onToggleEpisodeWatched(ep) },
                                size = 36.dp,
                                iconSize = 18.dp,
                                modifier = Modifier.testTag("episode_watched_${ep.id}")
                            )
                            VortixTvIconButton(
                                icon = if (epDl?.status == DownloadStatus.COMPLETED) Icons.Default.DownloadDone else Icons.Default.Download,
                                contentDescription = if (epDl?.status == DownloadStatus.COMPLETED) tr("and_play_offline") else tr("and_download"),
                                tint = if (epDl?.status == DownloadStatus.COMPLETED) DrmEmerald else Color.White,
                                onClick = {
                                    if (epDl != null && epDl.status == DownloadStatus.COMPLETED) {
                                        onPlayOffline(epDl)
                                    } else {
                                        onDownloadEpisode(item, ep)
                                    }
                                },
                                size = 38.dp,
                                modifier = Modifier.testTag("episode_download_${ep.id}")
                            )
                        }
                    }
                }
            }

            if (moreLikeThis.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = tr("vod_details_more_like_this"),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(moreLikeThis, key = { "sim_${it.id}" }) { sim ->
                                VortixGlassCard(
                                    onClick = { onSelectSimilar(sim) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .width(148.dp)
                                        .testTag("similar_poster_${sim.id}")
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(2f / 3f)
                                                .background(colors.canvasBackground)
                                        ) {
                                            val simPoster = sim.logoUrl.ifBlank { sim.backdropUrl }
                                            if (simPoster.isNotBlank()) {
                                                AsyncImage(
                                                    model = simPoster,
                                                    contentDescription = sim.title,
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
                                                    Icon(
                                                        imageVector = Icons.Default.Movie,
                                                        contentDescription = null,
                                                        tint = colors.textMuted.copy(alpha = 0.5f),
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                }
                                            }
                                            VortixDrmBadge(
                                                scheme = sim.drmScheme,
                                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                            )
                                            val simRating = formatRatingBadge(sim.rating)
                                            if (simRating.isNotEmpty()) {
                                                Text(
                                                    text = "★ $simRating",
                                                    style = VortixMonoStyle,
                                                    color = RatingGold,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color.Black.copy(alpha = 0.72f))
                                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (sim.isWatched) {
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
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = sim.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (sim.year.isNotBlank()) {
                                                Text(
                                                    text = sim.year,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.textMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showResumeDialog) {
            MovieResumePromptDialog(
                item = item,
                onResume = {
                    showResumeDialog = false
                    onPlayMovie(item)
                },
                onStartFromBeginning = {
                    showResumeDialog = false
                    onPlayMovieFromStart(item)
                },
                onDismiss = { showResumeDialog = false }
            )
        }

        val trailerTarget = embeddedTrailerTarget
        if (trailerTarget != null) {
            YoutubeTrailerWebViewDialog(
                title = item.title,
                videoId = trailerTarget.second,
                fallbackSearchUrl = trailerTarget.first,
                onDismiss = { embeddedTrailerTarget = null }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YoutubeTrailerWebViewDialog(
    title: String,
    videoId: String?,
    fallbackSearchUrl: String,
    onDismiss: () -> Unit
) {
    val colors = LocalVortixColors.current
    val embedUrl = remember(videoId, fallbackSearchUrl) {
        if (!videoId.isNullOrBlank()) {
            "https://www.youtube.com/embed/$videoId?autoplay=1&rel=0&playsinline=1"
        } else {
            fallbackSearchUrl.replace("https://www.youtube.com/", "https://m.youtube.com/", ignoreCase = true)
        }
    }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun releaseWebView(target: WebView?) {
        val wv = target ?: return
        if (webViewRef === wv) {
            webViewRef = null
            runCatching {
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.onPause()
                wv.destroy()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseWebView(webViewRef)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06080D))
                .safeDrawingPadding()
                .testTag("youtube_trailer_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.glassSurfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                VortixTvIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr("and_back"),
                    onClick = onDismiss,
                    size = 38.dp,
                    modifier = Modifier.testTag("youtube_trailer_back")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "YouTube Trailer",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1
                    )
                }
                VortixTvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = tr("btn_close"),
                    onClick = onDismiss,
                    size = 38.dp,
                    modifier = Modifier.testTag("youtube_trailer_close")
                )
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        loadUrl(embedUrl)
                        webViewRef = this
                    }
                },
                onRelease = { wv ->
                    releaseWebView(wv)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoveryChipGroup(
    heading: String,
    tokens: List<String>,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    tagPrefix: String,
    onChipClick: (String) -> Unit
) {
    val colors = LocalVortixColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = heading.uppercase(Locale.US),
            style = VortixMonoStyle.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            ),
            color = colors.textMuted,
            modifier = Modifier.semantics { heading() }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tokens.forEach { token ->
                VortixPillChip(
                    label = token,
                    selected = false,
                    compact = true,
                    leadingIcon = leadingIcon,
                    onClick = { onChipClick(token) },
                    modifier = Modifier.testTag("${tagPrefix}_$token")
                )
            }
        }
    }
}

@Composable
private fun MovieResumePromptDialog(
    item: StreamItemEntity,
    onResume: () -> Unit,
    onStartFromBeginning: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVortixColors.current
    val resumeFocusRequester = remember { FocusRequester() }
    val formattedResume = remember(item.resumePositionMs) {
        formatResumeTimestamp(item.resumePositionMs)
    }
    val formattedDuration = remember(item.durationMs) {
        if (item.durationMs > 0L) formatResumeTimestamp(item.durationMs) else ""
    }
    val progressFraction = if (item.durationMs > 0L) {
        (item.resumePositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0.02f, 0.99f)
    } else 0f

    LaunchedEffect(Unit) {
        runCatching { resumeFocusRequester.requestFocus() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(16.dp),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(0.90f)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(16.dp))
            .testTag("cinema_resume_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tr("resume_eyebrow"),
                    style = VortixMonoStyle.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = colors.accentGlow
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${tr("resume_stopped_at")} $formattedResume",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted
                    )
                    if (formattedDuration.isNotEmpty()) {
                        Text(
                            text = formattedDuration,
                            style = VortixMonoStyle,
                            color = colors.textMuted
                        )
                    }
                }
                if (progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = colors.accent,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                VortixTvButton(
                    label = "${tr("resume_btn_from")} $formattedResume",
                    leadingIcon = Icons.Default.PlayArrow,
                    primary = true,
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(resumeFocusRequester)
                        .testTag("cinema_resume_confirm")
                )
                VortixTvButton(
                    label = tr("resume_btn_restart"),
                    leadingIcon = Icons.Default.Replay,
                    onClick = onStartFromBeginning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cinema_resume_restart")
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            VortixTvButton(
                label = tr("btn_cancel"),
                compact = true,
                onClick = onDismiss,
                modifier = Modifier.testTag("cinema_resume_cancel")
            )
        }
    )
}

private val YOUTUBE_RAW_ID_RE = Regex("^[A-Za-z0-9_-]{11}$")
private val YOUTUBE_EXTRACT_ID_RE = Regex(
    """(?:youtube\.com/(?:watch\?(?:.*&)?v=|embed/|shorts/|v/)|youtu\.be/)([A-Za-z0-9_-]{11})""",
    RegexOption.IGNORE_CASE
)

internal fun buildTrailerLaunchTarget(item: StreamItemEntity): Pair<String, String?> {
    val raw = item.trailerUrl.trim()
    val isPlaceholder = raw.isEmpty() ||
        raw.equals("null", ignoreCase = true) ||
        raw.equals("n/a", ignoreCase = true) ||
        raw.equals("none", ignoreCase = true) ||
        raw == "0"

    if (!isPlaceholder) {
        if (YOUTUBE_RAW_ID_RE.matches(raw)) {
            return "https://www.youtube.com/watch?v=$raw" to raw
        }
        if (raw.startsWith("vnd.youtube:", ignoreCase = true)) {
            val id = raw.substringAfter("vnd.youtube:", "").substringBefore('?').substringBefore('&').trim()
            val webUrl = if (id.isNotEmpty()) "https://www.youtube.com/watch?v=$id" else raw
            return webUrl to id.takeIf { it.isNotEmpty() }
        }
        val normalized = when {
            raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true) -> raw
            raw.startsWith("www.youtube.com/", ignoreCase = true) ||
                raw.startsWith("youtube.com/", ignoreCase = true) ||
                raw.startsWith("youtu.be/", ignoreCase = true) ||
                raw.startsWith("m.youtube.com/", ignoreCase = true) -> "https://$raw"
            else -> ""
        }
        if (normalized.isNotEmpty()) {
            val videoId = YOUTUBE_EXTRACT_ID_RE.find(normalized)?.groupValues?.getOrNull(1)
            return normalized to videoId
        }
    }

    val cleanTitle = OnlineSubtitleClient.cleanMediaTitleForSearch(item.title)
        .ifBlank { item.title.trim() }
    val yearPart = item.year.trim().take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty()
    val query = listOf(cleanTitle, yearPart, "official trailer")
        .filter { it.isNotBlank() }
        .joinToString(" ")
    val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }
        .getOrDefault(query.replace(" ", "+"))
    return "https://www.youtube.com/results?search_query=$encoded" to null
}

private fun tryLaunchNativeYoutubeApp(context: Context, webUrl: String, videoId: String?): Boolean {
    val isYoutubeHost = webUrl.contains("youtube.com", ignoreCase = true) ||
        webUrl.contains("youtu.be", ignoreCase = true)
    val extraFlags = if (context !is Activity) Intent.FLAG_ACTIVITY_NEW_TASK else 0
    val pm = context.packageManager

    fun tryPackage(uriString: String, packageName: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                setPackage(packageName)
                if (extraFlags != 0) addFlags(extraFlags)
            }
            if (intent.resolveActivity(pm) == null) return@runCatching false
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    val watchUrl = if (videoId != null) "https://www.youtube.com/watch?v=$videoId" else webUrl
    if (videoId != null || isYoutubeHost) {
        if (tryPackage(watchUrl, "com.google.android.youtube.tv")) return true
        if (tryPackage(watchUrl, "com.google.android.youtube")) return true
    }
    return false
}

private fun parseDiscoveryTokens(raw: String, maxCount: Int = Int.MAX_VALUE): List<String> {
    if (raw.isBlank()) return emptyList()
    val seen = LinkedHashSet<String>()
    val out = ArrayList<String>()
    raw.split(',', '/', '|', ';').forEach { part ->
        val cleaned = part.trim()
        if (cleaned.isNotEmpty() &&
            !cleaned.equals("n/a", ignoreCase = true) &&
            !cleaned.equals("null", ignoreCase = true) &&
            !cleaned.equals("none", ignoreCase = true) &&
            seen.add(cleaned.lowercase(Locale.US))
        ) {
            out.add(cleaned)
            if (out.size >= maxCount) return out
        }
    }
    return out
}

private fun formatResumeTimestamp(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
