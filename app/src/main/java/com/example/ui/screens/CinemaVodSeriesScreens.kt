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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.components.VortixPillChip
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
    onRepairPoster: ((StreamItemEntity) -> Unit)? = null,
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

    val stacked = LocalConfiguration.current.screenWidthDp < 800
    val searchFocus = remember { FocusRequester() }
    val filters: @Composable () -> Unit = {
        if (isWideScreen && categories.isNotEmpty()) {
            VortixTvButton(
                label = tr("categories"), leadingIcon = Icons.AutoMirrored.Filled.List, compact = true,
                onClick = { showCategoriesPane = !showCategoriesPane },
                modifier = Modifier.testTag("cinema_categories_toggle")
            )
        }
        if (providers.size > 1) {
            PlaylistMenu(providers, selectedProviderFilter, onSelectProviderFilter, "cinema_provider")
        }
        LibraryMenu(
            title = tr("qa_sort"), icon = Icons.AutoMirrored.Filled.Sort,
            options = CinemaSortMode.entries, selectedIndex = sortMode.ordinal,
            labelOf = { it.localizedLabel() }, tag = "cinema_sort",
            optionTag = { "cinema_sort_" + it.name }, onSelect = onSelectSortMode,
            modifier = Modifier.widthIn(max = 156.dp)
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (showCategoriesPane && isWideScreen) title else activeCatName,
                    style = MaterialTheme.typography.headlineLarge, color = Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() }
                )
                if (items.isNotEmpty()) {
                    Text(items.size.toString(), style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                }
            }
            if (!stacked) filters()
            VortixTvIconButton(
                icon = Icons.Default.Search, contentDescription = tr("mode_search"),
                selected = searchExpanded || searchQuery.isNotBlank(),
                onClick = {
                    if (searchExpanded || searchQuery.isNotBlank()) {
                        onSearchChange("")
                        searchExpanded = false
                    } else searchExpanded = true
                },
                modifier = Modifier.testTag("cinema_search_button")
            )
        }
        if (stacked) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                filters()
            }
        }
        if (searchExpanded || searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = searchQuery, onValueChange = onSearchChange,
                placeholder = { Text(tr("mode_search") + " " + title) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    VortixTvIconButton(
                        icon = Icons.Default.Close, contentDescription = tr("btn_clear"),
                        onClick = { onSearchChange(""); searchExpanded = false },
                        size = 36.dp, iconSize = 18.dp
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).testTag("cinema_search_input")
            )
            LaunchedEffect(searchExpanded) { if (searchExpanded) searchFocus.requestFocus() }
        }
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val useVerticalSidebar = maxWidth >= 620.dp && categories.isNotEmpty()

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (useVerticalSidebar && showCategoriesPane) {
                    Box(Modifier.width(184.dp).fillMaxHeight().testTag("cinema_categories_sidebar")) {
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            columns = GridCells.Adaptive(minSize = 136.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(top = 4.dp, start = 8.dp, end = 8.dp, bottom = 32.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            items(items, key = { it.id }) { item ->
                                LibraryPoster(
                                    item, Modifier.testTag("cinema_card_" + item.id), onMissing = onRepairPoster,
                                    onClick = { onOpenDetails(item) }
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
        isFocused -> colors.focusedBorder
        selected -> colors.glassSurfaceElevated
        else -> Color.Transparent
    }
    val fg = when {
        isFocused -> settingsFocusedFg(colors.focusedBorder)
        selected -> colors.accentGlow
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
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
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
                color = if (isFocused) fg else colors.textMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinemaDetailsScreen(
    titleLogo: String = "",
    isTelevision: Boolean = false,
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
    val facts = remember(item.id) { PlaybackFactsCache.forItem(item) }
    val playFocus = remember { FocusRequester() }
    val suggested = remember(episodes) { nextEpisode(episodes) }
    var logoReady by remember(titleLogo) { mutableStateOf(false) }
    val isFav = isFavoriteOverride ?: item.isFavorite

    var showResumeDialog by remember(item.id) { mutableStateOf(false) }
    var embeddedTrailerTarget by remember(item.id) { mutableStateOf<Pair<String, String?>?>(null) }
    val isMovieCompleted = item.finished()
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
    var selectedSeason by remember(item.id, seasons) { mutableIntStateOf(suggested?.seasonNumber ?: 1) }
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
        val artworkHeight = if (isCompactPortrait) 355.dp else 445.dp
        CinemaArtwork(item, Modifier.fillMaxWidth().height(artworkHeight), hero = true)
        Box(Modifier.fillMaxWidth().height(artworkHeight)
            .background(artworkShade(colors.canvasBackground))
            .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f),
                0.45f to Color.Transparent, 1f to colors.canvasBackground)))

        CinemaFeed(
            isTelevision,
            padding = PaddingValues(if (isCompactPortrait) 16.dp else 24.dp),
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VortixDrmBadge(item.drmScheme)
                        if (item.year.isNotBlank()) Text(item.year, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        if (item.durationMs >= 60_000 && item.contentType == ContentType.VOD) {
                            Text(tr("and_n_minutes", "n" to (item.durationMs / 60_000)), color = colors.textMuted)
                        }
                        LibraryRating(item.rating)
                    }
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (!logoReady) Text(
                            text = item.libraryTitle(),
                            style = if (isCompactPortrait) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(if (isCompactPortrait) 1f else 0.72f).semantics { heading() }
                        )
                        if (titleLogo.isNotBlank()) AsyncImage(
                            model = titleLogo, contentDescription = item.title, contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart, onSuccess = { logoReady = true }, onError = { logoReady = false },
                            modifier = Modifier.widthIn(max = 320.dp).height(if (isCompactPortrait) 58.dp else 78.dp)
                        )
                    }
                    if (facts != null) {
                        val details = listOf(facts.video, facts.hdr, facts.audio)
                            .filter { it.isNotBlank() && it != "—" } +
                            if (facts.subtitles > 0) listOf(tr("tracks_tab_sub") + " " + facts.subtitles) else emptyList()
                        if (details.isNotEmpty()) Text(details.joinToString("   ·   "), color = colors.textMuted)
                    }
                    if (item.plot.isNotBlank()) {
                        Text(item.plot, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.86f),
                            maxLines = if (isCompactPortrait) 5 else 3, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(if (isCompactPortrait) 1f else 0.68f))
                    }
                    if (suggested != null && item.contentType == ContentType.SERIES) {
                        Text("${tr("and_up_next")}   S${suggested.seasonNumber} E${suggested.episodeNumber}   ${suggested.displayName()}",
                            color = colors.accentGlow, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 8.dp else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        val isSeriesWithoutEpisodes = item.contentType == ContentType.SERIES && episodes.isEmpty()
                        LaunchedEffect(item.id, isSeriesWithoutEpisodes) {
                            if (isTelevision && !isSeriesWithoutEpisodes) playFocus.requestFocus()
                        }
                        VortixTvButton(
                            label = when {
                                isSeriesWithoutEpisodes -> if (isEnrichingMetadata) tr("and_loading_episodes") else tr("and_no_episodes")
                                item.contentType == ContentType.SERIES && suggested != null ->
                                    "${tr(if (suggested.resumePositionMs > 0 && !suggested.isCompleted) "pill_resume" else "help_play")} S${suggested.seasonNumber}E${suggested.episodeNumber}"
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
                                    suggested?.let { ep -> onPlayEpisode(item, if (ep.isCompleted) ep.copy(resumePositionMs = 0L) else ep, episodes) }
                                } else if (isMovieCompleted) {
                                    onPlayMovieFromStart(item)
                                } else if (hasMeaningfulMovieResume) {
                                    showResumeDialog = true
                                } else {
                                    onPlayMovie(item)
                                }
                            },
                            modifier = Modifier.focusRequester(playFocus).testTag("cinema_play_primary")
                        )

                        VortixTvButton(
                            label = tr("qa_trailer"),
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

                        VortixTvIconButton(
                            contentDescription = if (item.isInWatchlist) tr("and_in_my_list") else tr("and_my_list"),
                            icon = if (item.isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            selected = item.isInWatchlist,
                        size = if (isCompactPortrait) 40.dp else 48.dp,
                            onClick = { onToggleWatchlist(item) },
                            modifier = Modifier.testTag("cinema_watchlist_button")
                        )

                        VortixTvIconButton(
                            contentDescription = if (item.isWatched) tr("qa_mark_unwatched") else tr("qa_mark_watched"),
                            icon = if (item.isWatched) Icons.Default.CheckCircle else Icons.Outlined.CheckCircle,
                            selected = item.isWatched,
                        size = if (isCompactPortrait) 40.dp else 48.dp,
                            onClick = { onToggleWatched(item) },
                            modifier = Modifier.testTag("cinema_watched_button")
                        )

                    }
                }
            }

            if (item.contentType == ContentType.SERIES) {
                item {
                    val (selCompleted, selTotal) = seasonProgressMap[selectedSeason] ?: (0 to 0)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = tr("osd_qa_episodes"),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (selTotal > 0) {
                                Text("$selCompleted / $selTotal", color = colors.textMuted, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        if (seasons.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(seasons, key = { "season_$it" }) { seasonNum ->
                                    val seasonLabel = tr("vod_type_season") + " " + seasonNum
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
                            Text(
                                ep.episodeNumber.toString(), style = MaterialTheme.typography.titleLarge,
                                color = colors.textMuted, modifier = Modifier.widthIn(min = 28.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ep.displayName().ifBlank { tr("vod_type_episode", "n" to ep.episodeNumber) },
                                    style = MaterialTheme.typography.titleMedium, color = Color.White,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (!ep.isCompleted && ep.resumePositionMs > 0 && ep.durationSec > 0) {
                                    ViewingProgress(watchedFraction(ep.resumePositionMs, ep.durationSec * 1000L), Modifier.fillMaxWidth())
                                }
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

            if (moreLikeThis.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                LibraryPoster(
                                    sim, Modifier.width(148.dp).testTag("similar_poster_" + sim.id),
                                    onClick = { onSelectSimilar(sim) }
                                )
                            }
                        }
                    }
                }
            }
            item(key = "refresh_artwork") {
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
            text = heading,
            style = MaterialTheme.typography.titleMedium,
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
                        letterSpacing = 0.sp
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

internal fun formatResumeTimestamp(ms: Long): String {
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

@Composable
internal fun LibraryPoster(
    item: StreamItemEntity,
    modifier: Modifier = Modifier,
    onMissing: ((StreamItemEntity) -> Unit)? = null,
    onClick: () -> Unit
) {
    val colors = LocalVortixColors.current
    var artVisible by remember(item.id, item.logoUrl, item.backdropUrl) { mutableStateOf(false) }
    VortixGlassCard(
        onClick = onClick, modifier = modifier, shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(colors.canvasBackground)) {
                CinemaArtwork(item, Modifier.fillMaxSize(), poster = true, onMissing = onMissing,
                    onArtVisible = { artVisible = it })
                VortixDrmBadge(item.drmScheme, Modifier.align(Alignment.TopStart).padding(8.dp))
                if (item.isInWatchlist || item.isWatched) {
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(4.dp)).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.isInWatchlist) Icon(Icons.Default.Bookmark, tr("and_in_my_list"),
                            tint = Color.White, modifier = Modifier.size(16.dp))
                        if (item.isWatched) Icon(Icons.Default.CheckCircle, tr("pill_watched"),
                            tint = DrmEmerald, modifier = Modifier.size(16.dp))
                    }
                }
                if (!item.isWatched && item.resumePositionMs > 5000L && item.durationMs > 0) {
                    ViewingProgress(watchedFraction(item.resumePositionMs, item.durationMs),
                        Modifier.align(Alignment.BottomStart).fillMaxWidth())
                }
            }
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                val caption = if (artVisible) item.libraryTitle() else item.genres.substringBefore(',').trim()
                    .ifBlank { item.categoryName }
                if (caption.isNotBlank()) Text(caption, style = MaterialTheme.typography.titleSmall, color = Color.White,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (item.year.isNotBlank() || formatRatingBadge(item.rating).isNotBlank()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.year, style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                        LibraryRating(item.rating)
                    }
                }
            }
        }
    }
}
