package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.VortixSettings
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassPanel
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.PlaybackSession
import kotlinx.coroutines.delay

@Composable
internal fun BoxScope.PlayerStatusOverlays(
    session: PlaybackSession,
    settings: VortixSettings,
    effectiveInPip: Boolean,
    overlayAlpha: Float,
    isScreenLocked: Boolean,
    showUnlockPill: Boolean,
    showControls: Boolean,
    firstFrameRecorded: Boolean,
    isBuffering: Boolean,
    hasError: Boolean,
    sleepRemainingSec: Int,
    typedChannelDigits: String,
    quickToast: String?,
    failoverNotice: String?,
    pendingZapIndex: Int,
    onUnlock: () -> Unit
) {
    val colors = LocalVortixColors.current
    // Unlock Pill when Phone Touch Lock is active
    if (!effectiveInPip && isScreenLocked && showUnlockPill) {
        VortixTvButton(
            label = tr("and_unlock_screen"),
            leadingIcon = Icons.Default.LockOpen,
            primary = true,
            compact = true,
            onClick = onUnlock,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 28.dp)
                .testTag("player_unlock_button")
        )
    }

    if (isBuffering && !hasError) {
        // The preview already acknowledges a zap. Avoid scheduling a spinner
        // animation over the first few frames of a short channel switch.
        var showSpinner by remember(session.requestedAtMs) {
            mutableStateOf(!session.channelChange || firstFrameRecorded)
        }
        if (!showSpinner) LaunchedEffect(session.requestedAtMs) {
            delay(350L)
            showSpinner = true
        }
        if (showSpinner) CircularProgressIndicator(
            color = colors.accentGlow,
            modifier = Modifier.align(Alignment.Center)
        )
    }

    // Subtle Sleep Timer Countdown Pill when OSD is hidden and <= 5 minutes remain
    if (!effectiveInPip && !isScreenLocked && !showControls && sleepRemainingSec in 1..300) {
        SleepTimerCountdownPill(
            remainingSec = sleepRemainingSec,
            subtle = true,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(
                    top = if (typedChannelDigits.isNotEmpty()) 84.dp else 18.dp,
                    end = 18.dp
                )
        )
    }

    // Numeric Direct Channel Entry OSD Badge
    if (typedChannelDigits.isNotEmpty()) {
        VortixGlassPanel(
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(top = 24.dp, end = 24.dp)
                .testTag("player_numeric_entry_pill")
        ) {
            Text(
                text = "CH $typedChannelDigits",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.accentGlow
            )
        }
    }

    // Quick OSD feedback pill (Seek ±10s / Aspect Mode / Speed / Sleep)
    if (quickToast != null && !hasError) {
        VortixGlassPanel(
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            modifier = Modifier
                .align(Alignment.Center)
                .testTag("player_quick_toast")
        ) {
            Text(
                text = quickToast,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }

    // Automatic Failover / Reconnect Status Pill
    if (failoverNotice != null) {
        VortixGlassPanel(
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = if (showControls) 76.dp else 18.dp)
                .testTag("player_failover_pill")
        ) {
            Text(failoverNotice, style = VortixMonoStyle, color = colors.accentGlow)
        }
    }

    // Instant Channel-Surfing Preview Pill
    if (pendingZapIndex in session.channelList.indices) {
        val previewCh = session.channelList[pendingZapIndex]
        val cleanedPreviewTitle = remember(
            previewCh.title,
            settings.channelNameEditorEnabled,
            settings.channelPrefixesToRemove,
            settings.channelSuffixesToRemove
        ) {
            ChannelNameCleaner.clean(previewCh.title, settings)
        }
        PlayerOverlayGlassPanel(
            overlayAlpha = overlayAlpha,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("#${previewCh.channelNumber}", style = VortixMonoStyle, color = colors.accentGlow)
                Text(cleanedPreviewTitle, style = MaterialTheme.typography.titleMedium)
                VortixDrmBadge(previewCh.drmScheme)
            }
        }
    }
}
