package com.example

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfileEntity
import com.example.i18n.tr
import com.example.ui.components.VortixBrandMark
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.viewmodel.VortixDestination

@Composable
internal fun VortixCollapsibleSidebar(
    current: VortixDestination,
    destinations: List<VortixDestination> = VortixDestination.entries,
    activeProfile: UserProfileEntity,
    isTelevision: Boolean,
    hasUpdateAvailable: Boolean = false,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (VortixDestination) -> Unit,
    onOpenProfiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val focusedFg = if (colors.focusedBorder.luminance() > 0.32f) Color.Black else Color.White
    val inputModeManager = LocalInputModeManager.current
    val isKeyboardOrTvInput = isTelevision || inputModeManager.inputMode == InputMode.Keyboard
    var hasDpadFocus by remember { mutableStateOf(false) }
    var manualExpanded by remember { mutableStateOf(false) }
    var collapsedBySelection by remember { mutableStateOf(false) }
    val expanded = (hasDpadFocus && isKeyboardOrTvInput && !collapsedBySelection) || manualExpanded

    LaunchedEffect(expanded) {
        onExpandedChange(expanded)
    }

    val sidebarWidth by animateDpAsState(
        targetValue = if (expanded) 208.dp else 64.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebar_width"
    )

    val bgBrush = Brush.horizontalGradient(
        colors = if (expanded) {
            listOf(Color(0xFF060910), Color(0xFF0A0F1A), Color(0xFF0B111E))
        } else {
            listOf(Color(0xF506080D), Color(0xEB080C14))
        }
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .width(sidebarWidth)
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .onFocusChanged { state ->
                val nowHasFocus = state.hasFocus
                if (!nowHasFocus) {
                    collapsedBySelection = false
                } else if (!hasDpadFocus) {
                    collapsedBySelection = false
                }
                hasDpadFocus = nowHasFocus
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (code == android.view.KeyEvent.KEYCODE_DPAD_UP || code == android.view.KeyEvent.KEYCODE_DPAD_DOWN) {
                        collapsedBySelection = false
                    }
                }
                false
            }
            .testTag("vortix_collapsible_sidebar")
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 8.dp)
        ) {
            // Compact Brand Header (non-focusable on TV so DPAD_LEFT always lands on nav destinations)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 8.dp)
            ) {
                IconButton(
                    onClick = { manualExpanded = !manualExpanded },
                    modifier = Modifier
                        .size(40.dp)
                        .then(if (isTelevision) Modifier.focusProperties { canFocus = false } else Modifier)
                        .testTag("sidebar_toggle_button")
                ) {
                    VortixBrandMark(size = 24.dp)
                }
                AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                    Text(
                        text = "Vortix TV", style = MaterialTheme.typography.titleLarge,
                        color = Color.White, maxLines = 1
                    )
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // Navigation Items — sized cleanly so all 8 destinations + Profile fit on 540dp 1080p TV without clipping
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp)
            ) {
                destinations.forEach { dest ->
                    val isSelected = current == dest
                    var isItemFocused by remember { mutableStateOf(false) }

                    val rowBg = when {
                        isItemFocused -> colors.focusedBorder
                        isSelected -> colors.accent.copy(alpha = 0.24f)
                        else -> Color.Transparent
                    }
                    val contentTint = when {
                        isItemFocused -> focusedFg
                        isSelected -> Color.White
                        else -> colors.textMuted
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(rowBg)
                            .onFocusChanged { isItemFocused = it.isFocused }
                            .clickable {
                                manualExpanded = false
                                collapsedBySelection = true
                                onSelect(dest)
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("nav_rail_${dest.name}")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (isSelected && !isItemFocused) colors.accent else Color.Transparent
                                )
                        )
                        Spacer(Modifier.width(7.dp))
                        Box {
                            Icon(
                                imageVector = dest.icon(),
                                contentDescription = dest.localizedLabel(),
                                tint = contentTint,
                                modifier = Modifier.size(19.dp)
                            )
                            if (dest == VortixDestination.SETTINGS && hasUpdateAvailable) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(DrmEmerald)
                                        .testTag("sidebar_update_badge")
                                )
                            }
                        }
                        AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                            Row {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = dest.localizedLabel(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected || isItemFocused) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = contentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Profile Avatar Switcher with crisp TV focus highlight
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            var isProfileFocused by remember { mutableStateOf(false) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isProfileFocused) colors.focusedBorder else Color.Transparent)
                    .border(
                        width = if (isProfileFocused) 2.dp else 0.dp,
                        color = if (isProfileFocused) colors.focusedBorder else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .onFocusChanged { isProfileFocused = it.isFocused }
                    .clickable {
                        manualExpanded = false
                        collapsedBySelection = true
                        onOpenProfiles()
                    }
                    .padding(horizontal = 10.dp)
                    .testTag("sidebar_profile_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(activeProfile.avatarColorHex))
                ) {
                    Text(
                        text = activeProfile.name.take(1).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                AnimatedVisibility(visible = expanded, enter = fadeIn(), exit = fadeOut()) {
                    Row {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = activeProfile.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isProfileFocused) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isProfileFocused) focusedFg else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Specular right border edge
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(Color.White.copy(alpha = if (expanded) 0.14f else 0.06f))
        )
    }
}

