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
    val isLiquidGlass: Boolean,
    val glassPanel: Color = glassSurface,
    val lowRamMode: Boolean = false
)

fun buildExtendedColors(
    accentTheme: AccentTheme,
    surfaceStyle: SurfaceStyle,
    focusHighlightColorHex: Long = 0xFFFFFFFFL,
    overlayTransparency: Float = 0.85f,
    lowRamMode: Boolean = false
): VortixExtendedColors {
    val accent = Color(accentTheme.primaryHex)
    val glow = Color(accentTheme.glowHex)
    val alpha = overlayTransparency.coerceIn(0.45f, 0.98f)
    val focusColor = if (focusHighlightColorHex == 0L) accent else Color(focusHighlightColorHex)

    return when (surfaceStyle) {
        SurfaceStyle.LIQUID_GLASS -> {
            val surfaceColor = Color(0xFF0E131D).copy(alpha = (alpha * 0.96f).coerceIn(0.48f, 0.98f))
            val elevatedColor = Color(0xFF151C2B).copy(alpha = (alpha + 0.09f).coerceIn(0.56f, 0.99f))
            val panelColor = Color(0xFF0C1019).copy(alpha = (alpha * 0.96f).coerceIn(0.48f, 0.98f))
            VortixExtendedColors(
                accent = accent,
                accentGlow = glow,
                canvasBackground = Color(0xFF07090E),
                glassSurface = surfaceColor,
                glassSurfaceElevated = elevatedColor,
                glassBorder = Color(0x18FFFFFF),
                focusedBorder = focusColor,
                textMuted = TextSecondary,
                isLiquidGlass = !lowRamMode,
                glassPanel = panelColor,
                lowRamMode = lowRamMode
            )
        }
        SurfaceStyle.CLASSIC_DARK -> {
            val surfaceColor = Color(0xFF0F131B).copy(alpha = (alpha + 0.08f).coerceIn(0.52f, 0.99f))
            val elevatedColor = Color(0xFF171D29).copy(alpha = (alpha + 0.13f).coerceIn(0.60f, 1.0f))
            val panelColor = Color(0xFF0B0E14).copy(alpha = (alpha + 0.06f).coerceIn(0.50f, 0.99f))
            VortixExtendedColors(
                accent = accent,
                accentGlow = glow,
                canvasBackground = ObsidianVoid,
                glassSurface = surfaceColor,
                glassSurfaceElevated = elevatedColor,
                glassBorder = Color(0x16FFFFFF),
                focusedBorder = focusColor,
                textMuted = TextSecondary,
                isLiquidGlass = false,
                glassPanel = panelColor,
                lowRamMode = lowRamMode
            )
        }
        SurfaceStyle.BLACK_OLED -> {
            VortixExtendedColors(
                accent = accent,
                accentGlow = glow,
                canvasBackground = Color.Black,
                glassSurface = Color(0xFF0A0A0D),
                glassSurfaceElevated = Color(0xFF141418),
                glassBorder = Color(0x1CFFFFFF),
                focusedBorder = focusColor,
                textMuted = TextSecondary,
                isLiquidGlass = false,
                glassPanel = Color(0xFF070709),
                lowRamMode = lowRamMode
            )
        }
    }
}

fun vortixColorsFor(
    accent: AccentTheme,
    surfaceStyle: SurfaceStyle,
    focusHighlightColorHex: Long = 0xFFFFFFFFL,
    overlayTransparency: Float = 0.85f,
    lowRamMode: Boolean = false
): VortixExtendedColors = buildExtendedColors(
    accentTheme = accent,
    surfaceStyle = surfaceStyle,
    focusHighlightColorHex = focusHighlightColorHex,
    overlayTransparency = overlayTransparency,
    lowRamMode = lowRamMode
)
