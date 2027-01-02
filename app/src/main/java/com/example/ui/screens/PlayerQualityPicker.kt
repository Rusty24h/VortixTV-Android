package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.data.model.StreamItemEntity
import com.example.i18n.tr
import com.example.player.VideoQualityOption
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixPillChip
import com.example.ui.theme.LocalVortixColors

@Composable
internal fun BoxScope.PlayerQualityPicker(
    visible: Boolean,
    overlayAlpha: Float,
    activeCandidate: StreamItemEntity,
    resolution: String,
    videoQualities: List<VideoQualityOption>,
    isAutoQuality: Boolean,
    qualityPanelFocusRequester: FocusRequester,
    onAuto: () -> Unit,
    onSelect: (VideoQualityOption) -> Unit
) {
    val colors = LocalVortixColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .safeDrawingPadding()
            .padding(top = 74.dp, bottom = 74.dp, end = 16.dp)
    ) {
        PlayerOverlayGlassPanel(
            overlayAlpha = overlayAlpha,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth(0.88f)
                .testTag("video_quality_panel")
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.HighQuality, contentDescription = null, tint = colors.accentGlow, modifier = Modifier.size(20.dp))
                            Text(tr("and_video_quality"), style = MaterialTheme.typography.titleLarge, color = Color.White)
                        }
                        VortixDrmBadge(activeCandidate.drmScheme)
                    }
                }
                item {
                    val liveDetail = if (resolution != "—") {
                        "${tr("and_auto_adaptive")} • ${resolution}"
                    } else {
                        tr("and_auto_adaptive")
                    }
                    VortixPillChip(
                        label = liveDetail,
                        selected = isAutoQuality,
                        compact = true,
                        onClick = onAuto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(qualityPanelFocusRequester)
                            .testTag("quality_picker_auto")
                    )
                }
                items(videoQualities, key = { "qp_${it.id}" }) { q ->
                    VortixPillChip(
                        label = q.label,
                        selected = !isAutoQuality && q.isSelected,
                        compact = true,
                        onClick = { onSelect(q) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quality_picker_${q.shortLabel}")
                    )
                }
            }
        }
    }
}
