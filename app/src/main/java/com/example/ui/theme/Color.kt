package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.AccentTheme
import com.example.data.model.SurfaceStyle

// Pitch-Obsidian Cinema Canvas
val ObsidianVoid = Color(0xFF05070B)
val MidnightCanvas = Color(0xFF06080D)
val DeepSlate = Color(0xFF0E131D)
val ElevatedSlate = Color(0xFF161D2B)

// Foreground Hierarchy
val TextPrimary = Color(0xFFF6F8FC)
val TextSecondary = Color(0xFFA0AEC0)
val TextMuted = Color(0xFF64748B)

// Essential Broadcast & DRM Indicators
val LiveRed = Color(0xFFE50914)
val RecordingRose = Color(0xFFF43F5E)
val DrmEmerald = Color(0xFF10B981)
val CatchUpSky = Color(0xFF38BDF8)
val RatingGold = Color(0xFFF59E0B)

data class VortixExtendedColors(
    val accent: Color,
    val accentGlow: Color,
    val canvasBackground: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val focusedBorder: Color,
    val textMuted: Color,
    val isLiquidGlass: Boolean
)

fun buildExtendedColors(accentTheme: AccentTheme, surfaceStyle: SurfaceStyle): VortixExtendedColors {
    val accent = Color(accentTheme.primaryHex)
    val glow = Color(accentTheme.glowHex)
    val isGlass = surfaceStyle == SurfaceStyle.LIQUID_GLASS
    return if (isGlass) {
        VortixExtendedColors(
            accent = accent,
            accentGlow = glow,
            canvasBackground = MidnightCanvas,
            glassSurface = Color(0xD40E1420),
            glassSurfaceElevated = Color(0xF6101726),
            glassBorder = Color(0x20FFFFFF),
            focusedBorder = Color(0xFFFFFFFF),
            textMuted = TextSecondary,
            isLiquidGlass = true
        )
    } else {
        VortixExtendedColors(
            accent = accent,
            accentGlow = glow,
            canvasBackground = ObsidianVoid,
            glassSurface = Color(0xFF0F141E),
            glassSurfaceElevated = Color(0xFF18202F),
            glassBorder = Color(0x1AFFFFFF),
            focusedBorder = Color(0xFFFFFFFF),
            textMuted = TextSecondary,
            isLiquidGlass = false
        )
    }
}
