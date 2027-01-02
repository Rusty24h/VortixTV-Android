package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.StreamTelemetry
import com.example.i18n.tr
import com.example.ui.components.VortixStatusBadge
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale

@Composable
internal fun BoxScope.PlayerTelemetryPanel(
    visible: Boolean,
    showControls: Boolean,
    overlayAlpha: Float,
    telemetry: StreamTelemetry,
    candidateIndex: Int,
    candidateCount: Int
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.TopEnd)
            .safeDrawingPadding()
            .padding(top = if (showControls) 76.dp else 16.dp, end = 16.dp)
    ) {
        PlayerOverlayGlassPanel(
            overlayAlpha = overlayAlpha,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.width(280.dp).testTag("telemetry_hud_panel")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("and_telemetry").uppercase(), style = VortixMonoStyle.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    val healthDisplay = when (telemetry.healthLabel) {
                        "Excellent" -> tr("and_telemetry_excellent")
                        "Good" -> tr("and_telemetry_good")
                        else -> telemetry.healthLabel
                    }
                    VortixStatusBadge(
                        text = healthDisplay.uppercase(),
                        tint = if (telemetry.healthLabel == "Excellent" || telemetry.healthLabel == "Good") DrmEmerald else RatingGold
                    )
                }
                TelemetryRow(tr("and_telemetry_video"), "${telemetry.resolution} • ${telemetry.fps}")
                TelemetryRow(tr("and_telemetry_codec"), "${telemetry.videoCodec} (${telemetry.hdrMode})")
                TelemetryRow(tr("and_telemetry_audio"), "${telemetry.audioCodec} (${telemetry.audioChannels})")
                TelemetryRow(tr("and_telemetry_bitrate"), if (telemetry.videoBitrateKbps > 0) "${telemetry.videoBitrateKbps} kbps" else tr("and_telemetry_adaptive"))
                TelemetryRow(tr("and_telemetry_buffer"), String.format(Locale.US, "%.1fs (Drop %d)", telemetry.bufferSeconds, telemetry.droppedFrames))
                if (candidateCount > 1) {
                    TelemetryRow(tr("and_telemetry_source"), "${candidateIndex + 1} / ${candidateCount}")
                }
            }
        }
    }
}
