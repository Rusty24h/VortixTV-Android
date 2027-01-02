package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SubtitleFontFamily
import com.example.data.model.SubtitlePosition
import com.example.data.model.VortixSettings
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.subtitlesSection(
    settings: VortixSettings,
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onSetPreferredSubtitleLanguage: (String) -> Unit,
    onSetSubtitleEncoding: (SubtitleEncoding) -> Unit,
    onSetSubtitleFontSize: (Int) -> Unit,
    onSetSubtitleBgOpacity: (Float) -> Unit,
    onSetSubtitleOffsetMs: (Long) -> Unit,
    onSetSubtitleFontFamily: (SubtitleFontFamily) -> Unit,
    onSetSubtitleTextColorHex: (Long) -> Unit,
    onSetSubtitleEdgeStyle: (SubtitleEdgeStyle) -> Unit,
    onSetSubtitlePosition: (SubtitlePosition) -> Unit,
    onSetDualSubtitlesEnabled: (Boolean) -> Unit,
    onSetOnlineSubtitlesFreeEnabled: (Boolean) -> Unit,
    onSetOnlineSubtitlesAutoFetch: (Boolean) -> Unit,
    onSetOpenSubtitlesApiKey: (String) -> Unit,
    onTestOnlineSubtitles: (Boolean, String) -> Unit
) {
    // 3-Tab Underline Bar
    item(key = "subtitles_tab_bar") {
        val colors = LocalVortixColors.current
        val tabs = remember {
            listOf(
                "Appearance & Style",
                "Languages and timing",
                "Online Search (Free)"
            )
        }
        val barShape = RoundedCornerShape(12.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 14.dp)
                .clip(barShape)
                .background(SettingsSurfaceBase.copy(alpha = 0.92f))
                .border(1.dp, SettingsHairlineBorder, barShape)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            tabs.forEachIndexed { idx, tabLabel ->
                val isSelected = activeSubTab == idx
                var isFocused by remember { mutableStateOf(false) }
                val tabShape = RoundedCornerShape(9.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(tabShape)
                        .background(
                            if (isFocused) colors.focusedBorder.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isFocused) 1.5.dp else 0.dp,
                            color = if (isFocused) colors.focusedBorder else Color.Transparent,
                            shape = tabShape
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable(role = Role.Tab) { onSelectSubTab(idx) }
                        .padding(top = 10.dp, start = 8.dp, end = 8.dp)
                        .testTag("settings_sub_tab_$idx")
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected || isFocused) Color.White else SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(if (isSelected) colors.accent else Color.Transparent)
                    )
                }
            }
        }
    }

    when (activeSubTab) {
        0 -> {
            // TAB 0: Appearance & Style — Live Preview Card + 4-Row Caption Styling Card
            item(key = "subtitles_tab0_appearance") {
                val colors = LocalVortixColors.current
                val sizePresets = remember {
                    listOf(
                        "Small (14sp)" to 14,
                        "Medium (18sp)" to 18,
                        "Large (24sp)" to 24,
                        "Extra Large (30sp)" to 30
                    )
                }
                val currentSizePreset = remember(settings.subtitleFontSizeSp) {
                    sizePresets.minBy { abs(it.second - settings.subtitleFontSizeSp) }
                }
                val textColorPresets = remember {
                    listOf(
                        "White" to 0xFFFFFFFFL,
                        "Yellow" to 0xFFFDE047L,
                        "Cyan" to 0xFF67E8F9L,
                        "Mint Green" to 0xFF86EFACL,
                        "Warm Peach" to 0xFFFDBA74L
                    )
                }

                // Live Subtitle Preview Card (height = 112.dp, dark cinema slate-navy gradient)
                val previewAlignment = when (settings.subtitlePosition) {
                    SubtitlePosition.BOTTOM -> Alignment.BottomCenter
                    SubtitlePosition.MIDDLE -> Alignment.Center
                    SubtitlePosition.TOP -> Alignment.TopCenter
                }
                val previewFontFamily = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> FontFamily.SansSerif
                    SubtitleFontFamily.SANS -> FontFamily.SansSerif
                    SubtitleFontFamily.SERIF -> FontFamily.Serif
                    SubtitleFontFamily.MONO -> FontFamily.Monospace
                }
                val previewFontWeight = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> FontWeight.Medium
                    else -> FontWeight.SemiBold
                }
                val previewLetterSpacing = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> 0.35.sp
                    SubtitleFontFamily.MONO -> 0.sp
                    else -> 0.1.sp
                }
                val previewTextColor = Color(settings.subtitleTextColorHex)
                val previewShadow = when (settings.subtitleEdgeStyle) {
                    SubtitleEdgeStyle.NONE -> null
                    SubtitleEdgeStyle.OUTLINE -> Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 2f
                    )
                    SubtitleEdgeStyle.DROP_SHADOW -> Shadow(
                        color = Color.Black.copy(alpha = 0.92f),
                        offset = Offset(2.5f, 3f),
                        blurRadius = 5f
                    )
                    SubtitleEdgeStyle.RAISED -> Shadow(
                        color = Color.Black.copy(alpha = 0.88f),
                        offset = Offset(1.5f, 2.5f),
                        blurRadius = 2f
                    )
                    SubtitleEdgeStyle.DEPRESSED -> Shadow(
                        color = Color.Black.copy(alpha = 0.90f),
                        offset = Offset(-1.5f, -2f),
                        blurRadius = 2f
                    )
                }
                val previewTextStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = previewFontFamily,
                    fontWeight = previewFontWeight,
                    fontSize = settings.subtitleFontSizeSp.coerceIn(12, 30).sp,
                    letterSpacing = previewLetterSpacing,
                    shadow = previewShadow,
                    textAlign = TextAlign.Center
                )
                val previewShape = RoundedCornerShape(14.dp)

                Box(
                    contentAlignment = previewAlignment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(previewShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0A1322),
                                    Color(0xFF122038),
                                    Color(0xFF090F1A)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.12f), previewShape)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("settings_sub_live_preview")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF04070D).copy(alpha = settings.subtitleBgOpacity.coerceIn(0f, 1f)))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        val previewSample = "Live Subtitle Preview — VortixTV Cinema"
                        Box(contentAlignment = Alignment.Center) {
                            if (settings.subtitleEdgeStyle == SubtitleEdgeStyle.OUTLINE) {
                                Text(
                                    text = previewSample,
                                    style = previewTextStyle.copy(
                                        shadow = null,
                                        drawStyle = Stroke(width = 4f, join = StrokeJoin.Round)
                                    ),
                                    color = Color.Black.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (settings.subtitleEdgeStyle == SubtitleEdgeStyle.RAISED) {
                                Text(
                                    text = previewSample,
                                    style = previewTextStyle.copy(
                                        shadow = Shadow(
                                            color = Color.White.copy(alpha = 0.35f),
                                            offset = Offset(-1f, -1f),
                                            blurRadius = 1f
                                        )
                                    ),
                                    color = Color.Transparent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = previewSample,
                                style = previewTextStyle,
                                color = previewTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (settings.dualSubtitlesEnabled) {
                            Text(
                                text = "Secondary subtitle track preview",
                                style = previewTextStyle.copy(
                                    fontSize = (settings.subtitleFontSizeSp * 0.72f).coerceIn(10f, 18f).sp
                                ),
                                color = previewTextColor.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                SettingsGroupHeader(title = "Caption styling")
                SettingsSurfaceGroup {
                    // Row 1: Font and size (Two SettingsCyclePill buttons)
                    SettingsInlineControlRow(
                        title = "Font and size",
                        subtitle = "You can also change the size while watching"
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsCyclePill(
                                label = settings.subtitleFontFamily.label,
                                onClick = {
                                    onSetSubtitleFontFamily(
                                        SubtitleFontFamily.entries.nextCycled(settings.subtitleFontFamily)
                                    )
                                },
                                testTag = "settings_sub_font_family_pill"
                            )
                            SettingsCyclePill(
                                label = currentSizePreset.first,
                                onClick = {
                                    val next = sizePresets.nextCycled(currentSizePreset)
                                    onSetSubtitleFontSize(next.second)
                                },
                                testTag = "settings_sub_size_slider"
                            )
                        }
                    }

                    SettingsRowDivider()

                    // Row 2: Text color & edge style (5 circular dots + Edge Style SettingsCyclePill)
                    SettingsInlineControlRow(
                        title = "Text color & edge style",
                        subtitle = "Adjust the outline or shadow for contrast",
                        breakpoint = 560.dp
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            textColorPresets.forEach { (colorName, hex) ->
                                SettingsColorDot(
                                    color = Color(hex),
                                    selected = settings.subtitleTextColorHex == hex,
                                    contentDescription = colorName,
                                    dotSize = 24.dp,
                                    onClick = { onSetSubtitleTextColorHex(hex) },
                                    modifier = Modifier.testTag(
                                        "settings_sub_color_${colorName.lowercase(Locale.US).replace(' ', '_')}"
                                    )
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            SettingsCyclePill(
                                label = settings.subtitleEdgeStyle.label,
                                onClick = {
                                    onSetSubtitleEdgeStyle(
                                        SubtitleEdgeStyle.entries.nextCycled(settings.subtitleEdgeStyle)
                                    )
                                },
                                testTag = "settings_sub_edge_style_pill"
                            )
                        }
                    }

                    SettingsRowDivider()

                    // Row 3: Position & backdrop opacity (Position SettingsCyclePill + Opacity Slider with D-Pad support)
                    val opacityPct = (settings.subtitleBgOpacity.coerceIn(0f, 1f) * 100f).roundToInt()
                    SettingsInlineControlRow(
                        title = "Position & backdrop opacity",
                        subtitle = "Box opacity: $opacityPct%",
                        breakpoint = 540.dp
                    ) {
                        var sliderFocused by remember { mutableStateOf(false) }
                        val sliderWrapShape = RoundedCornerShape(10.dp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsCyclePill(
                                label = settings.subtitlePosition.label,
                                onClick = {
                                    onSetSubtitlePosition(
                                        SubtitlePosition.entries.nextCycled(settings.subtitlePosition)
                                    )
                                },
                                testTag = "settings_sub_position_pill"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(38.dp)
                                    .clip(sliderWrapShape)
                                    .background(
                                        if (sliderFocused) colors.focusedBorder.copy(alpha = 0.14f)
                                        else Color.White.copy(alpha = 0.03f)
                                    )
                                    .border(
                                        width = if (sliderFocused) 2.dp else 1.dp,
                                        color = if (sliderFocused) colors.focusedBorder else Color.White.copy(alpha = 0.10f),
                                        shape = sliderWrapShape
                                    )
                                    .onFocusChanged { sliderFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (ev.key) {
                                            Key.DirectionLeft -> {
                                                if (settings.subtitleBgOpacity > 0.001f) {
                                                    val next = ((settings.subtitleBgOpacity - 0.1f) * 10f)
                                                        .roundToInt() / 10f
                                                    onSetSubtitleBgOpacity(next.coerceIn(0f, 1f))
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            Key.DirectionRight -> {
                                                if (settings.subtitleBgOpacity < 0.999f) {
                                                    val next = ((settings.subtitleBgOpacity + 0.1f) * 10f)
                                                        .roundToInt() / 10f
                                                    onSetSubtitleBgOpacity(next.coerceIn(0f, 1f))
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            else -> false
                                        }
                                    }
                                    .clickable {
                                        val steps = listOf(0.0f, 0.25f, 0.50f, 0.75f, 1.0f)
                                        val currentStep = steps.minBy { abs(it - settings.subtitleBgOpacity) }
                                        onSetSubtitleBgOpacity(steps.nextCycled(currentStep))
                                    }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Slider(
                                    value = settings.subtitleBgOpacity.coerceIn(0f, 1f),
                                    onValueChange = { raw ->
                                        val snapped = (raw * 20f).roundToInt() / 20f
                                        onSetSubtitleBgOpacity(snapped.coerceIn(0f, 1f))
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = colors.accent,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusProperties { canFocus = false }
                                        .testTag("settings_sub_opacity_slider")
                                )
                            }
                        }
                    }

                    SettingsRowDivider()

                    // Row 4: Two subtitle tracks
                    SettingsSwitchRow(
                        title = "Two subtitle tracks",
                        subtitle = "Show two external tracks at the same time",
                        checked = settings.dualSubtitlesEnabled,
                        onCheckedChange = onSetDualSubtitlesEnabled,
                        testTag = "settings_dual_subtitles_switch"
                    )
                }
            }
        }

        1 -> {
            // TAB 1: Languages and timing
            item(key = "subtitles_tab1_languages_sync") {
                val selectedLangOption = remember(settings.preferredSubtitleLanguage) {
                    TRACK_LANGUAGE_OPTIONS.firstOrNull {
                        it.first.equals(settings.preferredSubtitleLanguage, ignoreCase = true)
                    } ?: TRACK_LANGUAGE_OPTIONS.first()
                }
                val selectedLangLabel = if (selectedLangOption.first.isEmpty()) {
                    tr("and_off")
                } else {
                    selectedLangOption.second
                }

                SettingsGroupHeader(title = "Languages and timing", isFirst = true)
                SettingsSurfaceGroup {
                    SettingsInlineControlRow(
                        title = tr("pref_sub_lang"),
                        subtitle = "Use this language when a matching track is available"
                    ) {
                        SettingsCyclePill(
                            label = selectedLangLabel,
                            onClick = {
                                val next = TRACK_LANGUAGE_OPTIONS.nextCycled(selectedLangOption)
                                onSetPreferredSubtitleLanguage(next.first)
                            },
                            testTag = "pref_sub_${selectedLangOption.first.ifEmpty { "off" }}"
                        )
                    }

                    SettingsRowDivider()

                    SettingsInlineControlRow(
                        title = tr("and_default_encoding"),
                        subtitle = "For external SRT and ASS files"
                    ) {
                        SettingsCyclePill(
                            label = settings.subtitleEncoding.label,
                            onClick = {
                                onSetSubtitleEncoding(
                                    SubtitleEncoding.entries.nextCycled(settings.subtitleEncoding)
                                )
                            },
                            testTag = "sub_enc_${settings.subtitleEncoding.name}"
                        )
                    }

                    SettingsRowDivider()

                    SettingsStepperRow(
                        label = "Subtitle delay",
                        valueText = String.format(Locale.US, "%+.2fs", settings.subtitleOffsetMs / 1000f),
                        onDecrement = {
                            onSetSubtitleOffsetMs((settings.subtitleOffsetMs - 250L).coerceAtLeast(-5000L))
                        },
                        onIncrement = {
                            onSetSubtitleOffsetMs((settings.subtitleOffsetMs + 250L).coerceAtMost(5000L))
                        },
                        sliderValue = settings.subtitleOffsetMs.toFloat(),
                        sliderRange = -5000f..5000f,
                        onSliderChange = { onSetSubtitleOffsetMs((it / 250f).toLong() * 250L) },
                        sliderTestTag = "settings_sub_offset_slider"
                    )
                }
            }
        }

        else -> {
            // TAB 2: Online Search (Free) + Optional OpenSubtitles.com API Key
            item(key = "subtitles_tab2_online_search") {
                var isEditingOpenSubsKey by remember { mutableStateOf(false) }
                var openSubsKeyDraft by remember(settings.openSubtitlesApiKey) {
                    mutableStateOf(settings.openSubtitlesApiKey)
                }
                val hasOpenSubsKey = settings.openSubtitlesApiKey.isNotBlank()

                SettingsGroupHeader(
                    title = "Online subtitles",
                    isFirst = true
                )
                SettingsSurfaceGroup(modifier = Modifier.testTag("settings_online_subs_panel")) {
                    // Row 1: Community subtitles (with green Enabled pill when ON)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        val colors = LocalVortixColors.current
                        var isFreeFocused by remember { mutableStateOf(false) }
                        val rowShape = RoundedCornerShape(10.dp)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(
                                    if (isFreeFocused) colors.focusedBorder.copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isFreeFocused) 1.5.dp else 0.dp,
                                    color = if (isFreeFocused) colors.focusedBorder else Color.Transparent,
                                    shape = rowShape
                                )
                                .onFocusChanged { isFreeFocused = it.isFocused }
                                .clickable {
                                    onSetOnlineSubtitlesFreeEnabled(!settings.onlineSubtitlesFreeEnabled)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("settings_online_subs_free_switch")
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Community subtitles",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (settings.onlineSubtitlesFreeEnabled) {
                                        SettingsStatusPill(text = "Enabled", tint = DrmEmerald)
                                    }
                                }
                                Text(
                                    text = "Search community subtitle catalogs (Wyzie & OpenSubtitles public) with zero API key required.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    ),
                                    color = SettingsEyebrowColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = settings.onlineSubtitlesFreeEnabled,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accent,
                                    uncheckedThumbColor = Color(0xFFCBD5E1),
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                                    uncheckedBorderColor = Color.White.copy(alpha = 0.20f)
                                )
                            )
                        }
                    }

                    SettingsRowDivider()

                    // Row 2: Find subtitles automatically
                    SettingsSwitchRow(
                        title = "Find subtitles automatically",
                        subtitle = "Automatically search and attach matching subtitles when opening a movie or episode.",
                        checked = settings.onlineSubtitlesAutoFetch,
                        onCheckedChange = onSetOnlineSubtitlesAutoFetch,
                        testTag = "settings_online_subs_autofetch_switch"
                    )

                    SettingsRowDivider()

                    // Row 3: OpenSubtitles API key — Masked preview + Expandable editor on click
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "OpenSubtitles API key",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            if (hasOpenSubsKey) {
                                SettingsStatusPill(text = "Key saved", tint = DrmEmerald)
                            } else {
                                SettingsStatusPill(
                                    text = "Optional",
                                    tint = SettingsEyebrowColor,
                                    showDot = false
                                )
                            }
                        }

                        Text(
                            text = if (hasOpenSubsKey) {
                                "API Key: ${maskSecretKey(settings.openSubtitlesApiKey)}"
                            } else {
                                "Optional personal REST v1 key for higher daily download limits."
                            },
                            style = if (hasOpenSubsKey) {
                                VortixMonoStyle.copy(fontSize = 11.5.sp)
                            } else {
                                MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp)
                            },
                            color = if (hasOpenSubsKey) Color.White.copy(alpha = 0.88f) else SettingsEyebrowColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (hasOpenSubsKey) {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(SettingsInputBg)
                                    .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(9.dp))
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VortixTvButton(
                                label = if (isEditingOpenSubsKey) "Hide Editor" else "Edit API Key",
                                leadingIcon = Icons.Default.Edit,
                                compact = true,
                                onClick = { isEditingOpenSubsKey = !isEditingOpenSubsKey },
                                modifier = Modifier.testTag("settings_opensubs_edit_key_button")
                            )
                            VortixTvButton(
                                label = "Test Subtitle Search",
                                leadingIcon = Icons.Default.Search,
                                primary = true,
                                compact = true,
                                onClick = {
                                    onTestOnlineSubtitles(
                                        settings.onlineSubtitlesFreeEnabled,
                                        openSubsKeyDraft.trim().ifBlank { settings.openSubtitlesApiKey }
                                    )
                                },
                                modifier = Modifier.testTag("settings_opensubs_test_button")
                            )
                        }

                        if (isEditingOpenSubsKey) {
                            SettingsTextField(
                                value = openSubsKeyDraft,
                                onValueChange = { openSubsKeyDraft = it },
                                label = "OpenSubtitles.com API Key",
                                placeholder = "Paste your OpenSubtitles REST v1 API key",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_opensubs_key_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VortixTvButton(
                                    label = tr("and_save"),
                                    primary = true,
                                    compact = true,
                                    onClick = {
                                        onSetOpenSubtitlesApiKey(openSubsKeyDraft.trim())
                                        isEditingOpenSubsKey = false
                                    },
                                    modifier = Modifier.testTag("settings_opensubs_save_button")
                                )
                                if (openSubsKeyDraft.isNotBlank() || hasOpenSubsKey) {
                                    VortixTvButton(
                                        label = "Clear",
                                        compact = true,
                                        onClick = {
                                            openSubsKeyDraft = ""
                                            onSetOpenSubtitlesApiKey("")
                                            isEditingOpenSubsKey = false
                                        },
                                        modifier = Modifier.testTag("settings_opensubs_clear_button")
                                    )
                                }
                                VortixTvButton(
                                    label = tr("btn_cancel"),
                                    compact = true,
                                    onClick = {
                                        openSubsKeyDraft = settings.openSubtitlesApiKey
                                        isEditingOpenSubsKey = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
