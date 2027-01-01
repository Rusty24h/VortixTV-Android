package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.data.model.DrmScheme
import com.example.i18n.tr
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.RecordingRose
import com.example.ui.theme.VortixMonoStyle

@Composable
fun VortixAtmosphericCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVortixColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .drawWithCache {
                val studioSheen = if (!colors.lowRamMode && colors.isLiquidGlass && size.maxDimension > 0f) {
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF141B2D).copy(alpha = 0.28f),
                            0.42f to Color(0xFF0A0E18).copy(alpha = 0.08f),
                            1.0f to Color.Transparent
                        )
                    )
                } else null
                onDrawBehind {
                    if (studioSheen != null) drawRect(brush = studioSheen)
                }
            },
        content = content
    )
}

private fun focusedForegroundFor(highlight: Color): Color =
    if (highlight.luminance() > 0.32f) Color.Black else Color.White

@Composable
fun VortixGlassCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    onFocused: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!colors.lowRamMode && isFocused) 1.02f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tv_focus_scale"
    )

    val borderColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent.copy(alpha = 0.85f)
        else -> colors.glassBorder
    }
    val borderWidth: Dp = if (isFocused) 2.dp else if (selected) 1.25.dp else 1.dp
    val topSurface = if (isFocused || selected) colors.glassSurfaceElevated else colors.glassSurface
    val bgBrush = remember(topSurface, colors.glassSurface) {
        Brush.verticalGradient(
            colors = listOf(topSurface, colors.glassSurface)
        )
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = modifier
                .zIndex(if (isFocused) 2f else 0f)
                .scale(scale)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(shape)
                .background(bgBrush)
                .border(BorderStroke(borderWidth, borderColor), shape)
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (it.isFocused) onFocused?.invoke()
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = androidx.compose.material3.ripple(color = colors.accentGlow),
                    onClick = onClick
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun VortixGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVortixColors.current
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(colors.glassPanel)
                .border(BorderStroke(1.dp, colors.glassBorder), shape)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun VortixPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    badgeText: String? = null,
    compact: Boolean = false
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!colors.lowRamMode && isFocused) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pill_focus_scale"
    )
    val shape = RoundedCornerShape(50)
    val focusedFg = focusedForegroundFor(colors.focusedBorder)
    val bgColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent
        else -> colors.glassSurface
    }
    val borderColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accentGlow
        else -> colors.glassBorder
    }
    val fgColor = if (isFocused) focusedFg else Color.White

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = if (compact) 38.dp else 44.dp)
            .semantics {
                role = Role.Button
                semanticsSelected = selected
            }
            .clip(shape)
            .background(bgColor)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 13.dp else 16.dp, vertical = if (compact) 7.dp else 9.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (isFocused) focusedFg else if (selected) Color.White else colors.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!badgeText.isNullOrBlank()) {
            Text(
                text = badgeText,
                style = VortixMonoStyle,
                color = when {
                    isFocused -> focusedFg.copy(alpha = 0.78f)
                    selected -> Color.White.copy(alpha = 0.90f)
                    else -> colors.textMuted
                }
            )
        }
    }
}

