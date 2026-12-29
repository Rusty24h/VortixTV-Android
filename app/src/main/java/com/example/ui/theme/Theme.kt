package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentTheme
import com.example.data.model.SurfaceStyle

val LocalVortixColors = staticCompositionLocalOf {
    buildExtendedColors(AccentTheme.CLASSIC_BLUE, SurfaceStyle.LIQUID_GLASS)
}

val VortixShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VortixTVTheme(
    accentTheme: AccentTheme = AccentTheme.CLASSIC_BLUE,
    surfaceStyle: SurfaceStyle = SurfaceStyle.LIQUID_GLASS,
    content: @Composable () -> Unit
) {
    val extended = buildExtendedColors(accentTheme, surfaceStyle)

    val colorScheme = darkColorScheme(
        primary = extended.accent,
        onPrimary = Color.White,
        primaryContainer = extended.accent.copy(alpha = 0.22f),
        onPrimaryContainer = Color.White,
        secondary = extended.accentGlow,
        onSecondary = ObsidianVoid,
        secondaryContainer = extended.glassSurfaceElevated,
        onSecondaryContainer = Color.White,
        tertiary = CatchUpSky,
        onTertiary = ObsidianVoid,
        background = extended.canvasBackground,
        onBackground = Color.White,
        surface = extended.glassSurface,
        onSurface = Color.White,
        surfaceVariant = extended.glassSurfaceElevated,
        onSurfaceVariant = TextSecondary,
        outline = extended.glassBorder,
        outlineVariant = Color(0x28FFFFFF),
        error = LiveRed,
        onError = Color.White
    )

    CompositionLocalProvider(
        LocalVortixColors provides extended,
        LocalContentColor provides Color.White
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VortixShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                content()
            }
        }
    }
}
