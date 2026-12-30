package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
        if (q.isEmpty()) categories else categories.filter { it.name.lowercase().contains(q) }
    }

    val activeCatName = remember(selectedCategoryExtId, categories, title) {
        if (selectedCategoryExtId.isEmpty()) title
        else categories.firstOrNull { it.externalId == selectedCategoryExtId }?.name ?: title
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
                    overflow = TextOverflow.Ellipsis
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
                                        label = cat.name,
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
                                    label = cat.name,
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
    onDiscoverChip: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = LocalVortixColors.current
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_cinema_hero_1798483784778) else null
    val isFav = isFavoriteOverride ?: item.isFavorite

    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted()
    }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes.filter { it.seasonNumber == selectedSeason }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.canvasBackground)) {
        AsyncImage(
            model = item.backdropUrl.ifBlank { item.logoUrl.ifBlank { R.drawable.img_cinema_hero_1798483784778 } },
            contentDescription = item.title,
            placeholder = previewPainter,
            error = painterResource(R.drawable.img_cinema_hero_1798483784778),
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
            contentPadding = PaddingValues(24.dp),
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
                    Text(item.title, style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold))
                    if (item.plot.isNotBlank()) {
                        Text(item.plot, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        val isSeriesWithoutEpisodes = item.contentType == ContentType.SERIES && episodes.isEmpty()
                        VortixTvButton(
                            label = when {
                                isSeriesWithoutEpisodes -> if (isEnrichingMetadata) tr("and_loading_episodes") else tr("and_no_episodes")
                                item.contentType == ContentType.SERIES -> "${tr("help_play")} S${episodes.first().seasonNumber}E${episodes.first().episodeNumber}"
                                item.resumePositionMs > 5000L -> tr("resume_btn_continue")
                                else -> tr("help_play")
                            },
                            leadingIcon = Icons.Default.PlayArrow,
                            primary = true,
                            enabled = !isSeriesWithoutEpisodes,
                            onClick = {
                                if (item.contentType == ContentType.SERIES) {
                                    episodes.firstOrNull()?.let { ep -> onPlayEpisode(item, ep, episodes) }
                                } else {
                                    onPlayMovie(item)
                                }
                            },
                            modifier = Modifier.testTag("cinema_play_primary")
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

                        if (item.trailerUrl.isNotBlank()) {
                            VortixTvButton(
                                label = tr("qa_trailer"),
                                leadingIcon = Icons.Default.Theaters,
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.trailerUrl)))
                                    }
                                },
                                modifier = Modifier.testTag("cinema_watch_trailer")
                            )
                        }

                        VortixTvButton(
                            label = if (item.isInWatchlist) tr("and_in_my_list") else tr("and_my_list"),
                            leadingIcon = if (item.isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            onClick = { onToggleWatchlist(item) },
                            modifier = Modifier.testTag("cinema_watchlist_button")
                        )

                        VortixTvButton(
                            label = if (item.isWatched) tr("pill_watched") else tr("qa_mark_watched"),
                            leadingIcon = if (item.isWatched) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                            onClick = { onToggleWatched(item) },
                            modifier = Modifier.testTag("cinema_watched_button")
                        )

                        VortixTvButton(
                            label = if (isEnrichingMetadata) tr("and_enriching") else tr("and_refresh_artwork"),
                            leadingIcon = Icons.Default.Refresh,
                            enabled = !isEnrichingMetadata,
                            onClick = { onRefreshArtwork(item) },
                            modifier = Modifier.testTag("cinema_refresh_artwork_button")
                        )
                    }
                }
            }

            val discoveryTags = buildList {
                item.genres.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
                if (item.director.isNotBlank()) add(item.director)
                item.cast.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3).forEach { add(it) }
            }
            if (discoveryTags.isNotEmpty()) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        discoveryTags.forEach { chip ->
                            VortixPillChip(
                                label = chip,
                                selected = false,
                                onClick = { onDiscoverChip(chip) }
                            )
                        }
                    }
                }
            }

            if (item.contentType == ContentType.SERIES) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("osd_qa_episodes"), style = MaterialTheme.typography.titleLarge)
                        if (seasons.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(seasons) { seasonNum ->
                                    VortixPillChip(
                                        label = "${tr("vod_type_season")} $seasonNum",
                                        selected = selectedSeason == seasonNum,
                                        onClick = { selectedSeason = seasonNum }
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
                        Text(tr("vod_details_more_like_this"), style = MaterialTheme.typography.titleLarge)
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
    }
}