@Composable
fun VortixTvButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    primary: Boolean = false,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!colors.lowRamMode && isFocused && enabled) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tv_btn_scale"
    )
    val shape = RoundedCornerShape(10.dp)
    val focusedFg = focusedForegroundFor(colors.focusedBorder)
    val bgColor = when {
        !enabled -> Color.White.copy(alpha = 0.12f)
        isFocused -> colors.focusedBorder
        primary -> colors.accent
        else -> colors.glassSurfaceElevated
    }
    val fgColor = when {
        !enabled -> Color.White.copy(alpha = 0.4f)
        isFocused -> focusedFg
        else -> Color.White
    }
    val borderColor = when {
        isFocused -> colors.focusedBorder
        primary -> colors.accentGlow.copy(alpha = 0.7f)
        else -> Color.White.copy(alpha = 0.24f)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = if (compact) 40.dp else 44.dp)
            .semantics { role = Role.Button }
            .clip(shape)
            .background(bgColor)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 8.dp else 10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (primary || isFocused) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VortixTvIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    selected: Boolean = false,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (!colors.lowRamMode && isFocused) 1.08f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tv_icon_btn_scale"
    )
    val focusedFg = focusedForegroundFor(colors.focusedBorder)
    val bgColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent.copy(alpha = 0.30f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val resolvedTint = if (isFocused) focusedFg else tint
    val borderColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accentGlow
        else -> Color.White.copy(alpha = 0.16f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .zIndex(if (isFocused) 2f else 0f)
            .scale(scale)
            .size(size)
            .semantics { role = Role.Button }
            .clip(CircleShape)
            .background(bgColor)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, CircleShape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Formats provider/TMDB/IMDb ratings cleanly (e.g. "7.649" -> "7.6") and hides
 * missing/zero ratings ("0", "0.0", "N/A", blank) so cards never show "★ 0".
 */
fun formatRatingBadge(raw: String): String {
    val cleaned = raw.trim()
    if (cleaned.isEmpty()) return ""
    val num = cleaned.replace(",", ".").toDoubleOrNull() ?: return ""
    if (num <= 0.0 || num.isNaN() || num.isInfinite()) return ""
    val rounded = kotlin.math.round(num * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", rounded)
    }
}

private val ChannelLogoBackgroundBrush = Brush.radialGradient(
    colors = listOf(Color(0xFF232D40), Color(0xFF0E1420))
)

@Composable
fun VortixChannelLogoBox(
    logoUrl: String,
    title: String,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalVortixColors.current
    var loadFailed by remember(logoUrl) { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(ChannelLogoBackgroundBrush)
    ) {
        if (logoUrl.isNotBlank() && !loadFailed) {
            if (compact) {
                // Compact tile (Guide row / Search row): generous image area on subtle frosted matte
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFE6ECF5).copy(alpha = 0.88f))
                        .padding(3.dp)
                ) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        onError = { loadFailed = true },
                        onSuccess = { loadFailed = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                // Wide Home shelf card: refined compact logo plaque centered in obsidian frame
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE8EEF6).copy(alpha = 0.90f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        onError = { loadFailed = true },
                        onSuccess = { loadFailed = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = colors.textMuted.copy(alpha = 0.55f),
                modifier = Modifier.size(if (compact) 18.dp else 32.dp)
            )
        }
    }
}

@Composable
fun VortixTvStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    onSliderChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    sliderTestTag: String = ""
) {
    val colors = LocalVortixColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VortixTvIconButton(
                    icon = Icons.Default.Remove,
                    contentDescription = "Decrease $label",
                    onClick = onDecrement,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Text(
                    text = valueText,
                    style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
                    color = colors.accentGlow
                )
                VortixTvIconButton(
                    icon = Icons.Default.Add,
                    contentDescription = "Increase $label",
                    onClick = onIncrement,
                    size = 36.dp,
                    iconSize = 18.dp
                )
            }
        }
        Slider(
            value = sliderValue.coerceIn(sliderRange.start, sliderRange.endInclusive),
            onValueChange = onSliderChange,
            valueRange = sliderRange,
            modifier = Modifier
                .focusProperties { canFocus = false }
                .let { if (sliderTestTag.isNotBlank()) it.testTag(sliderTestTag) else it }
        )
    }
}

@Composable
fun VortixStatusBadge(
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tint.copy(alpha = 0.18f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = VortixMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
            color = tint,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun VortixDrmBadge(scheme: DrmScheme, modifier: Modifier = Modifier) {
    if (scheme == DrmScheme.NONE) return
    val tint = when (scheme) {
        DrmScheme.WIDEVINE -> DrmEmerald
        DrmScheme.PLAYREADY -> CatchUpSky
        DrmScheme.CLEARKEY -> RatingGold
        DrmScheme.NONE -> Color.Transparent
    }
    VortixStatusBadge(text = "DRM", tint = tint, modifier = modifier)
}

@Composable
fun VortixLiveDotBadge(isRecording: Boolean = false, modifier: Modifier = Modifier) {
    val tint = if (isRecording) RecordingRose else LiveRed
    Surface(
        color = tint,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = if (isRecording) "REC" else tr("osd_live"),
                style = VortixMonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ParentalPinDialog(
    title: String,
    subtitle: String,
    expectedPin: String?,
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit
) {
    var entered by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val incorrectPinText = tr("and_pin_incorrect")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalVortixColors.current.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = LocalVortixColors.current.textMuted)
                    Spacer(Modifier.height(16.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.16f)
                                )
                        )
                    }
                }
                if (errorText != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorText!!, color = Color(0xFFFF5252), style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(16.dp))
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "<"))
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                        row.forEach { key ->
                            VortixGlassCard(
                                onClick = {
                                    errorText = null
                                    when (key) {
                                        "C" -> entered = ""
                                        "<" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> if (entered.length < 4) {
                                            entered += key
                                            if (entered.length == 4 && expectedPin != null) {
                                                if (entered == expectedPin) {
                                                    onPinConfirmed(entered)
                                                } else {
                                                    errorText = incorrectPinText
                                                    entered = ""
                                                }
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("pin_key_$key")
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    if (key == "<") {
                                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", modifier = Modifier.size(20.dp))
                                    } else {
                                        Text(key, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (expectedPin == null) {
                VortixTvButton(
                    label = tr("and_save"),
                    primary = true,
                    compact = true,
                    enabled = entered.length == 4,
                    onClick = { onPinConfirmed(entered) },
                    modifier = Modifier.testTag("pin_confirm_button")
                )
            }
        },
        dismissButton = {
            VortixTvButton(
                label = tr("btn_cancel"),
                compact = true,
                onClick = onDismiss
            )
        }
    )
}
