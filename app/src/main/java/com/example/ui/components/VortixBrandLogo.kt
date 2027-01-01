package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalVortixColors

// Neutral graphite tile so the in-app mark sits calmly on every surface theme
private val BrandTileFill = Color(0xFF151A24)
private val BrandTileBorder = Color(0x1FFFFFFF)

/**
 * In-app VortixTV brand mark: neutral graphite tile with the curved-TV glyph
 * tinted in the active accent color, so it always matches the chosen theme.
 * (The launcher icon and Android TV banner keep the full-color brand gradient.)
 */
@Composable
fun VortixBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val accent = LocalVortixColors.current.accent
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(BrandTileFill)
            .border(1.dp, BrandTileBorder, shape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_vortix_mark),
            contentDescription = "VortixTV",
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(accent),
            modifier = Modifier.size(size * 0.70f)
        )
    }
}

/**
 * Horizontal VortixTV wordmark lockup: [Mark] VORTIX TV
 * "TV" is set in the accent color as plain text — no pill, no extra fill.
 */
@Composable
fun VortixWordmark(
    modifier: Modifier = Modifier,
    markSize: Dp = 28.dp
) {
    val accent = LocalVortixColors.current.accent
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        VortixBrandMark(size = markSize)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((markSize.value * 0.18f).dp)
        ) {
            Text(
                text = "VORTIX",
                color = Color(0xFFF1F5F9),
                fontSize = (markSize.value * 0.60f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (markSize.value * 0.06f).sp
            )
            Text(
                text = "TV",
                color = accent,
                fontSize = (markSize.value * 0.60f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (markSize.value * 0.06f).sp
            )
        }
    }
}