@Composable
internal fun CompactBottomNav(
    current: VortixDestination,
    hasUpdateAvailable: Boolean = false,
    onSelect: (VortixDestination) -> Unit
) {
    val colors = LocalVortixColors.current
    val compactTabs = listOf(
        VortixDestination.HOME,
        VortixDestination.SEARCH,
        VortixDestination.LIVE_EPG,
        VortixDestination.MOVIES,
        VortixDestination.SETTINGS
    )
    NavigationBar(
        containerColor = Color(0xF0080B12),
        tonalElevation = 0.dp,
        modifier = Modifier.navigationBarsPadding()
    ) {
        compactTabs.forEach { dest ->
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = {
                    Box {
                        Icon(dest.icon(), contentDescription = dest.localizedLabel(), modifier = Modifier.size(22.dp))
                        if (dest == VortixDestination.SETTINGS && hasUpdateAvailable) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(DrmEmerald)
                            )
                        }
                    }
                },
                label = { Text(dest.localizedShortLabel(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    indicatorColor = colors.accent.copy(alpha = 0.25f),
                    unselectedIconColor = colors.textMuted,
                    unselectedTextColor = colors.textMuted
                ),
                modifier = Modifier.testTag("nav_bar_${dest.name}")
            )
        }
    }
}

private fun VortixDestination.icon(): ImageVector = when (this) {
    VortixDestination.HOME -> Icons.Default.Home
    VortixDestination.SEARCH -> Icons.Default.Search
    VortixDestination.LIVE_EPG -> Icons.Default.LiveTv
    VortixDestination.MULTIVIEW -> Icons.Default.GridView
    VortixDestination.MOVIES -> Icons.Default.Movie
    VortixDestination.SERIES -> Icons.Default.Tv
    VortixDestination.DVR_CATCHUP -> Icons.Default.FiberManualRecord
    VortixDestination.RADIO -> Icons.Default.Radio
    VortixDestination.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun VortixDestination.localizedLabel(): String = when (this) {
    VortixDestination.HOME -> tr("mode_home")
    VortixDestination.SEARCH -> tr("mode_search")
    VortixDestination.LIVE_EPG -> tr("mode_live")
    VortixDestination.MULTIVIEW -> tr("qa_multiview")
    VortixDestination.MOVIES -> tr("mode_vod")
    VortixDestination.SERIES -> tr("mode_series")
    VortixDestination.DVR_CATCHUP -> tr("and_nav_dvr_short")
    VortixDestination.RADIO -> tr("and_nav_radio")
    VortixDestination.SETTINGS -> tr("mode_settings")
}

@Composable
private fun VortixDestination.localizedShortLabel(): String = when (this) {
    VortixDestination.HOME -> tr("mode_home")
    VortixDestination.SEARCH -> tr("mode_search")
    VortixDestination.LIVE_EPG -> tr("and_nav_live_short")
    VortixDestination.MULTIVIEW -> tr("and_nav_multi_short")
    VortixDestination.MOVIES -> tr("mode_vod")
    VortixDestination.SERIES -> tr("mode_series")
    VortixDestination.DVR_CATCHUP -> tr("and_nav_dvr_short")
    VortixDestination.RADIO -> tr("and_nav_radio")
    VortixDestination.SETTINGS -> tr("mode_settings")
}
