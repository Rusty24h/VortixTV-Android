package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.parser.XmltvEpgParser
import com.example.data.remote.ChannelLogoResolver
import com.example.i18n.tr
import com.example.player.ActiveRecordingState
import com.example.player.VortixDrmEngine
import com.example.player.VortixPlayerFactory
import com.example.ui.components.VortixChannelLogoBox
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixLiveDotBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LiveSmartGroup { ALL, FAVORITES, RECENT }

@Composable
fun LiveEpgScreen(
    categories: List<CategoryEntity>,
    categoryCounts: Map<String, Int>,
    selectedCategoryExtId: String,
    channels: List<StreamItemEntity>,
    totalLiveCount: Int,
    favoriteChannels: List<StreamItemEntity>,
    recentChannels: List<StreamItemEntity>,
    customGroupNames: List<String> = emptyList(),
    selectedCustomGroup: String = "",
    customGroupChannels: List<StreamItemEntity> = emptyList(),
    providers: List<ProviderEntity>,
    selectedProviderFilter: Long,
    epgPrograms: List<EpgProgramEntity>,
    epgAliases: Map<String, String> = emptyMap(),
    activeRecordings: Map<Long, ActiveRecordingState>,
    settings: VortixSettings,
    isMiniPlayerActive: Boolean = false,
    searchQuery: String,
    okHttpClient: OkHttpClient,
    resolvePlayableUrl: suspend (StreamItemEntity) -> String,
    effectiveUserAgentFor: (StreamItemEntity) -> String = { settings.userAgentPreset.headerValue },
    onHydrateShortEpg: (StreamItemEntity) -> Unit,
    onSelectProviderFilter: (Long) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (CategoryEntity?) -> Unit,
    onSelectCustomGroup: (String) -> Unit = {},
    onPlayChannel: (StreamItemEntity, List<StreamItemEntity>) -> Unit,
    onPlayCatchUp: (StreamItemEntity, EpgProgramEntity) -> Unit,
    onToggleFavorite: (StreamItemEntity) -> Unit,
    onAddToMultiView: (StreamItemEntity) -> Unit,
    onToggleRecord: (StreamItemEntity, String) -> Unit,
    onHideChannel: (StreamItemEntity) -> Unit = {},
    onSetCustomEpgId: (StreamItemEntity, String) -> Unit = { _, _ -> },
    onSetCustomGroup: (StreamItemEntity, String) -> Unit = { _, _ -> },
    onSetCustomLogoUrl: (StreamItemEntity, String) -> Unit = { _, _ -> },
    onMoveFavorite: (StreamItemEntity, Boolean) -> Unit = { _, _ -> },
    onScheduleDvr: (StreamItemEntity, EpgProgramEntity) -> Unit = { _, _ -> },
    onScheduleReminder: (StreamItemEntity, EpgProgramEntity) -> Unit = { _, _ -> },
    onAddSource: () -> Unit
) {
    val colors = LocalVortixColors.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val epgOffsetMs = settings.epgOffsetMinutes * 60_000L
    val timePattern = if (settings.use24HourClock) "HH:mm" else "h:mm a"
    val timeFmt = remember(timePattern) { SimpleDateFormat(timePattern, Locale.getDefault()) }

    val epgByChannel = remember(epgPrograms) {
        epgPrograms.groupBy { it.epgChannelId }
    }
    val runtimeEpgAliases = remember(epgByChannel, epgAliases) {
        XmltvEpgParser.buildRuntimeAliasMap(epgByChannel, epgAliases)
    }
    val availableEpgIds = remember(epgByChannel, epgAliases) {
        (epgByChannel.keys + epgAliases.values).filter { it.isNotBlank() }.distinct().sorted()
    }

    val currentHourBucket = nowMs / 3_600_000L
    val timelineSlots = remember(currentHourBucket) {
        val hourMs = 3_600_000L
        val base = currentHourBucket * hourMs
        (-1..4).map { offset -> base + offset * hourMs }
    }

    var smartGroup by remember { mutableStateOf(LiveSmartGroup.ALL) }
    var showGroupsPane by remember { mutableStateOf(true) }
    var groupSearchQuery by remember { mutableStateOf("") }
    var groupFilterExpanded by remember { mutableStateOf(false) }
    var highlightedChannelId by remember { mutableStateOf<Long?>(null) }
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotBlank()) }
    var managingChannel by remember { mutableStateOf<StreamItemEntity?>(null) }
    var schedulingDvrTarget by remember { mutableStateOf<Pair<StreamItemEntity, EpgProgramEntity>?>(null) }

    val activeProviderLiveTotal = remember(providers, selectedProviderFilter, totalLiveCount) {
        if (selectedProviderFilter > 0L) {
            providers.firstOrNull { it.id == selectedProviderFilter }?.channelCount?.takeIf { it > 0 } ?: totalLiveCount
        } else {
            totalLiveCount
        }
    }

    val filteredCategories = remember(categories, groupSearchQuery) {
        val q = groupSearchQuery.trim().lowercase()
        if (q.isEmpty()) categories else categories.filter { it.name.lowercase().contains(q) }
    }

    val liveFavs = remember(favoriteChannels) {
        favoriteChannels.filter { it.contentType == com.example.data.model.ContentType.LIVE }
    }

    val displayedChannels = remember(smartGroup, selectedCategoryExtId, selectedCustomGroup, customGroupChannels, channels, liveFavs, recentChannels, searchQuery) {
        val base = when {
            selectedCustomGroup.isNotBlank() -> customGroupChannels
            selectedCategoryExtId.isNotEmpty() -> channels
            smartGroup == LiveSmartGroup.FAVORITES -> liveFavs
            smartGroup == LiveSmartGroup.RECENT -> recentChannels
            else -> channels
        }
        val q = searchQuery.trim().lowercase()
        if (q.isNotEmpty() && (selectedCustomGroup.isNotBlank() || (selectedCategoryExtId.isEmpty() && smartGroup != LiveSmartGroup.ALL))) {
            base.filter { it.title.lowercase().contains(q) || it.categoryName.lowercase().contains(q) }
        } else {
            base
        }
    }

    val previewChannel = remember(displayedChannels, highlightedChannelId) {
        displayedChannels.firstOrNull { it.id == highlightedChannelId } ?: displayedChannels.firstOrNull()
    }

    val groupFallbackLabel = tr("and_group")
    val favoritesLabel = tr("vcat_favorites")
    val recentLabel = tr("and_recent")
    val allChannelsLabel = tr("vcat_all_channels")

    val activeGroupLabel = remember(
        smartGroup,
        selectedCategoryExtId,
        selectedCustomGroup,
        categories,
        groupFallbackLabel,
        favoritesLabel,
        recentLabel,
        allChannelsLabel
    ) {
        when {
            selectedCustomGroup.isNotBlank() -> selectedCustomGroup
            selectedCategoryExtId.isNotEmpty() -> categories.firstOrNull { it.externalId == selectedCategoryExtId }?.name ?: groupFallbackLabel
            smartGroup == LiveSmartGroup.FAVORITES -> favoritesLabel
            smartGroup == LiveSmartGroup.RECENT -> recentLabel
            else -> allChannelsLabel
        }
    }

    // Trigger Xtream short-EPG hydration when user settles on a channel
    LaunchedEffect(previewChannel?.id) {
        val ch = previewChannel ?: return@LaunchedEffect
        delay(450L)
        onHydrateShortEpg(ch)
    }

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 620
    val recordingChannelIds = remember(activeRecordings) {
        activeRecordings.values.map { it.channelId }.toSet()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Bar: Groups Toggle (TV/Tablet) + Title + Active Group Badge + Search
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isWideScreen) {
                val groupsLabel = tr("and_groups")
                VortixTvButton(
                    label = if (showGroupsPane) groupsLabel else "$groupsLabel ▸",
                    leadingIcon = Icons.AutoMirrored.Filled.List,
                    compact = true,
                    onClick = { showGroupsPane = !showGroupsPane },
                    modifier = Modifier.testTag("live_toggle_groups")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = activeGroupLabel,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val badgeCount = if (selectedCategoryExtId.isEmpty() && smartGroup == LiveSmartGroup.ALL && searchQuery.isBlank() && activeProviderLiveTotal > displayedChannels.size) {
                    "$activeProviderLiveTotal CH"
                } else {
                    "${displayedChannels.size} CH"
                }
                VortixStatusBadge(badgeCount, colors.accentGlow)
                if (isWideScreen && categories.isNotEmpty()) {
                    Text(
                        text = tr("and_n_groups", "n" to categories.size),
                        style = VortixMonoStyle,
                        color = colors.textMuted,
                        maxLines = 1
                    )
                }
            }

            if (searchExpanded || searchQuery.isNotBlank()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(tr("and_search_channels_ph")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        VortixTvIconButton(
                            icon = Icons.Default.Close,
                            contentDescription = tr("btn_close"),
                            onClick = {
                                onSearchChange("")
                                searchExpanded = false
                            },
                            size = 32.dp,
                            iconSize = 16.dp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .width(230.dp)
                        .testTag("live_search_input")
                )
            } else {
                VortixTvButton(
                    label = tr("mode_search"),
                    leadingIcon = Icons.Default.Search,
                    compact = true,
                    onClick = { searchExpanded = true },
                    modifier = Modifier.testTag("live_search_toggle")
                )
            }
        }

        // Optional Playlist Filter Strip when 2+ providers exist
        if (providers.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    VortixPillChip(
                        label = tr("and_all_playlists"),
                        selected = selectedProviderFilter == 0L,
                        compact = true,
                        onClick = { onSelectProviderFilter(0L) },
                        modifier = Modifier.testTag("playlist_filter_all")
                    )
                }
                items(providers, key = { "prov_f_${it.id}" }) { p ->
                    VortixPillChip(
                        label = p.name,
                        selected = selectedProviderFilter == p.id,
                        compact = true,
                        onClick = { onSelectProviderFilter(p.id) },
                        modifier = Modifier.testTag("playlist_filter_${p.id}")
                    )
                }
            }
        }

        if (displayedChannels.isEmpty() && categories.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(tr("and_no_live_channels"), style = MaterialTheme.typography.titleMedium, color = colors.textMuted)
                    VortixTvButton(
                        label = tr("and_add_playlist"),
                        leadingIcon = Icons.Default.Add,
                        primary = true,
                        onClick = onAddSource
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val canShowVerticalSidebar = maxWidth >= 620.dp

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // TiviMate-Style Left Vertical Groups Panel (handles 900+ categories effortlessly)
                    if (showGroupsPane && canShowVerticalSidebar) {
                        VortixGlassPanel(
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(8.dp),
                            modifier = Modifier
                                .width(204.dp)
                                .fillMaxHeight()
                                .testTag("live_groups_sidebar")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (categories.size > 12) {
                                    if (groupFilterExpanded || groupSearchQuery.isNotEmpty()) {
                                        OutlinedTextField(
                                            value = groupSearchQuery,
                                            onValueChange = { groupSearchQuery = it },
                                            placeholder = { Text(tr("and_filter_groups_ph"), maxLines = 1) },
                                            singleLine = true,
                                            trailingIcon = {
                                                VortixTvIconButton(
                                                    icon = Icons.Default.Close,
                                                    contentDescription = tr("btn_clear"),
                                                    onClick = {
                                                        groupSearchQuery = ""
                                                        groupFilterExpanded = false
                                                    },
                                                    size = 28.dp,
                                                    iconSize = 14.dp
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("live_group_filter_input")
                                        )
                                    } else {
                                        VortixTvButton(
                                            label = tr("and_filter_groups_ph"),
                                            leadingIcon = Icons.Default.Search,
                                            compact = true,
                                            onClick = { groupFilterExpanded = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("live_group_filter_toggle")
                                        )
                                    }
                                }

                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    contentPadding = PaddingValues(bottom = 12.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    item(key = "smart_all") {
                                        GroupSidebarRow(
                                            label = tr("vcat_all_channels"),
                                            count = activeProviderLiveTotal,
                                            selected = selectedCategoryExtId.isEmpty() && selectedCustomGroup.isEmpty() && smartGroup == LiveSmartGroup.ALL,
                                            icon = Icons.Default.LiveTv,
                                            onClick = {
                                                smartGroup = LiveSmartGroup.ALL
                                                onSelectCategory(null)
                                            },
                                            modifier = Modifier.testTag("cat_all_live")
                                        )
                                    }
                                    item(key = "smart_fav") {
                                        GroupSidebarRow(
                                            label = tr("vcat_favorites"),
                                            count = liveFavs.size,
                                            selected = selectedCategoryExtId.isEmpty() && selectedCustomGroup.isEmpty() && smartGroup == LiveSmartGroup.FAVORITES,
                                            icon = Icons.Default.Star,
                                            iconTint = RatingGold,
                                            onClick = {
                                                smartGroup = LiveSmartGroup.FAVORITES
                                                onSelectCategory(null)
                                            },
                                            modifier = Modifier.testTag("cat_favorites_live")
                                        )
                                    }
                                    if (recentChannels.isNotEmpty()) {
                                        item(key = "smart_recent") {
                                            GroupSidebarRow(
                                                label = tr("and_recent"),
                                                count = recentChannels.size,
                                                selected = selectedCategoryExtId.isEmpty() && selectedCustomGroup.isEmpty() && smartGroup == LiveSmartGroup.RECENT,
                                                icon = Icons.Default.History,
                                                iconTint = CatchUpSky,
                                                onClick = {
                                                    smartGroup = LiveSmartGroup.RECENT
                                                    onSelectCategory(null)
                                                },
                                                modifier = Modifier.testTag("cat_recent_live")
                                            )
                                        }
                                    }
                                    if (customGroupNames.isNotEmpty()) {
                                        item(key = "custom_groups_div") {
                                            HorizontalDivider(
                                                color = Color.White.copy(alpha = 0.08f),
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                        }
                                        items(customGroupNames, key = { "cg_$it" }) { cg ->
                                            GroupSidebarRow(
                                                label = cg,
                                                count = null,
                                                selected = selectedCustomGroup == cg,
                                                icon = Icons.Default.FolderSpecial,
                                                iconTint = RatingGold,
                                                onClick = {
                                                    smartGroup = LiveSmartGroup.ALL
                                                    onSelectCustomGroup(cg)
                                                },
                                                modifier = Modifier.testTag("cat_custom_$cg")
                                            )
                                        }
                                    }
                                    if (filteredCategories.isNotEmpty()) {
                                        item(key = "groups_div") {
                                            HorizontalDivider(
                                                color = Color.White.copy(alpha = 0.08f),
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                        }
                                        items(filteredCategories, key = { it.id }) { cat ->
                                            GroupSidebarRow(
                                                label = cat.name,
                                                count = categoryCounts[cat.externalId],
                                                selected = selectedCategoryExtId == cat.externalId,
                                                icon = when {
                                                    cat.isLocked -> Icons.Default.Lock
                                                    cat.isPinned -> Icons.Default.PushPin
                                                    else -> null
                                                },
                                                onClick = {
                                                    smartGroup = LiveSmartGroup.ALL
                                                    onSelectCategory(cat)
                                                },
                                                modifier = Modifier.testTag("cat_live_${cat.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Pane: Compact Category Chips (phones only) + Preview Deck + 2D EPG Grid
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        if (!canShowVerticalSidebar && (categories.isNotEmpty() || customGroupNames.isNotEmpty())) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item {
                                    VortixPillChip(
                                        label = tr("scope_all"),
                                        selected = selectedCategoryExtId.isEmpty() && selectedCustomGroup.isEmpty() && smartGroup == LiveSmartGroup.ALL,
                                        compact = true,
                                        onClick = {
                                            smartGroup = LiveSmartGroup.ALL
                                            onSelectCategory(null)
                                        },
                                        modifier = Modifier.testTag("cat_all_live")
                                    )
                                }
                                item {
                                    VortixPillChip(
                                        label = tr("vcat_favorites"),
                                        selected = selectedCategoryExtId.isEmpty() && selectedCustomGroup.isEmpty() && smartGroup == LiveSmartGroup.FAVORITES,
                                        compact = true,
                                        leadingIcon = Icons.Default.Star,
                                        onClick = {
                                            smartGroup = LiveSmartGroup.FAVORITES
                                            onSelectCategory(null)
                                        },
                                        modifier = Modifier.testTag("cat_favorites_live")
                                    )
                                }
                                items(customGroupNames, key = { "cg_chip_$it" }) { cg ->
                                    VortixPillChip(
                                        label = cg,
                                        selected = selectedCustomGroup == cg,
                                        compact = true,
                                        leadingIcon = Icons.Default.FolderSpecial,
                                        onClick = {
                                            smartGroup = LiveSmartGroup.ALL
                                            onSelectCustomGroup(cg)
                                        },
                                        modifier = Modifier.testTag("cat_custom_$cg")
                                    )
                                }
                                items(categories.take(60), key = { it.id }) { cat ->
                                    VortixPillChip(
                                        label = cat.name,
                                        selected = selectedCategoryExtId == cat.externalId && selectedCustomGroup.isEmpty(),
                                        compact = true,
                                        onClick = {
                                            smartGroup = LiveSmartGroup.ALL
                                            onSelectCategory(cat)
                                        },
                                        leadingIcon = when {
                                            cat.isLocked -> Icons.Default.Lock
                                            cat.isPinned -> Icons.Default.PushPin
                                            else -> null
                                        },
                                        modifier = Modifier.testTag("cat_live_${cat.id}")
                                    )
                                }
                            }
                        }

                        if (displayedChannels.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                Text(
                                    text = if (smartGroup == LiveSmartGroup.FAVORITES) tr("and_no_fav_channels") else tr("and_no_matching_channels"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textMuted
                                )
                            }
                        } else {
                            // Top TiviMate Preview & Info Deck
                            if (previewChannel != null) {
                                val previewPrograms = remember(
                                    previewChannel.id,
                                    previewChannel.customEpgChannelId,
                                    previewChannel.epgChannelId,
                                    epgByChannel,
                                    runtimeEpgAliases
                                ) {
                                    XmltvEpgParser.resolveChannelPrograms(previewChannel, epgByChannel, runtimeEpgAliases)
                                }
                                val shiftedNow = nowMs - epgOffsetMs
                                val previewNow = previewPrograms.firstOrNull { shiftedNow in it.startTimeMs..it.endTimeMs }
                                val previewNext = previewPrograms.firstOrNull { it.startTimeMs > shiftedNow }
                                val previewRec = previewChannel.id in recordingChannelIds

                                LiveEpgPreviewDeck(
                                    channel = previewChannel,
                                    currentProgram = previewNow,
                                    nextProgram = previewNext,
                                    isRecording = previewRec,
                                    nowMs = nowMs,
                                    epgOffsetMs = epgOffsetMs,
                                    timeFmt = timeFmt,
                                    settings = settings,
                                    showPreview = settings.showEpgPreview && !isMiniPlayerActive,
                                    okHttpClient = okHttpClient,
                                    resolvePlayableUrl = resolvePlayableUrl,
                                    effectiveUserAgentFor = effectiveUserAgentFor,
                                    onWatchFullscreen = { onPlayChannel(previewChannel, displayedChannels) },
                                    onToggleFavorite = { onToggleFavorite(previewChannel) },
                                    onAddToMultiView = { onAddToMultiView(previewChannel) },
                                    onToggleRecord = { onToggleRecord(previewChannel, previewNow?.title ?: previewChannel.title) },
                                    onManageChannel = { managingChannel = previewChannel }
                                )
                            }

                            // 2D Timeline Ruler
                            val timelineScroll = rememberScrollState()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.glassSurface)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = tr("and_channel_col"),
                                    style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textMuted,
                                    modifier = Modifier.width(204.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.horizontalScroll(timelineScroll)
                                ) {
                                    timelineSlots.forEach { slotMs ->
                                        val isCurrentHour = nowMs in slotMs until (slotMs + 3_600_000L)
                                        Text(
                                            text = timeFmt.format(Date(slotMs)),
                                            style = VortixMonoStyle.copy(fontWeight = if (isCurrentHour) FontWeight.Bold else FontWeight.Normal),
                                            color = if (isCurrentHour) Color.White else colors.textMuted,
                                            modifier = Modifier.width(170.dp)
                                        )
                                    }
                                }
                            }

                            // Bottom 2D Channel & EPG Grid
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 24.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                items(displayedChannels, key = { it.id }) { ch ->
                                    val programs = remember(
                                        ch.id,
                                        ch.customEpgChannelId,
                                        ch.epgChannelId,
                                        epgByChannel,
                                        runtimeEpgAliases
                                    ) {
                                        XmltvEpgParser.resolveChannelPrograms(ch, epgByChannel, runtimeEpgAliases)
                                    }
                                    val isRec = ch.id in recordingChannelIds
                                    val isSelected = previewChannel?.id == ch.id

                                    EpgChannelRow(
                                        channel = ch,
                                        programs = programs,
                                        isSelected = isSelected,
                                        isRecording = isRec,
                                        isWideViewport = isWideScreen,
                                        showChannelNumbers = settings.showChannelNumbers,
                                        nowMs = nowMs,
                                        epgOffsetMs = epgOffsetMs,
                                        timeFmt = timeFmt,
                                        sharedScrollState = timelineScroll,
                                        onHighlight = { highlightedChannelId = ch.id },
                                        onPlay = {
                                            highlightedChannelId = ch.id
                                            onPlayChannel(ch, displayedChannels)
                                        },
                                        onPlayCatchUp = { prog -> onPlayCatchUp(ch, prog) },
                                        onScheduleProgram = { prog -> schedulingDvrTarget = ch to prog }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val channelToManage = managingChannel
    if (channelToManage != null) {
        ManageChannelDialog(
            channel = channelToManage,
            existingCustomGroups = customGroupNames,
            availableEpgIds = availableEpgIds,
            onDismiss = { managingChannel = null },
            onSaveCustomGroup = { groupName ->
                onSetCustomGroup(channelToManage, groupName)
                managingChannel = channelToManage.copy(customGroupName = groupName.trim())
            },
            onSaveCustomEpgId = { epgId ->
                onSetCustomEpgId(channelToManage, epgId)
                managingChannel = channelToManage.copy(customEpgChannelId = epgId.trim())
            },
            onSaveCustomLogoUrl = { logoUrl ->
                onSetCustomLogoUrl(channelToManage, logoUrl)
                managingChannel = channelToManage.copy(customLogoUrl = logoUrl.trim())
            },
            onMoveFavorite = { moveUp -> onMoveFavorite(channelToManage, moveUp) },
            onHideChannel = {
                onHideChannel(channelToManage)
                managingChannel = null
            }
        )
    }

    val dvrTarget = schedulingDvrTarget
    if (dvrTarget != null) {
        ScheduleDvrDialog(
            channel = dvrTarget.first,
            program = dvrTarget.second,
            epgOffsetMs = epgOffsetMs,
            timeFmt = timeFmt,
            onDismiss = { schedulingDvrTarget = null },
            onRemindMe = {
                onScheduleReminder(dvrTarget.first, dvrTarget.second)
                schedulingDvrTarget = null
            },
            onScheduleDvr = {
                onScheduleDvr(dvrTarget.first, dvrTarget.second)
                schedulingDvrTarget = null
            }
        )
    }
}

@Composable
private fun GroupSidebarRow(
    label: String,
    count: Int?,
    selected: Boolean,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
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
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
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
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) Color.Black else (iconTint ?: fg),
                modifier = Modifier.size(15.dp)
            )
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

@OptIn(UnstableApi::class)
@Composable
private fun LiveEpgPreviewDeck(
    channel: StreamItemEntity,
    currentProgram: EpgProgramEntity?,
    nextProgram: EpgProgramEntity?,
    isRecording: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    settings: VortixSettings,
    showPreview: Boolean = settings.showEpgPreview,
    okHttpClient: OkHttpClient,
    resolvePlayableUrl: suspend (StreamItemEntity) -> String,
    effectiveUserAgentFor: (StreamItemEntity) -> String,
    onWatchFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToMultiView: () -> Unit,
    onToggleRecord: () -> Unit,
    onManageChannel: () -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val context = LocalContext.current

    var isMuted by remember { mutableStateOf(false) }
    var isBuffering by remember(channel.id) { mutableStateOf(true) }
    var candidateIndex by remember(channel.id) { mutableIntStateOf(0) }
    val candidates = remember(channel.id, channel.backupLinksJson) {
        VortixDrmEngine.extractFailoverCandidates(channel)
    }

    val previewPlayer = remember(showPreview, settings.preferHardwareDecoding) {
        if (showPreview) {
            VortixPlayerFactory.createPlayer(
                context = context,
                bufferProfile = BufferProfile.LOW_LATENCY,
                preferHardwareDecoding = settings.preferHardwareDecoding,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
                handleAudioFocus = false
            )
        } else null
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(previewPlayer) {
        onDispose { previewPlayer?.release() }
    }

    DisposableEffect(lifecycleOwner, previewPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> previewPlayer?.pause()
                Lifecycle.Event.ON_START -> previewPlayer?.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(previewPlayer, channel.id, candidates.size) {
        val p = previewPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                if (candidateIndex + 1 < candidates.size) {
                    candidateIndex += 1
                } else {
                    isBuffering = false
                }
            }
        }
        p.addListener(listener)
        onDispose { p.removeListener(listener) }
    }

    LaunchedEffect(previewPlayer, isMuted) {
        previewPlayer?.volume = if (isMuted) 0f else 1f
    }

    // Debounced live tuning (450ms) so fast D-pad scrolling never spams Stalker/DRM requests
    LaunchedEffect(previewPlayer, channel.id, candidateIndex, settings.userAgentPreset) {
        val p = previewPlayer ?: return@LaunchedEffect
        isBuffering = true
        if (candidateIndex == 0) delay(450L)
        val activeCandidate = candidates.getOrNull(candidateIndex) ?: channel
        val resolved = if (candidateIndex == 0) {
            runCatching { resolvePlayableUrl(activeCandidate) }.getOrDefault(activeCandidate.streamUrl)
        } else {
            activeCandidate.streamUrl
        }
        VortixPlayerFactory.prepareStream(
            player = p,
            context = context,
            okHttpClient = okHttpClient,
            stream = activeCandidate,
            resolvedUrl = resolved,
            defaultUserAgent = effectiveUserAgentFor(activeCandidate)
        )
    }

    VortixGlassPanel(
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("epg_live_preview_deck")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 480.dp

            if (isWide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(if (previewPlayer != null) 126.dp else 108.dp)
                ) {
                    PreviewInfoColumn(
                        channel = channel,
                        currentProgram = currentProgram,
                        nextProgram = nextProgram,
                        isRecording = isRecording,
                        showChannelNumbers = settings.showChannelNumbers,
                        nowMs = nowMs,
                        epgOffsetMs = epgOffsetMs,
                        timeFmt = timeFmt,
                        onWatchFullscreen = onWatchFullscreen,
                        onToggleFavorite = onToggleFavorite,
                        onAddToMultiView = onAddToMultiView,
                        onToggleRecord = onToggleRecord,
                        onManageChannel = onManageChannel,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    if (previewPlayer != null) {
                        PreviewVideoSurface(
                            player = previewPlayer,
                            isBuffering = isBuffering,
                            isMuted = isMuted,
                            onToggleMute = { isMuted = !isMuted },
                            onExpand = onWatchFullscreen,
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(16f / 9f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (previewPlayer != null) {
                        PreviewVideoSurface(
                            player = previewPlayer,
                            isBuffering = isBuffering,
                            isMuted = isMuted,
                            onToggleMute = { isMuted = !isMuted },
                            onExpand = onWatchFullscreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                    }
                    PreviewInfoColumn(
                        channel = channel,
                        currentProgram = currentProgram,
                        nextProgram = nextProgram,
                        isRecording = isRecording,
                        showChannelNumbers = settings.showChannelNumbers,
                        nowMs = nowMs,
                        epgOffsetMs = epgOffsetMs,
                        timeFmt = timeFmt,
                        onWatchFullscreen = onWatchFullscreen,
                        onToggleFavorite = onToggleFavorite,
                        onAddToMultiView = onAddToMultiView,
                        onToggleRecord = onToggleRecord,
                        onManageChannel = onManageChannel,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun PreviewVideoSurface(
    player: androidx.media3.exoplayer.ExoPlayer,
    isBuffering: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(BorderStroke(1.dp, colors.glassBorder), shape)
            .clickable(onClick = onExpand)
            .testTag("epg_preview_video_surface")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    keepScreenOn = true
                }
            },
            update = { it.player = player },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize()
        )
        if (isBuffering) {
            CircularProgressIndicator(
                color = colors.accentGlow,
                strokeWidth = 2.dp,
                modifier = Modifier.size(26.dp).align(Alignment.Center)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
        ) {
            VortixTvIconButton(
                icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isMuted) tr("remote_unmuted") else tr("remote_muted"),
                onClick = onToggleMute,
                size = 32.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("epg_preview_mute_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.Fullscreen,
                contentDescription = tr("and_mv_fullscreen"),
                onClick = onExpand,
                size = 32.dp,
                iconSize = 16.dp,
                modifier = Modifier.testTag("epg_preview_fullscreen_button")
            )
        }
    }
}

@Composable
private fun PreviewInfoColumn(
    channel: StreamItemEntity,
    currentProgram: EpgProgramEntity?,
    nextProgram: EpgProgramEntity?,
    isRecording: Boolean,
    showChannelNumbers: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onWatchFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToMultiView: () -> Unit,
    onToggleRecord: () -> Unit,
    onManageChannel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
                    ChannelLogoResolver.resolveLogoUrl(channel)
                }
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = channel.title,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 42.dp, height = 28.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VortixLiveDotBadge(isRecording = isRecording)
                        VortixDrmBadge(channel.drmScheme)
                        if (showChannelNumbers && channel.channelNumber > 0) {
                            Text("#${channel.channelNumber}", style = VortixMonoStyle, color = colors.textMuted)
                        }
                        if (channel.categoryName.isNotBlank()) {
                            Text(
                                text = channel.categoryName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = channel.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (currentProgram != null) {
                val adjStart = currentProgram.startTimeMs + epgOffsetMs
                val adjEnd = currentProgram.endTimeMs + epgOffsetMs
                val pct = if (adjEnd > adjStart) {
                    ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                } else 0f
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentProgram.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))}",
                        style = VortixMonoStyle,
                        color = colors.accentGlow
                    )
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(RoundedCornerShape(2.dp))
                )
                if (nextProgram != null) {
                    Text(
                        text = tr(
                            "and_next_program",
                            "time" to timeFmt.format(Date(nextProgram.startTimeMs + epgOffsetMs)),
                            "title" to nextProgram.title
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VortixTvButton(
                label = tr("help_watch"),
                leadingIcon = Icons.Default.PlayArrow,
                primary = true,
                compact = true,
                onClick = onWatchFullscreen,
                modifier = Modifier.testTag("epg_preview_watch_button")
            )
            VortixTvIconButton(
                icon = if (channel.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                contentDescription = tr("help_favorite"),
                tint = if (channel.isFavorite) RatingGold else Color.White,
                selected = channel.isFavorite,
                onClick = onToggleFavorite,
                size = 36.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_preview_fav_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.GridView,
                contentDescription = tr("qa_multiview"),
                tint = CatchUpSky,
                onClick = onAddToMultiView,
                size = 36.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_preview_mv_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.FiberManualRecord,
                contentDescription = if (isRecording) tr("dvr_btn_stop") else tr("and_record"),
                tint = if (isRecording) RecordingRose else Color.White,
                selected = isRecording,
                onClick = onToggleRecord,
                size = 36.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_preview_rec_button")
            )
            VortixTvIconButton(
                icon = Icons.Default.Tune,
                contentDescription = tr("and_manage_channel"),
                tint = Color.White,
                onClick = onManageChannel,
                size = 36.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_manage_channel_button")
            )
        }
    }
}

@Composable
private fun EpgChannelRow(
    channel: StreamItemEntity,
    programs: List<EpgProgramEntity>,
    isSelected: Boolean,
    isRecording: Boolean,
    isWideViewport: Boolean,
    showChannelNumbers: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    sharedScrollState: ScrollState,
    onHighlight: () -> Unit,
    onPlay: () -> Unit,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onScheduleProgram: (EpgProgramEntity) -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val shiftedNow = nowMs - epgOffsetMs
    val visiblePrograms = remember(programs, shiftedNow / 3_600_000L) {
        val minEnd = shiftedNow - 3L * 3_600_000L
        val maxStart = shiftedNow + 8L * 3_600_000L
        programs.asSequence()
            .filter { it.endTimeMs >= minEnd && it.startTimeMs <= maxStart }
            .take(12)
            .toList()
    }
    val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
        ChannelLogoResolver.resolveLogoUrl(channel)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // Channel Tile with Logo + Optional #Num + Title
        VortixGlassCard(
            onClick = {
                if (isSelected) onPlay() else onHighlight()
            },
            onFocused = onHighlight,
            selected = isSelected,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .width(204.dp)
                .testTag("epg_channel_${channel.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = channel.title,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 34.dp, height = 24.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showChannelNumbers && channel.channelNumber > 0) {
                            Text(
                                text = "#${channel.channelNumber}",
                                style = VortixMonoStyle,
                                color = colors.textMuted
                            )
                        }
                        VortixDrmBadge(channel.drmScheme)
                        if (isRecording) VortixLiveDotBadge(isRecording = true)
                        if (channel.isFavorite) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(12.dp))
                        }
                    }
                    Text(
                        text = channel.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2D EPG Program Cells synchronized with Timeline Ruler
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(sharedScrollState)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            if (visiblePrograms.isEmpty()) {
                VortixGlassCard(
                    onClick = onPlay,
                    onFocused = onHighlight,
                    selected = isSelected,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier.width(if (isWideViewport) 380.dp else 230.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VortixLiveDotBadge(isRecording = isRecording)
                            Text(
                                text = channel.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (channel.categoryName.isNotBlank()) {
                            Text(
                                text = channel.categoryName,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                visiblePrograms.forEach { prog ->
                    val adjStart = prog.startTimeMs + epgOffsetMs
                    val adjEnd = prog.endTimeMs + epgOffsetMs
                    val isLive = nowMs in adjStart..adjEnd
                    val isUpcoming = adjStart > nowMs
                    val isPastArchive = adjEnd < nowMs && (prog.hasArchive || channel.catchupDays > 0 || channel.catchupType.isNotBlank())
                    val pct = if (isLive && adjEnd > adjStart) {
                        ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    VortixGlassCard(
                        onClick = {
                            when {
                                isPastArchive -> onPlayCatchUp(prog)
                                isUpcoming -> onScheduleProgram(prog)
                                else -> onPlay()
                            }
                        },
                        onFocused = onHighlight,
                        selected = isLive && isSelected,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier
                            .width(196.dp)
                            .testTag("epg_prog_${prog.id}")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))}",
                                    style = VortixMonoStyle,
                                    color = if (isLive) Color.White else colors.textMuted
                                )
                                when {
                                    isPastArchive -> VortixStatusBadge(text = tr("and_catchup_badge"), tint = CatchUpSky)
                                    isUpcoming -> Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = tr("and_schedule_dvr"),
                                        tint = RatingGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = prog.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isLive) {
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManageChannelDialog(
    channel: StreamItemEntity,
    existingCustomGroups: List<String>,
    availableEpgIds: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSaveCustomGroup: (String) -> Unit,
    onSaveCustomEpgId: (String) -> Unit,
    onSaveCustomLogoUrl: (String) -> Unit,
    onMoveFavorite: (Boolean) -> Unit,
    onHideChannel: () -> Unit
) {
    val colors = LocalVortixColors.current
    var customGroupInput by remember(channel.id) { mutableStateOf(channel.customGroupName) }
    var customEpgInput by remember(channel.id) { mutableStateOf(channel.customEpgChannelId) }
    var customLogoInput by remember(channel.id) { mutableStateOf(channel.customLogoUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth(0.92f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr("and_manage_channel"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(channel.title, style = MaterialTheme.typography.bodySmall, color = colors.accentGlow, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("manage_channel_dialog")
            ) {
                // Custom Group assignment
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("and_custom_group"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customGroupInput,
                            onValueChange = { customGroupInput = it },
                            placeholder = { Text(tr("and_custom_group_ph")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manage_channel_group_input")
                        )
                        VortixTvButton(
                            label = tr("and_save"),
                            compact = true,
                            primary = true,
                            onClick = { onSaveCustomGroup(customGroupInput) },
                            modifier = Modifier.testTag("manage_channel_group_save")
                        )
                    }
                    if (existingCustomGroups.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingCustomGroups.forEach { cg ->
                                VortixPillChip(
                                    label = cg,
                                    selected = customGroupInput == cg,
                                    compact = true,
                                    onClick = {
                                        customGroupInput = cg
                                        onSaveCustomGroup(cg)
                                    }
                                )
                            }
                        }
                    }
                }

                // Custom EPG Channel ID Override
                val matchingEpgIds = remember(customEpgInput, availableEpgIds, channel.title) {
                    val query = customEpgInput.trim()
                    when {
                        query.length >= 2 -> availableEpgIds
                            .filter { it.contains(query, ignoreCase = true) }
                            .take(6)
                        query.isEmpty() -> {
                            val titleToken = channel.title
                                .replace(Regex("[^A-Za-z0-9 ]"), " ")
                                .split(Regex("\\s+"))
                                .firstOrNull { it.length >= 3 }
                            if (!titleToken.isNullOrBlank()) {
                                availableEpgIds
                                    .filter { it.contains(titleToken, ignoreCase = true) }
                                    .take(6)
                            } else {
                                emptyList()
                            }
                        }
                        else -> emptyList()
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("and_custom_epg_id"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customEpgInput,
                            onValueChange = { customEpgInput = it },
                            placeholder = {
                                Text(
                                    if (channel.epgChannelId.isNotBlank()) channel.epgChannelId else tr("and_xmltv_channel_id")
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manage_channel_epg_input")
                        )
                        VortixTvButton(
                            label = tr("and_apply"),
                            compact = true,
                            onClick = { onSaveCustomEpgId(customEpgInput) },
                            modifier = Modifier.testTag("manage_channel_epg_save")
                        )
                    }
                    if (matchingEpgIds.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("manage_channel_epg_suggestions")
                        ) {
                            matchingEpgIds.forEach { epgId ->
                                VortixPillChip(
                                    label = epgId,
                                    selected = customEpgInput.equals(epgId, ignoreCase = true),
                                    compact = true,
                                    onClick = {
                                        customEpgInput = epgId
                                        onSaveCustomEpgId(epgId)
                                    }
                                )
                            }
                        }
                    }
                }

                // Custom Logo URL Override
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("and_custom_logo_url"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customLogoInput,
                            onValueChange = { customLogoInput = it },
                            placeholder = { Text(tr("and_custom_logo_ph")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("manage_channel_logo_input")
                        )
                        VortixTvButton(
                            label = tr("and_apply"),
                            compact = true,
                            onClick = { onSaveCustomLogoUrl(customLogoInput) },
                            modifier = Modifier.testTag("manage_channel_logo_save")
                        )
                    }
                }

                // Favorite Ordering
                if (channel.isFavorite) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("and_favorite_position"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VortixTvButton(
                                label = tr("and_move_up"),
                                leadingIcon = Icons.Default.ArrowUpward,
                                compact = true,
                                onClick = { onMoveFavorite(true) },
                                modifier = Modifier.testTag("manage_channel_fav_up")
                            )
                            VortixTvButton(
                                label = tr("and_move_down"),
                                leadingIcon = Icons.Default.ArrowDownward,
                                compact = true,
                                onClick = { onMoveFavorite(false) },
                                modifier = Modifier.testTag("manage_channel_fav_down")
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                VortixTvButton(
                    label = tr("and_hide_channel_guide"),
                    leadingIcon = Icons.Default.VisibilityOff,
                    compact = true,
                    onClick = onHideChannel,
                    modifier = Modifier.fillMaxWidth().testTag("manage_channel_hide_button")
                )
            }
        },
        confirmButton = {
            VortixTvButton(label = tr("and_done"), compact = true, primary = true, onClick = onDismiss)
        }
    )
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleDvrDialog(
    channel: StreamItemEntity,
    program: EpgProgramEntity,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onDismiss: () -> Unit,
    onRemindMe: () -> Unit,
    onScheduleDvr: () -> Unit
) {
    val colors = LocalVortixColors.current
    val adjStart = program.startTimeMs + epgOffsetMs
    val adjEnd = program.endTimeMs + epgOffsetMs
    val durationMin = ((adjEnd - adjStart) / 60_000L).coerceAtLeast(1L)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 540.dp)
            .fillMaxWidth(0.92f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RatingGold)
                Text(tr("and_upcoming_program"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("schedule_dvr_dialog")
            ) {
                Text(program.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    text = "${channel.title}  •  ${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))} (${tr("and_n_minutes", "n" to durationMin)})",
                    style = VortixMonoStyle,
                    color = colors.accentGlow
                )
                if (program.description.isNotBlank()) {
                    Text(
                        text = program.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = tr("and_upcoming_program_desc"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted
                )
            }
        },
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VortixTvButton(
                    label = tr("and_schedule_dvr"),
                    leadingIcon = Icons.Default.Schedule,
                    compact = true,
                    onClick = onScheduleDvr,
                    modifier = Modifier.testTag("epg_schedule_dvr_button")
                )
                VortixTvButton(
                    label = tr("and_remind_me"),
                    leadingIcon = Icons.Default.NotificationsActive,
                    primary = true,
                    compact = true,
                    onClick = onRemindMe,
                    modifier = Modifier.testTag("epg_remind_me_button")
                )
            }
        },
        dismissButton = {
            VortixTvButton(label = tr("btn_cancel"), compact = true, onClick = onDismiss)
        }
    )
}
