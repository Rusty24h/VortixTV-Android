package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.VortixI18n
import com.example.i18n.tr
import com.example.player.VideoAspectMode
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale
import kotlin.math.abs

internal fun formatSleepCountdown(remainingSec: Int): String {
    val safe = remainingSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

internal fun VideoAspectMode.localizedLabelNonComposable(): String = when (this) {
    VideoAspectMode.FIT -> VortixI18n.t("osd_aspect_fit")
    VideoAspectMode.FILL -> VortixI18n.t("osd_aspect_fill")
    VideoAspectMode.ZOOM -> label
}

@Composable
internal fun VideoAspectMode.localizedLabel(): String = when (this) {
    VideoAspectMode.FIT -> tr("osd_aspect_fit")
    VideoAspectMode.FILL -> tr("osd_aspect_fill")
    VideoAspectMode.ZOOM -> label
}

@Composable
internal fun OverlayGroupItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (isFocused) 2.dp else if (selected) 1.dp else 0.dp,
                color = if (isFocused) Color.White else if (selected) colors.accent else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun TelemetryRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = LocalVortixColors.current.textMuted)
        Text(value, style = VortixMonoStyle, color = Color.White)
    }
}

internal fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    else String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
internal fun SleepTimerCountdownPill(
    remainingSec: Int,
    subtle: Boolean,
    modifier: Modifier = Modifier
) {
    val formatted = formatSleepCountdown(remainingSec)
    val bgAlpha = if (subtle) 0.72f else 0.88f
    val borderAlpha = if (subtle) 0.34f else 0.55f
    val textAlpha = if (subtle) 0.86f else 1.0f
    val shape = RoundedCornerShape(50)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0B0E14).copy(alpha = bgAlpha))
            .border(1.dp, RatingGold.copy(alpha = borderAlpha), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics {
                contentDescription = "Sleep timer active, $formatted remaining"
            }
            .testTag("player_sleep_timer_pill")
    ) {
        Text(
            text = "⏱ $formatted",
            style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold),
            color = RatingGold.copy(alpha = textAlpha),
            maxLines = 1
        )
    }
}

@Composable
internal fun PlayerOverlayGlassPanel(
    overlayAlpha: Float,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVortixColors.current
    val resolvedBg = colors.glassSurface.copy(alpha = overlayAlpha.coerceIn(0.45f, 0.98f))
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(resolvedBg)
                .border(BorderStroke(1.dp, colors.glassBorder), shape)
                .padding(contentPadding),
            content = content
        )
    }
}

internal fun formatPlaybackSpeed(speed: Float): String = when {
    abs(speed - 0.5f) < 0.01f -> "0.5x"
    abs(speed - 0.75f) < 0.01f -> "0.75x"
    abs(speed - 1.0f) < 0.01f -> "1.0x"
    abs(speed - 1.25f) < 0.01f -> "1.25x"
    abs(speed - 1.5f) < 0.01f -> "1.5x"
    abs(speed - 1.75f) < 0.01f -> "1.75x"
    abs(speed - 2.0f) < 0.01f -> "2.0x"
    else -> String.format(Locale.US, "%.2gx", speed)
}
