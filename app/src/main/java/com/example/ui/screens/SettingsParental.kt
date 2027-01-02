package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryEntity
import com.example.data.model.CustomGroupEntity
import com.example.data.model.LiveSortMode
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.util.QuickCleanPrefixUtil
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.parentalSection(
    settings: VortixSettings,
    categories: List<CategoryEntity>,
    customGroups: List<CustomGroupEntity>,
    hiddenChannels: List<StreamItemEntity>,
    categorySearch: String,
    onCategorySearchChange: (String) -> Unit,
    onOpenPinSetup: () -> Unit,
    onToggleParentalLock: (Boolean) -> Unit,
    onSetRequirePinForSettings: (Boolean) -> Unit,
    onSetRequirePinForChannelOptions: (Boolean) -> Unit,
    onReorderCustomGroup: (CustomGroupEntity, Boolean) -> Unit,
    onToggleCustomGroupHidden: (CustomGroupEntity) -> Unit,
    onToggleCustomGroupLocked: (CustomGroupEntity) -> Unit,
    onDeleteCustomGroup: (Long) -> Unit,
    onUnhideChannel: (StreamItemEntity) -> Unit,
    onUnhideAllChannels: () -> Unit,
    onBulkSetCategoriesHidden: (List<Long>, Boolean, String) -> Unit,
    onReorderCategory: (CategoryEntity, Boolean) -> Unit,
    onToggleCatPin: (CategoryEntity) -> Unit,
    onToggleCatHide: (CategoryEntity) -> Unit,
    onToggleCatLock: (CategoryEntity) -> Unit
) {
    item(key = "parental_pin_locks") {
        SettingsGroupHeader(
            title = "PIN and access",
            isFirst = true,
            trailing = {
                VortixTvButton(
                    label = if (settings.parentalPin.isEmpty()) tr("and_set_pin") else tr("and_change_pin"),
                    compact = true,
                    onClick = onOpenPinSetup,
                    modifier = Modifier.testTag("setup_pin_button")
                )
            }
        )
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_require_pin_locked"),
                subtitle = if (settings.parentalPin.length == 4) {
                    "Current PIN verification required to disable or change"
                } else {
                    "Set a 4-digit PIN to protect locked groups"
                },
                checked = settings.parentalLockEnabled,
                onCheckedChange = onToggleParentalLock,
                testTag = "settings_parental_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Protect settings",
                subtitle = "Ask for your PIN when opening Settings",
                checked = settings.requirePinForSettings,
                onCheckedChange = onSetRequirePinForSettings,
                testTag = "settings_pin_for_settings_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Protect channel options",
                subtitle = "Ask for your PIN before editing or hiding channels",
                checked = settings.requirePinForChannelOptions,
                onCheckedChange = onSetRequirePinForChannelOptions,
                testTag = "settings_pin_for_channel_options_switch"
            )
        }
    }

    item(key = "parental_custom_groups") {
        SettingsGroupHeader(title = "Custom groups (${customGroups.size})")
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_custom_groups_panel")) {
            if (customGroups.isEmpty()) {
                Text(
                    text = "Open channel options in the TV guide to create a group",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            } else {
                customGroups.forEachIndexed { idx, group ->
                    if (idx > 0) SettingsRowDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("custom_group_row_${group.id}")
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (group.isHidden) SettingsStatusPill("Hidden", RatingGold, showDot = false)
                                if (group.isLocked) SettingsStatusPill("Locked", DrmEmerald, showDot = false)
                            }
                            Text(
                                text = "Order #${idx + 1}",
                                style = VortixMonoStyle.copy(fontSize = 11.sp),
                                color = SettingsEyebrowColor
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowUpward,
                                contentDescription = "Move ${group.name} up",
                                tint = if (idx > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { if (idx > 0) onReorderCustomGroup(group, true) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_up_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowDownward,
                                contentDescription = "Move ${group.name} down",
                                tint = if (idx < customGroups.lastIndex) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { if (idx < customGroups.lastIndex) onReorderCustomGroup(group, false) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_down_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.VisibilityOff,
                                contentDescription = tr("and_hide_action"),
                                tint = if (group.isHidden) RatingGold else SettingsEyebrowColor,
                                selected = group.isHidden,
                                onClick = { onToggleCustomGroupHidden(group) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_hide_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Lock,
                                contentDescription = tr("and_lock_action"),
                                tint = if (group.isLocked) DrmEmerald else SettingsEyebrowColor,
                                selected = group.isLocked,
                                onClick = { onToggleCustomGroupLocked(group) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_lock_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = "Delete ${group.name}",
                                tint = ErrorRedBright.copy(alpha = 0.90f),
                                onClick = { onDeleteCustomGroup(group.id) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_delete_${group.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "parental_hidden_channels") {
        SettingsGroupHeader(
            title = tr("and_hidden_channels_n", "n" to hiddenChannels.size),
            trailing = if (hiddenChannels.isNotEmpty()) {
                {
                    VortixTvButton(
                        label = tr("and_restore_all"),
                        leadingIcon = Icons.Default.Visibility,
                        compact = true,
                        onClick = onUnhideAllChannels,
                        modifier = Modifier.testTag("settings_unhide_all_button")
                    )
                }
            } else null
        )
        SettingsSurfaceGroup {
            if (hiddenChannels.isEmpty()) {
                Text(
                    text = tr("and_no_hidden_channels"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            } else {
                hiddenChannels.take(40).forEachIndexed { idx, ch ->
                    if (idx > 0) SettingsRowDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ch.categoryName.isNotBlank()) {
                                Text(
                                    text = ch.categoryName,
                                    style = VortixMonoStyle.copy(fontSize = 11.sp),
                                    color = SettingsEyebrowColor
                                )
                            }
                        }
                        VortixTvButton(
                            label = tr("and_restore"),
                            leadingIcon = Icons.Default.Visibility,
                            compact = true,
                            onClick = { onUnhideChannel(ch) },
                            modifier = Modifier.testTag("unhide_channel_${ch.id}")
                        )
                    }
                }
            }
        }
    }

    val prefixGroups = QuickCleanPrefixUtil.groupCategoriesByPrefix(categories)
    if (prefixGroups.isNotEmpty()) {
        item(key = "parental_quick_clean_prefixes") {
            SettingsGroupHeader(
                title = tr("and_quick_clean_title"),
                subtitle = tr("and_quick_clean_desc")
            )
            SettingsSurfaceGroup(modifier = Modifier.testTag("settings_quick_clean_panel")) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    prefixGroups.take(24).forEach { group ->
                        val allHidden = group.visibleCount == 0
                        val badgeLabel = if (allHidden) {
                            "${group.prefix} (${group.categoryIds.size} hidden)"
                        } else {
                            "${group.prefix} (${group.visibleCount}/${group.categoryIds.size})"
                        }
                        VortixTvButton(
                            label = badgeLabel,
                            leadingIcon = if (allHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            primary = !allHidden,
                            compact = true,
                            onClick = {
                                onBulkSetCategoriesHidden(
                                    group.categoryIds,
                                    !allHidden,
                                    group.displayLabel
                                )
                            },
                            modifier = Modifier.testTag("quick_clean_prefix_${group.prefix}")
                        )
                    }
                }
            }
        }
    }

    val matchingCats = run {
        val q = categorySearch.trim().lowercase(Locale.US)
        if (q.isEmpty()) categories else categories.filter { it.name.lowercase(Locale.US).contains(q) }
    }
    item(key = "manage_groups_header") {
        SettingsGroupHeader(
            title = tr("and_manage_groups_n", "n" to matchingCats.size),
            subtitle = if (settings.groupsSortMode == LiveSortMode.MANUAL) {
                "Manual sort active — use arrows to reorder playlist categories"
            } else {
                "Tip: switch Groups Sorting to Manual in Appearance to reorder categories"
            }
        )
        if (categories.size > 10 || matchingCats.isEmpty()) {
            SettingsSurfaceGroup {
                if (categories.size > 10) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        SettingsTextField(
                            value = categorySearch,
                            onValueChange = onCategorySearchChange,
                            label = tr("and_search_groups_ph"),
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SettingsEyebrowColor) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (matchingCats.isEmpty()) {
                    if (categories.size > 10) SettingsRowDivider()
                    Text(
                        text = tr("and_no_matching_groups"),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = SettingsEyebrowColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }
            if (matchingCats.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (matchingCats.isNotEmpty()) {
        val isManualOrder = settings.groupsSortMode == LiveSortMode.MANUAL
        itemsIndexed(matchingCats, key = { _, cat -> "manage_cat_${cat.id}" }) { idx, cat ->
            val colors = LocalVortixColors.current
            val isFirstRow = idx == 0
            val isLastRow = idx == matchingCats.lastIndex
            val rowShape = RoundedCornerShape(
                topStart = if (isFirstRow) 14.dp else 0.dp,
                topEnd = if (isFirstRow) 14.dp else 0.dp,
                bottomStart = if (isLastRow) 14.dp else 0.dp,
                bottomEnd = if (isLastRow) 14.dp else 0.dp
            )
            val surfaceAlpha = colors.glassPanel.alpha.coerceAtLeast(0.86f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(SettingsSurfaceBase.copy(alpha = surfaceAlpha))
                    .border(
                        width = if (isFirstRow || isLastRow) 1.dp else 0.dp,
                        color = SettingsHairlineBorder,
                        shape = rowShape
                    )
            ) {
                if (!isFirstRow) SettingsRowDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cat.contentType.label,
                            style = VortixMonoStyle.copy(fontSize = 11.sp),
                            color = SettingsEyebrowColor
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isManualOrder) {
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowUpward,
                                contentDescription = "Move ${cat.name} up",
                                tint = if (idx > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { onReorderCategory(cat, true) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("manage_cat_up_${cat.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowDownward,
                                contentDescription = "Move ${cat.name} down",
                                tint = if (idx < matchingCats.lastIndex) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { onReorderCategory(cat, false) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("manage_cat_down_${cat.id}")
                            )
                        }
                        VortixTvIconButton(
                            icon = Icons.Default.PushPin,
                            contentDescription = tr("and_pin_action"),
                            tint = if (cat.isPinned) colors.accentGlow else SettingsEyebrowColor,
                            selected = cat.isPinned,
                            onClick = { onToggleCatPin(cat) },
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                        VortixTvIconButton(
                            icon = Icons.Default.VisibilityOff,
                            contentDescription = tr("and_hide_action"),
                            tint = if (cat.isHidden) RatingGold else SettingsEyebrowColor,
                            selected = cat.isHidden,
                            onClick = { onToggleCatHide(cat) },
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                        VortixTvIconButton(
                            icon = Icons.Default.Lock,
                            contentDescription = tr("and_lock_action"),
                            tint = if (cat.isLocked) DrmEmerald else SettingsEyebrowColor,
                            selected = cat.isLocked,
                            onClick = { onToggleCatLock(cat) },
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                    }
                }
            }
        }
    }
}
