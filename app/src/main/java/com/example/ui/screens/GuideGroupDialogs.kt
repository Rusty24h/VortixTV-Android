package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CategoryEntity
import com.example.data.model.CustomGroupEntity
import com.example.data.model.LiveSortMode
import com.example.data.model.ProviderEntity
import com.example.data.model.effectiveName
import com.example.i18n.tr
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose

internal sealed interface GroupOptionsTarget {
    data class Category(val entity: CategoryEntity) : GroupOptionsTarget
    data class Custom(val entity: CustomGroupEntity) : GroupOptionsTarget
    data object General : GroupOptionsTarget
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GroupOptionsDialog(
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
internal fun CreateCustomGroupDialog(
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
internal fun BulkDestinationGroupDialog(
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
