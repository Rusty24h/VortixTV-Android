package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveSortMode
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.model.effectiveTitle
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixTvButton
import kotlin.math.abs

internal fun StreamItemEntity.hasCatchUpSupport(): Boolean =
    catchupDays > 0 || catchupType.isNotBlank() || catchupSource.isNotBlank()

internal fun effectiveEpgOffsetMs(settings: VortixSettings, channel: StreamItemEntity): Long =
    (settings.epgOffsetMinutes + channel.epgOffsetMinutes) * 60_000L

internal fun displayChannelTitle(channel: StreamItemEntity, settings: VortixSettings): String =
    if (channel.customTitle.isNotBlank()) {
        channel.effectiveTitle()
    } else {
        ChannelNameCleaner.clean(channel.effectiveTitle(), settings)
    }

internal fun formatEpgOffsetMinutes(minutes: Int): String {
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

@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChannelTools(
    vertical: Boolean = false,
    sort: LiveSortMode,
    onSort: (LiveSortMode) -> Unit,
    onFavorites: () -> Unit,
    onCopyMove: () -> Unit,
    onReorder: () -> Unit,
    onGroupOptions: () -> Unit
) {
    @Composable
    fun Tool(label: String, icon: ImageVector, tag: String, action: () -> Unit) {
        if (vertical) {
            VortixTvButton(label = label, leadingIcon = icon, compact = true, onClick = action,
                modifier = Modifier.fillMaxWidth().testTag(tag))
        } else {
            VortixPillChip(label = label, leadingIcon = icon, compact = true, onClick = action,
                selected = icon == Icons.Default.Sort && sort != LiveSortMode.PLAYLIST_ORDER,
                modifier = Modifier.testTag(tag))
        }
    }
    val actions: @Composable () -> Unit = {
        Tool("Manage Favorites", Icons.Default.Star, "epg_bulk_favorites_btn", onFavorites)
        Tool("Copy / Move", Icons.Default.DriveFileMove, "epg_bulk_copy_move_btn", onCopyMove)
        Tool("Reorder", Icons.Default.SwapVert, "epg_reorder_channels_btn", onReorder)
        Tool("${tr("qa_sort")} · ${sort.label}", Icons.Default.Sort, "epg_channels_sort_btn") {
            onSort(LiveSortMode.entries[(sort.ordinal + 1) % LiveSortMode.entries.size])
        }
        Tool("Group Options", Icons.Default.Tune, "epg_active_group_options_btn", onGroupOptions)
    }
    if (vertical) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { actions() }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("epg_quick_toolbar")) {
            actions()
        }
    }
}
