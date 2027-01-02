package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.CustomGroupEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.LiveSortMode
import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.TvGuideActionTarget
import com.example.data.model.TvGuideButtonKey
import com.example.data.model.TvGuideKeyBindings
import com.example.data.model.VortixSettings
import com.example.data.model.effectiveName
import com.example.data.model.effectiveTitle
import com.example.data.parser.XmltvEpgParser
import com.example.i18n.tr
import com.example.player.ActiveRecordingState
import com.example.player.RefreshedStreamCredentials
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private enum class LiveSmartGroup { ALL, FAVORITES, RECENT }

private fun epgKeyCodeToDigitChar(keyCode: Int): Char? = when (keyCode) {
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
    isTelevision: Boolean = false,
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
    onAddSource: () -> Unit,
    customGroups: List<CustomGroupEntity> = emptyList(),
    customGroupCounts: Map<Long, Int> = emptyMap(),
    selectedCustomGroupId: Long? = null,
    onSelectCustomGroupById: (Long?) -> Unit = {},
    onCreateCustomGroup: suspend (String, Long) -> Long = { _, _ -> 0L },
    onDeleteCustomGroup: (Long) -> Unit = {},
    onToggleCustomGroupHidden: (CustomGroupEntity) -> Unit = {},
    onToggleCustomGroupLocked: (CustomGroupEntity) -> Unit = {},
    onToggleCategoryHidden: (CategoryEntity) -> Unit = {},
    onToggleCategoryLocked: (CategoryEntity) -> Unit = {},
    onReorderCategory: (CategoryEntity, Boolean) -> Unit = { _, _ -> },
    onReorderCustomGroup: (CustomGroupEntity, Boolean) -> Unit = { _, _ -> },
    onReorderChannel: (StreamItemEntity, List<StreamItemEntity>, Boolean) -> Unit = { _, _, _ -> },
    onBulkCopyOrMoveToCustomGroup: (List<Long>, Long, Long?) -> Unit = { _, _, _ -> },
    onBulkSetFavorites: (List<Long>, Boolean) -> Unit = { _, _ -> },
    onLoadChannelCatchUpDays: suspend (StreamItemEntity) -> List<EpgProgramEntity> = { emptyList() },
    onRefreshCredentials: ((StreamItemEntity) -> RefreshedStreamCredentials?)? = null,
    onOpenGlobalSearch: () -> Unit = {},
    onReturnToPlayer: () -> Unit = {},
    onSetGroupsSortMode: (LiveSortMode) -> Unit = {},
    onSetChannelsSortMode: (LiveSortMode) -> Unit = {},
    onVerifyParentalPin: (title: String, onUnlocked: () -> Unit) -> Unit = { _, cb -> cb() },
    onRenameChannel: (StreamItemEntity, String) -> Unit = { _, _ -> },
    onSetChannelEpgOffset: (StreamItemEntity, Int) -> Unit = { _, _ -> },
    onRenameCategory: (CategoryEntity, String) -> Unit = { _, _ -> },
    onRenameCustomGroup: (CustomGroupEntity, String) -> Unit = { _, _ -> },
    onCreateSeriesLinkRule: (titleQuery: String, channel: StreamItemEntity?) -> Unit = { _, _ -> }
) {
    val colors = LocalVortixColors.current
    val coroutineScope = rememberCoroutineScope()
    val groupsListState = rememberLazyListState()
    val epgGridListState = rememberLazyListState()

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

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

    var smartGroup by rememberSaveable { mutableStateOf(LiveSmartGroup.ALL) }
    var showGroupsPane by remember { mutableStateOf(!isTelevision) }
    var gridOnly by rememberSaveable { mutableStateOf(false) }
    var showGuideMenu by remember { mutableStateOf(false) }
    val groupsButton = remember { FocusRequester() }
    val selectedGroupFocus = remember { FocusRequester() }
    val channelFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }
    var focusGrid by remember { mutableStateOf(isTelevision) }
    var focusGroups by remember { mutableStateOf(false) }
    var gridHasFocus by remember { mutableStateOf(false) }
    var programHasFocus by remember { mutableStateOf(false) }
    val tvWindow = remember(nowMs / GuideWindow.HALF_HOUR) { GuideWindow(nowMs) }
    val initialScroll = with(LocalDensity.current) { tvWindow.initialScrollDp.dp.roundToPx() }
    val timelineScroll = rememberScrollState(if (isTelevision) initialScroll else 0)

    var groupSearchQuery by remember { mutableStateOf("") }
    var groupFilterExpanded by remember { mutableStateOf(false) }
    val lastWatched = settings.lastPlayedChannelId.takeIf { it > 0 } ?: recentChannels.firstOrNull()?.id
    var previousLastWatched by rememberSaveable { mutableStateOf(lastWatched) }
    var highlightedChannelId by rememberSaveable { mutableStateOf(if (isTelevision) lastWatched else null) }
    LaunchedEffect(lastWatched) {
        if (isTelevision && previousLastWatched != lastWatched && lastWatched != null) {
            previousLastWatched = lastWatched
            highlightedChannelId = lastWatched
            focusGrid = true
        }
    }
    var searchExpanded by remember { mutableStateOf(searchQuery.isNotBlank()) }
    var channelNumberBuffer by remember { mutableStateOf("") }

    // Modals & Interactive Management Modes
    var managingChannel by remember { mutableStateOf<StreamItemEntity?>(null) }
    var schedulingDvrTarget by remember { mutableStateOf<Pair<StreamItemEntity, EpgProgramEntity>?>(null) }
    var showCatchUpDaysForChannel by remember { mutableStateOf<StreamItemEntity?>(null) }
    var groupOptionsTarget by remember { mutableStateOf<GroupOptionsTarget?>(null) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var isReorderGroupsMode by remember { mutableStateOf(false) }
    var isBulkFavoritesMode by remember { mutableStateOf(false) }
    var isBulkCopyMoveMode by remember { mutableStateOf(false) }
    var isReorderChannelsMode by remember { mutableStateOf(false) }
    var selectedBulkChannelIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var bulkTransferMoveMode by remember { mutableStateOf<Boolean?>(null) }

    val hasSelectedCustomGroup = (selectedCustomGroupId != null && selectedCustomGroupId > 0L) || selectedCustomGroup.isNotBlank()

    // Clear bulk selection when switching active group/category so move source stays exact
    LaunchedEffect(selectedCategoryExtId, selectedCustomGroupId, selectedCustomGroup, smartGroup) {
        selectedBulkChannelIds = emptySet()
    }

    // If "All playlists" pill is hidden while 2+ providers exist and filter is 0L, auto-select first provider
    LaunchedEffect(settings.showAllPlaylistsCategory, providers, selectedProviderFilter) {
        if (!settings.showAllPlaylistsCategory && providers.size > 1 && selectedProviderFilter == 0L) {
            providers.firstOrNull()?.let { onSelectProviderFilter(it.id) }
        }
    }

    val entityGroupNamesLower = remember(customGroups) {
        customGroups.map { it.name.trim().lowercase(Locale.US) }.toSet()
    }
    val legacyCustomGroupNames = remember(customGroupNames, entityGroupNamesLower) {
        customGroupNames.filter { it.trim().lowercase(Locale.US) !in entityGroupNamesLower }
    }
    val allAssignableGroupNames = remember(customGroups, customGroupNames) {
        (customGroups.map { it.name } + customGroupNames)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    val filteredCustomGroups = remember(customGroups, groupSearchQuery) {
        val q = groupSearchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) customGroups else customGroups.filter { it.name.lowercase(Locale.US).contains(q) }
    }
    val filteredLegacyCustomGroups = remember(legacyCustomGroupNames, groupSearchQuery) {
        val q = groupSearchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) legacyCustomGroupNames else legacyCustomGroupNames.filter { it.lowercase(Locale.US).contains(q) }
    }
    val filteredCategories = remember(categories, groupSearchQuery) {
        val q = groupSearchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) categories else categories.filter {
            it.effectiveName().lowercase(Locale.US).contains(q) ||
                it.name.lowercase(Locale.US).contains(q)
        }
    }

    // Gracefully fall back to first visible group when built-in "All channels" or "Favorites" is hidden
    LaunchedEffect(
        settings.showAllChannelsCategory,
        settings.showFavoritesCategory,
        smartGroup,
        selectedCategoryExtId,
        selectedCustomGroupId,
        selectedCustomGroup,
        customGroups,
        legacyCustomGroupNames,
        categories,
        recentChannels.size
    ) {
        if (selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup) {
            val allHidden = smartGroup == LiveSmartGroup.ALL && !settings.showAllChannelsCategory
            val favHidden = smartGroup == LiveSmartGroup.FAVORITES && !settings.showFavoritesCategory
            if (allHidden || favHidden) {
                when {
                    settings.showAllChannelsCategory -> smartGroup = LiveSmartGroup.ALL
                    settings.showFavoritesCategory -> smartGroup = LiveSmartGroup.FAVORITES
                    recentChannels.isNotEmpty() -> smartGroup = LiveSmartGroup.RECENT
                    customGroups.isNotEmpty() -> onSelectCustomGroupById(customGroups.first().id)
                    legacyCustomGroupNames.isNotEmpty() -> onSelectCustomGroup(legacyCustomGroupNames.first())
                    categories.isNotEmpty() -> onSelectCategory(categories.first())
                }
            }
        }
    }

    val activeProviderLiveTotal = remember(providers, selectedProviderFilter, totalLiveCount) {
        if (selectedProviderFilter > 0L) {
            providers.firstOrNull { it.id == selectedProviderFilter }?.channelCount?.takeIf { it > 0 } ?: totalLiveCount
        } else {
            totalLiveCount
        }
    }

    val liveFavs = remember(favoriteChannels) {
        favoriteChannels.filter { it.contentType == ContentType.LIVE }
    }

    val displayedChannels = remember(
        smartGroup,
        selectedCategoryExtId,
        hasSelectedCustomGroup,
        customGroupChannels,
        channels,
        liveFavs,
        recentChannels,
        searchQuery,
        settings.channelNameEditorEnabled,
        settings.channelPrefixesToRemove,
        settings.channelSuffixesToRemove
    ) {
        val base = when {
            hasSelectedCustomGroup -> customGroupChannels
            selectedCategoryExtId.isNotEmpty() -> channels
            smartGroup == LiveSmartGroup.FAVORITES -> liveFavs
            smartGroup == LiveSmartGroup.RECENT -> recentChannels
            else -> channels
        }
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isNotEmpty() && (hasSelectedCustomGroup || (selectedCategoryExtId.isEmpty() && smartGroup != LiveSmartGroup.ALL))) {
            base.filter {
                it.effectiveTitle().lowercase(Locale.US).contains(q) ||
                    it.title.lowercase(Locale.US).contains(q) ||
                    displayChannelTitle(it, settings).lowercase(Locale.US).contains(q) ||
                    it.categoryName.lowercase(Locale.US).contains(q)
            }
        } else {
            base
        }
    }

    val previewIndex = remember(displayedChannels, highlightedChannelId) {
        val id = highlightedChannelId
        if (id == null) 0 else displayedChannels.indexOfFirst { it.id == id }.coerceAtLeast(0)
    }
    val previewChannel = displayedChannels.getOrNull(previewIndex)
    val editing = isBulkFavoritesMode || isBulkCopyMoveMode || isReorderChannelsMode
    val compactGrid = isTelevision && !editing
    val hasSchedule = epgPrograms.isNotEmpty()
    LaunchedEffect(compactGrid, initialScroll, programHasFocus) {
        if (compactGrid && !programHasFocus) timelineScroll.scrollTo(initialScroll)
    }

    fun returnToGrid() {
        if (!isTelevision) return
        showGroupsPane = false
        focusGroups = false
        groupFilterExpanded = false
        groupSearchQuery = ""
        focusGrid = true
    }

    fun openGroups() {
        showGroupsPane = true
        focusGrid = false
        focusGroups = isTelevision
    }

    // Include the section dividers in the lazy list index. Most playlists have more
    // categories than fit on screen, so compose the selected group before requesting focus.
    val groupIndex = remember(filteredCategories, filteredCustomGroups, filteredLegacyCustomGroups,
        selectedCategoryExtId, selectedCustomGroupId, selectedCustomGroup, smartGroup,
        settings.showAllChannelsCategory, settings.showFavoritesCategory, recentChannels.isNotEmpty()) {
        var index = 0
        val builtIn = !hasSelectedCustomGroup && selectedCategoryExtId.isEmpty()
        if (settings.showAllChannelsCategory) {
            if (builtIn && smartGroup == LiveSmartGroup.ALL) return@remember index
            index++
        }
        if (settings.showFavoritesCategory) {
            if (builtIn && smartGroup == LiveSmartGroup.FAVORITES) return@remember index
            index++
        }
        if (recentChannels.isNotEmpty()) {
            if (builtIn && smartGroup == LiveSmartGroup.RECENT) return@remember index
            index++
        }
        if (filteredCustomGroups.isNotEmpty() || filteredLegacyCustomGroups.isNotEmpty()) {
            index++
            for (group in filteredCustomGroups) {
                if (selectedCustomGroupId == group.id ||
                    (selectedCustomGroupId == null && selectedCustomGroup.equals(group.name, true))) return@remember index
                index++
            }
            for (name in filteredLegacyCustomGroups) {
                if (selectedCustomGroupId == null && selectedCustomGroup == name) return@remember index
                index++
            }
        }
        val categoryIndex = filteredCategories.indexOfFirst { it.externalId == selectedCategoryExtId }
        if (categoryIndex >= 0) index + 1 + categoryIndex else -1
    }

    LaunchedEffect(focusGroups, groupIndex) {
        if (!focusGroups) return@LaunchedEffect
        if (groupIndex >= 0) {
            if (groupsListState.layoutInfo.visibleItemsInfo.none { it.index == groupIndex }) {
                groupsListState.scrollToItem(groupIndex)
            }
            snapshotFlow { groupsListState.layoutInfo.visibleItemsInfo.any { it.index == groupIndex } }.first { it }
            selectedGroupFocus.requestFocus()
        } else {
            groupsButton.requestFocus()
        }
        focusGroups = false
    }

    LaunchedEffect(focusGrid, previewChannel?.id, previewIndex, editing) {
        if (!focusGrid) return@LaunchedEffect
        if (previewChannel == null) {
            groupsButton.requestFocus()
            return@LaunchedEffect
        }
        if (epgGridListState.layoutInfo.visibleItemsInfo.none { it.key == previewChannel.id }) {
            epgGridListState.scrollToItem((previewIndex - 2).coerceAtLeast(0))
        }
        snapshotFlow { epgGridListState.layoutInfo.visibleItemsInfo.any { it.key == previewChannel.id } }.first { it }
        // The removed lazy item can reclaim focus during placement. Wait for the
        // new list to place its focus target before moving away from the header.
        withFrameNanos { }
        channelFocus.requestFocus()
        focusGrid = false
    }

    LaunchedEffect(isTelevision, searchExpanded) {
        if (isTelevision && searchExpanded) searchFocus.requestFocus()
    }

    // Let asynchronous category/search results replace the previous list before restoring focus.
    LaunchedEffect(displayedChannels, editing) {
        if (isTelevision && !showGroupsPane && !searchExpanded && !editing &&
            previewChannel?.id != highlightedChannelId) {
            highlightedChannelId = previewChannel?.id
            focusGrid = true
        }
    }


    val groupFallbackLabel = tr("and_group")
    val favoritesLabel = tr("vcat_favorites")
    val recentLabel = tr("and_recent")
    val allChannelsLabel = tr("vcat_all_channels")

    val activeGroupLabel = remember(
        smartGroup,
        selectedCategoryExtId,
        selectedCustomGroupId,
        selectedCustomGroup,
        customGroups,
        categories,
        groupFallbackLabel,
        favoritesLabel,
        recentLabel,
        allChannelsLabel
    ) {
        when {
            selectedCustomGroupId != null && selectedCustomGroupId > 0L ->
                customGroups.firstOrNull { it.id == selectedCustomGroupId }?.name
                    ?: selectedCustomGroup.ifBlank { groupFallbackLabel }
            selectedCustomGroup.isNotBlank() -> selectedCustomGroup
            selectedCategoryExtId.isNotEmpty() -> categories.firstOrNull { it.externalId == selectedCategoryExtId }?.effectiveName() ?: groupFallbackLabel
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

    val isWideScreen = isTelevision || LocalConfiguration.current.screenWidthDp >= 620
    val recordingChannelIds = remember(activeRecordings) {
        activeRecordings.values.map { it.channelId }.toSet()
    }

    // Mode helpers
    fun enterBulkFavorites(toggle: Boolean = true) {
        val next = if (toggle) !isBulkFavoritesMode else true
        isBulkCopyMoveMode = false
        isReorderChannelsMode = false
        selectedBulkChannelIds = emptySet()
        isBulkFavoritesMode = next
    }

    fun enterBulkCopyMove(toggle: Boolean = true) {
        val next = if (toggle) !isBulkCopyMoveMode else true
        isBulkFavoritesMode = false
        isReorderChannelsMode = false
        selectedBulkChannelIds = emptySet()
        isBulkCopyMoveMode = next
    }

    fun enterReorderChannels(toggle: Boolean = true) {
        val next = if (toggle) !isReorderChannelsMode else true
        isBulkFavoritesMode = false
        isBulkCopyMoveMode = false
        selectedBulkChannelIds = emptySet()
        if (next) {
            onSetChannelsSortMode(LiveSortMode.MANUAL)
        }
        isReorderChannelsMode = next
    }

    fun openActiveGroupOptions() {
        val group = customGroups.firstOrNull { it.id == selectedCustomGroupId }
        val category = categories.firstOrNull { it.externalId == selectedCategoryExtId }
        groupOptionsTarget = when {
            group != null -> GroupOptionsTarget.Custom(group)
            category != null -> GroupOptionsTarget.Category(category)
            else -> GroupOptionsTarget.General
        }
    }

    fun openChannelOptions(target: StreamItemEntity) {
        if (settings.parentalLockEnabled && settings.parentalPin.isNotBlank() && settings.requirePinForChannelOptions) {
            onVerifyParentalPin("Channel Options") {
                managingChannel = target
            }
        } else {
            managingChannel = target
        }
    }

    // TV Guide Remote Control Key Bindings
    val tvGuideBindings = remember(settings.tvGuideKeyBindingsJson) {
        TvGuideKeyBindings.parse(settings.tvGuideKeyBindingsJson)
    }
    var consumedLongPressKey by remember { mutableIntStateOf(-1) }

    fun resolveGuideTarget(key: TvGuideButtonKey, fallback: TvGuideActionTarget): TvGuideActionTarget {
        val bound = TvGuideKeyBindings.resolve(key, tvGuideBindings)
        return if (bound != TvGuideActionTarget.DEFAULT) bound else fallback
    }

    fun executeTvGuideAction(target: TvGuideActionTarget): Boolean = when (target) {
        TvGuideActionTarget.DEFAULT -> false
        TvGuideActionTarget.RETURN_TO_PLAYER -> {
            onReturnToPlayer()
            true
        }
        TvGuideActionTarget.CHANNEL_OPTIONS -> {
            val ch = previewChannel ?: return false
            openChannelOptions(ch)
            true
        }
        TvGuideActionTarget.MANAGE_FAVORITES -> {
            enterBulkFavorites(toggle = true)
            true
        }
        TvGuideActionTarget.COPY_MOVE_CHANNELS -> {
            enterBulkCopyMove(toggle = true)
            true
        }
        TvGuideActionTarget.CATCHUP_DAYS -> {
            val ch = previewChannel ?: return false
            showCatchUpDaysForChannel = ch
            true
        }
        TvGuideActionTarget.OPEN_SEARCH -> {
            onOpenGlobalSearch()
            true
        }
        TvGuideActionTarget.TOGGLE_FAVORITE -> {
            val ch = previewChannel ?: return false
            onToggleFavorite(ch)
            true
        }
        TvGuideActionTarget.JUMP_TOP_GROUPS -> {
            showGroupsPane = true
            coroutineScope.launch {
                groupsListState.animateScrollToItem(0)
                if (isTelevision) groupsButton.requestFocus()
            }
            true
        }
    }

    val anyModalOpen = showGuideMenu || managingChannel != null ||
        schedulingDvrTarget != null ||
        showCatchUpDaysForChannel != null ||
        groupOptionsTarget != null ||
        showCreateGroupDialog ||
        bulkTransferMoveMode != null

    BackHandler(enabled = isTelevision && !anyModalOpen &&
        (showGroupsPane || editing || searchExpanded || programHasFocus || gridOnly || isReorderGroupsMode)) {
        when {
            isReorderGroupsMode -> isReorderGroupsMode = false
            groupFilterExpanded -> {
                groupFilterExpanded = false
                groupSearchQuery = ""
                focusGroups = true
            }
            showGroupsPane -> returnToGrid()
            editing -> {
                isBulkFavoritesMode = false
                isBulkCopyMoveMode = false
                isReorderChannelsMode = false
                selectedBulkChannelIds = emptySet()
                returnToGrid()
            }
            searchExpanded -> {
                onSearchChange("")
                searchExpanded = false
                returnToGrid()
            }
            programHasFocus -> returnToGrid()
            gridOnly -> {
                gridOnly = false
                returnToGrid()
            }
        }
    }

    fun commitChannelNumberJump(rawDigits: String) {
        val num = rawDigits.toIntOrNull()
        channelNumberBuffer = ""
        if (num == null || num <= 0) return
        val exactIdx = displayedChannels.indexOfFirst { it.channelNumber == num }
        val targetIdx = when {
            exactIdx >= 0 -> exactIdx
            num in 1..displayedChannels.size -> num - 1
            else -> -1
        }
        val targetChannel = displayedChannels.getOrNull(targetIdx)
            ?: channels.firstOrNull { it.channelNumber == num }
            ?: channels.getOrNull(num - 1)
        if (targetChannel != null) {
            highlightedChannelId = targetChannel.id
            if (targetIdx >= 0) {
                coroutineScope.launch { epgGridListState.animateScrollToItem(targetIdx) }
            }
            onPlayChannel(targetChannel, if (targetIdx >= 0) displayedChannels else channels)
        }
    }

    LaunchedEffect(channelNumberBuffer) {
        if (channelNumberBuffer.isEmpty()) return@LaunchedEffect
        delay(1_600L)
        commitChannelNumberJump(channelNumberBuffer)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                if (anyModalOpen) return@onPreviewKeyEvent false
                val native = keyEvent.nativeKeyEvent
                val code = native.keyCode
                val digit = epgKeyCodeToDigitChar(code)
                if (native.action == KeyEvent.ACTION_UP) {
                    if (consumedLongPressKey == code) {
                        consumedLongPressKey = -1
                        return@onPreviewKeyEvent true
                    }
                    if (!searchExpanded && !groupFilterExpanded && digit != null && channelNumberBuffer.isNotEmpty()) {
                        return@onPreviewKeyEvent true
                    }
                    return@onPreviewKeyEvent false
                }
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false

                val repeat = native.repeatCount
                if (repeat == 0 && consumedLongPressKey == code) {
                    consumedLongPressKey = -1
                }

                // 0-9 Channel-Number Quick Jump (only when no dialog/search input is open)
                if (!searchExpanded && !groupFilterExpanded && repeat == 0) {
                    if (digit != null) {
                        if (channelNumberBuffer.length < 5) {
                            channelNumberBuffer += digit
                        }
                        return@onPreviewKeyEvent true
                    }
                    if (channelNumberBuffer.isNotEmpty()) {
                        when (code) {
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER,
                            KeyEvent.KEYCODE_DPAD_CENTER -> {
                                commitChannelNumberJump(channelNumberBuffer)
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_DEL -> {
                                channelNumberBuffer = channelNumberBuffer.dropLast(1)
                                return@onPreviewKeyEvent true
                            }
                            KeyEvent.KEYCODE_BACK -> {
                                channelNumberBuffer = ""
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                }

                when (code) {
                    KeyEvent.KEYCODE_BACK -> {
                        if (repeat >= 1) {
                            if (consumedLongPressKey == code) return@onPreviewKeyEvent true
                            val target = resolveGuideTarget(TvGuideButtonKey.LONG_BACK, TvGuideActionTarget.RETURN_TO_PLAYER)
                            if (executeTvGuideAction(target)) {
                                consumedLongPressKey = code
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (!searchExpanded && !groupFilterExpanded && repeat >= 1 && (!isTelevision || gridHasFocus)) {
                            if (consumedLongPressKey == code) return@onPreviewKeyEvent true
                            if (isTelevision && TvGuideKeyBindings.resolve(TvGuideButtonKey.LONG_OK, tvGuideBindings) == TvGuideActionTarget.DEFAULT) {
                                consumedLongPressKey = code
                                showGuideMenu = true
                                return@onPreviewKeyEvent true
                            }
                            val target = resolveGuideTarget(TvGuideButtonKey.LONG_OK, TvGuideActionTarget.CHANNEL_OPTIONS)
                            if (executeTvGuideAction(target)) {
                                consumedLongPressKey = code
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (!searchExpanded && !groupFilterExpanded && repeat >= 1) {
                            if (consumedLongPressKey == code) return@onPreviewKeyEvent true
                            val target = resolveGuideTarget(TvGuideButtonKey.LONG_LEFT, TvGuideActionTarget.JUMP_TOP_GROUPS)
                            if (executeTvGuideAction(target)) {
                                consumedLongPressKey = code
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (!searchExpanded && !groupFilterExpanded && repeat >= 1) {
                            if (consumedLongPressKey == code) return@onPreviewKeyEvent true
                            val target = TvGuideKeyBindings.resolve(TvGuideButtonKey.LONG_RIGHT, tvGuideBindings)
                            if (executeTvGuideAction(target)) {
                                consumedLongPressKey = code
                                return@onPreviewKeyEvent true
                            }
                        }
                    }
                    KeyEvent.KEYCODE_MENU -> if (repeat == 0) {
                        if (isTelevision && previewChannel != null && TvGuideKeyBindings.resolve(TvGuideButtonKey.MENU_KEY, tvGuideBindings) == TvGuideActionTarget.DEFAULT) {
                            showGuideMenu = true
                            return@onPreviewKeyEvent true
                        }
                        val target = resolveGuideTarget(TvGuideButtonKey.MENU_KEY, TvGuideActionTarget.CHANNEL_OPTIONS)
                        if (executeTvGuideAction(target)) return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_PROG_RED -> if (repeat == 0) {
                        val target = TvGuideKeyBindings.resolve(TvGuideButtonKey.RED_KEY, tvGuideBindings)
                        if (executeTvGuideAction(target)) return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_PROG_GREEN -> if (repeat == 0) {
                        val target = TvGuideKeyBindings.resolve(TvGuideButtonKey.GREEN_KEY, tvGuideBindings)
                        if (executeTvGuideAction(target)) return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_PROG_YELLOW -> if (repeat == 0) {
                        val target = TvGuideKeyBindings.resolve(TvGuideButtonKey.YELLOW_KEY, tvGuideBindings)
                        if (executeTvGuideAction(target)) return@onPreviewKeyEvent true
                    }
                    KeyEvent.KEYCODE_PROG_BLUE -> if (repeat == 0) {
                        val target = TvGuideKeyBindings.resolve(TvGuideButtonKey.BLUE_KEY, tvGuideBindings)
                        if (executeTvGuideAction(target)) return@onPreviewKeyEvent true
                    }
                }
                false
            }
    ) {
    Column(
        verticalArrangement = Arrangement.spacedBy(if (isTelevision) 4.dp else 8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isWideScreen) {
                val groupsLabel = tr("and_groups")
                VortixTvButton(
                    label = groupsLabel,
                    leadingIcon = Icons.AutoMirrored.Filled.List,
                    compact = true,
                    onClick = {
                        if (!isTelevision) showGroupsPane = !showGroupsPane
                        else if (showGroupsPane) returnToGrid() else openGroups()
                    },
                    modifier = Modifier.focusRequester(groupsButton).testTag("live_toggle_groups")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = activeGroupLabel, style = MaterialTheme.typography.titleLarge,
                    color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val count = if (selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup &&
                    smartGroup == LiveSmartGroup.ALL && searchQuery.isBlank() && !isTelevision) {
                    maxOf(activeProviderLiveTotal, displayedChannels.size)
                } else displayedChannels.size
                Text(count.toString(), color = colors.textMuted, style = MaterialTheme.typography.bodyLarge)
            }

            if (isWideScreen && providers.size > 1 && !searchExpanded && searchQuery.isBlank()) {
                PlaylistMenu(providers, selectedProviderFilter, onSelectProviderFilter, "playlist_filter",
                    allowAll = settings.showAllPlaylistsCategory)
            }
            if (isTelevision && previewChannel != null) {
                VortixTvIconButton(
                    icon = if (gridOnly) Icons.Default.Visibility else Icons.Default.Fullscreen,
                    contentDescription = if (gridOnly) tr("and_preview") else tr("and_mv_fullscreen"),
                    selected = gridOnly, size = 36.dp, iconSize = 20.dp,
                    onClick = { gridOnly = !gridOnly; returnToGrid() },
                    modifier = Modifier.testTag("epg_toggle_fullscreen")
                )
                VortixTvIconButton(
                    icon = Icons.Default.MoreVert, contentDescription = tr("and_manage_channel"),
                    size = 36.dp, iconSize = 20.dp, onClick = { showGuideMenu = true },
                    modifier = Modifier.testTag("epg_guide_menu")
                )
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
                                returnToGrid()
                            },
                            size = 32.dp,
                            iconSize = 16.dp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .width(230.dp)
                        .focusRequester(searchFocus)
                        .testTag("live_search_input")
                )
            } else {
                VortixTvIconButton(
                    icon = Icons.Default.Search, contentDescription = tr("mode_search"),
                    size = 36.dp, iconSize = 20.dp,
                    onClick = { searchExpanded = true },
                    modifier = Modifier.testTag("live_search_toggle")
                )
            }
        }

        if (!isWideScreen && providers.size > 1) {
            PlaylistMenu(providers, selectedProviderFilter, onSelectProviderFilter, "playlist_filter",
                allowAll = settings.showAllPlaylistsCategory)
        }

        if (displayedChannels.isEmpty() && categories.isEmpty() && customGroups.isEmpty() && (!isTelevision || totalLiveCount == 0)) {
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
                val canShowVerticalSidebar = isTelevision || maxWidth >= 620.dp

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Vertical groups panel
                    if (showGroupsPane && canShowVerticalSidebar) {
                        VortixGlassPanel(
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(8.dp),
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                                .testTag("live_groups_sidebar")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Groups Header: + New Group & Group Options / Reorder Toggle
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    VortixTvButton(
                                        label = "+ New Group",
                                        leadingIcon = Icons.Default.CreateNewFolder,
                                        compact = true,
                                        onClick = { showCreateGroupDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("epg_new_group_button")
                                    )
                                    VortixTvIconButton(
                                        icon = if (isReorderGroupsMode) Icons.Default.Check else Icons.Default.Sort,
                                        contentDescription = if (isReorderGroupsMode) "Finish Reordering Groups" else "Group Options",
                                        tint = if (isReorderGroupsMode) DrmEmerald else Color.White,
                                        selected = isReorderGroupsMode,
                                        onClick = {
                                            if (isReorderGroupsMode) {
                                                isReorderGroupsMode = false
                                            } else {
                                                groupOptionsTarget = GroupOptionsTarget.General
                                            }
                                        },
                                        size = 36.dp,
                                        iconSize = 17.dp,
                                        modifier = Modifier.testTag("epg_groups_options_button")
                                    )
                                }

                                if (isReorderGroupsMode) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.accent.copy(alpha = 0.20f))
                                            .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Reordering Groups",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tr("and_done"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.accentGlow,
                                            modifier = Modifier
                                                .clickable { isReorderGroupsMode = false }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .testTag("epg_reorder_groups_done")
                                        )
                                    }
                                }

                                if (categories.size + customGroups.size > 12) {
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
                                    state = groupsListState,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    contentPadding = PaddingValues(bottom = 12.dp),
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    if (settings.showAllChannelsCategory) {
                                        item(key = "smart_all") {
                                            GroupSidebarRow(
                                                label = tr("vcat_all_channels"),
                                                // Provider.channelCount can include movies and radio.
                                                count = when {
                                                    !isTelevision -> activeProviderLiveTotal
                                                    selectedCategoryExtId.isEmpty() && searchQuery.isBlank() -> channels.size
                                                    selectedProviderFilter == 0L -> totalLiveCount
                                                    else -> null
                                                },
                                                selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.ALL,
                                                selectedFocus = if (isTelevision) selectedGroupFocus else null,
                                                icon = Icons.Default.LiveTv,
                                                onClick = {
                                                    if (!isReorderGroupsMode) returnToGrid()
                                                    smartGroup = LiveSmartGroup.ALL
                                                    onSelectCustomGroupById(null)
                                                    onSelectCategory(null)
                                                },
                                                modifier = Modifier.testTag("cat_all_live")
                                            )
                                        }
                                    }
                                    if (settings.showFavoritesCategory) {
                                        item(key = "smart_fav") {
                                            GroupSidebarRow(
                                                label = tr("vcat_favorites"),
                                                count = liveFavs.size,
                                                selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.FAVORITES,
                                                selectedFocus = if (isTelevision) selectedGroupFocus else null,
                                                icon = Icons.Default.Star,
                                                iconTint = RatingGold,
                                                onClick = {
                                                    if (!isReorderGroupsMode) returnToGrid()
                                                    smartGroup = LiveSmartGroup.FAVORITES
                                                    onSelectCustomGroupById(null)
                                                    onSelectCategory(null)
                                                },
                                                modifier = Modifier.testTag("cat_favorites_live")
                                            )
                                        }
                                    }
                                    if (recentChannels.isNotEmpty()) {
                                        item(key = "smart_recent") {
                                            GroupSidebarRow(
                                                label = tr("and_recent"),
                                                count = recentChannels.size,
                                                selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.RECENT,
                                                selectedFocus = if (isTelevision) selectedGroupFocus else null,
                                                icon = Icons.Default.History,
                                                iconTint = CatchUpSky,
                                                onClick = {
                                                    if (!isReorderGroupsMode) returnToGrid()
                                                    smartGroup = LiveSmartGroup.RECENT
                                                    onSelectCustomGroupById(null)
                                                    onSelectCategory(null)
                                                },
                                                modifier = Modifier.testTag("cat_recent_live")
                                            )
                                        }
                                    }
                                    if (filteredCustomGroups.isNotEmpty() || filteredLegacyCustomGroups.isNotEmpty()) {
                                        item(key = "custom_groups_div") {
                                            HorizontalDivider(
                                                color = Color.White.copy(alpha = 0.08f),
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                        }
                                        itemsIndexed(filteredCustomGroups, key = { _, g -> "cg_ent_${g.id}" }) { idx, group ->
                                            val isSelectedCg = selectedCustomGroupId == group.id ||
                                                (selectedCustomGroupId == null && selectedCustomGroup.equals(group.name, ignoreCase = true))
                                            GroupSidebarRow(
                                                label = group.name,
                                                count = customGroupCounts[group.id],
                                                selected = isSelectedCg,
                                                selectedFocus = if (isTelevision) selectedGroupFocus else null,
                                                icon = if (group.isLocked) Icons.Default.Lock else Icons.Default.FolderSpecial,
                                                iconTint = if (group.isLocked) RecordingRose else RatingGold,
                                                onClick = {
                                                    if (!isReorderGroupsMode) returnToGrid()
                                                    smartGroup = LiveSmartGroup.ALL
                                                    onSelectCustomGroupById(group.id)
                                                },
                                                onLongClick = {
                                                    groupOptionsTarget = GroupOptionsTarget.Custom(group)
                                                },
                                                onOpenOptions = {
                                                    groupOptionsTarget = GroupOptionsTarget.Custom(group)
                                                },
                                                isReorderMode = isReorderGroupsMode,
                                                canMoveUp = idx > 0,
                                                canMoveDown = idx < filteredCustomGroups.lastIndex,
                                                onMoveUp = { onReorderCustomGroup(group, true) },
                                                onMoveDown = { onReorderCustomGroup(group, false) },
                                                modifier = Modifier.testTag("cat_custom_id_${group.id}")
                                            )
                                        }
                                        items(filteredLegacyCustomGroups, key = { "cg_leg_$it" }) { cg ->
                                            GroupSidebarRow(
                                                label = cg,
                                                count = null,
                                                selected = selectedCustomGroupId == null && selectedCustomGroup == cg,
                                                selectedFocus = if (isTelevision) selectedGroupFocus else null,
                                                icon = Icons.Default.FolderSpecial,
                                                iconTint = RatingGold,
                                                onClick = {
                                                    if (!isReorderGroupsMode) returnToGrid()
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
                                        itemsIndexed(filteredCategories, key = { _, cat -> cat.id }) { idx, cat ->
                                            GroupSidebarRow(
                                                label = cat.effectiveName(),
                                                count = categoryCounts[cat.externalId],
                                                selected = selectedCategoryExtId == cat.externalId && !hasSelectedCustomGroup,
                                                selectedFocus = if (isTelevision) selectedGroupFocus else null,
                                                icon = when {
                                                    cat.isLocked -> Icons.Default.Lock
                                                    cat.isPinned -> Icons.Default.PushPin
                                                    else -> null
                                                },
                                                iconTint = if (cat.isLocked) RecordingRose else null,
                                                onClick = {
                                                    if (!isReorderGroupsMode) returnToGrid()
                                                    smartGroup = LiveSmartGroup.ALL
                                                    onSelectCustomGroupById(null)
                                                    onSelectCategory(cat)
                                                },
                                                onLongClick = {
                                                    groupOptionsTarget = GroupOptionsTarget.Category(cat)
                                                },
                                                onOpenOptions = {
                                                    groupOptionsTarget = GroupOptionsTarget.Category(cat)
                                                },
                                                isReorderMode = isReorderGroupsMode,
                                                canMoveUp = idx > 0,
                                                canMoveDown = idx < filteredCategories.lastIndex,
                                                onMoveUp = { onReorderCategory(cat, true) },
                                                onMoveDown = { onReorderCategory(cat, false) },
                                                modifier = Modifier.testTag("cat_live_${cat.id}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right Pane: Compact Category Chips (phones) + Preview Deck + Quick Tools + 2D EPG Grid
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isTelevision) 4.dp else 8.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        if (!canShowVerticalSidebar && (categories.isNotEmpty() || customGroups.isNotEmpty() || legacyCustomGroupNames.isNotEmpty())) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item(key = "mob_new_group") {
                                    VortixPillChip(
                                        label = "+ Group",
                                        selected = false,
                                        compact = true,
                                        leadingIcon = Icons.Default.CreateNewFolder,
                                        onClick = { showCreateGroupDialog = true },
                                        modifier = Modifier.testTag("epg_new_group_mobile")
                                    )
                                }
                                if (settings.showAllChannelsCategory) {
                                    item(key = "mob_all") {
                                        VortixPillChip(
                                            label = tr("scope_all"),
                                            selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.ALL,
                                            compact = true,
                                            onClick = {
                                                smartGroup = LiveSmartGroup.ALL
                                                onSelectCustomGroupById(null)
                                                onSelectCategory(null)
                                            },
                                            modifier = Modifier.testTag("cat_all_live")
                                        )
                                    }
                                }
                                if (settings.showFavoritesCategory) {
                                    item(key = "mob_fav") {
                                        VortixPillChip(
                                            label = tr("vcat_favorites"),
                                            selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.FAVORITES,
                                            compact = true,
                                            leadingIcon = Icons.Default.Star,
                                            onClick = {
                                                smartGroup = LiveSmartGroup.FAVORITES
                                                onSelectCustomGroupById(null)
                                                onSelectCategory(null)
                                            },
                                            modifier = Modifier.testTag("cat_favorites_live")
                                        )
                                    }
                                }
                                items(customGroups, key = { "cg_chip_id_${it.id}" }) { group ->
                                    val count = customGroupCounts[group.id]
                                    VortixPillChip(
                                        label = group.name,
                                        selected = selectedCustomGroupId == group.id ||
                                            (selectedCustomGroupId == null && selectedCustomGroup.equals(group.name, ignoreCase = true)),
                                        compact = true,
                                        leadingIcon = if (group.isLocked) Icons.Default.Lock else Icons.Default.FolderSpecial,
                                        badgeText = count?.takeIf { it > 0 }?.toString(),
                                        onClick = {
                                            smartGroup = LiveSmartGroup.ALL
                                            onSelectCustomGroupById(group.id)
                                        },
                                        modifier = Modifier.testTag("cat_custom_id_${group.id}")
                                    )
                                }
                                items(legacyCustomGroupNames, key = { "cg_chip_$it" }) { cg ->
                                    VortixPillChip(
                                        label = cg,
                                        selected = selectedCustomGroupId == null && selectedCustomGroup == cg,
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
                                        label = cat.effectiveName(),
                                        selected = selectedCategoryExtId == cat.externalId && !hasSelectedCustomGroup,
                                        compact = true,
                                        onClick = {
                                            smartGroup = LiveSmartGroup.ALL
                                            onSelectCustomGroupById(null)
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
                            if (previewChannel != null && !gridOnly) {
                                val previewPrograms = remember(
                                    previewChannel.id,
                                    previewChannel.customEpgChannelId,
                                    previewChannel.epgChannelId,
                                    epgByChannel,
                                    runtimeEpgAliases
                                ) {
                                    XmltvEpgParser.resolveChannelPrograms(previewChannel, epgByChannel, runtimeEpgAliases)
                                }
                                val previewEpgOffsetMs = effectiveEpgOffsetMs(settings, previewChannel)
                                val shiftedNow = nowMs - previewEpgOffsetMs
                                val previewNow = previewPrograms.firstOrNull { shiftedNow in it.startTimeMs until it.endTimeMs }
                                val previewNext = previewPrograms.firstOrNull { it.startTimeMs > shiftedNow }
                                val previewRec = previewChannel.id in recordingChannelIds
                                val cleanedPreviewTitle = remember(
                                    previewChannel.id,
                                    previewChannel.title,
                                    previewChannel.customTitle,
                                    settings.channelNameEditorEnabled,
                                    settings.channelPrefixesToRemove,
                                    settings.channelSuffixesToRemove
                                ) {
                                    displayChannelTitle(previewChannel, settings)
                                }

                                LiveEpgPreviewDeck(
                                    compact = isTelevision,
                                    channel = previewChannel,
                                    cleanedTitle = cleanedPreviewTitle,
                                    currentProgram = previewNow,
                                    nextProgram = previewNext,
                                    isRecording = previewRec,
                                    nowMs = nowMs,
                                    epgOffsetMs = previewEpgOffsetMs,
                                    timeFmt = timeFmt,
                                    settings = settings,
                                    showPreview = settings.showEpgPreview && !isMiniPlayerActive && !settings.lowRamMode,
                                    okHttpClient = okHttpClient,
                                    resolvePlayableUrl = resolvePlayableUrl,
                                    effectiveUserAgentFor = effectiveUserAgentFor,
                                    onRefreshCredentials = onRefreshCredentials,
                                    onWatchFullscreen = { onPlayChannel(previewChannel, displayedChannels) },
                                    onToggleFavorite = { onToggleFavorite(previewChannel) },
                                    onAddToMultiView = { onAddToMultiView(previewChannel) },
                                    onToggleRecord = { onToggleRecord(previewChannel, previewNow?.title ?: cleanedPreviewTitle) },
                                    onOpenCatchUpDays = { showCatchUpDaysForChannel = previewChannel },
                                    onManageChannel = { openChannelOptions(previewChannel) }
                                )
                            }

                            // Compact EPG Management & Bulk Mode Toolbar
                            when {
                                isBulkFavoritesMode -> {
                                    val favCountInView = remember(displayedChannels) {
                                        displayedChannels.count { it.isFavorite }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(RatingGold.copy(alpha = 0.14f))
                                            .border(1.dp, RatingGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("epg_bulk_favorites_bar")
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = RatingGold, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Manage Favorites ($favCountInView/${displayedChannels.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        VortixTvButton(
                                            label = "Fav All",
                                            compact = true,
                                            onClick = { onBulkSetFavorites(displayedChannels.map { it.id }, true) },
                                            modifier = Modifier.testTag("epg_bulk_fav_all")
                                        )
                                        VortixTvButton(
                                            label = tr("btn_clear"),
                                            compact = true,
                                            onClick = { onBulkSetFavorites(displayedChannels.map { it.id }, false) },
                                            modifier = Modifier.testTag("epg_bulk_fav_clear")
                                        )
                                        VortixTvButton(
                                            label = tr("and_done"),
                                            primary = true,
                                            compact = true,
                                            onClick = { isBulkFavoritesMode = false },
                                            modifier = Modifier.testTag("epg_bulk_favorites_done")
                                        )
                                    }
                                }

                                isReorderChannelsMode -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.accent.copy(alpha = 0.16f))
                                            .border(1.dp, colors.accent.copy(alpha = 0.60f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("epg_reorder_channels_bar")
                                    ) {
                                        Icon(Icons.Default.SwapVert, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Reorder Channels (Manual Order)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        VortixTvButton(
                                            label = tr("and_done"),
                                            primary = true,
                                            compact = true,
                                            onClick = { isReorderChannelsMode = false },
                                            modifier = Modifier.testTag("epg_reorder_channels_done")
                                        )
                                    }
                                }

                                !isBulkCopyMoveMode && !isTelevision -> {
                                    ChannelTools(
                                        sort = settings.channelsSortMode,
                                        onSort = onSetChannelsSortMode,
                                        onFavorites = { enterBulkFavorites(false) },
                                        onCopyMove = { enterBulkCopyMove(false) },
                                        onReorder = { enterReorderChannels(false) },
                                        onGroupOptions = { openActiveGroupOptions() }
                                    )
                                }
                            }

                            if (compactGrid) {
                                TvGuideRuler(tvWindow, nowMs, timeFmt, timelineScroll, hasSchedule)
                            } else {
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
                                        modifier = Modifier.width(if (isReorderChannelsMode || isBulkFavoritesMode) 268.dp else 218.dp)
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
                            }

                            // Bottom 2D Channel & EPG Grid
                            LazyColumn(
                                state = epgGridListState,
                                verticalArrangement = Arrangement.spacedBy(if (compactGrid) 4.dp else 8.dp),
                                contentPadding = if (compactGrid) PaddingValues(0.dp)
                                    else PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 24.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                                    .onFocusChanged { gridHasFocus = it.hasFocus }
                                    .then(if (compactGrid && hasSchedule) Modifier.guidePlayhead(tvWindow, nowMs, timelineScroll) else Modifier)
                                    .testTag("epg_grid")
                            ) {
                                itemsIndexed(displayedChannels, key = { _, ch -> ch.id }) { idx, ch ->
                                    val programs = remember(
                                        ch.id,
                                        ch.customEpgChannelId,
                                        ch.epgChannelId,
                                        epgByChannel,
                                        runtimeEpgAliases
                                    ) {
                                        XmltvEpgParser.resolveChannelPrograms(ch, epgByChannel, runtimeEpgAliases)
                                    }
                                    val cleanedTitle = remember(
                                        ch.id,
                                        ch.title,
                                        ch.customTitle,
                                        settings.channelNameEditorEnabled,
                                        settings.channelPrefixesToRemove,
                                        settings.channelSuffixesToRemove
                                    ) {
                                        displayChannelTitle(ch, settings)
                                    }
                                    val chEpgOffsetMs = effectiveEpgOffsetMs(settings, ch)
                                    val isRec = ch.id in recordingChannelIds
                                    val isSelected = previewChannel?.id == ch.id

                                    val channelModifier = if (isTelevision && isSelected) {
                                        Modifier.focusRequester(channelFocus)
                                    } else Modifier
                                    if (compactGrid) {
                                        TvGuideRow(
                                            channel = ch,
                                            title = cleanedTitle,
                                            programs = programs,
                                            window = tvWindow,
                                            now = nowMs,
                                            offset = chEpgOffsetMs,
                                            scroll = timelineScroll,
                                            selected = isSelected,
                                            recording = isRec,
                                            numbers = settings.showChannelNumbers,
                                            catchUp = ch.hasCatchUpSupport(),
                                            hasSchedule = hasSchedule,
                                            onHighlight = { highlightedChannelId = ch.id },
                                            onPlay = {
                                                highlightedChannelId = ch.id
                                                onPlayChannel(ch, displayedChannels)
                                            },
                                            onArchive = {
                                                highlightedChannelId = ch.id
                                                onPlayCatchUp(ch, it)
                                            },
                                            onSchedule = { schedulingDvrTarget = ch to it },
                                            onGroups = { openGroups() },
                                            onProgramFocus = { programHasFocus = it },
                                            channelModifier = channelModifier
                                        )
                                        return@itemsIndexed
                                    }

                                    EpgChannelRow(
                                        channelModifier = channelModifier,
                                        channel = ch,
                                        cleanedTitle = cleanedTitle,
                                        hasCatchUp = ch.hasCatchUpSupport(),
                                        programs = programs,
                                        isSelected = isSelected,
                                        isRecording = isRec,
                                        isWideViewport = isWideScreen,
                                        showChannelNumbers = settings.showChannelNumbers,
                                        nowMs = nowMs,
                                        epgOffsetMs = chEpgOffsetMs,
                                        timeFmt = timeFmt,
                                        sharedScrollState = timelineScroll,
                                        isBulkFavoritesMode = isBulkFavoritesMode,
                                        isBulkCopyMoveMode = isBulkCopyMoveMode,
                                        isBulkSelected = ch.id in selectedBulkChannelIds,
                                        isReorderChannelsMode = isReorderChannelsMode,
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < displayedChannels.lastIndex,
                                        onHighlight = { highlightedChannelId = ch.id },
                                        onPlay = {
                                            highlightedChannelId = ch.id
                                            onPlayChannel(ch, displayedChannels)
                                        },
                                        onPlayCatchUp = { prog -> onPlayCatchUp(ch, prog) },
                                        onOpenCatchUpDays = { showCatchUpDaysForChannel = ch },
                                        onScheduleProgram = { prog -> schedulingDvrTarget = ch to prog },
                                        onToggleFavorite = { onToggleFavorite(ch) },
                                        onToggleBulkSelect = {
                                            selectedBulkChannelIds = if (ch.id in selectedBulkChannelIds) {
                                                selectedBulkChannelIds - ch.id
                                            } else {
                                                selectedBulkChannelIds + ch.id
                                            }
                                        },
                                        onMoveUp = { onReorderChannel(ch, displayedChannels, true) },
                                        onMoveDown = { onReorderChannel(ch, displayedChannels, false) }
                                    )
                                }
                            }

                            // Bottom Action Bar for Bulk Copy / Move Channels Mode
                            if (isBulkCopyMoveMode) {
                                val allSelected = displayedChannels.isNotEmpty() && selectedBulkChannelIds.size >= displayedChannels.size
                                val canMoveOutOfCustomGroup = selectedCustomGroupId != null && selectedCustomGroupId > 0L
                                VortixGlassPanel(
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, colors.accentGlow.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                        .testTag("epg_bulk_copy_move_bar")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        VortixStatusBadge(
                                            text = "${selectedBulkChannelIds.size} selected",
                                            tint = colors.accentGlow
                                        )
                                        VortixTvButton(
                                            label = if (allSelected) tr("btn_clear") else "Select All",
                                            compact = true,
                                            onClick = {
                                                selectedBulkChannelIds = if (allSelected) {
                                                    emptySet()
                                                } else {
                                                    displayedChannels.map { it.id }.toSet()
                                                }
                                            },
                                            modifier = Modifier.testTag("epg_bulk_select_all_btn")
                                        )
                                        Spacer(Modifier.weight(1f))
                                        VortixTvButton(
                                            label = "Copy to Group",
                                            leadingIcon = Icons.Default.FolderSpecial,
                                            primary = true,
                                            compact = true,
                                            enabled = selectedBulkChannelIds.isNotEmpty(),
                                            onClick = { bulkTransferMoveMode = false },
                                            modifier = Modifier.testTag("epg_bulk_copy_action")
                                        )
                                        if (canMoveOutOfCustomGroup) {
                                            VortixTvButton(
                                                label = "Move to Group",
                                                leadingIcon = Icons.Default.DriveFileMove,
                                                compact = true,
                                                enabled = selectedBulkChannelIds.isNotEmpty(),
                                                onClick = { bulkTransferMoveMode = true },
                                                modifier = Modifier.testTag("epg_bulk_move_action")
                                            )
                                        }
                                        VortixTvButton(
                                            label = tr("and_done"),
                                            compact = true,
                                            onClick = {
                                                isBulkCopyMoveMode = false
                                                selectedBulkChannelIds = emptySet()
                                            },
                                            modifier = Modifier.testTag("epg_bulk_copy_move_done")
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

        if (channelNumberBuffer.isNotEmpty()) {
            val previewMatch = remember(channelNumberBuffer, displayedChannels, channels) {
                val num = channelNumberBuffer.toIntOrNull()
                if (num == null || num <= 0) null
                else displayedChannels.firstOrNull { it.channelNumber == num }
                    ?: displayedChannels.getOrNull(num - 1)
                    ?: channels.firstOrNull { it.channelNumber == num }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xEB0A0E17))
                    .border(1.5.dp, colors.accentGlow.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("epg_channel_number_osd")
            ) {
                Text(
                    text = "# $channelNumberBuffer",
                    style = VortixMonoStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                if (previewMatch != null) {
                    Text(
                        text = displayChannelTitle(previewMatch, settings),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 200.dp)
                    )
                }
            }
        }
    }

    LaunchedEffect(previewChannel == null) {
        if (previewChannel == null) showGuideMenu = false
    }
    if (showGuideMenu && previewChannel != null) {
        Dialog(onDismissRequest = { showGuideMenu = false }) {
            VortixGlassPanel(
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.width(350.dp).background(colors.canvasBackground, RoundedCornerShape(16.dp))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(displayChannelTitle(previewChannel, settings), style = MaterialTheme.typography.titleLarge,
                        color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val initialAction = remember { FocusRequester() }
                    LaunchedEffect(Unit) { initialAction.requestFocus() }
                    VortixTvButton(
                        label = tr("and_manage_channel"), leadingIcon = Icons.Default.Tune, compact = true,
                        onClick = { showGuideMenu = false; openChannelOptions(previewChannel) },
                        modifier = Modifier.fillMaxWidth().focusRequester(initialAction).testTag("epg_menu_channel")
                    )
                    VortixTvButton(
                        label = tr("help_favorite"),
                        leadingIcon = if (previewChannel.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                        compact = true, onClick = { showGuideMenu = false; onToggleFavorite(previewChannel) },
                        modifier = Modifier.fillMaxWidth().testTag("epg_menu_favorite")
                    )
                    if (previewChannel.hasCatchUpSupport()) {
                        VortixTvButton(
                            label = tr("and_catchup_archive"), leadingIcon = Icons.Rounded.History, compact = true,
                            onClick = { showGuideMenu = false; showCatchUpDaysForChannel = previewChannel },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = colors.glassBorder)
                    ChannelTools(
                        vertical = true,
                        sort = settings.channelsSortMode,
                        onSort = onSetChannelsSortMode,
                        onFavorites = { showGuideMenu = false; enterBulkFavorites(false); returnToGrid() },
                        onCopyMove = { showGuideMenu = false; enterBulkCopyMove(false); returnToGrid() },
                        onReorder = { showGuideMenu = false; enterReorderChannels(false); returnToGrid() },
                        onGroupOptions = { showGuideMenu = false; openActiveGroupOptions() }
                    )
                }
            }
        }
    }

    // Channel Options Modal (PIN-gated when parental lock + requirePinForChannelOptions enabled)
    val channelToManage = managingChannel
    if (channelToManage != null) {
        val cleanedManageTitle = displayChannelTitle(channelToManage, settings)
        ManageChannelDialog(
            channel = channelToManage,
            cleanedTitle = cleanedManageTitle,
            existingCustomGroups = allAssignableGroupNames,
            availableEpgIds = availableEpgIds,
            onDismiss = { managingChannel = null },
            onOpenCatchUpDays = {
                managingChannel = null
                showCatchUpDaysForChannel = channelToManage
            },
            onRenameChannel = { newTitle ->
                val trimmed = newTitle.trim()
                onRenameChannel(channelToManage, trimmed)
                managingChannel = channelToManage.copy(customTitle = trimmed)
            },
            onSetChannelEpgOffset = { newOffset ->
                val clamped = newOffset.coerceIn(-720, 720)
                onSetChannelEpgOffset(channelToManage, clamped)
                managingChannel = channelToManage.copy(epgOffsetMinutes = clamped)
            },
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

    // Upcoming Program Schedule / Reminder Dialog
    val dvrTarget = schedulingDvrTarget
    if (dvrTarget != null) {
        ScheduleDvrDialog(
            channel = dvrTarget.first,
            cleanedChannelTitle = displayChannelTitle(dvrTarget.first, settings),
            program = dvrTarget.second,
            epgOffsetMs = effectiveEpgOffsetMs(settings, dvrTarget.first),
            timeFmt = timeFmt,
            onDismiss = { schedulingDvrTarget = null },
            onRemindMe = {
                onScheduleReminder(dvrTarget.first, dvrTarget.second)
                schedulingDvrTarget = null
            },
            onScheduleDvr = {
                onScheduleDvr(dvrTarget.first, dvrTarget.second)
                schedulingDvrTarget = null
            },
            onSeriesLink = {
                onCreateSeriesLinkRule(dvrTarget.second.title, dvrTarget.first)
                schedulingDvrTarget = null
            }
        )
    }

    // 7-Day Catch-Up Days & Program Schedule Sheet
    val catchUpChannel = showCatchUpDaysForChannel
    if (catchUpChannel != null) {
        val fallbackPrograms = remember(catchUpChannel.id, epgByChannel, runtimeEpgAliases) {
            XmltvEpgParser.resolveChannelPrograms(catchUpChannel, epgByChannel, runtimeEpgAliases)
        }
        CatchUpDaysDialog(
            channel = catchUpChannel,
            cleanedTitle = displayChannelTitle(catchUpChannel, settings),
            nowMs = nowMs,
            epgOffsetMs = effectiveEpgOffsetMs(settings, catchUpChannel),
            timeFmt = timeFmt,
            fallbackPrograms = fallbackPrograms,
            onLoadPrograms = { onLoadChannelCatchUpDays(catchUpChannel) },
            onDismiss = { showCatchUpDaysForChannel = null },
            onPlayCatchUp = { prog ->
                showCatchUpDaysForChannel = null
                onPlayCatchUp(catchUpChannel, prog)
            },
            onPlayLive = {
                showCatchUpDaysForChannel = null
                onPlayChannel(catchUpChannel, displayedChannels)
            },
            onScheduleProgram = { prog ->
                showCatchUpDaysForChannel = null
                schedulingDvrTarget = catchUpChannel to prog
            }
        )
    }

    // Group Options Modal (Category / Custom Group / General Sorting & Reordering)
    val optTarget = groupOptionsTarget
    if (optTarget != null) {
        GroupOptionsDialog(
            target = optTarget,
            providers = providers,
            currentGroupsSortMode = settings.groupsSortMode,
            isReorderGroupsMode = isReorderGroupsMode,
            onDismiss = { groupOptionsTarget = null },
            onCreateGroup = {
                groupOptionsTarget = null
                showCreateGroupDialog = true
            },
            onRenameGroup = { newName ->
                val trimmed = newName.trim()
                when (optTarget) {
                    is GroupOptionsTarget.Category -> {
                        onRenameCategory(optTarget.entity, trimmed)
                        groupOptionsTarget = GroupOptionsTarget.Category(optTarget.entity.copy(customName = trimmed))
                    }
                    is GroupOptionsTarget.Custom -> {
                        if (trimmed.isNotEmpty()) {
                            onRenameCustomGroup(optTarget.entity, trimmed)
                            groupOptionsTarget = GroupOptionsTarget.Custom(optTarget.entity.copy(name = trimmed))
                        }
                    }
                    GroupOptionsTarget.General -> Unit
                }
            },
            onToggleHidden = {
                when (optTarget) {
                    is GroupOptionsTarget.Category -> onToggleCategoryHidden(optTarget.entity)
                    is GroupOptionsTarget.Custom -> onToggleCustomGroupHidden(optTarget.entity)
                    GroupOptionsTarget.General -> Unit
                }
                groupOptionsTarget = null
            },
            onToggleLocked = {
                val performToggle: () -> Unit = {
                    when (optTarget) {
                        is GroupOptionsTarget.Category -> onToggleCategoryLocked(optTarget.entity)
                        is GroupOptionsTarget.Custom -> onToggleCustomGroupLocked(optTarget.entity)
                        GroupOptionsTarget.General -> Unit
                    }
                }
                val isLockedNow = when (optTarget) {
                    is GroupOptionsTarget.Category -> optTarget.entity.isLocked
                    is GroupOptionsTarget.Custom -> optTarget.entity.isLocked
                    GroupOptionsTarget.General -> false
                }
                groupOptionsTarget = null
                if (settings.parentalLockEnabled) {
                    onVerifyParentalPin(if (isLockedNow) "Unblock Group" else "Block Group") {
                        performToggle()
                    }
                } else {
                    performToggle()
                }
            },
            onDeleteCustomGroup = {
                if (optTarget is GroupOptionsTarget.Custom) {
                    onDeleteCustomGroup(optTarget.entity.id)
                }
                groupOptionsTarget = null
            },
            onSelectGroupsSortMode = { mode ->
                onSetGroupsSortMode(mode)
            },
            onToggleReorderGroupsMode = {
                val next = !isReorderGroupsMode
                if (next) {
                    onSetGroupsSortMode(LiveSortMode.MANUAL)
                    showGroupsPane = true
                }
                isReorderGroupsMode = next
                groupOptionsTarget = null
            },
            onOpenBulkFavorites = {
                groupOptionsTarget = null
                enterBulkFavorites(toggle = false)
            },
            onOpenBulkCopyMove = {
                groupOptionsTarget = null
                enterBulkCopyMove(toggle = false)
            },
            onOpenReorderChannels = {
                groupOptionsTarget = null
                enterReorderChannels(toggle = false)
            }
        )
    }

    // Create Custom Group Dialog (Name + Scope Picker: All Playlists vs Connected Provider)
    if (showCreateGroupDialog) {
        CreateCustomGroupDialog(
            providers = providers,
            initialScopeProviderId = selectedProviderFilter,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, scopeProviderId ->
                coroutineScope.launch {
                    val createdId = onCreateCustomGroup(name, scopeProviderId)
                    showCreateGroupDialog = false
                    if (createdId > 0L) {
                        smartGroup = LiveSmartGroup.ALL
                        onSelectCustomGroupById(createdId)
                    }
                }
            }
        )
    }

    // Destination Custom Group Picker Dialog for Bulk Copy / Move (with Inline + Create New Group)
    val isMoveTransfer = bulkTransferMoveMode
    if (isMoveTransfer != null) {
        val selectedIdsSnapshot = remember(selectedBulkChannelIds) { selectedBulkChannelIds.toList() }
        val moveFromId = if (isMoveTransfer) selectedCustomGroupId else null
        BulkDestinationGroupDialog(
            selectedCount = selectedIdsSnapshot.size,
            isMoveMode = isMoveTransfer,
            sourceCustomGroupId = moveFromId,
            customGroups = customGroups,
            customGroupCounts = customGroupCounts,
            providers = providers,
            defaultScopeProviderId = selectedProviderFilter,
            onDismiss = { bulkTransferMoveMode = null },
            onSelectGroup = { targetGroupId ->
                onBulkCopyOrMoveToCustomGroup(selectedIdsSnapshot, targetGroupId, moveFromId)
                bulkTransferMoveMode = null
                selectedBulkChannelIds = emptySet()
                isBulkCopyMoveMode = false
            },
            onCreateAndTransfer = { newName, scopeId ->
                coroutineScope.launch {
                    val createdId = onCreateCustomGroup(newName, scopeId)
                    if (createdId > 0L) {
                        onBulkCopyOrMoveToCustomGroup(selectedIdsSnapshot, createdId, moveFromId)
                        bulkTransferMoveMode = null
                        selectedBulkChannelIds = emptySet()
                        isBulkCopyMoveMode = false
                    }
                }
            }
        )
    }
}
