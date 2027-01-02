package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccentTheme
import com.example.data.model.LiveSortMode
import com.example.data.model.SurfaceStyle
import com.example.data.model.VortixSettings
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.localizedName
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.VortixDestination
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

internal fun resolveSidebarDestinations(csv: String): List<VortixDestination> {
    val all = VortixDestination.entries
    if (csv.isBlank()) return all
    val parsed = csv.split(',')
        .mapNotNull { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) null else runCatching { VortixDestination.valueOf(trimmed) }.getOrNull()
        }
        .distinct()
    val remaining = all.filterNot { it in parsed }
    return parsed + remaining
}

private fun VortixDestination.settingsIcon(): ImageVector = when (this) {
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
private fun VortixDestination.settingsLabel(): String = when (this) {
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
private fun VisualThemePreviewCard(
    style: SurfaceStyle,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(12.dp)
    val previewShape = RoundedCornerShape(10.dp)

    val cardBg = when {
        isFocused -> colors.focusedBorder.copy(alpha = 0.10f)
        selected -> colors.accent.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.025f)
    }
    val cardBorderColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent
        else -> Color.White.copy(alpha = 0.12f)
    }
    val cardBorderWidth = when {
        isFocused -> 2.dp
        selected -> 1.8.dp
        else -> 1.dp
    }

    val previewBg = when (style) {
        SurfaceStyle.LIQUID_GLASS -> Color(0xFF111C2D)
        SurfaceStyle.CLASSIC_DARK -> Color(0xFF0E131D)
        SurfaceStyle.BLACK_OLED -> Color(0xFF000000)
    }
    val sidebarBg = when (style) {
        SurfaceStyle.LIQUID_GLASS -> Color(0xFF0A1220)
        SurfaceStyle.CLASSIC_DARK -> Color(0xFF090C12)
        SurfaceStyle.BLACK_OLED -> Color(0xFF08080A)
    }
    val mainPanelBg = when (style) {
        SurfaceStyle.LIQUID_GLASS -> Color(0xFF152236)
        SurfaceStyle.CLASSIC_DARK -> Color(0xFF141A26)
        SurfaceStyle.BLACK_OLED -> Color(0xFF121216)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .clip(cardShape)
            .background(Color(0xFF0A0E17))
            .background(cardBg)
            .border(cardBorderWidth, cardBorderColor, cardShape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(10.dp)
            .testTag("surface_${style.name}")
    ) {
        // Mini App Wireframe Preview Box (height = 78dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(previewShape)
                .background(previewBg)
                .then(
                    if (style == SurfaceStyle.LIQUID_GLASS) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    colors.accentGlow.copy(alpha = 0.10f)
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .border(1.dp, Color.White.copy(alpha = 0.10f), previewShape)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Mini left sidebar
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .background(sidebarBg)
                        .padding(horizontal = 6.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.accentGlow)
                        )
                        Box(
                            modifier = Modifier
                                .height(3.5.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.50f))
                        )
                    }
                    repeat(3) { barIdx ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (barIdx == 1) 0.72f else 0.90f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = if (barIdx == 0) 0.20f else 0.12f))
                        )
                    }
                }

                // Hairline divider between mini sidebar and main panel
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.07f))
                )

                // Mini main content panel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(7.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(mainPanelBg)
                            .border(
                                width = 0.8.dp,
                                color = Color.White.copy(alpha = if (style == SurfaceStyle.LIQUID_GLASS) 0.12f else 0.07f),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.34f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.46f)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.15f))
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Active accent pill CTA
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(colors.accent)
                            )
                            // Secondary muted pill
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                            )
                        }
                    }
                }
            }
        }

        // Bottom Label + Selection Checkmark Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = SettingsEyebrowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.appearanceSection(
    settings: VortixSettings,
    onSetSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetAccentTheme: (AccentTheme) -> Unit,
    onSetFocusHighlightColorHex: (Long) -> Unit,
    onSetUiFontScale: (Float) -> Unit,
    onSetOverlayTransparency: (Float) -> Unit,
    onSetShowChannelNumbers: (Boolean) -> Unit,
    onSetShowEpgPreview: (Boolean) -> Unit,
    onSetHideSeparatorChannels: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetShowAllPlaylistsCategory: (Boolean) -> Unit,
    onSetShowFavoritesCategory: (Boolean) -> Unit,
    onSetShowAllChannelsCategory: (Boolean) -> Unit,
    onSetGroupsSortMode: (LiveSortMode) -> Unit,
    onSetChannelsSortMode: (LiveSortMode) -> Unit,
    onSetChannelNameEditorEnabled: (Boolean) -> Unit,
    onSetChannelPrefixesToRemove: (String) -> Unit,
    onSetChannelSuffixesToRemove: (String) -> Unit,
    onSetSidebarOrderCsv: (String) -> Unit,
    onSetOledIdleMinutes: (Int) -> Unit,
    onSetLowRamMode: (Boolean) -> Unit,
    onLaunchOledScreensaver: () -> Unit,
    onSyncTvHomeChannels: () -> Unit
) {
    item(key = "appearance_theme_surfaces") {
        val focusPresets = remember(settings.accentTheme) {
            listOf(
                "Classic White" to 0xFFFFFFFFL,
                "Match Accent" to settings.accentTheme.primaryHex,
                "Electric Cyan" to 0xFF22D3EEL,
                "Gold Amber" to 0xFFFBBF24L,
                "Emerald" to 0xFF34D399L,
                "Rose" to 0xFFF472B6L,
                "Royal Purple" to 0xFFA78BFAL
            )
        }
        val activeFocusName = remember(focusPresets, settings.focusHighlightColorHex) {
            focusPresets.firstOrNull { it.second == settings.focusHighlightColorHex }?.first ?: "Custom"
        }
        val fontScaleOptions = remember {
            listOf(
                "Compact (85%)" to 0.85f,
                "Normal (100%)" to 1.0f,
                "Large (112%)" to 1.12f,
                "Extra Large (125%)" to 1.25f
            )
        }
        val currentFontOption = remember(settings.uiFontScale) {
            fontScaleOptions.minBy { abs(it.second - settings.uiFontScale) }
        }
        val transparencyOptions = remember {
            listOf(
                "60%" to 0.60f,
                "75%" to 0.75f,
                "85%" to 0.85f,
                "95%" to 0.95f
            )
        }
        val currentAlphaOption = remember(settings.overlayTransparency) {
            transparencyOptions.minBy { abs(it.second - settings.overlayTransparency) }
        }

        val themeCards = remember {
            listOf(
                Triple(SurfaceStyle.LIQUID_GLASS, "Liquid Glass", "Translucent"),
                Triple(SurfaceStyle.CLASSIC_DARK, "Classic Dark", "Slate"),
                Triple(SurfaceStyle.BLACK_OLED, "Black OLED", "Pure black")
            )
        }

        SettingsGroupHeader(title = "Visual theme", isFirst = true)
        SettingsSurfaceGroup {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val threeUp = maxWidth >= 440.dp
                    if (threeUp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            themeCards.forEach { (style, title, subtitle) ->
                                VisualThemePreviewCard(
                                    style = style,
                                    title = title,
                                    subtitle = subtitle,
                                    selected = settings.surfaceStyle == style,
                                    onClick = { onSetSurfaceStyle(style) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            themeCards.forEach { (style, title, subtitle) ->
                                VisualThemePreviewCard(
                                    style = style,
                                    title = title,
                                    subtitle = subtitle,
                                    selected = settings.surfaceStyle == style,
                                    onClick = { onSetSurfaceStyle(style) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            SettingsRowDivider()

            // Accent color row inside Visual theme card (7 pure circular dots + active accent name)
            SettingsInlineControlRow(
                title = "Accent color",
                subtitle = "Used for selected items and progress bars",
                breakpoint = 560.dp
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    AccentTheme.entries.forEach { theme ->
                        SettingsColorDot(
                            color = Color(theme.primaryHex),
                            selected = settings.accentTheme == theme,
                            contentDescription = theme.localizedName(),
                            dotSize = 28.dp,
                            onClick = {
                                val wasMatchingAccent =
                                    settings.focusHighlightColorHex == settings.accentTheme.primaryHex
                                onSetAccentTheme(theme)
                                if (wasMatchingAccent) {
                                    onSetFocusHighlightColorHex(theme.primaryHex)
                                }
                            },
                            modifier = Modifier.testTag("accent_${theme.name}")
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = settings.accentTheme.localizedName(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        SettingsGroupHeader(title = "Display")
        SettingsSurfaceGroup {
            // Selection Highlight (7 pure circular color dots + active preset label)
            SettingsInlineControlRow(
                title = "Selection highlight",
                subtitle = "Highlight the control selected with the remote",
                breakpoint = 560.dp
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    focusPresets.forEach { (presetLabel, hex) ->
                        SettingsColorDot(
                            color = Color(hex),
                            selected = settings.focusHighlightColorHex == hex,
                            contentDescription = presetLabel,
                            dotSize = 28.dp,
                            onClick = { onSetFocusHighlightColorHex(hex) },
                            modifier = Modifier.testTag(
                                "focus_color_${presetLabel.lowercase(Locale.US).replace(' ', '_')}"
                            )
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = activeFocusName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SettingsRowDivider()

            SettingsChoiceRow(
                title = "Text size",
                options = fontScaleOptions,
                selected = currentFontOption,
                labelOf = { it.first },
                tagOf = { "ui_font_scale_" + (it.second * 100).toInt() },
                onSelect = { onSetUiFontScale(it.second) }
            )

            SettingsRowDivider()

            SettingsChoiceRow(
                title = "Overlay opacity",
                options = transparencyOptions,
                selected = currentAlphaOption,
                labelOf = { it.first },
                tagOf = { "overlay_alpha_" + (it.second * 100).toInt() },
                onSelect = { onSetOverlayTransparency(it.second) }
            )
        }
    }

    item(key = "appearance_guide_layout") {
        SettingsGroupHeader(title = "Guide layout")
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_show_channel_numbers"),
                checked = settings.showChannelNumbers,
                onCheckedChange = onSetShowChannelNumbers,
                testTag = "settings_show_chno_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_show_live_preview_guide"),
                checked = settings.showEpgPreview,
                onCheckedChange = onSetShowEpgPreview,
                testTag = "settings_show_preview_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_hide_separator_banners"),
                subtitle = tr("and_hide_separator_desc"),
                checked = settings.hideSeparatorChannels,
                onCheckedChange = onSetHideSeparatorChannels,
                testTag = "settings_hide_separators_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_use_24h_clock"),
                checked = settings.use24HourClock,
                onCheckedChange = onSetUse24HourClock,
                testTag = "settings_24h_clock_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Show \"All playlists\" category",
                checked = settings.showAllPlaylistsCategory,
                onCheckedChange = onSetShowAllPlaylistsCategory,
                testTag = "settings_show_all_playlists_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Show \"Favorites\" category",
                checked = settings.showFavoritesCategory,
                onCheckedChange = onSetShowFavoritesCategory,
                testTag = "settings_show_favorites_cat_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Show \"All channels\" category",
                checked = settings.showAllChannelsCategory,
                onCheckedChange = onSetShowAllChannelsCategory,
                testTag = "settings_show_all_channels_cat_switch"
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Group order",
                options = LiveSortMode.entries,
                selected = settings.groupsSortMode,
                labelOf = { it.label },
                tagOf = { "groups_sort_" + it.name },
                onSelect = onSetGroupsSortMode
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Channel order",
                options = LiveSortMode.entries,
                selected = settings.channelsSortMode,
                labelOf = { it.label },
                tagOf = { "channels_sort_" + it.name },
                onSelect = onSetChannelsSortMode
            )
        }
    }

    item(key = "appearance_channel_names_editor") {
        var prefixesDraft by remember(settings.channelPrefixesToRemove) {
            mutableStateOf(settings.channelPrefixesToRemove)
        }
        var suffixesDraft by remember(settings.channelSuffixesToRemove) {
            mutableStateOf(settings.channelSuffixesToRemove)
        }
        LaunchedEffect(prefixesDraft) {
            if (prefixesDraft != settings.channelPrefixesToRemove) {
                delay(400L)
                onSetChannelPrefixesToRemove(prefixesDraft)
            }
        }
        LaunchedEffect(suffixesDraft) {
            if (suffixesDraft != settings.channelSuffixesToRemove) {
                delay(400L)
                onSetChannelSuffixesToRemove(suffixesDraft)
            }
        }
        val sampleRaw = "NL | 4K | Sample Channel SD"
        val cleanedPreview = remember(sampleRaw, settings.channelNameEditorEnabled, prefixesDraft, suffixesDraft) {
            ChannelNameCleaner.clean(
                rawTitle = sampleRaw,
                enabled = settings.channelNameEditorEnabled,
                prefixesCsv = prefixesDraft,
                suffixesCsv = suffixesDraft
            )
        }

        Spacer(Modifier.height(10.dp))
        SettingsSurfaceGroup(
            modifier = Modifier.testTag("settings_channel_name_editor_panel")
        ) {
            SettingsSwitchRow(
                title = "Edit channel names",
                subtitle = "Strip country tags, quality badges, or suffixes from live channel names",
                checked = settings.channelNameEditorEnabled,
                onCheckedChange = onSetChannelNameEditorEnabled,
                testTag = "settings_channel_name_editor_switch"
            )
            SettingsRowDivider()
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsTextField(
                        value = prefixesDraft,
                        onValueChange = { prefixesDraft = it },
                        label = "Prefixes to remove",
                        placeholder = "NL | , 4K | ",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_channel_prefixes_input")
                    )
                    SettingsTextField(
                        value = suffixesDraft,
                        onValueChange = { suffixesDraft = it },
                        label = "Suffixes to remove",
                        placeholder = " SD, VIP",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_channel_suffixes_input")
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SettingsInputBg)
                        .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    ) {
                        Text(
                            text = "Preview",
                            style = VortixMonoStyle.copy(fontSize = 13.sp, letterSpacing = 0.sp),
                            color = SettingsEyebrowColor
                        )
                        Text(
                            text = "$sampleRaw  →  $cleanedPreview",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (cleanedPreview != sampleRaw) DrmEmerald else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("settings_channel_name_preview")
                        )
                    }
                    VortixTvButton(
                        label = tr("and_save"),
                        compact = true,
                        primary = true,
                        onClick = {
                            onSetChannelPrefixesToRemove(prefixesDraft)
                            onSetChannelSuffixesToRemove(suffixesDraft)
                        },
                        modifier = Modifier.testTag("settings_channel_name_save_button")
                    )
                }
            }
        }
    }

    item(key = "appearance_sidebar_order") {
        val colors = LocalVortixColors.current
        val orderedSidebar = remember(settings.sidebarOrderCsv) {
            resolveSidebarDestinations(settings.sidebarOrderCsv)
        }
        SettingsGroupHeader(
            title = "Navigation order",
            subtitle = "Move your most-used sections to the top",
            trailing = {
                VortixTvButton(
                    label = "Reset Default",
                    compact = true,
                    enabled = settings.sidebarOrderCsv.isNotBlank(),
                    onClick = { onSetSidebarOrderCsv("") },
                    modifier = Modifier.testTag("settings_sidebar_order_reset")
                )
            }
        )
        SettingsSurfaceGroup(
            modifier = Modifier.testTag("settings_sidebar_order_panel")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoCol = maxWidth >= 560.dp
                if (twoCol) {
                    val rows = orderedSidebar.withIndex().toList().chunked(2)
                    Column {
                        rows.forEachIndexed { rIdx, pair ->
                            if (rIdx > 0) SettingsRowDivider()
                            Row(modifier = Modifier.fillMaxWidth()) {
                                pair.forEachIndexed { cIdx, indexedDest ->
                                    if (cIdx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(48.dp)
                                                .align(Alignment.CenterVertically)
                                                .background(SettingsRowDividerColor)
                                        )
                                    }
                                    SidebarOrderCompactRow(
                                        index = indexedDest.index,
                                        total = orderedSidebar.size,
                                        dest = indexedDest.value,
                                        accentColor = colors.accentGlow,
                                        onMoveUp = {
                                            val idx = indexedDest.index
                                            if (idx > 0) {
                                                val next = orderedSidebar.toMutableList()
                                                val moved = next.removeAt(idx)
                                                next.add(idx - 1, moved)
                                                onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                            }
                                        },
                                        onMoveDown = {
                                            val idx = indexedDest.index
                                            if (idx < orderedSidebar.lastIndex) {
                                                val next = orderedSidebar.toMutableList()
                                                val moved = next.removeAt(idx)
                                                next.add(idx + 1, moved)
                                                onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    orderedSidebar.forEachIndexed { idx, dest ->
                        if (idx > 0) SettingsRowDivider()
                        SidebarOrderCompactRow(
                            index = idx,
                            total = orderedSidebar.size,
                            dest = dest,
                            accentColor = colors.accentGlow,
                            onMoveUp = {
                                if (idx > 0) {
                                    val next = orderedSidebar.toMutableList()
                                    val moved = next.removeAt(idx)
                                    next.add(idx - 1, moved)
                                    onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                }
                            },
                            onMoveDown = {
                                if (idx < orderedSidebar.lastIndex) {
                                    val next = orderedSidebar.toMutableList()
                                    val moved = next.removeAt(idx)
                                    next.add(idx + 1, moved)
                                    onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    item(key = "appearance_oled_launcher") {
        SettingsGroupHeader(title = "Screen and launcher")
        SettingsSurfaceGroup {
            SettingsChoiceRow(
                title = tr("and_oled_burnin_clock"),
                options = listOf(0, 2, 5, 10, 15),
                selected = settings.oledIdleMinutes,
                labelOf = { mins -> if (mins == 0) tr("and_off") else tr("and_n_minutes", "n" to mins) },
                tagOf = { mins -> "oled_idle_$mins" },
                onSelect = onSetOledIdleMinutes,
                trailingHeader = {
                    VortixTvButton(
                        label = tr("and_preview"),
                        leadingIcon = Icons.Default.Tv,
                        compact = true,
                        onClick = onLaunchOledScreensaver
                    )
                }
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_low_ram_title"),
                subtitle = tr("and_low_ram_desc"),
                checked = settings.lowRamMode,
                onCheckedChange = onSetLowRamMode,
                testTag = "settings_low_ram_switch"
            )
            SettingsRowDivider()
            SettingsActionRow(
                title = tr("and_tv_home_channels"),
                subtitle = tr("and_tv_home_desc"),
                trailing = {
                    VortixTvButton(
                        label = tr("and_sync_tv_home"),
                        leadingIcon = Icons.Default.Sync,
                        compact = true,
                        onClick = onSyncTvHomeChannels,
                        modifier = Modifier.testTag("settings_sync_tv_channels_button")
                    )
                }
            )
        }
    }
}

@Composable
private fun SidebarOrderCompactRow(
    index: Int,
    total: Int,
    dest: VortixDestination,
    accentColor: Color,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("sidebar_order_row_${dest.name}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        ) {
            Text(
                text = "${index + 1}",
                style = VortixMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                color = accentColor,
                modifier = Modifier.width(18.dp)
            )
            Icon(
                imageVector = dest.settingsIcon(),
                contentDescription = null,
                tint = SettingsEyebrowColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = dest.settingsLabel(),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            VortixTvIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = "Move ${dest.label} up",
                tint = if (index > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveUp,
                size = 30.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("sidebar_order_up_${dest.name}")
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = "Move ${dest.label} down",
                tint = if (index < total - 1) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveDown,
                size = 30.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("sidebar_order_down_${dest.name}")
            )
        }
    }
}
