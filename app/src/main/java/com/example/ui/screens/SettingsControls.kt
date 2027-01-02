package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.VortixTvStepperRow
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle

internal val SettingsSurfaceBase = Color(0xFF13161D)
internal val SettingsInputBg = Color(0xFF0C0E13)
internal val SettingsHairlineBorder = Color(0x18FFFFFF)
internal val SettingsRowDividerColor = Color(0x14FFFFFF)
internal val SettingsEyebrowColor = Color(0xFFB6BFCC)
internal val SettingsChevronColor = Color(0xFF96A1B2)
internal val ErrorRedBright = Color(0xFFFF827E)

internal fun settingsFocusedFg(highlight: Color): Color =
    if (highlight.luminance() > 0.179f) Color.Black else Color.White

internal fun maskSecretKey(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "Not configured"
    if (trimmed.length <= 6) return "••••••"
    if (trimmed.length <= 10) return "${trimmed.take(2)}••••${trimmed.takeLast(2)}"
    return "${trimmed.take(6)}••••${trimmed.takeLast(3)}"
}

internal fun <T> List<T>.nextCycled(current: T): T {
    if (isEmpty()) return current
    val idx = indexOf(current)
    return if (idx < 0) first() else this[(idx + 1) % size]
}

@Composable
internal fun SettingsGroupHeader(
    title: String,
    subtitle: String? = null,
    isFirst: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = if (isFirst) 4.dp else 24.dp,
                bottom = 8.dp,
                start = 0.dp,
                end = 0.dp
            )
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f).padding(end = if (trailing != null) 12.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = SettingsEyebrowColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = SettingsChevronColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
internal fun SettingsSurfaceGroup(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SettingsSurfaceBase)
            .padding(contentPadding),
        content = content
    )
}

@Composable
internal fun SettingsRowDivider(insetHorizontal: Boolean = true) {
    HorizontalDivider(
        thickness = 1.dp,
        color = SettingsRowDividerColor,
        modifier = if (insetHorizontal) Modifier.padding(horizontal = 16.dp) else Modifier
    )
}

@Composable
internal fun SettingsStatusPill(
    text: String,
    tint: Color,
    showDot: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = if (showDot) SettingsEyebrowColor else tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsRowLabel(title: String, subtitle: String, ink: Color, secondary: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            title, color = ink, style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium
            )
        )
        if (subtitle.isNotBlank()) {
            Text(subtitle, color = secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var focused by remember { mutableStateOf(false) }
    val ink = if (focused) settingsFocusedFg(colors.focusedBorder) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) colors.focusedBorder else Color.Transparent)
            .onFocusChanged { focused = it.isFocused }
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        SettingsRowLabel(title, subtitle, ink, if (focused) ink.copy(alpha = 0.74f) else SettingsEyebrowColor, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (focused) colors.focusedBorder else Color.White,
                checkedTrackColor = if (focused) ink else colors.accent,
                uncheckedThumbColor = ink.copy(alpha = 0.8f),
                uncheckedTrackColor = ink.copy(alpha = 0.1f),
                uncheckedBorderColor = ink.copy(alpha = 0.26f)
            )
        )
    }
}

@Composable
internal fun SettingsActionRow(
    title: String,
    subtitle: String = "",
    value: String = "",
    valueAccent: Boolean = false,
    leadingIcon: ImageVector? = null,
    showChevron: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var focused by remember { mutableStateOf(false) }
    val ink = if (focused) settingsFocusedFg(colors.focusedBorder) else Color.White
    val secondary = if (focused) ink.copy(alpha = 0.74f) else SettingsEyebrowColor
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (focused) colors.focusedBorder else Color.Transparent)
            .onFocusChanged { focused = it.isFocused }
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (testTag.isBlank()) it else it.testTag(testTag) }
    ) {
        if (leadingIcon != null) Icon(leadingIcon, null, tint = secondary, modifier = Modifier.size(20.dp))
        SettingsRowLabel(title, subtitle, ink, secondary, Modifier.weight(1f))
        if (trailing != null) {
            trailing()
        } else {
            if (value.isNotBlank()) {
                Text(
                    value,
                    color = if (!focused && valueAccent) colors.accentGlow else secondary,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.85f)
                )
            }
            if (showChevron && onClick != null) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = secondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun SettingsSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
    countBadge: String? = null
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val focusedFg = settingsFocusedFg(colors.focusedBorder)
    val bg = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.045f)
    }
    val textColor = when {
        isFocused -> focusedFg
        selected -> Color.White
        else -> Color(0xFFCBD5E1)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(bg)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (leadingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(leadingDotColor)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!countBadge.isNullOrBlank()) {
            Text(
                text = countBadge,
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = when {
                    isFocused -> focusedFg.copy(alpha = 0.75f)
                    selected -> colors.accentGlow
                    else -> SettingsEyebrowColor
                }
            )
        }
    }
}

