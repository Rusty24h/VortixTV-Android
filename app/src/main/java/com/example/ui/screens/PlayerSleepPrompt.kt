package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.RatingGold

@Composable
internal fun BoxScope.PlayerSleepPrompt(
    visible: Boolean,
    isCompactPhonePlayer: Boolean,
    showControls: Boolean,
    sleepRemainingSec: Int,
    sleepStayAwakeFocusRequester: FocusRequester,
    onExtend: () -> Unit,
    onCancel: () -> Unit,
    onStop: () -> Unit
) {
    if (visible) {
        val stayAwakeShape = RoundedCornerShape(16.dp)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .safeDrawingPadding()
                .padding(
                    start = if (isCompactPhonePlayer) 12.dp else 24.dp,
                    end = if (isCompactPhonePlayer) 12.dp else 24.dp,
                    bottom = if (showControls) 136.dp else 44.dp
                )
                .widthIn(max = 420.dp)
                .then(if (isCompactPhonePlayer) Modifier.fillMaxWidth(0.94f) else Modifier)
                .clip(stayAwakeShape)
                .background(Color(0xEE0B0E14))
                .border(BorderStroke(1.dp, RatingGold.copy(alpha = 0.55f)), stayAwakeShape)
                .padding(16.dp)
                .semantics {
                    contentDescription = "Sleep Timer, stopping playback in $sleepRemainingSec seconds"
                }
                .testTag("player_sleep_stay_awake_prompt")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = null,
                        tint = RatingGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Sleep Timer • Stopping in ${sleepRemainingSec}s",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LinearProgressIndicator(
                    progress = { (sleepRemainingSec / 60f).coerceIn(0f, 1f) },
                    color = RatingGold,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VortixTvButton(
                        label = "+15 min",
                        primary = true,
                        compact = true,
                        onClick = onExtend,
                        modifier = Modifier
                            .focusRequester(sleepStayAwakeFocusRequester)
                            .testTag("sleep_stay_awake_extend_button")
                    )
                    VortixTvButton(
                        label = "Cancel Timer",
                        compact = true,
                        onClick = onCancel,
                        modifier = Modifier.testTag("sleep_stay_awake_cancel_button")
                    )
                    VortixTvButton(
                        label = "Stop Now",
                        compact = true,
                        onClick = onStop,
                        modifier = Modifier.testTag("sleep_stay_awake_stop_button")
                    )
                }
            }
        }
    }
}
