package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserProfileEntity
import com.example.data.remote.LanPortalState
import com.example.data.remote.LanRemoteSetupServer
import com.example.i18n.tr
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PROFILE_SWATCHES = listOf(
    0xFF3B82F6L,
    0xFF10B981L,
    0xFF8B5CF6L,
    0xFFE50914L,
    0xFFF59E0BL,
    0xFF06B6D4L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSwitcherDialog(
    profiles: List<UserProfileEntity>,
    activeProfileId: Long,
    onDismiss: () -> Unit,
    onSelectProfile: (UserProfileEntity) -> Unit,
    onCreateProfile: (name: String, colorHex: Long, pin: String, isKidsMode: Boolean) -> Unit,
    onDeleteProfile: (Long) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val colors = LocalVortixColors.current
    val isKidsActive = profiles.firstOrNull { it.id == activeProfileId }?.isKidsMode == true
    var showCreateForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newColor by remember { mutableLongStateOf(PROFILE_SWATCHES[1]) }
    var newKidsMode by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("mode_profiles"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                if (!isKidsActive) {
                    VortixTvButton(
                        label = if (showCreateForm) tr("and_back") else tr("and_new"),
                        leadingIcon = if (showCreateForm) null else Icons.Default.Add,
                        compact = true,
                        onClick = { showCreateForm = !showCreateForm },
                        modifier = Modifier.testTag("profile_toggle_create_button")
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(PaddingValues(horizontal = 4.dp, vertical = 4.dp))
            ) {
                if (showCreateForm && !isKidsActive) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(tr("profile_name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PROFILE_SWATCHES.forEach { hex ->
                            val picked = newColor == hex
                            var isFocused by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isFocused) 2.dp else 0.dp,
                                        color = if (isFocused) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .clickable { newColor = hex }
                                    .testTag("profile_color_$hex")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (picked) 2.5.dp else 1.dp, if (picked) Color.White else Color.Transparent, CircleShape)
                                ) {
                                    if (picked) {
                                        Icon(Icons.Default.Check, contentDescription = tr("and_selected"), tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(tr("and_pin_optional")) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = newPin.isNotEmpty() && newPin.length != 4,
                        supportingText = if (newPin.isNotEmpty() && newPin.length != 4) {
                            { Text(tr("and_pin_hint")) }
                        } else null,
                        modifier = Modifier.fillMaxWidth().testTag("profile_pin_input")
                    )

                    var isKidsRowFocused by remember { mutableStateOf(false) }
                    val kidsRowShape = RoundedCornerShape(10.dp)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(kidsRowShape)
                            .background(if (isKidsRowFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                            .border(
                                width = if (isKidsRowFocused) 2.dp else 1.dp,
                                color = if (isKidsRowFocused) Color.White else colors.glassBorder,
                                shape = kidsRowShape
                            )
                            .onFocusChanged { isKidsRowFocused = it.isFocused }
                            .clickable { newKidsMode = !newKidsMode }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("profile_kids_switch")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.ChildCare, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                            Text(tr("and_kids_mode"), style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Switch(
                            checked = newKidsMode,
                            onCheckedChange = null
                        )
                    }

                    VortixTvButton(
                        label = tr("and_create_profile"),
                        primary = true,
                        enabled = newName.isNotBlank() && (newPin.isEmpty() || newPin.length == 4),
                        onClick = {
                            onCreateProfile(newName, newColor, newPin, newKidsMode)
                            newName = ""
                            newPin = ""
                            newKidsMode = false
                            showCreateForm = false
                        },
                        modifier = Modifier.fillMaxWidth().testTag("profile_save_button")
                    )
                } else {
                    profiles.forEach { profile ->
                        val isActive = profile.id == activeProfileId
                        VortixGlassCard(
                            onClick = { onSelectProfile(profile) },
                            selected = isActive,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("profile_item_${profile.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(profile.avatarColorHex))
                                    ) {
                                        Text(
                                            text = profile.name.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = profile.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (profile.isKidsMode) {
                                                VortixStatusBadge(tr("and_kids_badge"), CatchUpSky)
                                            }
                                            if (profile.pin.length == 4) {
                                                Icon(Icons.Default.Lock, contentDescription = tr("and_pin_protected"), tint = RatingGold, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        if (isActive) {
                                            Text(tr("and_active"), style = VortixMonoStyle, color = DrmEmerald)
                                        }
                                    }
                                }

                                if (!isKidsActive && profile.id != 1L && !isActive) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.Delete,
                                        contentDescription = tr("btn_delete_profile"),
                                        tint = colors.textMuted,
                                        onClick = { onDeleteProfile(profile.id) },
                                        size = 38.dp,
                                        modifier = Modifier.testTag("profile_delete_${profile.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(label = tr("btn_close"), compact = true, onClick = onDismiss)
        }
    )
}

@Composable
fun QrRemoteSetupDialog(
    portalState: LanPortalState,
    onDismiss: () -> Unit,
    onStopServer: () -> Unit = {}
) {
    BackHandler(onBack = onDismiss)
    val colors = LocalVortixColors.current
    val qrMatrix by produceState<Array<BooleanArray>?>(
        initialValue = null,
        key1 = portalState.portalUrl
    ) {
        value = if (portalState.portalUrl.isNotBlank()) {
            withContext(Dispatchers.Default) {
                runCatching { LanRemoteSetupServer.encodeQrMatrix(portalState.portalUrl, 37) }.getOrNull()
            }
        } else {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(max = 580.dp)
            .fillMaxWidth(0.90f),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = colors.accentGlow)
                Text(tr("and_phone_companion"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        },
        text = {
            val receivedPrefix = tr("and_received")
            val isReceivedStatus = portalState.statusText.startsWith("Received") ||
                portalState.statusText.startsWith(receivedPrefix)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qr_setup_dialog")
            ) {
                val isWide = maxWidth >= 420.dp
                if (isWide) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QrCodeBox(qrMatrix = qrMatrix, sizeDp = 184)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tr("and_phone_qr_desc"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            if (portalState.portalUrl.isNotBlank()) {
                                Text(
                                    text = "\u2066${portalState.portalUrl}\u2069",
                                    style = VortixMonoStyle.copy(fontSize = 14.sp),
                                    color = Color.White
                                )
                            }
                            if (portalState.sessionPin.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.canvasBackground)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(tr("and_pin_label"), style = VortixMonoStyle, color = colors.textMuted)
                                    Text(
                                        text = portalState.sessionPin,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 4.sp
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.testTag("qr_session_pin")
                                    )
                                }
                            }
                            Text(
                                text = portalState.statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isReceivedStatus) DrmEmerald else colors.textMuted
                            )
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        QrCodeBox(qrMatrix = qrMatrix, sizeDp = 190)
                        Text(
                            text = tr("and_phone_qr_desc"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                        if (portalState.portalUrl.isNotBlank()) {
                            Text(
                                text = "\u2066${portalState.portalUrl}\u2069",
                                style = VortixMonoStyle.copy(fontSize = 14.sp),
                                color = Color.White
                            )
                        }
                        if (portalState.sessionPin.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.canvasBackground)
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(tr("and_pin_label"), style = VortixMonoStyle, color = colors.textMuted)
                                Text(
                                    text = portalState.sessionPin,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 4.sp
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.testTag("qr_session_pin")
                                )
                            }
                        }
                        Text(
                            text = portalState.statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isReceivedStatus) DrmEmerald else colors.textMuted
                        )
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(
                label = tr("and_keep_running_close"),
                primary = true,
                compact = true,
                onClick = onDismiss,
                modifier = Modifier.testTag("qr_setup_done_button")
            )
        },
        dismissButton = {
            VortixTvButton(
                label = tr("and_stop_server"),
                compact = true,
                onClick = onStopServer,
                modifier = Modifier.testTag("qr_setup_stop_button")
            )
        }
    )
}

@Composable
internal fun QrCodeBox(qrMatrix: Array<BooleanArray>?, sizeDp: Int) {
    val colors = LocalVortixColors.current
    if (qrMatrix == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.canvasBackground.copy(alpha = 0.72f))
                .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
        ) {
            CircularProgressIndicator(
                color = colors.accentGlow,
                strokeWidth = 2.dp,
                modifier = Modifier.size(28.dp)
            )
        }
        return
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(10.dp)
    ) {
        Canvas(modifier = Modifier.size((sizeDp - 20).dp)) {
            val rows = qrMatrix.size
            val cols = qrMatrix.firstOrNull()?.size ?: rows
            if (rows > 0 && cols > 0) {
                val cellW = size.width / cols
                val cellH = size.height / rows
                for (y in 0 until rows) {
                    for (x in 0 until cols) {
                        if (qrMatrix[y][x]) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.5f, cellH + 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
