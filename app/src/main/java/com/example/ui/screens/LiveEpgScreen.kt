package com.example.ui.screens

import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.data.remote.ChannelLogoResolver
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.player.ActiveRecordingState
import com.example.player.RefreshedStreamCredentials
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
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class LiveSmartGroup { ALL, FAVORITES, RECENT }

private sealed interface GroupOptionsTarget {
    data class Category(val entity: CategoryEntity) : GroupOptionsTarget
    data class Custom(val entity: CustomGroupEntity) : GroupOptionsTarget
    data object General : GroupOptionsTarget
}

private fun StreamItemEntity.hasCatchUpSupport(): Boolean =
    catchupDays > 0 || catchupType.isNotBlank() || catchupSource.isNotBlank()

private fun effectiveEpgOffsetMs(settings: VortixSettings, channel: StreamItemEntity): Long =
    (settings.epgOffsetMinutes + channel.epgOffsetMinutes) * 60_000L

private fun displayChannelTitle(channel: StreamItemEntity, settings: VortixSettings): String =
    if (channel.customTitle.isNotBlank()) {
        channel.effectiveTitle()
    } else {
        ChannelNameCleaner.clean(channel.effectiveTitle(), settings)
    }

private fun formatEpgOffsetMinutes(minutes: Int): String {
    if (minutes == 0) return "0m"
    val sign = if (minutes > 0) "+" else "−"
    val absMin = abs(minutes)
    val hrs = absMin / 60
    val rem = absMin % 60
    return when {
        hrs > 0 && rem > 0 -> "$sign${hrs}h ${rem}m"
        hrs > 0 -> "$sign${hrs}h"
        else -> "$sign${rem}m"
    }
}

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

    var smartGroup by remember { mutableStateOf(LiveSmartGroup.ALL) }
    var showGroupsPane by remember { mutableStateOf(true) }
    var groupSearchQuery by remember { mutableStateOf("") }
    var groupFilterExpanded by remember { mutableStateOf(false) }
    var highlightedChannelId by remember { mutableStateOf<Long?>(null) }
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

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 620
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
            coroutineScope.launch { groupsListState.animateScrollToItem(0) }
            true
        }
    }

    val anyModalOpen = managingChannel != null ||
        schedulingDvrTarget != null ||
        showCatchUpDaysForChannel != null ||
        groupOptionsTarget != null ||
        showCreateGroupDialog ||
        bulkTransferMoveMode != null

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
                        if (!searchExpanded && !groupFilterExpanded && repeat >= 1) {
                            if (consumedLongPressKey == code) return@onPreviewKeyEvent true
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
                val badgeCount = if (
                    selectedCategoryExtId.isEmpty() &&
                    !hasSelectedCustomGroup &&
                    smartGroup == LiveSmartGroup.ALL &&
                    searchQuery.isBlank() &&
                    activeProviderLiveTotal > displayedChannels.size
                ) {
                    "$activeProviderLiveTotal CH"
                } else {
                    "${displayedChannels.size} CH"
                }
                VortixStatusBadge(badgeCount, colors.accentGlow)
                if (isWideScreen && (categories.isNotEmpty() || customGroups.isNotEmpty())) {
                    Text(
                        text = tr("and_n_groups", "n" to (categories.size + customGroups.size)),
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
                if (settings.showAllPlaylistsCategory) {
                    item {
                        VortixPillChip(
                            label = tr("and_all_playlists"),
                            selected = selectedProviderFilter == 0L,
                            compact = true,
                            onClick = { onSelectProviderFilter(0L) },
                            modifier = Modifier.testTag("playlist_filter_all")
                        )
                    }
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

        if (displayedChannels.isEmpty() && categories.isEmpty() && customGroups.isEmpty()) {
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
                    // TiviMate-Style Left Vertical Groups Panel (handles 900+ categories + Custom Groups)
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
                                                count = activeProviderLiveTotal,
                                                selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.ALL,
                                                icon = Icons.Default.LiveTv,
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
                                        item(key = "smart_fav") {
                                            GroupSidebarRow(
                                                label = tr("vcat_favorites"),
                                                count = liveFavs.size,
                                                selected = selectedCategoryExtId.isEmpty() && !hasSelectedCustomGroup && smartGroup == LiveSmartGroup.FAVORITES,
                                                icon = Icons.Default.Star,
                                                iconTint = RatingGold,
                                                onClick = {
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
                                                icon = Icons.Default.History,
                                                iconTint = CatchUpSky,
                                                onClick = {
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
                                                icon = if (group.isLocked) Icons.Default.Lock else Icons.Default.FolderSpecial,
                                                iconTint = if (group.isLocked) RecordingRose else RatingGold,
                                                onClick = {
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
                                        itemsIndexed(filteredCategories, key = { _, cat -> cat.id }) { idx, cat ->
                                            GroupSidebarRow(
                                                label = cat.effectiveName(),
                                                count = categoryCounts[cat.externalId],
                                                selected = selectedCategoryExtId == cat.externalId && !hasSelectedCustomGroup,
                                                icon = when {
                                                    cat.isLocked -> Icons.Default.Lock
                                                    cat.isPinned -> Icons.Default.PushPin
                                                    else -> null
                                                },
                                                iconTint = if (cat.isLocked) RecordingRose else null,
                                                onClick = {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                val previewEpgOffsetMs = effectiveEpgOffsetMs(settings, previewChannel)
                                val shiftedNow = nowMs - previewEpgOffsetMs
                                val previewNow = previewPrograms.firstOrNull { shiftedNow in it.startTimeMs..it.endTimeMs }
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

                                !isBulkCopyMoveMode -> {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        contentPadding = PaddingValues(horizontal = 2.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("epg_quick_toolbar")
                                    ) {
                                        item(key = "tool_favs") {
                                            VortixPillChip(
                                                label = "Manage Favorites",
                                                selected = false,
                                                leadingIcon = Icons.Default.Star,
                                                compact = true,
                                                onClick = { enterBulkFavorites(toggle = false) },
                                                modifier = Modifier.testTag("epg_bulk_favorites_btn")
                                            )
                                        }
                                        item(key = "tool_copymove") {
                                            VortixPillChip(
                                                label = "Copy / Move",
                                                selected = false,
                                                leadingIcon = Icons.Default.DriveFileMove,
                                                compact = true,
                                                onClick = { enterBulkCopyMove(toggle = false) },
                                                modifier = Modifier.testTag("epg_bulk_copy_move_btn")
                                            )
                                        }
                                        item(key = "tool_reorder") {
                                            VortixPillChip(
                                                label = "Reorder",
                                                selected = false,
                                                leadingIcon = Icons.Default.SwapVert,
                                                compact = true,
                                                onClick = { enterReorderChannels(toggle = false) },
                                                modifier = Modifier.testTag("epg_reorder_channels_btn")
                                            )
                                        }
                                        item(key = "tool_sort") {
                                            val nextSort = remember(settings.channelsSortMode) {
                                                val all = LiveSortMode.entries
                                                all[(settings.channelsSortMode.ordinal + 1) % all.size]
                                            }
                                            VortixPillChip(
                                                label = "Sort: ${settings.channelsSortMode.label}",
                                                selected = settings.channelsSortMode != LiveSortMode.PLAYLIST_ORDER,
                                                leadingIcon = Icons.Default.Sort,
                                                compact = true,
                                                onClick = { onSetChannelsSortMode(nextSort) },
                                                modifier = Modifier.testTag("epg_channels_sort_btn")
                                            )
                                        }
                                        item(key = "tool_group_opts") {
                                            val activeTarget: GroupOptionsTarget = remember(
                                                selectedCustomGroupId,
                                                selectedCategoryExtId,
                                                customGroups,
                                                categories
                                            ) {
                                                val cg = selectedCustomGroupId?.let { id -> customGroups.firstOrNull { it.id == id } }
                                                val cat = selectedCategoryExtId.takeIf { it.isNotEmpty() }
                                                    ?.let { ext -> categories.firstOrNull { it.externalId == ext } }
                                                when {
                                                    cg != null -> GroupOptionsTarget.Custom(cg)
                                                    cat != null -> GroupOptionsTarget.Category(cat)
                                                    else -> GroupOptionsTarget.General
                                                }
                                            }
                                            VortixPillChip(
                                                label = "Group Options",
                                                selected = false,
                                                leadingIcon = Icons.Default.Tune,
                                                compact = true,
                                                onClick = { groupOptionsTarget = activeTarget },
                                                modifier = Modifier.testTag("epg_active_group_options_btn")
                                            )
                                        }
                                    }
                                }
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

                            // Bottom 2D Channel & EPG Grid
                            LazyColumn(
                                state = epgGridListState,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 24.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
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

                                    EpgChannelRow(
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

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupSidebarRow(
    label: String,
    count: Int?,
    selected: Boolean,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onOpenOptions: (() -> Unit)? = null,
    isReorderMode: Boolean = false,
    canMoveUp: Boolean = true,
    canMoveDown: Boolean = true,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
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
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .weight(1f)
                .clip(shape)
                .background(bg)
                .border(
                    width = if (isFocused) 2.dp else if (selected) 1.dp else 0.dp,
                    color = if (isFocused) Color.White else if (selected) colors.accent else Color.Transparent,
                    shape = shape
                )
                .onFocusChanged { isFocused = it.isFocused }
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick
                        )
                    } else {
                        Modifier.clickable(onClick = onClick)
                    }
                )
                .padding(horizontal = 8.dp, vertical = 8.dp)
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

        if (isReorderMode && (onMoveUp != null || onMoveDown != null)) {
            VortixTvIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = tr("and_move_up"),
                tint = if (canMoveUp) Color.White else colors.textMuted.copy(alpha = 0.35f),
                onClick = { if (canMoveUp) onMoveUp?.invoke() },
                size = 26.dp,
                iconSize = 14.dp,
                modifier = Modifier.alpha(if (canMoveUp) 1f else 0.45f)
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = tr("and_move_down"),
                tint = if (canMoveDown) Color.White else colors.textMuted.copy(alpha = 0.35f),
                onClick = { if (canMoveDown) onMoveDown?.invoke() },
                size = 26.dp,
                iconSize = 14.dp,
                modifier = Modifier.alpha(if (canMoveDown) 1f else 0.45f)
            )
        } else if (onOpenOptions != null) {
            VortixTvIconButton(
                icon = Icons.Default.MoreVert,
                contentDescription = "Group options",
                tint = colors.textMuted,
                onClick = onOpenOptions,
                size = 26.dp,
                iconSize = 14.dp
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun LiveEpgPreviewDeck(
    channel: StreamItemEntity,
    cleanedTitle: String,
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
    onRefreshCredentials: ((StreamItemEntity) -> RefreshedStreamCredentials?)? = null,
    onWatchFullscreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToMultiView: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onManageChannel: () -> Unit = {}
) {
    val context = LocalContext.current

    var isMuted by remember { mutableStateOf(false) }
    var isBuffering by remember(channel.id) { mutableStateOf(true) }
    var candidateIndex by remember(channel.id) { mutableIntStateOf(0) }
    var previewUrlOverride by remember(channel.id, candidateIndex) { mutableStateOf<String?>(null) }
    var lastPreparedPreviewUrl by remember(channel.id, candidateIndex) { mutableStateOf("") }
    var autoTsToHlsTried by remember(channel.id, candidateIndex) { mutableStateOf(false) }
    val candidates = remember(channel.id, channel.backupLinksJson) {
        VortixDrmEngine.extractFailoverCandidates(channel)
    }

    val previewPlayer = remember(showPreview, settings.preferHardwareDecoding, settings.audioPassthroughEnabled) {
        if (showPreview) {
            VortixPlayerFactory.createPlayer(
                context = context,
                bufferProfile = BufferProfile.LOW_LATENCY,
                preferHardwareDecoding = settings.preferHardwareDecoding,
                preferredAudioLanguage = settings.preferredAudioLanguage,
                preferredSubtitleLanguage = settings.preferredSubtitleLanguage,
                handleAudioFocus = false,
                audioPassthroughEnabled = settings.audioPassthroughEnabled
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

    DisposableEffect(previewPlayer, channel.id, candidates.size, lastPreparedPreviewUrl) {
        val p = previewPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
            }

            override fun onPlayerError(error: PlaybackException) {
                val hlsUrl = if (!autoTsToHlsTried && lastPreparedPreviewUrl.isNotBlank()) {
                    VortixPlayerFactory.buildTsToHlsFallbackUrl(lastPreparedPreviewUrl)
                } else null
                if (hlsUrl != null && hlsUrl != lastPreparedPreviewUrl) {
                    autoTsToHlsTried = true
                    previewUrlOverride = hlsUrl
                    isBuffering = true
                } else if (candidateIndex + 1 < candidates.size) {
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
    LaunchedEffect(previewPlayer, channel.id, candidateIndex, previewUrlOverride, settings.userAgentPreset) {
        val p = previewPlayer ?: return@LaunchedEffect
        isBuffering = true
        if (candidateIndex == 0 && previewUrlOverride == null) delay(450L)
        val activeCandidate = candidates.getOrNull(candidateIndex) ?: channel
        val resolved = previewUrlOverride ?: if (candidateIndex == 0) {
            runCatching { resolvePlayableUrl(activeCandidate) }.getOrDefault(activeCandidate.streamUrl)
        } else {
            activeCandidate.streamUrl
        }
        lastPreparedPreviewUrl = resolved
        VortixPlayerFactory.prepareStream(
            player = p,
            context = context,
            okHttpClient = okHttpClient,
            stream = activeCandidate,
            resolvedUrl = resolved,
            defaultUserAgent = effectiveUserAgentFor(activeCandidate),
            credentialRefresher = onRefreshCredentials?.let { fn -> { _ -> fn(activeCandidate) } }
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
                        cleanedTitle = cleanedTitle,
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
                        onOpenCatchUpDays = onOpenCatchUpDays,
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
                        cleanedTitle = cleanedTitle,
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
                        onOpenCatchUpDays = onOpenCatchUpDays,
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
    cleanedTitle: String,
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
    onOpenCatchUpDays: () -> Unit = {},
    onManageChannel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val hasCatchUp = channel.hasCatchUpSupport()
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
                    title = cleanedTitle,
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
                        if (hasCatchUp) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = tr("title_catchup_avail"),
                                tint = CatchUpSky,
                                modifier = Modifier.size(15.dp)
                            )
                        }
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
                        text = cleanedTitle,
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
            if (hasCatchUp) {
                VortixTvIconButton(
                    icon = Icons.Rounded.History,
                    contentDescription = "Catch-Up Days",
                    tint = CatchUpSky,
                    onClick = onOpenCatchUpDays,
                    size = 36.dp,
                    iconSize = 17.dp,
                    modifier = Modifier.testTag("epg_preview_catchup_button")
                )
            }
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
    cleanedTitle: String,
    hasCatchUp: Boolean,
    programs: List<EpgProgramEntity>,
    isSelected: Boolean,
    isRecording: Boolean,
    isWideViewport: Boolean,
    showChannelNumbers: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    sharedScrollState: ScrollState,
    isBulkFavoritesMode: Boolean = false,
    isBulkCopyMoveMode: Boolean = false,
    isBulkSelected: Boolean = false,
    isReorderChannelsMode: Boolean = false,
    canMoveUp: Boolean = true,
    canMoveDown: Boolean = true,
    onHighlight: () -> Unit,
    onPlay: () -> Unit,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onScheduleProgram: (EpgProgramEntity) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onToggleBulkSelect: () -> Unit = {},
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val shiftedNow = nowMs - epgOffsetMs
    val visiblePrograms = remember(programs, shiftedNow / 3_600_000L, epgOffsetMs) {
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
        // Optional Interactive Mode Controls beside Channel Tile
        if (isBulkFavoritesMode) {
            VortixTvIconButton(
                icon = if (channel.isFavorite) Icons.Default.Star else Icons.Outlined.StarOutline,
                contentDescription = tr("help_favorite"),
                tint = if (channel.isFavorite) RatingGold else Color.White,
                selected = channel.isFavorite,
                onClick = onToggleFavorite,
                size = 36.dp,
                iconSize = 19.dp,
                modifier = Modifier.testTag("epg_bulk_fav_toggle_${channel.id}")
            )
        } else if (isReorderChannelsMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                VortixTvIconButton(
                    icon = Icons.Default.ArrowUpward,
                    contentDescription = tr("and_move_up"),
                    tint = if (canMoveUp) Color.White else colors.textMuted.copy(alpha = 0.35f),
                    onClick = { if (canMoveUp) onMoveUp() },
                    size = 30.dp,
                    iconSize = 16.dp,
                    modifier = Modifier
                        .alpha(if (canMoveUp) 1f else 0.45f)
                        .testTag("epg_reorder_up_${channel.id}")
                )
                VortixTvIconButton(
                    icon = Icons.Default.ArrowDownward,
                    contentDescription = tr("and_move_down"),
                    tint = if (canMoveDown) Color.White else colors.textMuted.copy(alpha = 0.35f),
                    onClick = { if (canMoveDown) onMoveDown() },
                    size = 30.dp,
                    iconSize = 16.dp,
                    modifier = Modifier
                        .alpha(if (canMoveDown) 1f else 0.45f)
                        .testTag("epg_reorder_down_${channel.id}")
                )
            }
        }

        // Channel Tile with Logo + Optional Checkbox / #Num / Catch-Up Clock Icon + Cleaned Title
        VortixGlassCard(
            onClick = {
                when {
                    isBulkFavoritesMode -> onToggleFavorite()
                    isBulkCopyMoveMode -> onToggleBulkSelect()
                    isReorderChannelsMode -> onHighlight()
                    isSelected -> onPlay()
                    else -> onHighlight()
                }
            },
            onFocused = onHighlight,
            selected = isSelected || (isBulkCopyMoveMode && isBulkSelected) || (isBulkFavoritesMode && channel.isFavorite),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .width(214.dp)
                .testTag("epg_channel_${channel.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBulkCopyMoveMode) {
                    Icon(
                        imageVector = if (isBulkSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = if (isBulkSelected) "Selected" else "Not selected",
                        tint = if (isBulkSelected) colors.accentGlow else colors.textMuted,
                        modifier = Modifier
                            .size(20.dp)
                            .testTag("epg_bulk_select_${channel.id}")
                    )
                }
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = cleanedTitle,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = cleanedTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasCatchUp) {
                            var clockFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (clockFocused) Color.White else CatchUpSky.copy(alpha = 0.14f))
                                    .onFocusChanged { clockFocused = it.isFocused }
                                    .clickable(onClick = onOpenCatchUpDays)
                                    .testTag("epg_catchup_icon_${channel.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = "Catch-Up Days",
                                    tint = if (clockFocused) Color.Black else CatchUpSky,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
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
                    onClick = {
                        when {
                            isBulkFavoritesMode -> onToggleFavorite()
                            isBulkCopyMoveMode -> onToggleBulkSelect()
                            else -> onPlay()
                        }
                    },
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
                                text = cleanedTitle,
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
                    val isPastArchive = adjEnd < nowMs && (prog.hasArchive || hasCatchUp)
                    val pct = if (isLive && adjEnd > adjStart) {
                        ((nowMs - adjStart).toFloat() / (adjEnd - adjStart).toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    VortixGlassCard(
                        onClick = {
                            when {
                                isBulkFavoritesMode -> onToggleFavorite()
                                isBulkCopyMoveMode -> onToggleBulkSelect()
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

private data class CatchUpDayBucket(
    val dayKey: Long,
    val label: String,
    val programs: List<EpgProgramEntity>
)

private fun startOfLocalDayMs(epochMs: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = epochMs
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

@Composable
private fun CatchUpDaysDialog(
    channel: StreamItemEntity,
    cleanedTitle: String,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    fallbackPrograms: List<EpgProgramEntity>,
    onLoadPrograms: suspend () -> List<EpgProgramEntity>,
    onDismiss: () -> Unit,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onPlayLive: () -> Unit,
    onScheduleProgram: (EpgProgramEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    val dayFmt = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }
    var isLoading by remember(channel.id) { mutableStateOf(true) }
    var loadedPrograms by remember(channel.id) { mutableStateOf<List<EpgProgramEntity>>(emptyList()) }

    LaunchedEffect(channel.id) {
        isLoading = true
        val fetched = runCatching { onLoadPrograms() }.getOrDefault(emptyList())
        loadedPrograms = if (fetched.isNotEmpty()) fetched else fallbackPrograms
        isLoading = false
    }

    val dayBuckets = remember(loadedPrograms, nowMs, epgOffsetMs) {
        val todayStart = startOfLocalDayMs(nowMs)
        val dayMs = 24L * 60L * 60L * 1000L
        val byDay = loadedPrograms
            .sortedBy { it.startTimeMs }
            .groupBy { startOfLocalDayMs(it.startTimeMs + epgOffsetMs) }

        val standardDays = (0..6).map { offset -> todayStart - offset * dayMs }
        val extraDays = byDay.keys.filter { it !in standardDays && it <= todayStart + dayMs }
        val orderedDays = (standardDays + extraDays).distinct().sortedDescending()

        orderedDays.map { dayKey ->
            val diffDays = ((todayStart - dayKey) / dayMs).toInt()
            val label = when (diffDays) {
                0 -> "Today"
                1 -> "Yesterday"
                else -> dayFmt.format(Date(dayKey))
            }
            CatchUpDayBucket(
                dayKey = dayKey,
                label = label,
                programs = byDay[dayKey].orEmpty()
            )
        }
    }

    var selectedDayKey by remember(channel.id, dayBuckets.size) {
        val defaultBucket = dayBuckets.firstOrNull { it.programs.isNotEmpty() } ?: dayBuckets.firstOrNull()
        mutableLongStateOf(defaultBucket?.dayKey ?: startOfLocalDayMs(nowMs))
    }

    val activeBucket = remember(dayBuckets, selectedDayKey) {
        dayBuckets.firstOrNull { it.dayKey == selectedDayKey } ?: dayBuckets.firstOrNull()
    }
    val hasCatchUp = channel.hasCatchUpSupport()
    val resolvedLogo = remember(channel.id, channel.customLogoUrl, channel.logoUrl) {
        ChannelLogoResolver.resolveLogoUrl(channel)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 780.dp)
            .fillMaxWidth(0.94f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VortixChannelLogoBox(
                    logoUrl = resolvedLogo,
                    title = cleanedTitle,
                    fallbackIcon = Icons.Default.LiveTv,
                    compact = true,
                    modifier = Modifier
                        .size(width = 44.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(18.dp))
                        Text("Catch-Up Days & Schedule", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                    Text(
                        text = buildString {
                            append(cleanedTitle)
                            if (channel.catchupDays > 0) append(" • ${channel.catchupDays}d Archive")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 460.dp)
                    .testTag("catchup_days_dialog")
            ) {
                val wideSheet = maxWidth >= 520.dp
                if (isLoading) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = CatchUpSky, strokeWidth = 2.5.dp)
                            Text("Loading 7-day schedule…", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                        }
                    }
                } else if (wideSheet) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Left Rail: Days List
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .width(172.dp)
                                .fillMaxHeight()
                                .testTag("catchup_days_list")
                        ) {
                            items(dayBuckets, key = { it.dayKey }) { bucket ->
                                val archiveCount = bucket.programs.count { prog ->
                                    val adjEnd = prog.endTimeMs + epgOffsetMs
                                    adjEnd <= nowMs && (prog.hasArchive || hasCatchUp)
                                }
                                GroupSidebarRow(
                                    label = bucket.label,
                                    count = if (archiveCount > 0) archiveCount else bucket.programs.size.takeIf { it > 0 },
                                    selected = bucket.dayKey == activeBucket?.dayKey,
                                    icon = Icons.Rounded.History,
                                    iconTint = if (archiveCount > 0) CatchUpSky else colors.textMuted,
                                    onClick = { selectedDayKey = bucket.dayKey },
                                    modifier = Modifier.testTag("catchup_day_${bucket.dayKey}")
                                )
                            }
                        }

                        // Right Pane: Vertical Program Schedule for Selected Day
                        CatchUpDayScheduleList(
                            programs = activeBucket?.programs.orEmpty(),
                            hasCatchUp = hasCatchUp,
                            nowMs = nowMs,
                            epgOffsetMs = epgOffsetMs,
                            timeFmt = timeFmt,
                            onPlayCatchUp = onPlayCatchUp,
                            onPlayLive = onPlayLive,
                            onScheduleProgram = onScheduleProgram,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().testTag("catchup_days_list")
                        ) {
                            items(dayBuckets, key = { it.dayKey }) { bucket ->
                                VortixPillChip(
                                    label = bucket.label,
                                    selected = bucket.dayKey == activeBucket?.dayKey,
                                    badgeText = bucket.programs.size.takeIf { it > 0 }?.toString(),
                                    compact = true,
                                    onClick = { selectedDayKey = bucket.dayKey },
                                    modifier = Modifier.testTag("catchup_day_${bucket.dayKey}")
                                )
                            }
                        }
                        CatchUpDayScheduleList(
                            programs = activeBucket?.programs.orEmpty(),
                            hasCatchUp = hasCatchUp,
                            nowMs = nowMs,
                            epgOffsetMs = epgOffsetMs,
                            timeFmt = timeFmt,
                            onPlayCatchUp = onPlayCatchUp,
                            onPlayLive = onPlayLive,
                            onScheduleProgram = onScheduleProgram,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(label = tr("btn_close"), compact = true, primary = true, onClick = onDismiss)
        }
    )
}

@Composable
private fun CatchUpDayScheduleList(
    programs: List<EpgProgramEntity>,
    hasCatchUp: Boolean,
    nowMs: Long,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onPlayCatchUp: (EpgProgramEntity) -> Unit,
    onPlayLive: () -> Unit,
    onScheduleProgram: (EpgProgramEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    if (programs.isEmpty()) {
        Box(contentAlignment = Alignment.Center, modifier = modifier) {
            Text(tr("and_no_archive_items"), style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
        }
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = modifier.testTag("catchup_schedule_list")
    ) {
        items(programs, key = { "cud_${it.id}_${it.startTimeMs}" }) { prog ->
            val adjStart = prog.startTimeMs + epgOffsetMs
            val adjEnd = prog.endTimeMs + epgOffsetMs
            val isLive = nowMs in adjStart..adjEnd
            val isUpcoming = adjStart > nowMs
            val isArchivePlayable = adjEnd <= nowMs && (prog.hasArchive || hasCatchUp)

            VortixGlassCard(
                onClick = {
                    when {
                        isArchivePlayable -> onPlayCatchUp(prog)
                        isLive -> onPlayLive()
                        isUpcoming -> onScheduleProgram(prog)
                        else -> onPlayCatchUp(prog)
                    }
                },
                selected = isArchivePlayable || isLive,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catchup_sched_prog_${prog.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))}",
                                style = VortixMonoStyle,
                                color = when {
                                    isArchivePlayable -> CatchUpSky
                                    isLive -> Color.White
                                    else -> colors.textMuted
                                }
                            )
                            when {
                                isArchivePlayable -> VortixStatusBadge(tr("and_catchup_badge"), CatchUpSky)
                                isLive -> VortixLiveDotBadge(isRecording = false)
                                isUpcoming -> VortixStatusBadge("UPCOMING", RatingGold)
                            }
                        }
                        Text(
                            text = prog.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isArchivePlayable || isLive || isUpcoming) Color.White else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (prog.description.isNotBlank()) {
                            Text(
                                text = prog.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    when {
                        isArchivePlayable -> Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = tr("help_play"),
                            tint = CatchUpSky,
                            modifier = Modifier.size(22.dp)
                        )
                        isLive -> Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = tr("help_watch"),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        isUpcoming -> Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = tr("and_schedule_dvr"),
                            tint = RatingGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupOptionsDialog(
    target: GroupOptionsTarget,
    providers: List<ProviderEntity>,
    currentGroupsSortMode: LiveSortMode,
    isReorderGroupsMode: Boolean,
    onDismiss: () -> Unit,
    onCreateGroup: () -> Unit,
    onRenameGroup: (String) -> Unit = {},
    onToggleHidden: () -> Unit,
    onToggleLocked: () -> Unit,
    onDeleteCustomGroup: () -> Unit,
    onSelectGroupsSortMode: (LiveSortMode) -> Unit,
    onToggleReorderGroupsMode: () -> Unit,
    onOpenBulkFavorites: () -> Unit,
    onOpenBulkCopyMove: () -> Unit,
    onOpenReorderChannels: () -> Unit
) {
    val colors = LocalVortixColors.current
    val titleText = when (target) {
        is GroupOptionsTarget.Category -> target.entity.effectiveName()
        is GroupOptionsTarget.Custom -> target.entity.name
        GroupOptionsTarget.General -> "Groups & Guide Options"
    }
    var renameGroupInput by remember(target) {
        mutableStateOf(
            when (target) {
                is GroupOptionsTarget.Category -> target.entity.effectiveName()
                is GroupOptionsTarget.Custom -> target.entity.name
                GroupOptionsTarget.General -> ""
            }
        )
    }
    val subtitleText = when (target) {
        is GroupOptionsTarget.Category -> "Playlist Category"
        is GroupOptionsTarget.Custom -> {
            val scopeName = if (target.entity.providerId == 0L) {
                tr("and_all_playlists")
            } else {
                providers.firstOrNull { it.id == target.entity.providerId }?.name ?: "Playlist"
            }
            "Custom Group • $scopeName"
        }
        GroupOptionsTarget.General -> "Organize groups, sorting & channels"
    }
    val isHidden = when (target) {
        is GroupOptionsTarget.Category -> target.entity.isHidden
        is GroupOptionsTarget.Custom -> target.entity.isHidden
        GroupOptionsTarget.General -> false
    }
    val isLocked = when (target) {
        is GroupOptionsTarget.Category -> target.entity.isLocked
        is GroupOptionsTarget.Custom -> target.entity.isLocked
        GroupOptionsTarget.General -> false
    }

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
                Text(titleText, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitleText, style = MaterialTheme.typography.bodySmall, color = colors.accentGlow)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("group_options_dialog")
            ) {
                // Rename Group (Playlist Category or Custom Group)
                if (target !is GroupOptionsTarget.General) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Rename Group", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = renameGroupInput,
                                onValueChange = { renameGroupInput = it },
                                placeholder = { Text("Enter group name") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("group_opt_rename_input")
                            )
                            VortixTvButton(
                                label = "Rename Group",
                                leadingIcon = Icons.Default.Edit,
                                compact = true,
                                primary = true,
                                enabled = target is GroupOptionsTarget.Category || renameGroupInput.trim().isNotEmpty(),
                                onClick = { onRenameGroup(renameGroupInput.trim()) },
                                modifier = Modifier.testTag("group_opt_rename_save")
                            )
                        }
                        if (target is GroupOptionsTarget.Category && target.entity.customName.isNotBlank()) {
                            VortixTvButton(
                                label = "Reset Name (${target.entity.name})",
                                compact = true,
                                onClick = {
                                    renameGroupInput = target.entity.name
                                    onRenameGroup("")
                                },
                                modifier = Modifier.testTag("group_opt_rename_reset")
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                }

                // Group Sorting Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Groups Sorting", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiveSortMode.entries.forEach { mode ->
                            VortixPillChip(
                                label = mode.label,
                                selected = currentGroupsSortMode == mode,
                                compact = true,
                                onClick = { onSelectGroupsSortMode(mode) },
                                modifier = Modifier.testTag("group_sort_${mode.name}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Group Management Actions
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VortixTvButton(
                        label = "Create Group",
                        leadingIcon = Icons.Default.CreateNewFolder,
                        primary = true,
                        compact = true,
                        onClick = onCreateGroup,
                        modifier = Modifier.testTag("group_opt_create")
                    )
                    VortixTvButton(
                        label = if (isReorderGroupsMode) "Exit Reorder Groups" else "Reorder Groups",
                        leadingIcon = Icons.Default.SwapVert,
                        compact = true,
                        onClick = onToggleReorderGroupsMode,
                        modifier = Modifier.testTag("group_opt_reorder_groups")
                    )
                    if (target !is GroupOptionsTarget.General) {
                        VortixTvButton(
                            label = if (isHidden) "Show Group" else "Hide Group",
                            leadingIcon = if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            compact = true,
                            onClick = onToggleHidden,
                            modifier = Modifier.testTag("group_opt_toggle_hidden")
                        )
                        VortixTvButton(
                            label = if (isLocked) "Unblock Group (PIN)" else "Block Group (PIN)",
                            leadingIcon = if (isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            compact = true,
                            onClick = onToggleLocked,
                            modifier = Modifier.testTag("group_opt_toggle_locked")
                        )
                    }
                    if (target is GroupOptionsTarget.Custom) {
                        VortixTvButton(
                            label = "Delete Group",
                            leadingIcon = Icons.Default.Delete,
                            compact = true,
                            onClick = onDeleteCustomGroup,
                            modifier = Modifier.testTag("group_opt_delete")
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Bulk Channel Organization Shortcuts
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Channel Actions", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VortixTvButton(
                            label = "Manage Favorites",
                            leadingIcon = Icons.Default.Star,
                            compact = true,
                            onClick = onOpenBulkFavorites
                        )
                        VortixTvButton(
                            label = "Copy / Move Channels",
                            leadingIcon = Icons.Default.DriveFileMove,
                            compact = true,
                            onClick = onOpenBulkCopyMove
                        )
                        VortixTvButton(
                            label = "Reorder Channels",
                            leadingIcon = Icons.Default.SwapVert,
                            compact = true,
                            onClick = onOpenReorderChannels
                        )
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(label = tr("and_done"), compact = true, primary = true, onClick = onDismiss)
        }
    )
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCustomGroupDialog(
    providers: List<ProviderEntity>,
    initialScopeProviderId: Long,
    onDismiss: () -> Unit,
    onCreate: (name: String, providerId: Long) -> Unit
) {
    val colors = LocalVortixColors.current
    var nameInput by remember { mutableStateOf("") }
    var selectedScopeId by remember(initialScopeProviderId) { mutableLongStateOf(initialScopeProviderId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth(0.92f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null, tint = RatingGold)
                Text("Create Custom Group", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("create_custom_group_dialog")
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Group Name") },
                    placeholder = { Text(tr("cg_placeholder")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_custom_group_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Playlist Scope", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VortixPillChip(
                            label = tr("and_all_playlists"),
                            selected = selectedScopeId == 0L,
                            compact = true,
                            onClick = { selectedScopeId = 0L },
                            modifier = Modifier.testTag("create_group_scope_all")
                        )
                        providers.forEach { provider ->
                            VortixPillChip(
                                label = provider.name,
                                selected = selectedScopeId == provider.id,
                                compact = true,
                                onClick = { selectedScopeId = provider.id },
                                modifier = Modifier.testTag("create_group_scope_${provider.id}")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(
                label = "Create Group",
                leadingIcon = Icons.Default.Add,
                primary = true,
                compact = true,
                enabled = nameInput.trim().isNotEmpty(),
                onClick = { onCreate(nameInput.trim(), selectedScopeId) },
                modifier = Modifier.testTag("create_custom_group_confirm")
            )
        },
        dismissButton = {
            VortixTvButton(label = tr("btn_cancel"), compact = true, onClick = onDismiss)
        }
    )
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BulkDestinationGroupDialog(
    selectedCount: Int,
    isMoveMode: Boolean,
    sourceCustomGroupId: Long?,
    customGroups: List<CustomGroupEntity>,
    customGroupCounts: Map<Long, Int>,
    providers: List<ProviderEntity>,
    defaultScopeProviderId: Long,
    onDismiss: () -> Unit,
    onSelectGroup: (Long) -> Unit,
    onCreateAndTransfer: (name: String, providerId: Long) -> Unit
) {
    val colors = LocalVortixColors.current
    var showInlineCreate by remember(customGroups.isEmpty()) { mutableStateOf(customGroups.isEmpty()) }
    var newGroupName by remember { mutableStateOf("") }
    var newGroupScopeId by remember(defaultScopeProviderId) { mutableLongStateOf(defaultScopeProviderId) }

    val destinationGroups = remember(customGroups, isMoveMode, sourceCustomGroupId) {
        if (isMoveMode && sourceCustomGroupId != null) {
            customGroups.filter { it.id != sourceCustomGroupId }
        } else {
            customGroups
        }
    }
    val actionVerb = if (isMoveMode) "Move" else "Copy"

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
                Text("$actionVerb $selectedCount Channels to Group", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Select an existing custom group or create a new one", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("bulk_destination_group_dialog")
            ) {
                if (destinationGroups.isNotEmpty()) {
                    destinationGroups.forEach { group ->
                        val count = customGroupCounts[group.id] ?: 0
                        VortixGlassCard(
                            onClick = { onSelectGroup(group.id) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_dest_group_${group.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (group.isLocked) Icons.Default.Lock else Icons.Default.FolderSpecial,
                                    contentDescription = null,
                                    tint = if (group.isLocked) RecordingRose else RatingGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                VortixStatusBadge("$count CH", colors.accentGlow)
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isMoveMode) "No other custom groups available yet. Create one below." else "No custom groups yet. Create one below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                if (!showInlineCreate) {
                    VortixTvButton(
                        label = "+ Create New Group",
                        leadingIcon = Icons.Default.CreateNewFolder,
                        compact = true,
                        onClick = { showInlineCreate = true },
                        modifier = Modifier.fillMaxWidth().testTag("bulk_dest_show_create")
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("+ Create New Group", style = MaterialTheme.typography.titleSmall, color = RatingGold)
                        OutlinedTextField(
                            value = newGroupName,
                            onValueChange = { newGroupName = it },
                            placeholder = { Text(tr("cg_placeholder")) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulk_dest_new_group_input")
                        )
                        if (providers.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VortixPillChip(
                                    label = tr("and_all_playlists"),
                                    selected = newGroupScopeId == 0L,
                                    compact = true,
                                    onClick = { newGroupScopeId = 0L }
                                )
                                providers.forEach { p ->
                                    VortixPillChip(
                                        label = p.name,
                                        selected = newGroupScopeId == p.id,
                                        compact = true,
                                        onClick = { newGroupScopeId = p.id }
                                    )
                                }
                            }
                        }
                        VortixTvButton(
                            label = "Create & $actionVerb",
                            leadingIcon = Icons.Default.Add,
                            primary = true,
                            compact = true,
                            enabled = newGroupName.trim().isNotEmpty(),
                            onClick = { onCreateAndTransfer(newGroupName.trim(), newGroupScopeId) },
                            modifier = Modifier.fillMaxWidth().testTag("bulk_dest_create_confirm")
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            VortixTvButton(label = tr("btn_cancel"), compact = true, onClick = onDismiss)
        }
    )
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManageChannelDialog(
    channel: StreamItemEntity,
    cleanedTitle: String,
    existingCustomGroups: List<String>,
    availableEpgIds: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onOpenCatchUpDays: () -> Unit = {},
    onRenameChannel: (String) -> Unit = {},
    onSetChannelEpgOffset: (Int) -> Unit = {},
    onSaveCustomGroup: (String) -> Unit,
    onSaveCustomEpgId: (String) -> Unit,
    onSaveCustomLogoUrl: (String) -> Unit,
    onMoveFavorite: (Boolean) -> Unit,
    onHideChannel: () -> Unit
) {
    val colors = LocalVortixColors.current
    var customTitleInput by remember(channel.id, channel.customTitle) {
        mutableStateOf(channel.effectiveTitle())
    }
    var channelEpgOffsetMin by remember(channel.id, channel.epgOffsetMinutes) {
        mutableIntStateOf(channel.epgOffsetMinutes)
    }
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
                Text(cleanedTitle, style = MaterialTheme.typography.bodySmall, color = colors.accentGlow, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                // Quick Catch-Up Days launcher
                VortixTvButton(
                    label = if (channel.hasCatchUpSupport()) "Catch-Up Days (7-Day Archive)" else "Browse 7-Day Program Schedule",
                    leadingIcon = Icons.Rounded.History,
                    compact = true,
                    onClick = onOpenCatchUpDays,
                    modifier = Modifier.fillMaxWidth().testTag("manage_channel_catchup_days")
                )

                // Inline Rename Channel
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rename Channel", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = customTitleInput,
                            onValueChange = { customTitleInput = it },
                            placeholder = { Text(channel.title) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_channel_rename_input")
                        )
                        VortixTvButton(
                            label = tr("and_save"),
                            leadingIcon = Icons.Default.Edit,
                            compact = true,
                            primary = true,
                            onClick = { onRenameChannel(customTitleInput.trim()) },
                            modifier = Modifier.testTag("manage_channel_rename_save")
                        )
                    }
                    if (channel.customTitle.isNotBlank()) {
                        VortixTvButton(
                            label = "Reset Name (${channel.title})",
                            compact = true,
                            onClick = {
                                customTitleInput = channel.title
                                onRenameChannel("")
                            },
                            modifier = Modifier.testTag("manage_channel_rename_reset")
                        )
                    }
                }

                // Per-Channel EPG Time Offset (-720..+720m in 30m steps)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Channel EPG Offset", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        VortixStatusBadge(
                            text = formatEpgOffsetMinutes(channelEpgOffsetMin),
                            tint = if (channelEpgOffsetMin == 0) colors.textMuted else colors.accentGlow,
                            modifier = Modifier.testTag("manage_channel_epg_offset_badge")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VortixTvButton(
                            label = "−30m",
                            compact = true,
                            enabled = channelEpgOffsetMin > -720,
                            onClick = {
                                val next = (channelEpgOffsetMin - 30).coerceIn(-720, 720)
                                channelEpgOffsetMin = next
                                onSetChannelEpgOffset(next)
                            },
                            modifier = Modifier.testTag("manage_channel_epg_offset_minus")
                        )
                        VortixTvButton(
                            label = "+30m",
                            compact = true,
                            enabled = channelEpgOffsetMin < 720,
                            onClick = {
                                val next = (channelEpgOffsetMin + 30).coerceIn(-720, 720)
                                channelEpgOffsetMin = next
                                onSetChannelEpgOffset(next)
                            },
                            modifier = Modifier.testTag("manage_channel_epg_offset_plus")
                        )
                        VortixTvButton(
                            label = "Reset 0m",
                            compact = true,
                            enabled = channelEpgOffsetMin != 0,
                            onClick = {
                                channelEpgOffsetMin = 0
                                onSetChannelEpgOffset(0)
                            },
                            modifier = Modifier.testTag("manage_channel_epg_offset_reset")
                        )
                    }
                }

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
                val matchingEpgIds = remember(customEpgInput, availableEpgIds, cleanedTitle) {
                    val query = customEpgInput.trim()
                    when {
                        query.length >= 2 -> availableEpgIds
                            .filter { it.contains(query, ignoreCase = true) }
                            .take(6)
                        query.isEmpty() -> {
                            val titleToken = cleanedTitle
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
    cleanedChannelTitle: String,
    program: EpgProgramEntity,
    epgOffsetMs: Long,
    timeFmt: SimpleDateFormat,
    onDismiss: () -> Unit,
    onRemindMe: () -> Unit,
    onScheduleDvr: () -> Unit,
    onSeriesLink: () -> Unit = {}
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
                    text = "$cleanedChannelTitle  •  ${timeFmt.format(Date(adjStart))}–${timeFmt.format(Date(adjEnd))} (${tr("and_n_minutes", "n" to durationMin)})",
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
                    label = "Series-Link Auto-Record",
                    leadingIcon = Icons.Default.Repeat,
                    compact = true,
                    onClick = onSeriesLink,
                    modifier = Modifier.testTag("epg_series_link_button")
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
