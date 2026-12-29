package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.UserProfileEntity
import com.example.data.remote.LanPortalState
import com.example.data.remote.LanRemoteSetupServer
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixStatusBadge
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle

private val PROFILE_SWATCHES = listOf(
    0xFF3B82F6L,
    0xFF10B981L,
    0xFF8B5CF6L,
    0xFFE50914L,
    0xFFF59E0BL,
    0xFF06B6D4L
)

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
                Text("Profiles", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                VortixTvButton(
                    label = if (showCreateForm) "Back" else "New",
                    leadingIcon = if (showCreateForm) null else Icons.Default.Add,
                    compact = true,
                    onClick = { showCreateForm = !showCreateForm },
                    modifier = Modifier.testTag("profile_toggle_create_button")
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (showCreateForm) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("4-Digit PIN (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_pin_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.ChildCare, contentDescription = null, tint = CatchUpSky, modifier = Modifier.size(20.dp))
                            Text("Kids Mode", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        }
                        Switch(
                            checked = newKidsMode,
                            onCheckedChange = { newKidsMode = it },
                            modifier = Modifier.testTag("profile_kids_switch")
                        )
                    }

                    VortixTvButton(
                        label = "Create Profile",
                        primary = true,
                        enabled = newName.isNotBlank(),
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
                                                VortixStatusBadge("KIDS", CatchUpSky)
                                            }
                                            if (profile.pin.length == 4) {
                                                Icon(Icons.Default.Lock, contentDescription = "PIN protected", tint = RatingGold, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        if (isActive) {
                                            Text("Active", style = VortixMonoStyle, color = DrmEmerald)
                                        }
                                    }
                                }

                                if (profile.id != 1L && !isActive) {
                                    VortixTvIconButton(
                                        icon = Icons.Default.Delete,
                                        contentDescription = "Delete profile",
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
            VortixTvButton(label = "Close", compact = true, onClick = onDismiss)
        }
    )
}

@Composable
fun QrRemoteSetupDialog(
    portalState: LanPortalState,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val colors = LocalVortixColors.current
    val qrMatrix = remember(portalState.portalUrl) {
        if (portalState.portalUrl.isNotBlank()) {
            runCatching { LanRemoteSetupServer.encodeQrMatrix(portalState.portalUrl, 37) }.getOrNull()
        } else {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.90f)
            .widthIn(max = 580.dp),
        containerColor = colors.glassSurfaceElevated,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = colors.accentGlow)
                Text("Phone Companion", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        },
        text = {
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
                                text = "Scan with your phone on the same Wi-Fi to add playlists, control your TV with a remote & search keyboard, or download/restore backups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                            if (portalState.portalUrl.isNotBlank()) {
                                Text(
                                    text = portalState.portalUrl,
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
                                    Text("PIN", style = VortixMonoStyle, color = colors.textMuted)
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
                                color = if (portalState.statusText.startsWith("Received")) DrmEmerald else colors.textMuted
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
                        if (portalState.portalUrl.isNotBlank()) {
                            Text(
                                text = portalState.portalUrl,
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
                                Text("PIN", style = VortixMonoStyle, color = colors.textMuted)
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
                            color = if (portalState.statusText.startsWith("Received")) DrmEmerald else colors.textMuted
                        )
                    }
                }
            }
        },
        confirmButton = {
            VortixTvButton(
                label = "Done",
                primary = true,
                compact = true,
                onClick = onDismiss,
                modifier = Modifier.testTag("qr_setup_done_button")
            )
        }
    )
}

@Composable
internal fun QrCodeBox(qrMatrix: Array<BooleanArray>?, sizeDp: Int) {
    if (qrMatrix == null) return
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