/**
 * TV-native click-to-cycle dropdown pill button:
 * Every click / D-Pad OK press instantly cycles to the next option with zero popup focus traps.
 */
@Composable
internal fun SettingsCyclePill(
    label: String,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val overlayBg = if (isFocused) {
        colors.focusedBorder.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.04f)
    }
    val borderColor = if (isFocused) colors.focusedBorder else Color.White.copy(alpha = 0.14f)
    val borderWidth = if (isFocused) 2.dp else 1.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .background(Color(0xFF0D111A))
            .background(overlayBg)
            .border(borderWidth, borderColor, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp)
            .let { if (!testTag.isNullOrBlank()) it.testTag(testTag) else it }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Rounded.UnfoldMore,
            contentDescription = "Cycle option",
            tint = if (isFocused) Color.White else SettingsEyebrowColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun SettingsColorDot(
    color: Color,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    dotSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val showHalo = selected || isFocused
    val haloColor = if (isFocused) colors.focusedBorder else Color.White
    val outerSize = dotSize + 9.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .then(
                if (showHalo) {
                    Modifier.border(2.5.dp, haloColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(4.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(color)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.24f),
                    shape = CircleShape
                )
        )
    }
}

@Composable
internal fun SettingsInlineControlRow(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    breakpoint: Dp = 440.dp,
    controls: @Composable () -> Unit
) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (maxWidth >= breakpoint) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SettingsRowLabel(title, subtitle, Color.White, SettingsEyebrowColor, Modifier.weight(1f))
                controls()
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsRowLabel(title, subtitle, Color.White, SettingsEyebrowColor, Modifier.fillMaxWidth())
                controls()
            }
        }
    }
}

@Composable
internal fun <T> SettingsChoiceRow(
    title: String,
    subtitle: String = "",
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isSelectedPredicate: ((T, T) -> Boolean)? = null,
    tagOf: ((T) -> String)? = null,
    trailingHeader: (@Composable () -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedIndex = options.indexOfFirst { isSelectedPredicate?.invoke(it, selected) ?: (it == selected) }
    val trigger = remember { FocusRequester() }
    var restoreFocus by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (!expanded && restoreFocus) {
            trigger.requestFocus()
            restoreFocus = false
        }
    }
    SettingsActionRow(
        title = title,
        subtitle = subtitle,
        value = labelOf(options.getOrNull(selectedIndex) ?: selected),
        onClick = { expanded = true },
        testTag = tagOf?.let { "picker_" + it(selected) }.orEmpty(),
        modifier = modifier.focusRequester(trigger)
    )
    if (trailingHeader != null) {
        Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp), contentAlignment = Alignment.CenterEnd) {
            trailingHeader()
        }
    }
    if (expanded) {
        val close = {
            restoreFocus = true
            expanded = false
        }
        TvChoiceDialog(title, options, selectedIndex, labelOf, tagOf, onSelect, close)
    }
}

@Composable
internal fun SettingsStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    onSliderChange: (Float) -> Unit,
    sliderTestTag: String = ""
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        VortixTvStepperRow(
            label = label,
            valueText = valueText,
            onDecrement = onDecrement,
            onIncrement = onIncrement,
            sliderValue = sliderValue,
            sliderRange = sliderRange,
            onSliderChange = onSliderChange,
            sliderTestTag = sliderTestTag
        )
    }
}

@Composable
internal fun SettingsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    leadingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp
            )
        },
        placeholder = if (placeholder.isNotBlank()) {
            {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.5.sp
                )
            }
        } else null,
        leadingIcon = leadingIcon,
        singleLine = true,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, color = Color.White),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = Color(0x22FFFFFF),
            focusedContainerColor = SettingsInputBg,
            unfocusedContainerColor = SettingsInputBg,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = colors.accentGlow,
            unfocusedLabelColor = SettingsEyebrowColor,
            focusedPlaceholderColor = SettingsChevronColor,
            unfocusedPlaceholderColor = SettingsChevronColor,
            cursorColor = colors.accentGlow
        ),
        modifier = modifier
    )
}

@Composable
internal fun SettingsKeyValueRow(
    keyText: String,
    valueText: String,
    monoValue: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = keyText,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = SettingsEyebrowColor,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = valueText,
            style = if (monoValue) VortixMonoStyle else MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
