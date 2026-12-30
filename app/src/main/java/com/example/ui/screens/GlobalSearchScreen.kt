package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.ChannelLogoResolver
import com.example.data.repository.EpgSearchHit
import com.example.data.repository.GlobalSearchResults
import com.example.i18n.tr
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.components.formatRatingBadge
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class GlobalSearchScope(val labelKey: String) {
    ALL("scope_all"),
    LIVE("mode_live"),
    EPG("and_scope_epg_shows"),
    MOVIES("mode_vod"),
    SERIES("mode_series"),
    GROUPS("and_groups")
}

@Composable
fun GlobalSearchScreen(
    query: String,
    results: GlobalSearchResults,
    settings: VortixSettings,
    onQueryChange: (String) -> Unit,
    onScanRemoteCatalog: () -> Unit,
    onPlayLive: (StreamItemEntity) -> Unit,
    onOpenCinema: (StreamItemEntity) -> Unit,
    onOpenCategory: (CategoryEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    val isCompactPhone = LocalConfiguration.current.screenWidthDp < 620
    var scope by remember { mutableStateOf(GlobalSearchScope.ALL) }
    val timePattern = if (settings.use24HourClock) "HH:mm" else "h:mm a"
    val timeFmt = remember(timePattern) { SimpleDateFormat(timePattern, Locale.getDefault()) }
    val epgOffsetMs = settings.epgOffsetMinutes * 60_000L

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("global_search_screen")
    ) {
        // Header + Search Input + Remote Catalog Scan Action
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tr("and_global_search"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
            if (query.trim().length >= 2) {
                VortixStatusBadge(tr("and_n_hits", "n" to results.totalCount), colors.accentGlow)
            }
            if (results.isSearching || results.isSearchingRemote) {
                CircularProgressIndicator(
                    color = colors.accentGlow,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (isCompactPhone) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = tr("and_search_compact_ph"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.accentGlow) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            VortixTvIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = tr("btn_clear"),
                                onClick = { onQueryChange("") },
                                size = 34.dp,
                                iconSize = 18.dp
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )
                VortixTvButton(
                    label = if (results.isSearchingRemote) tr("and_scanning_remote") else tr("and_scan_remote_catalog"),
                    leadingIcon = Icons.Default.CloudDownload,
                    compact = true,
                    enabled = query.trim().length >= 2 && !results.isSearchingRemote,
                    onClick = onScanRemoteCatalog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_remote_button")
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = tr("and_search_scope_ph"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.accentGlow) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            VortixTvIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = tr("btn_clear"),
                                onClick = { onQueryChange("") },
                                size = 34.dp,
                                iconSize = 18.dp
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_search_input")
                )

                VortixTvButton(
                    label = if (results.isSearchingRemote) tr("and_scanning_short") else tr("and_scan_remote_catalog"),
                    leadingIcon = Icons.Default.CloudDownload,
                    compact = true,
                    enabled = query.trim().length >= 2 && !results.isSearchingRemote,
                    onClick = onScanRemoteCatalog,
                    modifier = Modifier.testTag("global_search_remote_button")
                )
            }
        }

        if (results.remoteStatus.isNotBlank()) {
            Text(
                text = results.remoteStatus,
                style = VortixMonoStyle,
                color = colors.accentGlow
            )
        }

        // Scope Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GlobalSearchScope.entries, key = { it.name }) { s ->
                val count = when (s) {
                    GlobalSearchScope.ALL -> results.totalCount
                    GlobalSearchScope.LIVE -> results.liveChannels.size
                    GlobalSearchScope.EPG -> results.epgPrograms.size
                    GlobalSearchScope.MOVIES -> results.movies.size
                    GlobalSearchScope.SERIES -> results.series.size
                    GlobalSearchScope.GROUPS -> results.categories.size
                }
                val scopeLabel = tr(s.labelKey)
                val label = if (query.trim().length >= 2) "$scopeLabel ($count)" else scopeLabel
                VortixPillChip(
                    label = label,
                    selected = scope == s,
                    compact = true,
                    onClick = { scope = s },
                    modifier = Modifier.testTag("global_search_scope_${s.name}")
                )
            }
        }

        val activeScopeCount = when (scope) {
            GlobalSearchScope.ALL -> results.totalCount
            GlobalSearchScope.LIVE -> results.liveChannels.size
            GlobalSearchScope.EPG -> results.epgPrograms.size
            GlobalSearchScope.MOVIES -> results.movies.size
            GlobalSearchScope.SERIES -> results.series.size
            GlobalSearchScope.GROUPS -> results.categories.size
        }

        if (query.trim().length < 2) {
            Text(
                text = tr("and_search_hint_2chars"),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else if (results.totalCount == 0 && !results.isSearching) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = tr("and_no_local_matches", "query" to query),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textMuted
                    )
                    VortixTvButton(
                        label = if (results.isSearchingRemote) tr("and_scanning_remote") else tr("and_scan_remote_full"),
                        leadingIcon = Icons.Default.CloudDownload,
                        primary = true,
                        enabled = !results.isSearchingRemote,
                        onClick = onScanRemoteCatalog
                    )
                }
            }
        } else if (scope != GlobalSearchScope.ALL && activeScopeCount == 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                VortixGlassPanel(
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr("and_no_results_in_scope", "scope" to tr(scope.labelKey)),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = tr("and_hits_in_other_cats", "n" to results.totalCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        VortixTvButton(
                            label = tr("and_show_all_results"),
                            compact = true,
                            primary = true,
                            onClick = { scope = GlobalSearchScope.ALL }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 28.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // 1. Groups / Categories
                if ((scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.GROUPS) && results.categories.isNotEmpty()) {
                    item(key = "hdr_groups") {
                        SearchSectionHeader("${tr("and_groups")} (${results.categories.size})", Icons.Default.Folder)
                    }
                    item(key = "row_groups") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(results.categories, key = { "gcat_${it.id}" }) { cat ->
                                val catTypeBadge = when (cat.contentType) {
                                    ContentType.LIVE -> tr("mode_live")
                                    ContentType.VOD -> tr("mode_vod")
                                    ContentType.SERIES -> tr("mode_series")
                                    ContentType.RADIO -> tr("and_nav_radio")
                                }.uppercase()
                                VortixGlassCard(
                                    onClick = { onOpenCategory(cat) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("search_cat_${cat.id}")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 220.dp)
                                        )
                                        VortixStatusBadge(catTypeBadge, colors.accentGlow)
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Live TV Channels
                if ((scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.LIVE) && results.liveChannels.isNotEmpty()) {
                    item(key = "hdr_live") {
                        SearchSectionHeader("${tr("mode_live")} (${results.liveChannels.size})", Icons.Default.LiveTv)
                    }
                    items(results.liveChannels, key = { "slive_${it.id}" }) { ch ->
                        val resolvedLogo = remember(ch.id, ch.customLogoUrl, ch.logoUrl) {
                            ChannelLogoResolver.resolveLogoUrl(ch)
                        }
                        VortixGlassCard(
                            onClick = { onPlayLive(ch) },
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_live_${ch.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                VortixChannelLogoBox(
                                    logoUrl = resolvedLogo,
                                    title = ch.title,
                                    fallbackIcon = Icons.Default.LiveTv,
                                    compact = true,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (settings.showChannelNumbers && ch.channelNumber > 0) {
                                            Text("#${ch.channelNumber}", style = VortixMonoStyle, color = colors.accentGlow)
                                        }
                                        Text(ch.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (ch.categoryName.isNotBlank()) {
                                        Text(ch.categoryName, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                VortixDrmBadge(ch.drmScheme)
                                VortixStatusBadge(tr("osd_live"), DrmEmerald)
                            }
                        }
                    }
                }

                // 3. EPG Programs (On Now & Upcoming)
                if ((scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.EPG) && results.epgPrograms.isNotEmpty()) {
                    item(key = "hdr_epg") {
                        SearchSectionHeader("${tr("and_scope_epg_shows")} (${results.epgPrograms.size})", Icons.Default.Schedule)
                    }
                    items(results.epgPrograms, key = { "sepg_${it.program.id}" }) { hit ->
                        EpgSearchResultCard(
                            hit = hit,
                            timeFmt = timeFmt,
                            epgOffsetMs = epgOffsetMs,
                            onClick = { hit.channel?.let(onPlayLive) }
                        )
                    }
                }

                // 4. Movies
                if ((scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.MOVIES) && results.movies.isNotEmpty()) {
                    item(key = "hdr_movies") {
                        SearchSectionHeader("${tr("mode_vod")} (${results.movies.size})", Icons.Default.Movie)
                    }
                    items(results.movies, key = { "svod_${it.id}" }) { movie ->
                        CinemaSearchResultCard(
                            item = movie,
                            badgeText = tr("vod_type_movie").uppercase(),
                            badgeColor = CatchUpSky,
                            isSeries = false,
                            onClick = { onOpenCinema(movie) }
                        )
                    }
                }

                // 5. Series
                if ((scope == GlobalSearchScope.ALL || scope == GlobalSearchScope.SERIES) && results.series.isNotEmpty()) {
                    item(key = "hdr_series") {
                        SearchSectionHeader("${tr("mode_series")} (${results.series.size})", Icons.Default.Tv)
                    }
                    items(results.series, key = { "sser_${it.id}" }) { ser ->
                        CinemaSearchResultCard(
                            item = ser,
                            badgeText = tr("mode_series").uppercase(),
                            badgeColor = RatingGold,
                            isSeries = true,
                            onClick = { onOpenCinema(ser) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val colors = LocalVortixColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
    }
}

@Composable
private fun EpgSearchResultCard(
    hit: EpgSearchHit,
    timeFmt: SimpleDateFormat,
    epgOffsetMs: Long,
    onClick: () -> Unit
) {
    val colors = LocalVortixColors.current
    val startStr = timeFmt.format(Date(hit.program.startTimeMs + epgOffsetMs))
    val endStr = timeFmt.format(Date(hit.program.endTimeMs + epgOffsetMs))

    VortixGlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_epg_${hit.program.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            VortixStatusBadge(
                text = if (hit.isNow) tr("and_on_now") else startStr,
                tint = if (hit.isNow) DrmEmerald else colors.accentGlow
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(hit.program.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val chTitle = hit.channel?.title ?: hit.program.epgChannelId
                Text(
                    text = "$chTitle  •  $startStr–$endStr" + if (hit.program.description.isNotBlank()) " — ${hit.program.description}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hit.channel == null) {
                VortixStatusBadge(
                    text = tr("and_channel_unmapped"),
                    tint = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun CinemaSearchResultCard(
    item: StreamItemEntity,
    badgeText: String,
    badgeColor: Color,
    isSeries: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalVortixColors.current
    VortixGlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_cinema_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(42.dp)
                    .height(63.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.canvasBackground)
            ) {
                val posterUrl = item.logoUrl.ifBlank { item.backdropUrl }
                if (posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        error = painterResource(R.drawable.img_cinema_hero_1798483784778),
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
                            imageVector = if (isSeries) Icons.Default.Tv else Icons.Default.Movie,
                            contentDescription = null,
                            tint = colors.textMuted.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val formattedSearchRating = formatRatingBadge(item.rating)
                val meta = buildList {
                    if (item.year.isNotBlank()) add(item.year)
                    if (formattedSearchRating.isNotEmpty()) add("★ $formattedSearchRating")
                    if (item.categoryName.isNotBlank()) add(item.categoryName)
                }.joinToString("  •  ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            VortixStatusBadge(badgeText, badgeColor)
        }
    }
}
