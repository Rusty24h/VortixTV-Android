package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PreferencesRepository
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.CategoryEntity
import com.example.data.model.CustomGroupEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.ExternalPlayerMode
import com.example.data.model.LiveSortMode
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.RemoteKeyBindings
import com.example.data.model.StartupBehavior
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.StreamOutputFormat
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleEncoding
import com.example.data.model.SubtitleFontFamily
import com.example.data.model.SubtitlePosition
import com.example.data.model.SurfaceStyle
import com.example.data.model.TvGuideActionTarget
import com.example.data.model.TvGuideButtonKey
import com.example.data.model.TvGuideKeyBindings
import com.example.data.model.UserAgentPreset
import com.example.data.model.UserProfileEntity
import com.example.data.model.VortixSettings
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.AppUpdateState
import com.example.data.remote.LanRemoteSetupServer
import com.example.data.remote.SpeedDiagnosticReport
import com.example.data.remote.TraktDeviceCode
import com.example.data.remote.UpdateStage
import com.example.data.util.ChannelNameCleaner
import com.example.data.util.QrBitmapDecoder
import com.example.data.util.QuickCleanPrefixUtil
import com.example.i18n.VortixI18n
import com.example.i18n.VortixI18nState
import com.example.i18n.localizedDescription
import com.example.i18n.localizedLabel
import com.example.i18n.localizedName
import com.example.i18n.tr
import com.example.player.DeviceDrmCapabilities
import com.example.player.VideoAspectMode
import com.example.player.VortixPlayerFactory
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.components.VortixTvStepperRow
import com.example.ui.components.VortixWordmark
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold
import com.example.ui.theme.VortixMonoStyle
import com.example.ui.viewmodel.VortixDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Swiss-modernist matte surface palette tokens
private val SettingsSurfaceBase = Color(0xFF0D111A)
private val SettingsInputBg = Color(0xFF080B12)
private val SettingsHairlineBorder = Color(0x16FFFFFF)
private val SettingsRowDividerColor = Color(0x0FFFFFFF)
private val SettingsEyebrowColor = Color(0xFF94A3B8)
private val SettingsChevronColor = Color(0xFF64748B)
private val ErrorRedBright = Color(0xFFFF5252)

private enum class PinVerifyAction { CHANGE_PIN, DISABLE_LOCK }

private fun settingsFocusedFg(highlight: Color): Color =
    if (highlight.luminance() > 0.32f) Color.Black else Color.White

private fun maskSecretKey(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "Not configured"
    if (trimmed.length <= 6) return "••••••"
    if (trimmed.length <= 10) return "${trimmed.take(2)}••••${trimmed.takeLast(2)}"
    return "${trimmed.take(6)}••••${trimmed.takeLast(3)}"
}

private fun <T> List<T>.nextCycled(current: T): T {
    if (isEmpty()) return current
    val idx = indexOf(current)
    return if (idx < 0) first() else this[(idx + 1) % size]
}

internal fun resolveSidebarDestinations(csv: String): List<VortixDestination> {
    val all = VortixDestination.entries
    if (csv.isBlank()) return all
    val parsed = csv.split(',')
        .mapNotNull { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) null else runCatching { VortixDestination.valueOf(trimmed) }.getOrNull()
        }
        .distinct()
    val remaining = all.filterNot { it in parsed }
    return parsed + remaining
}

private fun formatSafTreeUriDisplay(uriString: String): String {
    if (uriString.isBlank()) return "Internal App Storage"
    return runCatching {
        val uri = Uri.parse(uriString)
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: uri.lastPathSegment
            ?: uriString
        val decoded = Uri.decode(docId)
        when {
            decoded.startsWith("primary:", ignoreCase = true) ->
                "Internal Storage / ${decoded.substringAfter(':').ifBlank { "Root" }}"
            decoded.contains(':') -> {
                val vol = decoded.substringBefore(':')
                val rel = decoded.substringAfter(':').ifBlank { "Root" }
                "$vol / $rel"
            }
            else -> decoded
        }
    }.getOrDefault(uriString)
}

private fun VortixDestination.settingsIcon(): ImageVector = when (this) {
    VortixDestination.HOME -> Icons.Default.Home
    VortixDestination.SEARCH -> Icons.Default.Search
    VortixDestination.LIVE_EPG -> Icons.Default.LiveTv
    VortixDestination.MULTIVIEW -> Icons.Default.GridView
    VortixDestination.MOVIES -> Icons.Default.Movie
    VortixDestination.SERIES -> Icons.Default.Tv
    VortixDestination.DVR_CATCHUP -> Icons.Default.FiberManualRecord
    VortixDestination.RADIO -> Icons.Default.Radio
    VortixDestination.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun VortixDestination.settingsLabel(): String = when (this) {
    VortixDestination.HOME -> tr("mode_home")
    VortixDestination.SEARCH -> tr("mode_search")
    VortixDestination.LIVE_EPG -> tr("mode_live")
    VortixDestination.MULTIVIEW -> tr("qa_multiview")
    VortixDestination.MOVIES -> tr("mode_vod")
    VortixDestination.SERIES -> tr("mode_series")
    VortixDestination.DVR_CATCHUP -> tr("and_nav_dvr_short")
    VortixDestination.RADIO -> tr("and_nav_radio")
    VortixDestination.SETTINGS -> tr("mode_settings")
}

private enum class SettingsSection(val labelKey: String, val icon: ImageVector) {
    SOURCES("and_set_playlists_profiles", Icons.Default.Person),
    STARTUP("and_set_startup_sync", Icons.Default.PowerSettingsNew),
    APPEARANCE("and_set_appearance_ui", Icons.Default.Palette),
    LANGUAGE("settings_cat_language", Icons.Default.Language),
    PLAYBACK("and_set_playback_drm", Icons.Default.Security),
    EPG("and_set_tv_guide_epg", Icons.Default.LiveTv),
    REMOTE("and_set_remote_osd", Icons.Default.Gamepad),
    SUBTITLES("settings_cat_subtitles", Icons.Default.ClosedCaption),
    PARENTAL("and_set_parental_groups", Icons.Default.Lock),
    BACKUP("and_set_backup_restore", Icons.Default.Storage),
    UPDATES("and_set_updates", Icons.Default.SystemUpdate),
    ABOUT("settings_cat_about", Icons.Default.Info)
}

@Composable
private fun SettingsSection.subtitleText(): String = when (this) {
    SettingsSection.SOURCES -> "Profiles, IPTV playlists, Trakt sync, and TMDB artwork metadata"
    SettingsSection.STARTUP -> "Launch screen destination, TV boot behavior, and background sync"
    SettingsSection.APPEARANCE -> "Theme surfaces, typography, TV guide layout, and sidebar navigation"
    SettingsSection.LANGUAGE -> tr("lang_section_desc")
    SettingsSection.PLAYBACK -> "Hardware decoding, buffers, audio tracks, and DVR recordings"
    SettingsSection.EPG -> "Program guide refresh intervals, external XMLTV sources, and history"
    SettingsSection.REMOTE -> "Channel zap timing, OSD overlays, and hardware remote remapping"
    SettingsSection.SUBTITLES -> "Default subtitle tracks, character encoding, typography, and sync"
    SettingsSection.PARENTAL -> "PIN locks, custom channel groups, hidden channels, and group visibility"
    SettingsSection.BACKUP -> "On-device storage, JSON backups, and WebDAV cross-device sync"
    SettingsSection.UPDATES -> "Installed version, GitHub Releases channel, and automatic checks"
    SettingsSection.ABOUT -> "App identity, community links, and media engine architecture"
}

private val TRACK_LANGUAGE_OPTIONS = listOf(
    "" to "Auto / Off",
    "en" to "English",
    "ar" to "Arabic",
    "fr" to "French",
    "es" to "Spanish",
    "de" to "German",
    "tr" to "Turkish",
    "hi" to "Hindi",
    "pt" to "Portuguese",
    "it" to "Italian"
)

// ============================================================================
// Reusable Swiss-Modernist Settings Primitives
// ============================================================================

@Composable
private fun SettingsGroupHeader(
    title: String,
    subtitle: String? = null,
    isFirst: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = if (isFirst) 4.dp else 20.dp,
                bottom = 8.dp,
                start = 2.dp,
                end = 2.dp
            )
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f).padding(end = if (trailing != null) 12.dp else 0.dp)
        ) {
            Text(
                text = title.uppercase(Locale.US),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                ),
                color = SettingsEyebrowColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = SettingsChevronColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun SettingsSurfaceGroup(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalVortixColors.current
    val shape = RoundedCornerShape(14.dp)
    val surfaceAlpha = colors.glassPanel.alpha.coerceAtLeast(0.86f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SettingsSurfaceBase.copy(alpha = surfaceAlpha))
            .border(1.dp, SettingsHairlineBorder, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
private fun SettingsRowDivider(insetHorizontal: Boolean = true) {
    HorizontalDivider(
        thickness = 1.dp,
        color = SettingsRowDividerColor,
        modifier = if (insetHorizontal) Modifier.padding(horizontal = 16.dp) else Modifier
    )
}

@Composable
private fun SettingsStatusPill(
    text: String,
    tint: Color,
    showDot: Boolean = true,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.13f))
            .border(1.dp, tint.copy(alpha = 0.28f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = RoundedCornerShape(10.dp)
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(rowShape)
            .background(if (isFocused) colors.focusedBorder.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                width = if (isFocused) 1.5.dp else 0.dp,
                color = if (isFocused) colors.focusedBorder else Color.Transparent,
                shape = rowShape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = SettingsEyebrowColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = Color(0xFFCBD5E1),
                uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.20f)
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String = "",
    value: String = "",
    valueAccent: Boolean = false,
    leadingIcon: ImageVector? = null,
    showChevron: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val rowShape = RoundedCornerShape(10.dp)
    val interactiveMod = if (onClick != null) {
        Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(rowShape)
            .background(if (isFocused) colors.focusedBorder.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                width = if (isFocused) 1.5.dp else 0.dp,
                color = if (isFocused) colors.focusedBorder else Color.Transparent,
                shape = rowShape
            )
            .then(interactiveMod)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .let { if (testTag.isNotBlank()) it.testTag(testTag) else it }
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (isFocused) Color.White else SettingsEyebrowColor,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = SettingsEyebrowColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (value.isNotBlank()) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (valueAccent) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (valueAccent) colors.accentGlow else SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (valueAccent) colors.accent.copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (showChevron && onClick != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (isFocused) Color.White else SettingsChevronColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
    countBadge: String? = null
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val focusedFg = settingsFocusedFg(colors.focusedBorder)
    val bg = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.045f)
    }
    val border = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val textColor = when {
        isFocused -> focusedFg
        selected -> Color.White
        else -> Color(0xFFCBD5E1)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 34.dp)
            .clip(shape)
            .background(bg)
            .border(if (isFocused) 1.5.dp else 1.dp, border, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        if (leadingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(leadingDotColor)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!countBadge.isNullOrBlank()) {
            Text(
                text = countBadge,
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = when {
                    isFocused -> focusedFg.copy(alpha = 0.75f)
                    selected -> colors.accentGlow
                    else -> SettingsEyebrowColor
                }
            )
        }
    }
}

/**
 * TV-native click-to-cycle dropdown pill button:
 * Every click / D-Pad OK press instantly cycles to the next option with zero popup focus traps.
 */
@Composable
private fun SettingsCyclePill(
    label: String,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val overlayBg = if (isFocused) {
        colors.focusedBorder.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.04f)
    }
    val borderColor = if (isFocused) colors.focusedBorder else Color.White.copy(alpha = 0.14f)
    val borderWidth = if (isFocused) 2.dp else 1.dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(shape)
            .background(Color(0xFF0D111A))
            .background(overlayBg)
            .border(borderWidth, borderColor, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp)
            .let { if (!testTag.isNullOrBlank()) it.testTag(testTag) else it }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Rounded.UnfoldMore,
            contentDescription = "Cycle option",
            tint = if (isFocused) Color.White else SettingsEyebrowColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun SettingsColorDot(
    color: Color,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    dotSize: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val showHalo = selected || isFocused
    val haloColor = if (isFocused) colors.focusedBorder else Color.White
    val outerSize = dotSize + 9.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .then(
                if (showHalo) {
                    Modifier.border(2.5.dp, haloColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(4.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(color)
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.24f),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun SettingsInlineControlRow(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    breakpoint: Dp = 440.dp,
    controls: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        val isWide = maxWidth >= breakpoint
        if (isWide) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 16.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = SettingsEyebrowColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                controls()
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp
                            ),
                            color = SettingsEyebrowColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                controls()
            }
        }
    }
}

@Composable
private fun VisualThemePreviewCard(
    style: SurfaceStyle,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    var isFocused by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(12.dp)
    val previewShape = RoundedCornerShape(10.dp)

    val cardBg = when {
        isFocused -> colors.focusedBorder.copy(alpha = 0.10f)
        selected -> colors.accent.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.025f)
    }
    val cardBorderColor = when {
        isFocused -> colors.focusedBorder
        selected -> colors.accent
        else -> Color.White.copy(alpha = 0.12f)
    }
    val cardBorderWidth = when {
        isFocused -> 2.dp
        selected -> 1.8.dp
        else -> 1.dp
    }

    val previewBg = when (style) {
        SurfaceStyle.LIQUID_GLASS -> Color(0xFF111C2D)
        SurfaceStyle.CLASSIC_DARK -> Color(0xFF0E131D)
        SurfaceStyle.BLACK_OLED -> Color(0xFF000000)
    }
    val sidebarBg = when (style) {
        SurfaceStyle.LIQUID_GLASS -> Color(0xFF0A1220)
        SurfaceStyle.CLASSIC_DARK -> Color(0xFF090C12)
        SurfaceStyle.BLACK_OLED -> Color(0xFF08080A)
    }
    val mainPanelBg = when (style) {
        SurfaceStyle.LIQUID_GLASS -> Color(0xFF152236)
        SurfaceStyle.CLASSIC_DARK -> Color(0xFF141A26)
        SurfaceStyle.BLACK_OLED -> Color(0xFF121216)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .clip(cardShape)
            .background(Color(0xFF0A0E17))
            .background(cardBg)
            .border(cardBorderWidth, cardBorderColor, cardShape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(10.dp)
            .testTag("surface_${style.name}")
    ) {
        // Mini App Wireframe Preview Box (height = 78dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(previewShape)
                .background(previewBg)
                .then(
                    if (style == SurfaceStyle.LIQUID_GLASS) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    colors.accentGlow.copy(alpha = 0.10f)
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .border(1.dp, Color.White.copy(alpha = 0.10f), previewShape)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Mini left sidebar
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(34.dp)
                        .fillMaxHeight()
                        .background(sidebarBg)
                        .padding(horizontal = 6.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.accentGlow)
                        )
                        Box(
                            modifier = Modifier
                                .height(3.5.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.50f))
                        )
                    }
                    repeat(3) { barIdx ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (barIdx == 1) 0.72f else 0.90f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = if (barIdx == 0) 0.20f else 0.12f))
                        )
                    }
                }

                // Hairline divider between mini sidebar and main panel
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.07f))
                )

                // Mini main content panel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(7.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(mainPanelBg)
                            .border(
                                width = 0.8.dp,
                                color = Color.White.copy(alpha = if (style == SurfaceStyle.LIQUID_GLASS) 0.12f else 0.07f),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.34f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.46f)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color.White.copy(alpha = 0.15f))
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Active accent pill CTA
                            Box(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(colors.accent)
                            )
                            // Secondary muted pill
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                            )
                        }
                    }
                }
            }
        }

        // Bottom Label + Selection Checkmark Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = SettingsEyebrowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> SettingsChoiceRow(
    title: String,
    subtitle: String = "",
    options: List<T>,
    selected: T,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isSelectedPredicate: ((T, T) -> Boolean)? = null,
    tagOf: ((T) -> String)? = null,
    trailingHeader: (@Composable () -> Unit)? = null
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = SettingsEyebrowColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingHeader != null) {
                Spacer(Modifier.width(12.dp))
                trailingHeader()
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEach { option ->
                val isSelected = isSelectedPredicate?.invoke(option, selected) ?: (option == selected)
                val tag = tagOf?.invoke(option)
                SettingsSegmentChip(
                    label = labelOf(option),
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    modifier = if (!tag.isNullOrBlank()) Modifier.testTag(tag) else Modifier
                )
            }
        }
    }
}

@Composable
private fun SettingsStepperRow(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    onSliderChange: (Float) -> Unit,
    sliderTestTag: String = ""
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        VortixTvStepperRow(
            label = label,
            valueText = valueText,
            onDecrement = onDecrement,
            onIncrement = onIncrement,
            sliderValue = sliderValue,
            sliderRange = sliderRange,
            onSliderChange = onSliderChange,
            sliderTestTag = sliderTestTag
        )
    }
}

@Composable
private fun SettingsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    leadingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.sp
            )
        },
        placeholder = if (placeholder.isNotBlank()) {
            {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.5.sp
                )
            }
        } else null,
        leadingIcon = leadingIcon,
        singleLine = true,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(10.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, color = Color.White),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = Color(0x22FFFFFF),
            focusedContainerColor = SettingsInputBg,
            unfocusedContainerColor = SettingsInputBg,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = colors.accentGlow,
            unfocusedLabelColor = SettingsEyebrowColor,
            focusedPlaceholderColor = SettingsChevronColor,
            unfocusedPlaceholderColor = SettingsChevronColor,
            cursorColor = colors.accentGlow
        ),
        modifier = modifier
    )
}

@Composable
private fun SettingsKeyValueRow(
    keyText: String,
    valueText: String,
    monoValue: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = keyText,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = SettingsEyebrowColor,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = valueText,
            style = if (monoValue) VortixMonoStyle else MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ============================================================================
// Main SettingsScreen Entry Point
// ============================================================================

@Composable
fun SettingsScreen(
    settings: VortixSettings,
    activeProfile: UserProfileEntity,
    providers: List<ProviderEntity>,
    categories: List<CategoryEntity>,
    hiddenChannels: List<StreamItemEntity> = emptyList(),
    offlineStorageMb: Float,
    dvrStorageMb: Float,
    drmCapabilities: DeviceDrmCapabilities,
    appUpdateState: AppUpdateState = AppUpdateState(),
    traktDeviceCode: TraktDeviceCode? = null,
    isTraktSyncing: Boolean = false,
    traktStatusText: String = "",
    onAddSource: () -> Unit,
    onOpenQrSetup: () -> Unit,
    onOpenProfileSwitcher: () -> Unit,
    onUpdateProvider: (ProviderEntity, Boolean) -> Unit = { _, _ -> },
    onResyncProvider: (ProviderEntity) -> Unit,
    onDeleteProvider: (ProviderEntity) -> Unit,
    onSetStartupBehavior: (StartupBehavior) -> Unit = {},
    onSetAutoStartOnBoot: (Boolean) -> Unit = {},
    onSetSyncPlaylistsOnStartup: (Boolean) -> Unit = {},
    onSetPreferredAudioLanguage: (String) -> Unit = {},
    onSetPreferredSubtitleLanguage: (String) -> Unit = {},
    onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    onSetAutoRotatePlayerLandscape: (Boolean) -> Unit = {},
    onSetAudioSyncOffsetMs: (Long) -> Unit = {},
    onSetTimeshiftBufferMinutes: (Int) -> Unit = {},
    onSetTraktAutoScrobble: (Boolean) -> Unit = {},
    onStartTraktLogin: (String, String) -> Unit = { _, _ -> },
    onCancelTraktLogin: () -> Unit = {},
    onSyncTraktNow: () -> Unit = {},
    onDisconnectTrakt: () -> Unit = {},
    onSetTmdbApiKey: (String) -> Unit = {},
    onTestTmdbConnection: (String) -> Unit = {},
    onTestOnlineSubtitles: (freeEnabled: Boolean, openSubtitlesApiKey: String) -> Unit = { _, _ -> },
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit = {},
    onSyncTvHomeChannels: () -> Unit = {},
    onUnhideChannel: (StreamItemEntity) -> Unit = {},
    onUnhideAllChannels: () -> Unit = {},
    onSetAccentTheme: (AccentTheme) -> Unit,
    onSetSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetBufferProfile: (BufferProfile) -> Unit,
    onSetPreferredStreamFormat: (StreamOutputFormat) -> Unit,
    onSetUserAgentPreset: (UserAgentPreset) -> Unit,
    onSetDefaultAspectMode: (String) -> Unit,
    onSetAutoReconnect: (Boolean) -> Unit,
    onSetZapDebounce: (Int) -> Unit,
    onSetOsdTimeoutSeconds: (Int) -> Unit,
    onSetShowChannelNumbers: (Boolean) -> Unit,
    onSetShowEpgPreview: (Boolean) -> Unit,
    onSetHideSeparatorChannels: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetShowPlayerClock: (Boolean) -> Unit,
    onSetConfirmBackToExit: (Boolean) -> Unit,
    onSetEpgOffsetMinutes: (Int) -> Unit,
    onSetEpgUpdateHours: (Int) -> Unit,
    onRefreshAllEpg: () -> Unit,
    onClearEpgCache: () -> Unit,
    onSetPreferHardwareDecoding: (Boolean) -> Unit,
    onSetAutoFrameRate: (Boolean) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetSkipIntroSeconds: (Int) -> Unit,
    onSetOledIdleMinutes: (Int) -> Unit,
    onSetSubtitleEncoding: (SubtitleEncoding) -> Unit,
    onSetSubtitleFontSize: (Int) -> Unit,
    onSetSubtitleOffsetMs: (Long) -> Unit,
    onSetSubtitleBgOpacity: (Float) -> Unit,
    onSetParentalPin: (String, Boolean) -> Unit,
    onToggleCatPin: (CategoryEntity) -> Unit,
    onToggleCatHide: (CategoryEntity) -> Unit,
    onToggleCatLock: (CategoryEntity) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onLaunchOledScreensaver: () -> Unit,
    onProbeHardwareDrm: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onDownloadAndInstallUpdate: () -> Unit = {},
    onInstallDownloadedUpdate: () -> Unit = {},
    onOpenUnknownSourcesSettings: () -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    epgSources: List<EpgSourceEntity> = emptyList(),
    isCloudSyncing: Boolean = false,
    cloudSyncStatusText: String = "",
    onSetMinimizeToMiniPlayerOnBack: (Boolean) -> Unit = {},
    onSetRemoteKeyBinding: (RemoteButtonKey, RemoteActionTarget) -> Unit = { _, _ -> },
    onResetRemoteKeyBindings: () -> Unit = {},
    onAddEpgSource: (String, String) -> Unit = { _, _ -> },
    onToggleEpgSourceEnabled: (EpgSourceEntity) -> Unit = {},
    onMoveEpgSourcePriority: (EpgSourceEntity, Boolean) -> Unit = { _, _ -> },
    onRefreshEpgSource: (EpgSourceEntity) -> Unit = {},
    onDeleteEpgSource: (EpgSourceEntity) -> Unit = {},
    onSetWebDavAutoSync: (Boolean) -> Unit = {},
    onTestWebDavConnection: (String, String, String) -> Unit = { _, _, _ -> },
    onPushCloudSync: (String, String, String) -> Unit = { _, _, _ -> },
    onPullCloudSync: (String, String, String) -> Unit = { _, _, _ -> },
    i18nState: VortixI18nState = VortixI18n.state.value,
    onSetAppLanguage: (String) -> Unit = {},
    customGroups: List<CustomGroupEntity> = emptyList(),
    onSetFocusHighlightColorHex: (Long) -> Unit = {},
    onSetUiFontScale: (Float) -> Unit = {},
    onSetOverlayTransparency: (Float) -> Unit = {},
    onSetSidebarOrderCsv: (String) -> Unit = {},
    onSetShowAllPlaylistsCategory: (Boolean) -> Unit = {},
    onSetShowFavoritesCategory: (Boolean) -> Unit = {},
    onSetShowAllChannelsCategory: (Boolean) -> Unit = {},
    onSetGroupsSortMode: (LiveSortMode) -> Unit = {},
    onSetChannelsSortMode: (LiveSortMode) -> Unit = {},
    onSetChannelNameEditorEnabled: (Boolean) -> Unit = {},
    onSetChannelPrefixesToRemove: (String) -> Unit = {},
    onSetChannelSuffixesToRemove: (String) -> Unit = {},
    onSetUpdateEpgOnPlaylistChange: (Boolean) -> Unit = {},
    onSetRecentChannelsCount: (Int) -> Unit = {},
    onSetHistoryRetentionDays: (Int) -> Unit = {},
    onSetHistoryMinWatchSeconds: (Int) -> Unit = {},
    onSetAudioPassthroughEnabled: (Boolean) -> Unit = {},
    onSetExternalPlayerMode: (ExternalPlayerMode) -> Unit = {},
    onSetDvrFolderTreeUri: (String) -> Unit = {},
    onSetDvrStartPaddingMinutes: (Int) -> Unit = {},
    onSetDvrEndPaddingMinutes: (Int) -> Unit = {},
    onSetRequirePinForSettings: (Boolean) -> Unit = {},
    onSetRequirePinForChannelOptions: (Boolean) -> Unit = {},
    onToggleCustomGroupHidden: (CustomGroupEntity) -> Unit = {},
    onToggleCustomGroupLocked: (CustomGroupEntity) -> Unit = {},
    onDeleteCustomGroup: (Long) -> Unit = {},
    onReorderCategory: (CategoryEntity, Boolean) -> Unit = { _, _ -> },
    onReorderCustomGroup: (CustomGroupEntity, Boolean) -> Unit = { _, _ -> },
    onSetTvGuideKeyBinding: (TvGuideButtonKey, TvGuideActionTarget) -> Unit = { _, _ -> },
    onResetTvGuideKeyBindings: () -> Unit = {},
    speedDiagnosticReport: SpeedDiagnosticReport? = null,
    isRunningSpeedTest: Boolean = false,
    onRunSpeedDiagnostics: () -> Unit = {},
    onApplyRecommendedBuffer: () -> Unit = {},
    onBulkSetCategoriesHidden: (List<Long>, Boolean, String) -> Unit = { _, _, _ -> },
    vtx1GeneratedCode: String = "",
    onGenerateVtx1SyncCode: () -> Unit = {},
    onImportVtx1SyncCode: (String) -> Unit = {},
    onSetNonSeamlessAutoFrameRate: (Boolean) -> Unit = {},
    onSetAutoTuneReminders: (Boolean) -> Unit = {},
    onSetLowRamMode: (Boolean) -> Unit = {},
    onSaveNasShareConfig: (url: String, user: String, pass: String, autoDvr: Boolean, autoBackup: Boolean) -> Unit = { _, _, _, _, _ -> },
    onTestNasShareConnection: (url: String, user: String, pass: String) -> Unit = { _, _, _ -> },
    onUploadBackupToNasNow: (url: String, user: String, pass: String) -> Unit = { _, _, _ -> },
    nasStatusText: String = "",
    onExportDebugReport: (Uri) -> Unit = {},
    onShowStatus: (String) -> Unit = {}
) {
    val colors = LocalVortixColors.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    var activeSection by remember { mutableStateOf(SettingsSection.SOURCES) }
    var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showPinSetup by remember { mutableStateOf(false) }
    var pendingPinVerifyAction by remember { mutableStateOf<PinVerifyAction?>(null) }
    var editingProvider by remember { mutableStateOf<ProviderEntity?>(null) }
    var pickingRemoteKey by remember { mutableStateOf<RemoteButtonKey?>(null) }
    var pickingTvGuideKey by remember { mutableStateOf<TvGuideButtonKey?>(null) }
    var showStartupBehaviorDrawer by remember { mutableStateOf(false) }

    val handleSetSubtitleFontFamily: (SubtitleFontFamily) -> Unit = { family ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitleFontFamily = family) } } }
    }
    val handleSetSubtitleTextColorHex: (Long) -> Unit = { colorHex ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitleTextColorHex = colorHex) } } }
    }
    val handleSetSubtitleEdgeStyle: (SubtitleEdgeStyle) -> Unit = { style ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitleEdgeStyle = style) } } }
    }
    val handleSetSubtitlePosition: (SubtitlePosition) -> Unit = { position ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(subtitlePosition = position) } } }
    }
    val handleSetDualSubtitlesEnabled: (Boolean) -> Unit = { enabled ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(dualSubtitlesEnabled = enabled) } } }
    }
    val handleSetOnlineSubtitlesFreeEnabled: (Boolean) -> Unit = { enabled ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(onlineSubtitlesFreeEnabled = enabled) } } }
    }
    val handleSetOnlineSubtitlesAutoFetch: (Boolean) -> Unit = { enabled ->
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(onlineSubtitlesAutoFetch = enabled) } } }
    }
    val handleSetOpenSubtitlesApiKey: (String) -> Unit = { keyInput ->
        val clean = keyInput.trim()
        coroutineScope.launch { runCatching { prefsRepo.update { it.copy(openSubtitlesApiKey = clean) } } }
        onShowStatus(
            if (clean.isBlank()) "OpenSubtitles API key cleared"
            else "OpenSubtitles API key saved"
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    val dvrFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            onSetDvrFolderTreeUri(uri.toString())
            onShowStatus("DVR folder: ${formatSafTreeUriDisplay(uri.toString())}")
        }
    }

    val debugReportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri -> if (uri != null) onExportDebugReport(uri) }

    val qrCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            val decoded = QrBitmapDecoder.decodeFromBitmap(bmp)
            if (decoded != null) {
                onImportVtx1SyncCode(decoded)
            } else {
                onShowStatus("No QR code found in captured photo — hold steady & try again")
            }
        }
    }

    val qrImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val decoded = QrBitmapDecoder.decodeFromUri(context, uri)
            if (decoded != null) {
                onImportVtx1SyncCode(decoded)
            } else {
                onShowStatus("No VTX1 QR code detected in selected image")
            }
        }
    }

    val handleOpenPinSetup: () -> Unit = {
        if (settings.parentalPin.length == 4) {
            pendingPinVerifyAction = PinVerifyAction.CHANGE_PIN
        } else {
            showPinSetup = true
        }
    }

    val handleToggleParentalLock: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            if (settings.parentalPin.length != 4) showPinSetup = true
            else onSetParentalPin(settings.parentalPin, true)
        } else {
            if (settings.parentalPin.length == 4) pendingPinVerifyAction = PinVerifyAction.DISABLE_LOCK
            else onSetParentalPin(settings.parentalPin, false)
        }
    }

    val handlePickDvrFolder: () -> Unit = {
        runCatching { dvrFolderLauncher.launch(null) }
            .onFailure { onShowStatus("Folder picker unavailable on this device") }
    }

    val handleResetDvrFolder: () -> Unit = {
        if (settings.dvrFolderTreeUri.isNotBlank()) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.releasePersistableUriPermission(Uri.parse(settings.dvrFolderTreeUri), flags)
            }
        }
        onSetDvrFolderTreeUri("")
        onShowStatus("DVR folder reset to Internal App Storage")
    }

    if (showStartupBehaviorDrawer) {
        BackHandler { showStartupBehaviorDrawer = false }
    }

    var categorySearch by remember { mutableStateOf("") }

    // Single reusable detail pane binder (guaranteed scroll-to-top per section via key + LaunchedEffect)
    val renderDetailPane: @Composable (Modifier) -> Unit = { paneModifier ->
        val sectionTitle = tr(activeSection.labelKey)
        val sectionSubtitle = activeSection.subtitleText()

        key(activeSection) {
            val detailListState = rememberLazyListState()
            LaunchedEffect(activeSection) {
                detailListState.scrollToItem(0)
            }

            Column(modifier = paneModifier) {
                // Clean Section Title (22sp SemiBold) + 1-line description
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = sectionSubtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                LazyColumn(
                    state = detailListState,
                    contentPadding = PaddingValues(top = 12.dp, bottom = 44.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeSection) {
                        SettingsSection.SOURCES -> sourcesSection(
                            settings = settings,
                            activeProfile = activeProfile,
                            providers = providers,
                            traktDeviceCode = traktDeviceCode,
                            isTraktSyncing = isTraktSyncing,
                            traktStatusText = traktStatusText,
                            onOpenProfileSwitcher = onOpenProfileSwitcher,
                            onAddSource = onAddSource,
                            onOpenQrSetup = onOpenQrSetup,
                            onEditProvider = { editingProvider = it },
                            onResyncProvider = onResyncProvider,
                            onDeleteProvider = onDeleteProvider,
                            onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                            onStartTraktLogin = onStartTraktLogin,
                            onCancelTraktLogin = onCancelTraktLogin,
                            onSyncTraktNow = onSyncTraktNow,
                            onDisconnectTrakt = onDisconnectTrakt,
                            onSetTmdbApiKey = onSetTmdbApiKey,
                            onTestTmdbConnection = onTestTmdbConnection,
                            onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled
                        )

                        SettingsSection.STARTUP -> startupSection(
                            settings = settings,
                            onOpenStartupDrawer = { showStartupBehaviorDrawer = true },
                            onSetAutoStartOnBoot = onSetAutoStartOnBoot,
                            onSetSyncPlaylistsOnStartup = onSetSyncPlaylistsOnStartup,
                            onSetEpgUpdateHours = onSetEpgUpdateHours,
                            onRefreshAllEpg = onRefreshAllEpg
                        )

                        SettingsSection.APPEARANCE -> appearanceSection(
                            settings = settings,
                            onSetSurfaceStyle = onSetSurfaceStyle,
                            onSetAccentTheme = onSetAccentTheme,
                            onSetFocusHighlightColorHex = onSetFocusHighlightColorHex,
                            onSetUiFontScale = onSetUiFontScale,
                            onSetOverlayTransparency = onSetOverlayTransparency,
                            onSetShowChannelNumbers = onSetShowChannelNumbers,
                            onSetShowEpgPreview = onSetShowEpgPreview,
                            onSetHideSeparatorChannels = onSetHideSeparatorChannels,
                            onSetUse24HourClock = onSetUse24HourClock,
                            onSetShowAllPlaylistsCategory = onSetShowAllPlaylistsCategory,
                            onSetShowFavoritesCategory = onSetShowFavoritesCategory,
                            onSetShowAllChannelsCategory = onSetShowAllChannelsCategory,
                            onSetGroupsSortMode = onSetGroupsSortMode,
                            onSetChannelsSortMode = onSetChannelsSortMode,
                            onSetChannelNameEditorEnabled = onSetChannelNameEditorEnabled,
                            onSetChannelPrefixesToRemove = onSetChannelPrefixesToRemove,
                            onSetChannelSuffixesToRemove = onSetChannelSuffixesToRemove,
                            onSetSidebarOrderCsv = onSetSidebarOrderCsv,
                            onSetOledIdleMinutes = onSetOledIdleMinutes,
                            onSetLowRamMode = onSetLowRamMode,
                            onLaunchOledScreensaver = onLaunchOledScreensaver,
                            onSyncTvHomeChannels = onSyncTvHomeChannels
                        )

                        SettingsSection.LANGUAGE -> languageSection(
                            i18nState = i18nState,
                            onSetAppLanguage = onSetAppLanguage
                        )

                        SettingsSection.PLAYBACK -> playbackSection(
                            settings = settings,
                            drmCapabilities = drmCapabilities,
                            speedDiagnosticReport = speedDiagnosticReport,
                            isRunningSpeedTest = isRunningSpeedTest,
                            onRunSpeedDiagnostics = onRunSpeedDiagnostics,
                            onApplyRecommendedBuffer = onApplyRecommendedBuffer,
                            onProbeHardwareDrm = onProbeHardwareDrm,
                            onSetPreferHardwareDecoding = onSetPreferHardwareDecoding,
                            onSetAudioPassthroughEnabled = onSetAudioPassthroughEnabled,
                            onSetAutoFrameRate = onSetAutoFrameRate,
                            onSetNonSeamlessAutoFrameRate = onSetNonSeamlessAutoFrameRate,
                            onSetAutoReconnect = onSetAutoReconnect,
                            onSetAutoPlayNext = onSetAutoPlayNext,
                            onSetAutoRotatePlayerLandscape = onSetAutoRotatePlayerLandscape,
                            onSetPreferredStreamFormat = onSetPreferredStreamFormat,
                            onSetBufferProfile = onSetBufferProfile,
                            onSetExternalPlayerMode = onSetExternalPlayerMode,
                            onSetTimeshiftBufferMinutes = onSetTimeshiftBufferMinutes,
                            onSetDefaultAspectMode = onSetDefaultAspectMode,
                            onSetUserAgentPreset = onSetUserAgentPreset,
                            onSetPreferredAudioLanguage = onSetPreferredAudioLanguage,
                            onSetAudioSyncOffsetMs = onSetAudioSyncOffsetMs,
                            onSetSkipIntroSeconds = onSetSkipIntroSeconds,
                            onPickDvrFolder = handlePickDvrFolder,
                            onResetDvrFolder = handleResetDvrFolder,
                            onSetDvrStartPaddingMinutes = onSetDvrStartPaddingMinutes,
                            onSetDvrEndPaddingMinutes = onSetDvrEndPaddingMinutes
                        )

                        SettingsSection.EPG -> epgSection(
                            settings = settings,
                            epgSources = epgSources,
                            onSetEpgUpdateHours = onSetEpgUpdateHours,
                            onSetUpdateEpgOnPlaylistChange = onSetUpdateEpgOnPlaylistChange,
                            onSetEpgOffsetMinutes = onSetEpgOffsetMinutes,
                            onSetAutoTuneReminders = onSetAutoTuneReminders,
                            onRefreshAllEpg = onRefreshAllEpg,
                            onClearEpgCache = onClearEpgCache,
                            onAddEpgSource = onAddEpgSource,
                            onMoveEpgSourcePriority = onMoveEpgSourcePriority,
                            onToggleEpgSourceEnabled = onToggleEpgSourceEnabled,
                            onRefreshEpgSource = onRefreshEpgSource,
                            onDeleteEpgSource = onDeleteEpgSource,
                            onSetRecentChannelsCount = onSetRecentChannelsCount,
                            onSetHistoryRetentionDays = onSetHistoryRetentionDays,
                            onSetHistoryMinWatchSeconds = onSetHistoryMinWatchSeconds
                        )

                        SettingsSection.REMOTE -> remoteSection(
                            settings = settings,
                            onSetZapDebounce = onSetZapDebounce,
                            onSetOsdTimeoutSeconds = onSetOsdTimeoutSeconds,
                            onSetShowPlayerClock = onSetShowPlayerClock,
                            onSetConfirmBackToExit = onSetConfirmBackToExit,
                            onSetMinimizeToMiniPlayerOnBack = onSetMinimizeToMiniPlayerOnBack,
                            onPickRemoteKey = { pickingRemoteKey = it },
                            onResetRemoteKeyBindings = onResetRemoteKeyBindings,
                            onPickTvGuideKey = { pickingTvGuideKey = it },
                            onResetTvGuideKeyBindings = onResetTvGuideKeyBindings
                        )

                        SettingsSection.SUBTITLES -> subtitlesSection(
                            settings = settings,
                            activeSubTab = activeSubTab,
                            onSelectSubTab = { activeSubTab = it },
                            onSetPreferredSubtitleLanguage = onSetPreferredSubtitleLanguage,
                            onSetSubtitleEncoding = onSetSubtitleEncoding,
                            onSetSubtitleFontSize = onSetSubtitleFontSize,
                            onSetSubtitleBgOpacity = onSetSubtitleBgOpacity,
                            onSetSubtitleOffsetMs = onSetSubtitleOffsetMs,
                            onSetSubtitleFontFamily = handleSetSubtitleFontFamily,
                            onSetSubtitleTextColorHex = handleSetSubtitleTextColorHex,
                            onSetSubtitleEdgeStyle = handleSetSubtitleEdgeStyle,
                            onSetSubtitlePosition = handleSetSubtitlePosition,
                            onSetDualSubtitlesEnabled = handleSetDualSubtitlesEnabled,
                            onSetOnlineSubtitlesFreeEnabled = handleSetOnlineSubtitlesFreeEnabled,
                            onSetOnlineSubtitlesAutoFetch = handleSetOnlineSubtitlesAutoFetch,
                            onSetOpenSubtitlesApiKey = handleSetOpenSubtitlesApiKey,
                            onTestOnlineSubtitles = onTestOnlineSubtitles
                        )

                        SettingsSection.PARENTAL -> parentalSection(
                            settings = settings,
                            categories = categories,
                            customGroups = customGroups,
                            hiddenChannels = hiddenChannels,
                            categorySearch = categorySearch,
                            onCategorySearchChange = { categorySearch = it },
                            onOpenPinSetup = handleOpenPinSetup,
                            onToggleParentalLock = handleToggleParentalLock,
                            onSetRequirePinForSettings = onSetRequirePinForSettings,
                            onSetRequirePinForChannelOptions = onSetRequirePinForChannelOptions,
                            onReorderCustomGroup = onReorderCustomGroup,
                            onToggleCustomGroupHidden = onToggleCustomGroupHidden,
                            onToggleCustomGroupLocked = onToggleCustomGroupLocked,
                            onDeleteCustomGroup = onDeleteCustomGroup,
                            onUnhideChannel = onUnhideChannel,
                            onUnhideAllChannels = onUnhideAllChannels,
                            onBulkSetCategoriesHidden = onBulkSetCategoriesHidden,
                            onReorderCategory = onReorderCategory,
                            onToggleCatPin = onToggleCatPin,
                            onToggleCatHide = onToggleCatHide,
                            onToggleCatLock = onToggleCatLock
                        )

                        SettingsSection.BACKUP -> backupSection(
                            settings = settings,
                            offlineStorageMb = offlineStorageMb,
                            dvrStorageMb = dvrStorageMb,
                            isCloudSyncing = isCloudSyncing,
                            cloudSyncStatusText = cloudSyncStatusText,
                            vtx1GeneratedCode = vtx1GeneratedCode,
                            onGenerateVtx1SyncCode = onGenerateVtx1SyncCode,
                            onImportVtx1SyncCode = onImportVtx1SyncCode,
                            onScanVtx1QrCamera = {
                                runCatching { qrCameraLauncher.launch(null) }.onFailure {
                                    onShowStatus("Camera unavailable on this device — use Import QR Image or Paste Code")
                                }
                            },
                            onImportVtx1QrImage = {
                                runCatching { qrImageLauncher.launch("image/*") }.onFailure {
                                    onShowStatus("Unable to open image picker")
                                }
                            },
                            onSaveNasShareConfig = onSaveNasShareConfig,
                            onTestNasShareConnection = onTestNasShareConnection,
                            onUploadBackupToNasNow = onUploadBackupToNasNow,
                            nasStatusText = nasStatusText,
                            onShowStatus = onShowStatus,
                            onTriggerExport = { exportLauncher.launch("vortixtv-backup.vortix.json") },
                            onTriggerImport = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            onSetWebDavAutoSync = onSetWebDavAutoSync,
                            onTestWebDavConnection = onTestWebDavConnection,
                            onPushCloudSync = onPushCloudSync,
                            onPullCloudSync = onPullCloudSync
                        )

                        SettingsSection.UPDATES -> updatesSection(
                            settings = settings,
                            appUpdateState = appUpdateState,
                            onCheckForUpdates = onCheckForUpdates,
                            onInstallDownloadedUpdate = onInstallDownloadedUpdate,
                            onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                            onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                            onOpenExternalUrl = onOpenExternalUrl,
                            onSetAutoCheckUpdates = onSetAutoCheckUpdates
                        )

                        SettingsSection.ABOUT -> aboutSection(
                            appUpdateState = appUpdateState,
                            onJumpToUpdates = {
                                activeSection = SettingsSection.UPDATES
                                onCheckForUpdates()
                            },
                            onExportDebugReport = {
                                debugReportLauncher.launch("vortixtv-debug-report.txt")
                            },
                            onOpenExternalUrl = onOpenExternalUrl
                        )
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTwoPane = maxWidth >= 680.dp

            if (isTwoPane) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Calm Swiss-Modernist Navigation Rail (268dp) — zero noisy outer border
                    SettingsNavigationRail(
                        activeSection = activeSection,
                        hasUpdateAvailable = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE,
                        onSelect = { activeSection = it },
                        modifier = Modifier
                            .width(268.dp)
                            .fillMaxHeight()
                    )

                    // Single crisp 1dp vertical hairline separating rail & detail pane
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    )

                    renderDetailPane(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 24.dp, end = 6.dp)
                    )
                }
            } else {
                // Compact Phone Layout: calm horizontal section strip + hairline + detail pane
                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = tr("settings_title"),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SettingsSection.entries) { section ->
                            val selected = activeSection == section
                            SettingsSegmentChip(
                                label = tr(section.labelKey),
                                selected = selected,
                                onClick = { activeSection = section },
                                modifier = Modifier.testTag("settings_section_${section.name}")
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(10.dp))
                    renderDetailPane(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        // Slide-over Drawer for Launch Screen on Startup
        AnimatedVisibility(
            visible = showStartupBehaviorDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showStartupBehaviorDrawer = false }
            )
        }

        AnimatedVisibility(
            visible = showStartupBehaviorDrawer,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            StartupBehaviorDrawer(
                selectedBehavior = settings.startupBehavior,
                onSelect = { chosen ->
                    onSetStartupBehavior(chosen)
                    showStartupBehaviorDrawer = false
                },
                onClose = { showStartupBehaviorDrawer = false }
            )
        }
    }

    // Modal Dialogs
    val verifyAction = pendingPinVerifyAction
    if (verifyAction != null) {
        ParentalPinDialog(
            title = "Verify Current PIN",
            subtitle = when (verifyAction) {
                PinVerifyAction.CHANGE_PIN -> "Enter your current 4-digit PIN to set a new PIN"
                PinVerifyAction.DISABLE_LOCK -> "Enter your current 4-digit PIN to disable Parental Lock"
            },
            expectedPin = settings.parentalPin,
            onDismiss = { pendingPinVerifyAction = null },
            onPinConfirmed = {
                pendingPinVerifyAction = null
                when (verifyAction) {
                    PinVerifyAction.CHANGE_PIN -> showPinSetup = true
                    PinVerifyAction.DISABLE_LOCK -> onSetParentalPin(settings.parentalPin, false)
                }
            }
        )
    }

    if (showPinSetup) {
        ParentalPinDialog(
            title = tr("and_set_4_digit_pin"),
            subtitle = "",
            expectedPin = null,
            onDismiss = { showPinSetup = false },
            onPinConfirmed = { pin ->
                onSetParentalPin(pin, true)
                showPinSetup = false
            }
        )
    }

    val provToEdit = editingProvider
    if (provToEdit != null) {
        EditProviderDialog(
            provider = provToEdit,
            onDismiss = { editingProvider = null },
            onSave = { updated, resync ->
                editingProvider = null
                onUpdateProvider(updated, resync)
            }
        )
    }

    val keyToBind = pickingRemoteKey
    if (keyToBind != null) {
        val currentBindings = remember(settings.remoteKeyBindingsJson) {
            RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
        }
        RemoteActionPickerDialog(
            key = keyToBind,
            activeTarget = RemoteKeyBindings.resolve(keyToBind, currentBindings),
            onDismiss = { pickingRemoteKey = null },
            onSelect = { chosen ->
                onSetRemoteKeyBinding(keyToBind, chosen)
                pickingRemoteKey = null
            }
        )
    }

    val guideKeyToBind = pickingTvGuideKey
    if (guideKeyToBind != null) {
        val currentGuideBindings = remember(settings.tvGuideKeyBindingsJson) {
            TvGuideKeyBindings.parse(settings.tvGuideKeyBindingsJson)
        }
        TvGuideActionPickerDialog(
            key = guideKeyToBind,
            activeTarget = TvGuideKeyBindings.resolve(guideKeyToBind, currentGuideBindings),
            onDismiss = { pickingTvGuideKey = null },
            onSelect = { chosen ->
                onSetTvGuideKeyBinding(guideKeyToBind, chosen)
                pickingTvGuideKey = null
            }
        )
    }
}

// ============================================================================
// Left Navigation Rail (TV & Tablet Split-View)
// ============================================================================

@Composable
private fun SettingsNavigationRail(
    activeSection: SettingsSection,
    hasUpdateAvailable: Boolean,
    onSelect: (SettingsSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    Column(
        modifier = modifier.padding(end = 14.dp, top = 2.dp, bottom = 8.dp)
    ) {
        Text(
            text = tr("settings_title"),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp
            ),
            color = Color.White,
            modifier = Modifier.padding(start = 12.dp, bottom = 12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(SettingsSection.entries) { section ->
                val selected = activeSection == section
                var isFocused by remember { mutableStateOf(false) }
                val itemShape = RoundedCornerShape(9.dp)
                val rowBg = when {
                    isFocused -> colors.focusedBorder.copy(alpha = 0.16f)
                    selected -> Color.White.copy(alpha = 0.07f)
                    else -> Color.Transparent
                }
                val iconTint = when {
                    isFocused -> Color.White
                    selected -> colors.accentGlow
                    else -> SettingsEyebrowColor
                }
                val labelColor = when {
                    isFocused || selected -> Color.White
                    else -> SettingsEyebrowColor
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(itemShape)
                        .background(rowBg)
                        .border(
                            width = if (isFocused) 1.5.dp else 0.dp,
                            color = if (isFocused) colors.focusedBorder else Color.Transparent,
                            shape = itemShape
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable { onSelect(section) }
                        .padding(vertical = 7.dp, horizontal = 10.dp)
                        .testTag("settings_section_${section.name}")
                ) {
                    // Crisp 3dp left-edge accent bar on active section
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) colors.accent else Color.Transparent)
                    )
                    Spacer(Modifier.width(9.dp))
                    Icon(
                        imageVector = section.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr(section.labelKey),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (section == SettingsSection.UPDATES && hasUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(DrmEmerald)
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// Section 1: SOURCES (Profile, Playlists, Trakt.tv PKCE, TMDB Metadata API)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.sourcesSection(
    settings: VortixSettings,
    activeProfile: UserProfileEntity,
    providers: List<ProviderEntity>,
    traktDeviceCode: TraktDeviceCode?,
    isTraktSyncing: Boolean,
    traktStatusText: String,
    onOpenProfileSwitcher: () -> Unit,
    onAddSource: () -> Unit,
    onOpenQrSetup: () -> Unit,
    onEditProvider: (ProviderEntity) -> Unit,
    onResyncProvider: (ProviderEntity) -> Unit,
    onDeleteProvider: (ProviderEntity) -> Unit,
    onSetTraktAutoScrobble: (Boolean) -> Unit,
    onStartTraktLogin: (String, String) -> Unit,
    onCancelTraktLogin: () -> Unit,
    onSyncTraktNow: () -> Unit,
    onDisconnectTrakt: () -> Unit,
    onSetTmdbApiKey: (String) -> Unit,
    onTestTmdbConnection: (String) -> Unit,
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit
) {
    item(key = "sources_profile_playlists") {
        val colors = LocalVortixColors.current
        SettingsSurfaceGroup {
            // Compact Active Profile Row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(activeProfile.avatarColorHex))
                    ) {
                        Text(
                            text = activeProfile.name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeProfile.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeProfile.isKidsMode) {
                                SettingsStatusPill(tr("and_kids_badge"), CatchUpSky, showDot = false)
                            }
                        }
                        Text(
                            text = tr("active_profile"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = SettingsEyebrowColor
                        )
                    }
                }
                VortixTvButton(
                    label = tr("and_switch"),
                    leadingIcon = Icons.Default.Person,
                    compact = true,
                    onClick = onOpenProfileSwitcher,
                    modifier = Modifier.testTag("settings_switch_profile")
                )
            }

            SettingsRowDivider()

            // Playlists Header + Primary Actions (immediately visible at top on 1280x720)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp)
            ) {
                Text(
                    text = tr("and_connected_playlists_n", "n" to providers.size),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VortixTvButton(
                        label = tr("and_phone_qr_short"),
                        leadingIcon = Icons.Default.QrCode2,
                        compact = true,
                        onClick = onOpenQrSetup,
                        modifier = Modifier.testTag("settings_qr_setup")
                    )
                    VortixTvButton(
                        label = tr("and_add_source"),
                        leadingIcon = Icons.Default.Add,
                        primary = true,
                        compact = true,
                        onClick = onAddSource,
                        modifier = Modifier.testTag("settings_add_source")
                    )
                }
            }

            if (providers.isEmpty()) {
                Text(
                    text = tr("and_no_playlists_connected"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 13.dp)
                )
            } else {
                providers.forEach { provider ->
                    SettingsRowDivider()
                    val isAccountActive = provider.accountStatus.equals("Active", ignoreCase = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = provider.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                SettingsStatusPill(provider.type.name, colors.accentGlow, showDot = false)
                                if (provider.accountStatus.isNotBlank()) {
                                    SettingsStatusPill(
                                        text = provider.accountStatus,
                                        tint = if (isAccountActive) DrmEmerald else RatingGold,
                                        showDot = true
                                    )
                                }
                            }
                            Text(
                                text = "${provider.channelCount} Live • ${provider.vodCount} VOD • ${provider.seriesCount} Series",
                                style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                                color = SettingsEyebrowColor
                            )
                            val metaLine = buildList {
                                if (provider.expiryDate.isNotBlank()) add("Expires ${provider.expiryDate}")
                                if (provider.maxConnections.isNotBlank()) add("Max Conn ${provider.maxConnections}")
                                if (provider.macAddress.isNotBlank()) add("MAC ${provider.macAddress}")
                                if (provider.customUserAgent.isNotBlank()) add("Custom UA")
                            }.joinToString("  •  ")
                            if (metaLine.isNotEmpty()) {
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SettingsChevronColor
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VortixTvIconButton(
                                icon = Icons.Default.Edit,
                                contentDescription = "Edit playlist",
                                tint = Color.White,
                                onClick = { onEditProvider(provider) },
                                size = 36.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("edit_provider_${provider.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Refresh,
                                contentDescription = "Sync playlist",
                                tint = colors.accentGlow,
                                onClick = { onResyncProvider(provider) },
                                size = 36.dp,
                                iconSize = 17.dp
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = "Remove playlist",
                                tint = ErrorRedBright.copy(alpha = 0.90f),
                                onClick = { onDeleteProvider(provider) },
                                size = 36.dp,
                                iconSize = 17.dp
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "sources_integrations") {
        SettingsGroupHeader(title = "Integrations & Metadata")

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 640.dp
            if (sideBySide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TraktIntegrationCard(
                        settings = settings,
                        traktDeviceCode = traktDeviceCode,
                        isTraktSyncing = isTraktSyncing,
                        traktStatusText = traktStatusText,
                        onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                        onStartTraktLogin = onStartTraktLogin,
                        onCancelTraktLogin = onCancelTraktLogin,
                        onSyncTraktNow = onSyncTraktNow,
                        onDisconnectTrakt = onDisconnectTrakt,
                        modifier = Modifier.weight(1f)
                    )
                    TmdbIntegrationCard(
                        settings = settings,
                        onSetTmdbApiKey = onSetTmdbApiKey,
                        onTestTmdbConnection = onTestTmdbConnection,
                        onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TraktIntegrationCard(
                        settings = settings,
                        traktDeviceCode = traktDeviceCode,
                        isTraktSyncing = isTraktSyncing,
                        traktStatusText = traktStatusText,
                        onSetTraktAutoScrobble = onSetTraktAutoScrobble,
                        onStartTraktLogin = onStartTraktLogin,
                        onCancelTraktLogin = onCancelTraktLogin,
                        onSyncTraktNow = onSyncTraktNow,
                        onDisconnectTrakt = onDisconnectTrakt
                    )
                    TmdbIntegrationCard(
                        settings = settings,
                        onSetTmdbApiKey = onSetTmdbApiKey,
                        onTestTmdbConnection = onTestTmdbConnection,
                        onSetTmdbEnrichmentEnabled = onSetTmdbEnrichmentEnabled
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TraktIntegrationCard(
    settings: VortixSettings,
    traktDeviceCode: TraktDeviceCode?,
    isTraktSyncing: Boolean,
    traktStatusText: String,
    onSetTraktAutoScrobble: (Boolean) -> Unit,
    onStartTraktLogin: (String, String) -> Unit,
    onCancelTraktLogin: () -> Unit,
    onSyncTraktNow: () -> Unit,
    onDisconnectTrakt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVortixColors.current
    val isTraktConnected = settings.traktAccessToken.isNotBlank()
    var clientIdDraft by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
    var clientSecretDraft by remember(settings.traktClientSecret) { mutableStateOf(settings.traktClientSecret) }
    var isEditingCredentials by remember { mutableStateOf(false) }

    val maskedSummary = remember(clientIdDraft, clientSecretDraft) {
        if (clientIdDraft.isBlank()) {
            "Client ID: Not configured  •  Click Edit Key to enter"
        } else {
            val authMode = if (clientSecretDraft.isBlank()) "PKCE (No Secret Needed)" else "Secret Configured"
            "Client ID: ${maskSecretKey(clientIdDraft)}  •  $authMode"
        }
    }

    SettingsSurfaceGroup(
        modifier = modifier.testTag("settings_trakt_panel")
    ) {
        // Card Header
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = tr("and_trakt_sync"),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            when {
                isTraktConnected -> SettingsStatusPill(
                    text = "Connected • @${settings.traktUsername.ifBlank { "Trakt" }}",
                    tint = DrmEmerald
                )
                clientIdDraft.isNotBlank() -> SettingsStatusPill(
                    text = "API Key Ready",
                    tint = DrmEmerald
                )
                else -> SettingsStatusPill(
                    text = "Optional",
                    tint = SettingsEyebrowColor,
                    showDot = false
                )
            }
        }

        SettingsRowDivider()

        if (isTraktConnected) {
            SettingsSwitchRow(
                title = tr("and_trakt_scrobble"),
                subtitle = tr("and_trakt_scrobble_desc"),
                checked = settings.traktAutoScrobble,
                onCheckedChange = onSetTraktAutoScrobble,
                testTag = "settings_trakt_scrobble_switch"
            )
            SettingsRowDivider()
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = maskedSummary,
                    style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                    color = SettingsEyebrowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(SettingsInputBg)
                        .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(9.dp))
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = if (isTraktSyncing) tr("and_syncing") else tr("and_sync_now"),
                        leadingIcon = Icons.Default.Sync,
                        primary = true,
                        compact = true,
                        enabled = !isTraktSyncing,
                        onClick = onSyncTraktNow,
                        modifier = Modifier.testTag("settings_trakt_sync_button")
                    )
                    VortixTvButton(
                        label = tr("and_disconnect"),
                        compact = true,
                        onClick = onDisconnectTrakt,
                        modifier = Modifier.testTag("settings_trakt_disconnect_button")
                    )
                    VortixTvButton(
                        label = if (isEditingCredentials) "Done" else "Edit Key",
                        leadingIcon = Icons.Default.Edit,
                        compact = true,
                        onClick = { isEditingCredentials = !isEditingCredentials },
                        modifier = Modifier.testTag("settings_trakt_edit_key_button")
                    )
                }
                if (isEditingCredentials) {
                    SettingsTextField(
                        value = clientIdDraft,
                        onValueChange = { clientIdDraft = it },
                        label = tr("trakt_client_id_label"),
                        placeholder = "Required — Trakt app Client ID",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_id_input")
                    )
                    SettingsTextField(
                        value = clientSecretDraft,
                        onValueChange = { clientSecretDraft = it },
                        label = tr("and_trakt_client_secret"),
                        placeholder = "Optional — leave blank for PKCE apps",
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_secret_input")
                    )
                }
            }
        } else if (traktDeviceCode != null) {
            val traktQr = remember(traktDeviceCode.verificationUrl) {
                runCatching { LanRemoteSetupServer.encodeQrMatrix(traktDeviceCode.verificationUrl, 33) }.getOrNull()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                QrCodeBox(qrMatrix = traktQr, sizeDp = 112)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tr("and_activate_on", "url" to traktDeviceCode.verificationUrl),
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = traktDeviceCode.userCode,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        ),
                        color = colors.accentGlow,
                        modifier = Modifier.testTag("settings_trakt_user_code")
                    )
                    VortixTvButton(
                        label = tr("btn_cancel"),
                        compact = true,
                        onClick = onCancelTraktLogin,
                        modifier = Modifier.testTag("settings_trakt_cancel_button")
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = tr("and_trakt_desc"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = SettingsEyebrowColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                // Clean masked summary row — keeps Android TV soft keyboard closed until Edit Key is clicked
                Text(
                    text = maskedSummary,
                    style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                    color = if (clientIdDraft.isNotBlank()) Color.White.copy(alpha = 0.88f) else SettingsEyebrowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(SettingsInputBg)
                        .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(9.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Always immediately clickable on Android TV (Secret optional for PKCE)
                    VortixTvButton(
                        label = tr("and_connect_trakt"),
                        leadingIcon = Icons.Default.Sync,
                        primary = true,
                        compact = true,
                        onClick = { onStartTraktLogin(clientIdDraft.trim(), clientSecretDraft.trim()) },
                        modifier = Modifier.testTag("settings_trakt_connect_button")
                    )
                    VortixTvButton(
                        label = if (isEditingCredentials) "Hide Editor" else "Edit Key",
                        leadingIcon = Icons.Default.Edit,
                        compact = true,
                        onClick = { isEditingCredentials = !isEditingCredentials },
                        modifier = Modifier.testTag("settings_trakt_edit_key_button")
                    )
                }
                if (isEditingCredentials) {
                    SettingsTextField(
                        value = clientIdDraft,
                        onValueChange = { clientIdDraft = it },
                        label = tr("trakt_client_id_label"),
                        placeholder = "Required — Trakt app Client ID",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_id_input")
                    )
                    SettingsTextField(
                        value = clientSecretDraft,
                        onValueChange = { clientSecretDraft = it },
                        label = tr("and_trakt_client_secret"),
                        placeholder = "Optional — leave blank for PKCE apps",
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_trakt_client_secret_input")
                    )
                }
            }
        }

        if (traktStatusText.isNotBlank()) {
            Text(
                text = traktStatusText,
                style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                color = colors.accentGlow,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    .testTag("settings_trakt_status_text")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TmdbIntegrationCard(
    settings: VortixSettings,
    onSetTmdbApiKey: (String) -> Unit,
    onTestTmdbConnection: (String) -> Unit,
    onSetTmdbEnrichmentEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var tmdbKeyDraft by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var isEditingKey by remember { mutableStateOf(false) }
    val hasKey = settings.tmdbApiKey.isNotBlank()

    SettingsSurfaceGroup(
        modifier = modifier.testTag("settings_tmdb_panel")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "TMDB Metadata API",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            if (hasKey) {
                SettingsStatusPill(text = "Connected", tint = DrmEmerald)
            } else {
                SettingsStatusPill(text = "Cinemeta Fallback", tint = SettingsEyebrowColor, showDot = false)
            }
        }

        SettingsRowDivider()

        SettingsSwitchRow(
            title = tr("and_auto_enrich_artwork"),
            subtitle = tr("and_auto_enrich_desc"),
            checked = settings.tmdbEnrichmentEnabled,
            onCheckedChange = onSetTmdbEnrichmentEnabled,
            testTag = "settings_tmdb_toggle"
        )

        SettingsRowDivider()

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Masked API key summary — no auto-popping TV soft keyboard
            Text(
                text = if (tmdbKeyDraft.isNotBlank()) {
                    "API Key: ${maskSecretKey(tmdbKeyDraft)}"
                } else {
                    "API Key: Not configured  •  Cinemeta fallback active"
                },
                style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                color = if (tmdbKeyDraft.isNotBlank()) Color.White.copy(alpha = 0.88f) else SettingsEyebrowColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(SettingsInputBg)
                    .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(9.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VortixTvButton(
                    label = "Test TMDB",
                    leadingIcon = Icons.Default.Sync,
                    primary = true,
                    compact = true,
                    onClick = { onTestTmdbConnection(tmdbKeyDraft.trim()) },
                    modifier = Modifier.testTag("settings_tmdb_test_button")
                )
                VortixTvButton(
                    label = if (isEditingKey) "Hide Editor" else "Edit Key",
                    leadingIcon = Icons.Default.Edit,
                    compact = true,
                    onClick = { isEditingKey = !isEditingKey },
                    modifier = Modifier.testTag("settings_tmdb_edit_key_button")
                )
            }

            if (isEditingKey) {
                SettingsTextField(
                    value = tmdbKeyDraft,
                    onValueChange = { tmdbKeyDraft = it },
                    label = tr("and_tmdb_key_ph"),
                    placeholder = "TMDB v3 API key or v4 Read Token",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_tmdb_key_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = tr("and_save_key"),
                        primary = true,
                        compact = true,
                        onClick = {
                            onSetTmdbApiKey(tmdbKeyDraft.trim())
                            isEditingKey = false
                        },
                        modifier = Modifier.testTag("settings_tmdb_save_button")
                    )
                    if (tmdbKeyDraft.isNotBlank()) {
                        VortixTvButton(
                            label = "Clear",
                            compact = true,
                            onClick = {
                                tmdbKeyDraft = ""
                                onSetTmdbApiKey("")
                                isEditingKey = false
                            },
                            modifier = Modifier.testTag("settings_tmdb_clear_button")
                        )
                    }
                    VortixTvButton(
                        label = tr("btn_cancel"),
                        compact = true,
                        onClick = {
                            tmdbKeyDraft = settings.tmdbApiKey
                            isEditingKey = false
                        }
                    )
                }
            }
        }
    }
}

// ============================================================================
// Section 2: STARTUP
// ============================================================================

private fun LazyListScope.startupSection(
    settings: VortixSettings,
    onOpenStartupDrawer: () -> Unit,
    onSetAutoStartOnBoot: (Boolean) -> Unit,
    onSetSyncPlaylistsOnStartup: (Boolean) -> Unit,
    onSetEpgUpdateHours: (Int) -> Unit,
    onRefreshAllEpg: () -> Unit
) {
    item(key = "startup_launch") {
        SettingsGroupHeader(title = tr("and_launch_screen_startup"), isFirst = true)
        SettingsSurfaceGroup {
            SettingsActionRow(
                title = tr("and_open_on_launch"),
                subtitle = settings.startupBehavior.localizedDescription(),
                value = settings.startupBehavior.localizedLabel(),
                valueAccent = true,
                leadingIcon = settings.startupBehavior.icon(),
                onClick = onOpenStartupDrawer,
                testTag = "startup_behavior_drawer_trigger"
            )
        }
    }

    item(key = "startup_power_sync") {
        SettingsGroupHeader(title = tr("and_tv_power_bg_sync"))
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_auto_start_boot"),
                checked = settings.autoStartOnBoot,
                onCheckedChange = onSetAutoStartOnBoot,
                testTag = "settings_autostart_boot_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_refresh_epg_launch"),
                checked = settings.syncPlaylistsOnStartup,
                onCheckedChange = onSetSyncPlaylistsOnStartup,
                testTag = "settings_sync_startup_switch"
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_bg_epg_schedule"),
                options = listOf(0, 1, 4, 6, 8, 12, 24),
                selected = settings.epgUpdateHours,
                labelOf = { hrs -> if (hrs == 0) tr("and_manual") else "${hrs}h" },
                tagOf = { hrs -> "startup_sync_hours_$hrs" },
                onSelect = onSetEpgUpdateHours
            )
            SettingsRowDivider()
            SettingsActionRow(
                title = tr("and_run_bg_epg_now"),
                subtitle = "Trigger a full background EPG and playlist guide refresh immediately",
                trailing = {
                    VortixTvButton(
                        label = tr("and_sync_now"),
                        leadingIcon = Icons.Default.Refresh,
                        compact = true,
                        onClick = onRefreshAllEpg,
                        modifier = Modifier.testTag("startup_sync_now_button")
                    )
                }
            )
        }
    }
}

// ============================================================================
// Section 3: APPEARANCE (Theme & Surfaces, TV Guide Layout & Names, Sidebar Order)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.appearanceSection(
    settings: VortixSettings,
    onSetSurfaceStyle: (SurfaceStyle) -> Unit,
    onSetAccentTheme: (AccentTheme) -> Unit,
    onSetFocusHighlightColorHex: (Long) -> Unit,
    onSetUiFontScale: (Float) -> Unit,
    onSetOverlayTransparency: (Float) -> Unit,
    onSetShowChannelNumbers: (Boolean) -> Unit,
    onSetShowEpgPreview: (Boolean) -> Unit,
    onSetHideSeparatorChannels: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetShowAllPlaylistsCategory: (Boolean) -> Unit,
    onSetShowFavoritesCategory: (Boolean) -> Unit,
    onSetShowAllChannelsCategory: (Boolean) -> Unit,
    onSetGroupsSortMode: (LiveSortMode) -> Unit,
    onSetChannelsSortMode: (LiveSortMode) -> Unit,
    onSetChannelNameEditorEnabled: (Boolean) -> Unit,
    onSetChannelPrefixesToRemove: (String) -> Unit,
    onSetChannelSuffixesToRemove: (String) -> Unit,
    onSetSidebarOrderCsv: (String) -> Unit,
    onSetOledIdleMinutes: (Int) -> Unit,
    onSetLowRamMode: (Boolean) -> Unit,
    onLaunchOledScreensaver: () -> Unit,
    onSyncTvHomeChannels: () -> Unit
) {
    item(key = "appearance_theme_surfaces") {
        val focusPresets = remember(settings.accentTheme) {
            listOf(
                "Classic White" to 0xFFFFFFFFL,
                "Match Accent" to settings.accentTheme.primaryHex,
                "Electric Cyan" to 0xFF22D3EEL,
                "Gold Amber" to 0xFFFBBF24L,
                "Emerald" to 0xFF34D399L,
                "Rose" to 0xFFF472B6L,
                "Royal Purple" to 0xFFA78BFAL
            )
        }
        val activeFocusName = remember(focusPresets, settings.focusHighlightColorHex) {
            focusPresets.firstOrNull { it.second == settings.focusHighlightColorHex }?.first ?: "Custom"
        }
        val fontScaleOptions = remember {
            listOf(
                "Compact (85%)" to 0.85f,
                "Normal (100%)" to 1.0f,
                "Large (112%)" to 1.12f,
                "Extra Large (125%)" to 1.25f
            )
        }
        val currentFontOption = remember(settings.uiFontScale) {
            fontScaleOptions.minBy { abs(it.second - settings.uiFontScale) }
        }
        val transparencyOptions = remember {
            listOf(
                "60%" to 0.60f,
                "75%" to 0.75f,
                "85%" to 0.85f,
                "95%" to 0.95f
            )
        }
        val currentAlphaOption = remember(settings.overlayTransparency) {
            transparencyOptions.minBy { abs(it.second - settings.overlayTransparency) }
        }

        val themeCards = remember {
            listOf(
                Triple(SurfaceStyle.LIQUID_GLASS, "Liquid Glass", "Frosted depth & ambient glow"),
                Triple(SurfaceStyle.CLASSIC_DARK, "Classic Dark", "Crisp high-contrast slate"),
                Triple(SurfaceStyle.BLACK_OLED, "Black OLED", "True #000000 OLED black")
            )
        }

        SettingsGroupHeader(title = "Visual theme", isFirst = true)
        SettingsSurfaceGroup {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Visual theme",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White
                    )
                    Text(
                        text = "Select the surface theme of the application",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = SettingsEyebrowColor
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val threeUp = maxWidth >= 440.dp
                    if (threeUp) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            themeCards.forEach { (style, title, subtitle) ->
                                VisualThemePreviewCard(
                                    style = style,
                                    title = title,
                                    subtitle = subtitle,
                                    selected = settings.surfaceStyle == style,
                                    onClick = { onSetSurfaceStyle(style) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            themeCards.forEach { (style, title, subtitle) ->
                                VisualThemePreviewCard(
                                    style = style,
                                    title = title,
                                    subtitle = subtitle,
                                    selected = settings.surfaceStyle == style,
                                    onClick = { onSetSurfaceStyle(style) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            SettingsRowDivider()

            // Accent color row inside Visual theme card (7 pure circular dots + active accent name)
            SettingsInlineControlRow(
                title = "Accent color",
                subtitle = "Highlights selections, progress bars, and focus rings.",
                breakpoint = 560.dp
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    AccentTheme.entries.forEach { theme ->
                        SettingsColorDot(
                            color = Color(theme.primaryHex),
                            selected = settings.accentTheme == theme,
                            contentDescription = theme.localizedName(),
                            dotSize = 28.dp,
                            onClick = {
                                val wasMatchingAccent =
                                    settings.focusHighlightColorHex == settings.accentTheme.primaryHex
                                onSetAccentTheme(theme)
                                if (wasMatchingAccent) {
                                    onSetFocusHighlightColorHex(theme.primaryHex)
                                }
                            },
                            modifier = Modifier.testTag("accent_${theme.name}")
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = settings.accentTheme.localizedName(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        SettingsGroupHeader(title = "Interface & Display")
        SettingsSurfaceGroup {
            // Selection Highlight (7 pure circular color dots + active preset label)
            SettingsInlineControlRow(
                title = "Selection highlight",
                subtitle = "D-Pad focus ring and active card outline color.",
                breakpoint = 560.dp
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    focusPresets.forEach { (presetLabel, hex) ->
                        SettingsColorDot(
                            color = Color(hex),
                            selected = settings.focusHighlightColorHex == hex,
                            contentDescription = presetLabel,
                            dotSize = 28.dp,
                            onClick = { onSetFocusHighlightColorHex(hex) },
                            modifier = Modifier.testTag(
                                "focus_color_${presetLabel.lowercase(Locale.US).replace(' ', '_')}"
                            )
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = activeFocusName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SettingsRowDivider()

            SettingsInlineControlRow(
                title = "UI Font Size",
                subtitle = "Click to cycle typography scale across menus and guide."
            ) {
                SettingsCyclePill(
                    label = currentFontOption.first,
                    onClick = {
                        val next = fontScaleOptions.nextCycled(currentFontOption)
                        onSetUiFontScale(next.second)
                    },
                    testTag = "ui_font_scale_${(currentFontOption.second * 100).toInt()}"
                )
            }

            SettingsRowDivider()

            SettingsInlineControlRow(
                title = "Overlay Transparency",
                subtitle = "Click to cycle opacity for floating overlays and panels."
            ) {
                SettingsCyclePill(
                    label = currentAlphaOption.first,
                    onClick = {
                        val next = transparencyOptions.nextCycled(currentAlphaOption)
                        onSetOverlayTransparency(next.second)
                    },
                    testTag = "overlay_alpha_${(currentAlphaOption.second * 100).toInt()}"
                )
            }
        }
    }

    item(key = "appearance_guide_layout") {
        SettingsGroupHeader(title = "TV Guide Layout & Names")
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_show_channel_numbers"),
                checked = settings.showChannelNumbers,
                onCheckedChange = onSetShowChannelNumbers,
                testTag = "settings_show_chno_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_show_live_preview_guide"),
                checked = settings.showEpgPreview,
                onCheckedChange = onSetShowEpgPreview,
                testTag = "settings_show_preview_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_hide_separator_banners"),
                subtitle = tr("and_hide_separator_desc"),
                checked = settings.hideSeparatorChannels,
                onCheckedChange = onSetHideSeparatorChannels,
                testTag = "settings_hide_separators_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_use_24h_clock"),
                checked = settings.use24HourClock,
                onCheckedChange = onSetUse24HourClock,
                testTag = "settings_24h_clock_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Show \"All playlists\" category",
                checked = settings.showAllPlaylistsCategory,
                onCheckedChange = onSetShowAllPlaylistsCategory,
                testTag = "settings_show_all_playlists_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Show \"Favorites\" category",
                checked = settings.showFavoritesCategory,
                onCheckedChange = onSetShowFavoritesCategory,
                testTag = "settings_show_favorites_cat_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Show \"All channels\" category",
                checked = settings.showAllChannelsCategory,
                onCheckedChange = onSetShowAllChannelsCategory,
                testTag = "settings_show_all_channels_cat_switch"
            )
            SettingsRowDivider()
            SettingsInlineControlRow(
                title = "Groups Sorting",
                subtitle = "Click to cycle live category ordering in the TV Guide."
            ) {
                SettingsCyclePill(
                    label = settings.groupsSortMode.label,
                    onClick = {
                        onSetGroupsSortMode(LiveSortMode.entries.nextCycled(settings.groupsSortMode))
                    },
                    testTag = "groups_sort_${settings.groupsSortMode.name}"
                )
            }
            SettingsRowDivider()
            SettingsInlineControlRow(
                title = "Channels Sorting",
                subtitle = "Click to cycle channel ordering within each group."
            ) {
                SettingsCyclePill(
                    label = settings.channelsSortMode.label,
                    onClick = {
                        onSetChannelsSortMode(LiveSortMode.entries.nextCycled(settings.channelsSortMode))
                    },
                    testTag = "channels_sort_${settings.channelsSortMode.name}"
                )
            }
        }
    }

    item(key = "appearance_channel_names_editor") {
        var prefixesDraft by remember(settings.channelPrefixesToRemove) {
            mutableStateOf(settings.channelPrefixesToRemove)
        }
        var suffixesDraft by remember(settings.channelSuffixesToRemove) {
            mutableStateOf(settings.channelSuffixesToRemove)
        }
        LaunchedEffect(prefixesDraft) {
            if (prefixesDraft != settings.channelPrefixesToRemove) {
                delay(400L)
                onSetChannelPrefixesToRemove(prefixesDraft)
            }
        }
        LaunchedEffect(suffixesDraft) {
            if (suffixesDraft != settings.channelSuffixesToRemove) {
                delay(400L)
                onSetChannelSuffixesToRemove(suffixesDraft)
            }
        }
        val sampleRaw = "NL | 4K | Sample Channel SD"
        val cleanedPreview = remember(sampleRaw, settings.channelNameEditorEnabled, prefixesDraft, suffixesDraft) {
            ChannelNameCleaner.clean(
                rawTitle = sampleRaw,
                enabled = settings.channelNameEditorEnabled,
                prefixesCsv = prefixesDraft,
                suffixesCsv = suffixesDraft
            )
        }

        Spacer(Modifier.height(10.dp))
        SettingsSurfaceGroup(
            modifier = Modifier.testTag("settings_channel_name_editor_panel")
        ) {
            SettingsSwitchRow(
                title = "Channel Names Editor",
                subtitle = "Strip country tags, quality badges, or suffixes from live channel names",
                checked = settings.channelNameEditorEnabled,
                onCheckedChange = onSetChannelNameEditorEnabled,
                testTag = "settings_channel_name_editor_switch"
            )
            SettingsRowDivider()
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsTextField(
                        value = prefixesDraft,
                        onValueChange = { prefixesDraft = it },
                        label = "Prefixes to remove",
                        placeholder = "NL | , 4K | ",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_channel_prefixes_input")
                    )
                    SettingsTextField(
                        value = suffixesDraft,
                        onValueChange = { suffixesDraft = it },
                        label = "Suffixes to remove",
                        placeholder = " SD, VIP",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_channel_suffixes_input")
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SettingsInputBg)
                        .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    ) {
                        Text(
                            text = "LIVE PREVIEW",
                            style = VortixMonoStyle.copy(fontSize = 10.sp, letterSpacing = 1.sp),
                            color = SettingsEyebrowColor
                        )
                        Text(
                            text = "$sampleRaw  →  $cleanedPreview",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (cleanedPreview != sampleRaw) DrmEmerald else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("settings_channel_name_preview")
                        )
                    }
                    VortixTvButton(
                        label = tr("and_save"),
                        compact = true,
                        primary = true,
                        onClick = {
                            onSetChannelPrefixesToRemove(prefixesDraft)
                            onSetChannelSuffixesToRemove(suffixesDraft)
                        },
                        modifier = Modifier.testTag("settings_channel_name_save_button")
                    )
                }
            }
        }
    }

    item(key = "appearance_sidebar_order") {
        val colors = LocalVortixColors.current
        val orderedSidebar = remember(settings.sidebarOrderCsv) {
            resolveSidebarDestinations(settings.sidebarOrderCsv)
        }
        SettingsGroupHeader(
            title = "Sidebar Navigation Order",
            subtitle = "Arrange navigation rail items in your preferred order",
            trailing = {
                VortixTvButton(
                    label = "Reset Default",
                    compact = true,
                    enabled = settings.sidebarOrderCsv.isNotBlank(),
                    onClick = { onSetSidebarOrderCsv("") },
                    modifier = Modifier.testTag("settings_sidebar_order_reset")
                )
            }
        )
        SettingsSurfaceGroup(
            modifier = Modifier.testTag("settings_sidebar_order_panel")
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoCol = maxWidth >= 560.dp
                if (twoCol) {
                    val rows = orderedSidebar.withIndex().toList().chunked(2)
                    Column {
                        rows.forEachIndexed { rIdx, pair ->
                            if (rIdx > 0) SettingsRowDivider()
                            Row(modifier = Modifier.fillMaxWidth()) {
                                pair.forEachIndexed { cIdx, indexedDest ->
                                    if (cIdx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(48.dp)
                                                .align(Alignment.CenterVertically)
                                                .background(SettingsRowDividerColor)
                                        )
                                    }
                                    SidebarOrderCompactRow(
                                        index = indexedDest.index,
                                        total = orderedSidebar.size,
                                        dest = indexedDest.value,
                                        accentColor = colors.accentGlow,
                                        onMoveUp = {
                                            val idx = indexedDest.index
                                            if (idx > 0) {
                                                val next = orderedSidebar.toMutableList()
                                                val moved = next.removeAt(idx)
                                                next.add(idx - 1, moved)
                                                onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                            }
                                        },
                                        onMoveDown = {
                                            val idx = indexedDest.index
                                            if (idx < orderedSidebar.lastIndex) {
                                                val next = orderedSidebar.toMutableList()
                                                val moved = next.removeAt(idx)
                                                next.add(idx + 1, moved)
                                                onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    orderedSidebar.forEachIndexed { idx, dest ->
                        if (idx > 0) SettingsRowDivider()
                        SidebarOrderCompactRow(
                            index = idx,
                            total = orderedSidebar.size,
                            dest = dest,
                            accentColor = colors.accentGlow,
                            onMoveUp = {
                                if (idx > 0) {
                                    val next = orderedSidebar.toMutableList()
                                    val moved = next.removeAt(idx)
                                    next.add(idx - 1, moved)
                                    onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                }
                            },
                            onMoveDown = {
                                if (idx < orderedSidebar.lastIndex) {
                                    val next = orderedSidebar.toMutableList()
                                    val moved = next.removeAt(idx)
                                    next.add(idx + 1, moved)
                                    onSetSidebarOrderCsv(next.joinToString(",") { it.name })
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    item(key = "appearance_oled_launcher") {
        SettingsGroupHeader(title = "Screen Protection & Launcher")
        SettingsSurfaceGroup {
            SettingsChoiceRow(
                title = tr("and_oled_burnin_clock"),
                options = listOf(0, 2, 5, 10, 15),
                selected = settings.oledIdleMinutes,
                labelOf = { mins -> if (mins == 0) tr("and_off") else tr("and_n_minutes", "n" to mins) },
                tagOf = { mins -> "oled_idle_$mins" },
                onSelect = onSetOledIdleMinutes,
                trailingHeader = {
                    VortixTvButton(
                        label = tr("and_preview"),
                        leadingIcon = Icons.Default.Tv,
                        compact = true,
                        onClick = onLaunchOledScreensaver
                    )
                }
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_low_ram_title"),
                subtitle = tr("and_low_ram_desc"),
                checked = settings.lowRamMode,
                onCheckedChange = onSetLowRamMode,
                testTag = "settings_low_ram_switch"
            )
            SettingsRowDivider()
            SettingsActionRow(
                title = tr("and_tv_home_channels"),
                subtitle = tr("and_tv_home_desc"),
                trailing = {
                    VortixTvButton(
                        label = tr("and_sync_tv_home"),
                        leadingIcon = Icons.Default.Sync,
                        compact = true,
                        onClick = onSyncTvHomeChannels,
                        modifier = Modifier.testTag("settings_sync_tv_channels_button")
                    )
                }
            )
        }
    }
}

@Composable
private fun SidebarOrderCompactRow(
    index: Int,
    total: Int,
    dest: VortixDestination,
    accentColor: Color,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("sidebar_order_row_${dest.name}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.weight(1f).padding(end = 6.dp)
        ) {
            Text(
                text = "${index + 1}",
                style = VortixMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                color = accentColor,
                modifier = Modifier.width(18.dp)
            )
            Icon(
                imageVector = dest.settingsIcon(),
                contentDescription = null,
                tint = SettingsEyebrowColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = dest.settingsLabel(),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            VortixTvIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = "Move ${dest.label} up",
                tint = if (index > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveUp,
                size = 30.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("sidebar_order_up_${dest.name}")
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = "Move ${dest.label} down",
                tint = if (index < total - 1) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveDown,
                size = 30.dp,
                iconSize = 15.dp,
                modifier = Modifier.testTag("sidebar_order_down_${dest.name}")
            )
        }
    }
}

// ============================================================================
// Section 4: LANGUAGE
// ============================================================================

private fun LazyListScope.languageSection(
    i18nState: VortixI18nState,
    onSetAppLanguage: (String) -> Unit
) {
    item(key = "language_picker") {
        val colors = LocalVortixColors.current
        var langSearch by remember { mutableStateOf("") }
        val filteredLanguages = remember(langSearch) {
            val q = langSearch.trim().lowercase(Locale.US)
            if (q.isEmpty()) {
                VortixI18n.SUPPORTED_LANGUAGES
            } else {
                VortixI18n.SUPPORTED_LANGUAGES.filter {
                    it.nativeName.lowercase(Locale.US).contains(q) ||
                        it.englishName.lowercase(Locale.US).contains(q) ||
                        it.code.lowercase(Locale.US).contains(q)
                }
            }
        }
        val systemMeta = remember { VortixI18n.getLanguageMeta(VortixI18n.resolveSystemLanguage()) }
        val isSystemSelected = i18nState.isSystemDefault
        val focusedFg = settingsFocusedFg(colors.focusedBorder)

        SettingsGroupHeader(
            title = tr("lang_section_title"),
            isFirst = true,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingsStatusPill(
                        text = tr("and_lang_count", "n" to VortixI18n.SUPPORTED_LANGUAGES.size),
                        tint = colors.accentGlow,
                        showDot = false
                    )
                    if (i18nState.isRtl) {
                        SettingsStatusPill(tr("and_lang_rtl_badge"), CatchUpSky, showDot = false)
                    }
                }
            }
        )

        SettingsSurfaceGroup(
            modifier = Modifier.testTag("settings_language_panel")
        ) {
            // System Default row
            var isSystemFocused by remember { mutableStateOf(false) }
            val sysShape = RoundedCornerShape(10.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .clip(sysShape)
                    .background(
                        when {
                            isSystemFocused -> colors.focusedBorder
                            isSystemSelected -> colors.accent.copy(alpha = 0.16f)
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = if (isSystemFocused) 1.5.dp else 0.dp,
                        color = if (isSystemFocused) colors.focusedBorder else Color.Transparent,
                        shape = sysShape
                    )
                    .onFocusChanged { isSystemFocused = it.isFocused }
                    .clickable { onSetAppLanguage(VortixI18n.SYSTEM_LANGUAGE_CODE) }
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .testTag("settings_lang_system")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = tr("and_lang_system"),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = if (isSystemFocused) focusedFg else Color.White
                    )
                    Text(
                        text = tr("and_lang_system_desc", "lang" to systemMeta.nativeName),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = if (isSystemFocused) focusedFg.copy(alpha = 0.72f) else SettingsEyebrowColor
                    )
                }
                if (isSystemSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = tr("and_selected"),
                        tint = if (isSystemFocused) focusedFg else DrmEmerald,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            SettingsRowDivider()

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                SettingsTextField(
                    value = langSearch,
                    onValueChange = { langSearch = it },
                    label = tr("and_lang_search_ph"),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SettingsEyebrowColor) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_lang_search_input")
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = if (maxWidth >= 560.dp) 3 else 2
                    val rows = remember(filteredLanguages, cols) { filteredLanguages.chunked(cols) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowLangs ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowLangs.forEach { lang ->
                                    val isSelected = !i18nState.isSystemDefault && i18nState.effectiveCode == lang.code
                                    var isFocused by remember { mutableStateOf(false) }
                                    val cellShape = RoundedCornerShape(10.dp)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(cellShape)
                                            .background(
                                                when {
                                                    isFocused -> colors.focusedBorder
                                                    isSelected -> colors.accent.copy(alpha = 0.20f)
                                                    else -> Color.White.copy(alpha = 0.035f)
                                                }
                                            )
                                            .border(
                                                width = if (isFocused) 1.5.dp else 1.dp,
                                                color = when {
                                                    isFocused -> colors.focusedBorder
                                                    isSelected -> colors.accent.copy(alpha = 0.65f)
                                                    else -> SettingsHairlineBorder
                                                },
                                                shape = cellShape
                                            )
                                            .onFocusChanged { isFocused = it.isFocused }
                                            .clickable { onSetAppLanguage(lang.code) }
                                            .padding(horizontal = 11.dp, vertical = 9.dp)
                                            .testTag("settings_lang_${lang.code}")
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                                        ) {
                                            Text(
                                                text = lang.nativeName,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                                                ),
                                                color = if (isFocused) focusedFg else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "${lang.englishName} • ${lang.code}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isFocused) focusedFg.copy(alpha = 0.72f) else SettingsEyebrowColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (lang.rtl) {
                                                    Text(
                                                        text = tr("and_lang_rtl_badge"),
                                                        style = VortixMonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                        color = if (isFocused) focusedFg else CatchUpSky
                                                    )
                                                }
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = tr("and_selected"),
                                                tint = if (isFocused) focusedFg else DrmEmerald,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                                repeat(cols - rowLangs.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// Section 5: PLAYBACK (Decoder/DRM, Streaming & Buffers, Audio, DVR)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.playbackSection(
    settings: VortixSettings,
    drmCapabilities: DeviceDrmCapabilities,
    speedDiagnosticReport: SpeedDiagnosticReport?,
    isRunningSpeedTest: Boolean,
    onRunSpeedDiagnostics: () -> Unit,
    onApplyRecommendedBuffer: () -> Unit,
    onProbeHardwareDrm: () -> Unit,
    onSetPreferHardwareDecoding: (Boolean) -> Unit,
    onSetAudioPassthroughEnabled: (Boolean) -> Unit,
    onSetAutoFrameRate: (Boolean) -> Unit,
    onSetNonSeamlessAutoFrameRate: (Boolean) -> Unit,
    onSetAutoReconnect: (Boolean) -> Unit,
    onSetAutoPlayNext: (Boolean) -> Unit,
    onSetAutoRotatePlayerLandscape: (Boolean) -> Unit,
    onSetPreferredStreamFormat: (StreamOutputFormat) -> Unit,
    onSetBufferProfile: (BufferProfile) -> Unit,
    onSetExternalPlayerMode: (ExternalPlayerMode) -> Unit,
    onSetTimeshiftBufferMinutes: (Int) -> Unit,
    onSetDefaultAspectMode: (String) -> Unit,
    onSetUserAgentPreset: (UserAgentPreset) -> Unit,
    onSetPreferredAudioLanguage: (String) -> Unit,
    onSetAudioSyncOffsetMs: (Long) -> Unit,
    onSetSkipIntroSeconds: (Int) -> Unit,
    onPickDvrFolder: () -> Unit,
    onResetDvrFolder: () -> Unit,
    onSetDvrStartPaddingMinutes: (Int) -> Unit,
    onSetDvrEndPaddingMinutes: (Int) -> Unit
) {
    item(key = "playback_engine_status") {
        val ffmpegReady = remember { VortixPlayerFactory.detectFfmpegAudioAvailable() }
        SettingsGroupHeader(title = tr("and_video_decoder_drm"), isFirst = true)
        SettingsSurfaceGroup {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (ffmpegReady) DrmEmerald else SettingsEyebrowColor)
                        )
                        Text(
                            text = if (ffmpegReady) {
                                "FFmpeg Audio: Active (AC3 • E-AC3 • DTS • TrueHD • FLAC)"
                            } else {
                                "FFmpeg Audio: Hardware / Platform Decoders"
                            },
                            style = VortixMonoStyle.copy(fontSize = 12.sp),
                            color = if (ffmpegReady) DrmEmerald else SettingsEyebrowColor,
                            modifier = Modifier.testTag("settings_ffmpeg_status")
                        )
                    }
                    if (drmCapabilities.isProbed) {
                        Text(
                            text = "Widevine ${drmCapabilities.widevineSecurityLevel} • PlayReady ${if (drmCapabilities.playReadySupported) "Supported" else "Unavailable"} • ClearKey ${if (drmCapabilities.clearKeySupported) "Supported" else "Off"}",
                            style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                            color = SettingsEyebrowColor
                        )
                    }
                }
                VortixTvButton(
                    label = if (drmCapabilities.isProbed) tr("and_recheck_drm") else tr("and_check_drm"),
                    compact = true,
                    onClick = onProbeHardwareDrm,
                    modifier = Modifier.testTag("probe_drm_button")
                )
            }
        }
    }

    item(key = "playback_streaming_buffers") {
        val externalModes = remember {
            listOf(
                ExternalPlayerMode.OFF to "Off",
                ExternalPlayerMode.ALWAYS to "Always",
                ExternalPlayerMode.VOD_ONLY to "VOD Only",
                ExternalPlayerMode.LIVE_ONLY to "Live Only"
            )
        }

        SettingsGroupHeader(title = "Streaming & Buffers")
        SettingsSurfaceGroup {
            SettingsChoiceRow(
                title = tr("and_xtream_live_format"),
                options = StreamOutputFormat.entries,
                selected = settings.preferredStreamFormat,
                labelOf = { it.label },
                tagOf = { "stream_fmt_${it.name}" },
                onSelect = onSetPreferredStreamFormat
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_buffer_size"),
                options = BufferProfile.entries,
                selected = settings.bufferProfile,
                labelOf = { it.localizedName() },
                tagOf = { "buffer_profile_${it.name}" },
                onSelect = onSetBufferProfile
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "External Player Mode",
                options = externalModes,
                selected = externalModes.firstOrNull { it.first == settings.externalPlayerMode } ?: externalModes.first(),
                isSelectedPredicate = { pair, _ -> pair.first == settings.externalPlayerMode },
                labelOf = { it.second },
                tagOf = { "external_player_${it.first.name}" },
                onSelect = { onSetExternalPlayerMode(it.first) }
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Audio Passthrough (AC3 / EAC3 / DTS)",
                subtitle = "Route surround bitstreams directly to HDMI ARC / AVR receiver",
                checked = settings.audioPassthroughEnabled,
                onCheckedChange = onSetAudioPassthroughEnabled,
                testTag = "settings_audio_passthrough_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_hw_video_decoding"),
                checked = settings.preferHardwareDecoding,
                onCheckedChange = onSetPreferHardwareDecoding,
                testTag = "settings_hw_decode_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_afr_title"),
                subtitle = tr("and_afr_desc"),
                checked = settings.autoFrameRateEnabled,
                onCheckedChange = onSetAutoFrameRate,
                testTag = "settings_afr_switch"
            )
            if (settings.autoFrameRateEnabled) {
                SettingsRowDivider()
                SettingsSwitchRow(
                    title = tr("and_non_seamless_afr_title"),
                    subtitle = tr("and_non_seamless_afr_desc"),
                    checked = settings.nonSeamlessAutoFrameRate,
                    onCheckedChange = onSetNonSeamlessAutoFrameRate,
                    testTag = "settings_non_seamless_afr_switch"
                )
            }
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_auto_reconnect_drop"),
                checked = settings.autoReconnectStream,
                onCheckedChange = onSetAutoReconnect,
                testTag = "settings_autoreconnect_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_autoplay_next_vod"),
                checked = settings.autoPlayNextEpisode,
                onCheckedChange = onSetAutoPlayNext,
                testTag = "settings_autoplay_next_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_auto_rotate_phone"),
                checked = settings.autoRotatePlayerLandscape,
                onCheckedChange = onSetAutoRotatePlayerLandscape,
                testTag = "settings_auto_rotate_switch"
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_timeshift_buffer_title"),
                options = listOf(0, 5, 15, 30),
                selected = settings.timeshiftBufferMinutes,
                labelOf = { mins -> if (mins == 0) tr("and_off") else tr("and_n_minutes", "n" to mins) },
                tagOf = { mins -> "timeshift_buf_$mins" },
                onSelect = onSetTimeshiftBufferMinutes
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("default_aspect_label"),
                options = VideoAspectMode.entries,
                selected = VideoAspectMode.entries.firstOrNull { it.name == settings.defaultAspectModeName } ?: VideoAspectMode.FIT,
                isSelectedPredicate = { mode, _ -> mode.name == settings.defaultAspectModeName },
                labelOf = { it.label },
                onSelect = { onSetDefaultAspectMode(it.name) }
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_http_ua_preset"),
                options = UserAgentPreset.entries,
                selected = settings.userAgentPreset,
                labelOf = { it.label },
                tagOf = { "ua_${it.name}" },
                onSelect = onSetUserAgentPreset
            )
        }
    }

    item(key = "playback_speed_diagnostics") {
        val colors = LocalVortixColors.current
        SettingsGroupHeader(
            title = tr("and_speed_diag_title"),
            subtitle = tr("and_speed_diag_desc")
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_speed_diagnostics_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wide = maxWidth >= 380.dp
                    if (wide) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = speedDiagnosticReport?.ratingLabel ?: "IPTV Connection Benchmark",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (speedDiagnosticReport != null) DrmEmerald else Color.White
                                )
                                Text(
                                    text = speedDiagnosticReport?.summary
                                        ?: "Runs 3 lightweight latency probes and a 2 MB download burst.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = SettingsEyebrowColor
                                )
                            }
                            VortixTvButton(
                                label = if (isRunningSpeedTest) "Testing…" else "Run Speed Test",
                                leadingIcon = Icons.Rounded.Speed,
                                primary = true,
                                compact = true,
                                enabled = !isRunningSpeedTest,
                                onClick = onRunSpeedDiagnostics,
                                modifier = Modifier.testTag("settings_run_speed_test_button")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = speedDiagnosticReport?.ratingLabel ?: "IPTV Connection Benchmark",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                                color = if (speedDiagnosticReport != null) DrmEmerald else Color.White
                            )
                            Text(
                                text = speedDiagnosticReport?.summary
                                    ?: "Runs 3 lightweight latency probes and a 2 MB download burst.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = SettingsEyebrowColor
                            )
                            VortixTvButton(
                                label = if (isRunningSpeedTest) "Testing…" else "Run Speed Test",
                                leadingIcon = Icons.Rounded.Speed,
                                primary = true,
                                compact = true,
                                enabled = !isRunningSpeedTest,
                                onClick = onRunSpeedDiagnostics,
                                modifier = Modifier.testTag("settings_run_speed_test_button")
                            )
                        }
                    }
                }

                if (isRunningSpeedTest) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.accentGlow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Measuring ping, jitter, and streaming throughput…",
                            style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                            color = colors.accentGlow
                        )
                    }
                } else if (speedDiagnosticReport != null) {
                    SettingsRowDivider()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DOWNLOAD", style = MaterialTheme.typography.labelSmall, color = SettingsEyebrowColor)
                            Text(
                                text = String.format(Locale.US, "%.1f Mbps", speedDiagnosticReport.downloadMbps),
                                style = VortixMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("LATENCY", style = MaterialTheme.typography.labelSmall, color = SettingsEyebrowColor)
                            Text(
                                text = "${speedDiagnosticReport.latencyMs} ms",
                                style = VortixMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("JITTER", style = MaterialTheme.typography.labelSmall, color = SettingsEyebrowColor)
                            Text(
                                text = "${speedDiagnosticReport.jitterMs} ms",
                                style = VortixMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Recommended Buffer: ${speedDiagnosticReport.recommendedBuffer.localizedName()}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = CatchUpSky
                        )
                        if (settings.bufferProfile != speedDiagnosticReport.recommendedBuffer) {
                            VortixTvButton(
                                label = "Apply Recommended",
                                leadingIcon = Icons.Default.Check,
                                compact = true,
                                onClick = onApplyRecommendedBuffer,
                                modifier = Modifier.testTag("settings_apply_recommended_buffer_button")
                            )
                        } else {
                            SettingsStatusPill("Active", DrmEmerald)
                        }
                    }
                }
            }
        }
    }

    item(key = "playback_audio_tracks") {
        SettingsGroupHeader(title = "Audio & Track Preferences")
        SettingsSurfaceGroup {
            SettingsChoiceRow(
                title = tr("pref_audio_lang"),
                options = TRACK_LANGUAGE_OPTIONS,
                selected = TRACK_LANGUAGE_OPTIONS.firstOrNull {
                    it.first.equals(settings.preferredAudioLanguage, ignoreCase = true)
                } ?: TRACK_LANGUAGE_OPTIONS.first(),
                isSelectedPredicate = { opt, _ -> settings.preferredAudioLanguage.equals(opt.first, ignoreCase = true) },
                labelOf = { (code, label) -> if (code.isEmpty()) tr("and_auto_stream_default") else label },
                tagOf = { (code, _) -> "pref_audio_${code.ifEmpty { "auto" }}" },
                onSelect = { onSetPreferredAudioLanguage(it.first) }
            )
            SettingsRowDivider()
            SettingsStepperRow(
                label = tr("and_audio_sync"),
                valueText = if (settings.audioSyncOffsetMs == 0L) "0 ms" else String.format(Locale.US, "%+d ms", settings.audioSyncOffsetMs),
                onDecrement = { onSetAudioSyncOffsetMs((settings.audioSyncOffsetMs - 25L).coerceAtLeast(-500L)) },
                onIncrement = { onSetAudioSyncOffsetMs((settings.audioSyncOffsetMs + 25L).coerceAtMost(500L)) },
                sliderValue = settings.audioSyncOffsetMs.toFloat(),
                sliderRange = -500f..500f,
                onSliderChange = { onSetAudioSyncOffsetMs((it / 25f).toLong() * 25L) },
                sliderTestTag = "settings_audio_sync_slider"
            )
            SettingsRowDivider()
            SettingsStepperRow(
                label = tr("and_skip_intro_jump"),
                valueText = "${settings.skipIntroSeconds} s",
                onDecrement = { onSetSkipIntroSeconds((settings.skipIntroSeconds - 5).coerceAtLeast(15)) },
                onIncrement = { onSetSkipIntroSeconds((settings.skipIntroSeconds + 5).coerceAtMost(180)) },
                sliderValue = settings.skipIntroSeconds.toFloat(),
                sliderRange = 15f..180f,
                onSliderChange = { onSetSkipIntroSeconds((it / 5f).toInt() * 5) },
                sliderTestTag = "settings_skip_intro_slider"
            )
        }
    }

    item(key = "playback_dvr") {
        val folderDisplay = remember(settings.dvrFolderTreeUri) {
            formatSafTreeUriDisplay(settings.dvrFolderTreeUri)
        }
        SettingsGroupHeader(title = "DVR & Recordings")
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_dvr_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Recordings Folder",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text = folderDisplay,
                    style = VortixMonoStyle.copy(fontSize = 12.sp),
                    color = if (settings.dvrFolderTreeUri.isNotBlank()) DrmEmerald else SettingsEyebrowColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("settings_dvr_folder_path")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = "Choose Folder",
                        leadingIcon = Icons.Default.FolderOpen,
                        primary = true,
                        compact = true,
                        onClick = onPickDvrFolder,
                        modifier = Modifier.testTag("settings_dvr_choose_folder_button")
                    )
                    VortixTvButton(
                        label = "Reset to Internal",
                        compact = true,
                        enabled = settings.dvrFolderTreeUri.isNotBlank(),
                        onClick = onResetDvrFolder,
                        modifier = Modifier.testTag("settings_dvr_reset_folder_button")
                    )
                }
            }
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Start Recording Padding",
                options = listOf(0, 1, 2, 3, 5, 10),
                selected = settings.dvrStartPaddingMinutes,
                labelOf = { "${it}m" },
                tagOf = { "dvr_start_pad_$it" },
                onSelect = onSetDvrStartPaddingMinutes
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "End Recording Padding",
                options = listOf(0, 2, 5, 10, 15, 30),
                selected = settings.dvrEndPaddingMinutes,
                labelOf = { "${it}m" },
                tagOf = { "dvr_end_pad_$it" },
                onSelect = onSetDvrEndPaddingMinutes
            )
        }
    }
}

// ============================================================================
// Section 6: EPG (Refresh & Offset, External XMLTV, Recent & Catch-Up History)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.epgSection(
    settings: VortixSettings,
    epgSources: List<EpgSourceEntity>,
    onSetEpgUpdateHours: (Int) -> Unit,
    onSetUpdateEpgOnPlaylistChange: (Boolean) -> Unit,
    onSetEpgOffsetMinutes: (Int) -> Unit,
    onSetAutoTuneReminders: (Boolean) -> Unit,
    onRefreshAllEpg: () -> Unit,
    onClearEpgCache: () -> Unit,
    onAddEpgSource: (String, String) -> Unit,
    onMoveEpgSourcePriority: (EpgSourceEntity, Boolean) -> Unit,
    onToggleEpgSourceEnabled: (EpgSourceEntity) -> Unit,
    onRefreshEpgSource: (EpgSourceEntity) -> Unit,
    onDeleteEpgSource: (EpgSourceEntity) -> Unit,
    onSetRecentChannelsCount: (Int) -> Unit,
    onSetHistoryRetentionDays: (Int) -> Unit,
    onSetHistoryMinWatchSeconds: (Int) -> Unit
) {
    item(key = "epg_refresh_offset") {
        val offsetHrs = settings.epgOffsetMinutes / 60f
        val offsetText = if (settings.epgOffsetMinutes == 0) tr("and_epg_provider_time")
        else String.format(Locale.US, "%+.1f hrs", offsetHrs)

        SettingsGroupHeader(title = "Refresh & Offset", isFirst = true)
        SettingsSurfaceGroup {
            SettingsChoiceRow(
                title = tr("and_auto_update_interval"),
                options = listOf(0, 1, 4, 6, 8, 12, 24),
                selected = settings.epgUpdateHours,
                labelOf = { hrs -> if (hrs == 0) tr("and_manual") else "${hrs}h" },
                tagOf = { hrs -> "epg_update_hours_$hrs" },
                onSelect = onSetEpgUpdateHours
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Update EPG on Playlist Change",
                subtitle = "Automatically refresh program guide whenever playlists are synced or edited",
                checked = settings.updateEpgOnPlaylistChange,
                onCheckedChange = onSetUpdateEpgOnPlaylistChange,
                testTag = "settings_epg_on_playlist_change_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_auto_tune_reminders_title"),
                subtitle = tr("and_auto_tune_reminders_desc"),
                checked = settings.autoTuneReminders,
                onCheckedChange = onSetAutoTuneReminders,
                testTag = "settings_auto_tune_reminders_switch"
            )
            SettingsRowDivider()
            SettingsStepperRow(
                label = tr("and_epg_offset"),
                valueText = offsetText,
                onDecrement = { onSetEpgOffsetMinutes((settings.epgOffsetMinutes - 30).coerceAtLeast(-720)) },
                onIncrement = { onSetEpgOffsetMinutes((settings.epgOffsetMinutes + 30).coerceAtMost(720)) },
                sliderValue = settings.epgOffsetMinutes.toFloat(),
                sliderRange = -720f..720f,
                onSliderChange = { onSetEpgOffsetMinutes((it / 30f).toInt() * 30) },
                sliderTestTag = "settings_epg_offset_slider"
            )
            SettingsRowDivider()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                VortixTvButton(
                    label = tr("and_update_epg_now"),
                    leadingIcon = Icons.Default.Refresh,
                    primary = true,
                    compact = true,
                    onClick = onRefreshAllEpg,
                    modifier = Modifier.testTag("settings_refresh_epg_button")
                )
                VortixTvButton(
                    label = tr("and_clear_epg_cache"),
                    leadingIcon = Icons.Default.DeleteSweep,
                    compact = true,
                    onClick = onClearEpgCache,
                    modifier = Modifier.testTag("settings_clear_epg_button")
                )
            }
        }
    }

    item(key = "epg_external_xmltv") {
        var epgNameDraft by remember { mutableStateOf("") }
        var epgUrlDraft by remember { mutableStateOf("") }
        val orderedSources = remember(epgSources) {
            epgSources.sortedWith(compareBy<EpgSourceEntity> { it.priority }.thenBy { it.id })
        }

        SettingsGroupHeader(
            title = tr("and_ext_epg_sources_n", "n" to orderedSources.size),
            subtitle = tr("and_ext_epg_desc")
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_epg_sources_panel")) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactRow = maxWidth < 460.dp
                Column {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SettingsTextField(
                                value = epgNameDraft,
                                onValueChange = { epgNameDraft = it },
                                label = tr("and_source_name_lbl"),
                                placeholder = "XMLTV",
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("settings_epg_source_name_input")
                            )
                            SettingsTextField(
                                value = epgUrlDraft,
                                onValueChange = { epgUrlDraft = it },
                                label = tr("and_xmltv_url_lbl"),
                                placeholder = "https://.../epg.xml.gz",
                                modifier = Modifier
                                    .weight(1.45f)
                                    .testTag("settings_epg_source_url_input")
                            )
                        }
                        VortixTvButton(
                            label = tr("and_add_epg_source"),
                            leadingIcon = Icons.Default.Add,
                            primary = true,
                            compact = true,
                            enabled = epgUrlDraft.isNotBlank(),
                            onClick = {
                                val cleanUrl = epgUrlDraft.trim()
                                if (cleanUrl.isNotEmpty()) {
                                    val cleanName = epgNameDraft.trim().ifBlank { "External EPG #${orderedSources.size + 1}" }
                                    onAddEpgSource(cleanName, cleanUrl)
                                    epgNameDraft = ""
                                    epgUrlDraft = ""
                                }
                            },
                            modifier = Modifier.testTag("settings_add_epg_source_button")
                        )
                    }

                    if (orderedSources.isEmpty()) {
                        SettingsRowDivider()
                        Text(
                            text = tr("and_no_ext_epg"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = SettingsEyebrowColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    } else {
                        orderedSources.forEachIndexed { index, src ->
                            SettingsRowDivider()
                            EpgSourceRow(
                                index = index,
                                totalCount = orderedSources.size,
                                source = src,
                                compactRow = compactRow,
                                onMoveUp = { onMoveEpgSourcePriority(src, true) },
                                onMoveDown = { onMoveEpgSourcePriority(src, false) },
                                onToggleEnabled = { onToggleEpgSourceEnabled(src) },
                                onRefresh = { onRefreshEpgSource(src) },
                                onDelete = { onDeleteEpgSource(src) }
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "epg_recent_history") {
        SettingsGroupHeader(title = "Recent Channels & Catch-Up History")
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_recent_history_panel")) {
            SettingsChoiceRow(
                title = "Recent Channels Count",
                options = listOf(5, 10, 15, 20),
                selected = settings.recentChannelsCount,
                labelOf = { "$it" },
                tagOf = { "recent_channels_count_$it" },
                onSelect = onSetRecentChannelsCount
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Catch-Up History Retention",
                options = listOf(1, 3, 7, 14, 30),
                selected = settings.historyRetentionDays,
                labelOf = { "${it}d" },
                tagOf = { "history_retention_days_$it" },
                onSelect = onSetHistoryRetentionDays
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "History Min Watch Time",
                options = listOf(5, 10, 30, 60),
                selected = settings.historyMinWatchSeconds,
                labelOf = { "${it}s" },
                tagOf = { "history_min_watch_$it" },
                onSelect = onSetHistoryMinWatchSeconds
            )
        }
    }
}

// ============================================================================
// Section 7: REMOTE (OSD & Zap Timing, Hardware Remote Remapping)
// ============================================================================

private fun LazyListScope.remoteSection(
    settings: VortixSettings,
    onSetZapDebounce: (Int) -> Unit,
    onSetOsdTimeoutSeconds: (Int) -> Unit,
    onSetShowPlayerClock: (Boolean) -> Unit,
    onSetConfirmBackToExit: (Boolean) -> Unit,
    onSetMinimizeToMiniPlayerOnBack: (Boolean) -> Unit,
    onPickRemoteKey: (RemoteButtonKey) -> Unit,
    onResetRemoteKeyBindings: () -> Unit,
    onPickTvGuideKey: (TvGuideButtonKey) -> Unit,
    onResetTvGuideKeyBindings: () -> Unit
) {
    item(key = "remote_osd_zap") {
        SettingsGroupHeader(title = "OSD & Zap Timing", isFirst = true)
        SettingsSurfaceGroup {
            SettingsStepperRow(
                label = tr("and_channel_zap_delay"),
                valueText = "${settings.zapDebounceMs} ms",
                onDecrement = { onSetZapDebounce((settings.zapDebounceMs - 50).coerceAtLeast(150)) },
                onIncrement = { onSetZapDebounce((settings.zapDebounceMs + 50).coerceAtMost(800)) },
                sliderValue = settings.zapDebounceMs.toFloat(),
                sliderRange = 150f..800f,
                onSliderChange = { onSetZapDebounce((it / 50f).toInt() * 50) }
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = tr("and_osd_autohide"),
                options = listOf(3, 5, 8, 12),
                selected = settings.osdTimeoutSeconds,
                labelOf = { sec -> tr("and_n_seconds", "n" to sec) },
                onSelect = onSetOsdTimeoutSeconds
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_show_clock_player"),
                checked = settings.showPlayerClock,
                onCheckedChange = onSetShowPlayerClock,
                testTag = "settings_player_clock_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_confirm_back_exit"),
                checked = settings.confirmBackToExit,
                onCheckedChange = onSetConfirmBackToExit,
                testTag = "settings_confirm_exit_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_minimize_back"),
                subtitle = tr("and_minimize_back_desc"),
                checked = settings.minimizeToMiniPlayerOnBack,
                onCheckedChange = onSetMinimizeToMiniPlayerOnBack,
                testTag = "settings_miniplayer_back_switch"
            )
        }
    }

    item(key = "remote_hardware_remapping") {
        var remoteTab by remember { mutableStateOf(0) }
        val playerBindings = remember(settings.remoteKeyBindingsJson) {
            RemoteKeyBindings.parse(settings.remoteKeyBindingsJson)
        }
        val guideBindings = remember(settings.tvGuideKeyBindingsJson) {
            TvGuideKeyBindings.parse(settings.tvGuideKeyBindingsJson)
        }

        SettingsGroupHeader(
            title = "Hardware Remote Remapping",
            trailing = {
                VortixTvButton(
                    label = tr("km_btn_reset"),
                    compact = true,
                    onClick = {
                        if (remoteTab == 0) onResetRemoteKeyBindings()
                        else onResetTvGuideKeyBindings()
                    },
                    modifier = Modifier.testTag("settings_reset_remote_bindings_button")
                )
            }
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_remote_remapping_panel")) {
            // Segmented Pill Switcher: Player Remote (16) / TV Guide Remote (9)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                SettingsSegmentChip(
                    label = "Player Remote",
                    countBadge = "${RemoteButtonKey.entries.size}",
                    selected = remoteTab == 0,
                    onClick = { remoteTab = 0 },
                    modifier = Modifier.testTag("remote_tab_player")
                )
                SettingsSegmentChip(
                    label = "TV Guide Remote",
                    countBadge = "${TvGuideButtonKey.entries.size}",
                    selected = remoteTab == 1,
                    onClick = { remoteTab = 1 },
                    modifier = Modifier.testTag("remote_tab_tv_guide")
                )
            }

            if (remoteTab == 0) {
                RemoteButtonKey.entries.forEach { key ->
                    SettingsRowDivider()
                    val target = RemoteKeyBindings.resolve(key, playerBindings)
                    val isCustomized = target != RemoteActionTarget.DEFAULT
                    SettingsActionRow(
                        title = key.localizedLabel(),
                        value = target.localizedLabel(),
                        valueAccent = isCustomized,
                        onClick = { onPickRemoteKey(key) },
                        testTag = "remote_bind_${key.name}"
                    )
                }
            } else {
                TvGuideButtonKey.entries.forEach { key ->
                    SettingsRowDivider()
                    val target = TvGuideKeyBindings.resolve(key, guideBindings)
                    val isCustomized = target != TvGuideActionTarget.DEFAULT
                    SettingsActionRow(
                        title = key.label,
                        value = target.label,
                        valueAccent = isCustomized,
                        onClick = { onPickTvGuideKey(key) },
                        testTag = "tvguide_bind_${key.name}"
                    )
                }
            }
        }
    }

    item(key = "remote_shortcuts_reference") {
        SettingsGroupHeader(title = tr("and_tv_shortcuts_title"))
        SettingsSurfaceGroup {
            SettingsKeyValueRow("DPAD Up / Down • CH+/−", "${tr("and_act_next_ch")} / ${tr("and_act_prev_ch")}")
            SettingsRowDivider()
            SettingsKeyValueRow("DPAD Left (${tr("mode_live")})", tr("and_act_groups_ov"))
            SettingsRowDivider()
            SettingsKeyValueRow("DPAD Left / Right (VOD)", "−10s / +10s")
            SettingsRowDivider()
            SettingsKeyValueRow("0–9", tr("channels"))
            SettingsRowDivider()
            SettingsKeyValueRow("OK / Center", tr("and_act_show_osd"))
            SettingsRowDivider()
            SettingsKeyValueRow("INFO / I", tr("and_act_telemetry"))
        }
    }
}

// ============================================================================
// Section 8: SUBTITLES (3-Tab Underline Bar, Live Preview, Online Search)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.subtitlesSection(
    settings: VortixSettings,
    activeSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onSetPreferredSubtitleLanguage: (String) -> Unit,
    onSetSubtitleEncoding: (SubtitleEncoding) -> Unit,
    onSetSubtitleFontSize: (Int) -> Unit,
    onSetSubtitleBgOpacity: (Float) -> Unit,
    onSetSubtitleOffsetMs: (Long) -> Unit,
    onSetSubtitleFontFamily: (SubtitleFontFamily) -> Unit,
    onSetSubtitleTextColorHex: (Long) -> Unit,
    onSetSubtitleEdgeStyle: (SubtitleEdgeStyle) -> Unit,
    onSetSubtitlePosition: (SubtitlePosition) -> Unit,
    onSetDualSubtitlesEnabled: (Boolean) -> Unit,
    onSetOnlineSubtitlesFreeEnabled: (Boolean) -> Unit,
    onSetOnlineSubtitlesAutoFetch: (Boolean) -> Unit,
    onSetOpenSubtitlesApiKey: (String) -> Unit,
    onTestOnlineSubtitles: (Boolean, String) -> Unit
) {
    // 3-Tab Underline Bar
    item(key = "subtitles_tab_bar") {
        val colors = LocalVortixColors.current
        val tabs = remember {
            listOf(
                "Appearance & Style",
                "Languages & Sync",
                "Online Search (Free)"
            )
        }
        val barShape = RoundedCornerShape(12.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 14.dp)
                .clip(barShape)
                .background(SettingsSurfaceBase.copy(alpha = 0.92f))
                .border(1.dp, SettingsHairlineBorder, barShape)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            tabs.forEachIndexed { idx, tabLabel ->
                val isSelected = activeSubTab == idx
                var isFocused by remember { mutableStateOf(false) }
                val tabShape = RoundedCornerShape(9.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(tabShape)
                        .background(
                            if (isFocused) colors.focusedBorder.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isFocused) 1.5.dp else 0.dp,
                            color = if (isFocused) colors.focusedBorder else Color.Transparent,
                            shape = tabShape
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable(role = Role.Tab) { onSelectSubTab(idx) }
                        .padding(top = 10.dp, start = 8.dp, end = 8.dp)
                        .testTag("settings_sub_tab_$idx")
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected || isFocused) Color.White else SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(if (isSelected) colors.accent else Color.Transparent)
                    )
                }
            }
        }
    }

    when (activeSubTab) {
        0 -> {
            // TAB 0: Appearance & Style — Live Preview Card + 4-Row Caption Styling Card
            item(key = "subtitles_tab0_appearance") {
                val colors = LocalVortixColors.current
                val sizePresets = remember {
                    listOf(
                        "Small (14sp)" to 14,
                        "Medium (18sp)" to 18,
                        "Large (24sp)" to 24,
                        "Extra Large (30sp)" to 30
                    )
                }
                val currentSizePreset = remember(settings.subtitleFontSizeSp) {
                    sizePresets.minBy { abs(it.second - settings.subtitleFontSizeSp) }
                }
                val textColorPresets = remember {
                    listOf(
                        "White" to 0xFFFFFFFFL,
                        "Yellow" to 0xFFFDE047L,
                        "Cyan" to 0xFF67E8F9L,
                        "Mint Green" to 0xFF86EFACL,
                        "Warm Peach" to 0xFFFDBA74L
                    )
                }

                // Live Subtitle Preview Card (height = 112.dp, dark cinema slate-navy gradient)
                val previewAlignment = when (settings.subtitlePosition) {
                    SubtitlePosition.BOTTOM -> Alignment.BottomCenter
                    SubtitlePosition.MIDDLE -> Alignment.Center
                    SubtitlePosition.TOP -> Alignment.TopCenter
                }
                val previewFontFamily = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> FontFamily.SansSerif
                    SubtitleFontFamily.SANS -> FontFamily.SansSerif
                    SubtitleFontFamily.SERIF -> FontFamily.Serif
                    SubtitleFontFamily.MONO -> FontFamily.Monospace
                }
                val previewFontWeight = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> FontWeight.Medium
                    else -> FontWeight.SemiBold
                }
                val previewLetterSpacing = when (settings.subtitleFontFamily) {
                    SubtitleFontFamily.ROUNDED -> 0.35.sp
                    SubtitleFontFamily.MONO -> 0.sp
                    else -> 0.1.sp
                }
                val previewTextColor = Color(settings.subtitleTextColorHex)
                val previewShadow = when (settings.subtitleEdgeStyle) {
                    SubtitleEdgeStyle.NONE -> null
                    SubtitleEdgeStyle.OUTLINE -> Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 2f
                    )
                    SubtitleEdgeStyle.DROP_SHADOW -> Shadow(
                        color = Color.Black.copy(alpha = 0.92f),
                        offset = Offset(2.5f, 3f),
                        blurRadius = 5f
                    )
                    SubtitleEdgeStyle.RAISED -> Shadow(
                        color = Color.Black.copy(alpha = 0.88f),
                        offset = Offset(1.5f, 2.5f),
                        blurRadius = 2f
                    )
                    SubtitleEdgeStyle.DEPRESSED -> Shadow(
                        color = Color.Black.copy(alpha = 0.90f),
                        offset = Offset(-1.5f, -2f),
                        blurRadius = 2f
                    )
                }
                val previewTextStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = previewFontFamily,
                    fontWeight = previewFontWeight,
                    fontSize = settings.subtitleFontSizeSp.coerceIn(12, 30).sp,
                    letterSpacing = previewLetterSpacing,
                    shadow = previewShadow,
                    textAlign = TextAlign.Center
                )
                val previewShape = RoundedCornerShape(14.dp)

                Box(
                    contentAlignment = previewAlignment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(previewShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0A1322),
                                    Color(0xFF122038),
                                    Color(0xFF090F1A)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.12f), previewShape)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("settings_sub_live_preview")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF04070D).copy(alpha = settings.subtitleBgOpacity.coerceIn(0f, 1f)))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        val previewSample = "Live Subtitle Preview — VortixTV Cinema"
                        Box(contentAlignment = Alignment.Center) {
                            if (settings.subtitleEdgeStyle == SubtitleEdgeStyle.OUTLINE) {
                                Text(
                                    text = previewSample,
                                    style = previewTextStyle.copy(
                                        shadow = null,
                                        drawStyle = Stroke(width = 4f, join = StrokeJoin.Round)
                                    ),
                                    color = Color.Black.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (settings.subtitleEdgeStyle == SubtitleEdgeStyle.RAISED) {
                                Text(
                                    text = previewSample,
                                    style = previewTextStyle.copy(
                                        shadow = Shadow(
                                            color = Color.White.copy(alpha = 0.35f),
                                            offset = Offset(-1f, -1f),
                                            blurRadius = 1f
                                        )
                                    ),
                                    color = Color.Transparent,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = previewSample,
                                style = previewTextStyle,
                                color = previewTextColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (settings.dualSubtitlesEnabled) {
                            Text(
                                text = "Secondary subtitle track preview",
                                style = previewTextStyle.copy(
                                    fontSize = (settings.subtitleFontSizeSp * 0.72f).coerceIn(10f, 18f).sp
                                ),
                                color = previewTextColor.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                SettingsGroupHeader(title = "Caption styling")
                SettingsSurfaceGroup {
                    // Row 1: Font & Size (Two SettingsCyclePill buttons)
                    SettingsInlineControlRow(
                        title = "Font & Size",
                        subtitle = "Typography family and scale for rendered captions (also adjustable live in the player)."
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsCyclePill(
                                label = settings.subtitleFontFamily.label,
                                onClick = {
                                    onSetSubtitleFontFamily(
                                        SubtitleFontFamily.entries.nextCycled(settings.subtitleFontFamily)
                                    )
                                },
                                testTag = "settings_sub_font_family_pill"
                            )
                            SettingsCyclePill(
                                label = currentSizePreset.first,
                                onClick = {
                                    val next = sizePresets.nextCycled(currentSizePreset)
                                    onSetSubtitleFontSize(next.second)
                                },
                                testTag = "settings_sub_size_slider"
                            )
                        }
                    }

                    SettingsRowDivider()

                    // Row 2: Text color & edge style (5 circular dots + Edge Style SettingsCyclePill)
                    SettingsInlineControlRow(
                        title = "Text color & edge style",
                        subtitle = "Choose caption text tint and drop-shadow / outline style.",
                        breakpoint = 560.dp
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            textColorPresets.forEach { (colorName, hex) ->
                                SettingsColorDot(
                                    color = Color(hex),
                                    selected = settings.subtitleTextColorHex == hex,
                                    contentDescription = colorName,
                                    dotSize = 24.dp,
                                    onClick = { onSetSubtitleTextColorHex(hex) },
                                    modifier = Modifier.testTag(
                                        "settings_sub_color_${colorName.lowercase(Locale.US).replace(' ', '_')}"
                                    )
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            SettingsCyclePill(
                                label = settings.subtitleEdgeStyle.label,
                                onClick = {
                                    onSetSubtitleEdgeStyle(
                                        SubtitleEdgeStyle.entries.nextCycled(settings.subtitleEdgeStyle)
                                    )
                                },
                                testTag = "settings_sub_edge_style_pill"
                            )
                        }
                    }

                    SettingsRowDivider()

                    // Row 3: Position & backdrop opacity (Position SettingsCyclePill + Opacity Slider with D-Pad support)
                    val opacityPct = (settings.subtitleBgOpacity.coerceIn(0f, 1f) * 100f).roundToInt()
                    SettingsInlineControlRow(
                        title = "Position & backdrop opacity",
                        subtitle = "Box opacity: $opacityPct%",
                        breakpoint = 540.dp
                    ) {
                        var sliderFocused by remember { mutableStateOf(false) }
                        val sliderWrapShape = RoundedCornerShape(10.dp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsCyclePill(
                                label = settings.subtitlePosition.label,
                                onClick = {
                                    onSetSubtitlePosition(
                                        SubtitlePosition.entries.nextCycled(settings.subtitlePosition)
                                    )
                                },
                                testTag = "settings_sub_position_pill"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(38.dp)
                                    .clip(sliderWrapShape)
                                    .background(
                                        if (sliderFocused) colors.focusedBorder.copy(alpha = 0.14f)
                                        else Color.White.copy(alpha = 0.03f)
                                    )
                                    .border(
                                        width = if (sliderFocused) 2.dp else 1.dp,
                                        color = if (sliderFocused) colors.focusedBorder else Color.White.copy(alpha = 0.10f),
                                        shape = sliderWrapShape
                                    )
                                    .onFocusChanged { sliderFocused = it.isFocused }
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                        when (ev.key) {
                                            Key.DirectionLeft -> {
                                                if (settings.subtitleBgOpacity > 0.001f) {
                                                    val next = ((settings.subtitleBgOpacity - 0.1f) * 10f)
                                                        .roundToInt() / 10f
                                                    onSetSubtitleBgOpacity(next.coerceIn(0f, 1f))
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            Key.DirectionRight -> {
                                                if (settings.subtitleBgOpacity < 0.999f) {
                                                    val next = ((settings.subtitleBgOpacity + 0.1f) * 10f)
                                                        .roundToInt() / 10f
                                                    onSetSubtitleBgOpacity(next.coerceIn(0f, 1f))
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                            else -> false
                                        }
                                    }
                                    .clickable {
                                        val steps = listOf(0.0f, 0.25f, 0.50f, 0.75f, 1.0f)
                                        val currentStep = steps.minBy { abs(it - settings.subtitleBgOpacity) }
                                        onSetSubtitleBgOpacity(steps.nextCycled(currentStep))
                                    }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Slider(
                                    value = settings.subtitleBgOpacity.coerceIn(0f, 1f),
                                    onValueChange = { raw ->
                                        val snapped = (raw * 20f).roundToInt() / 20f
                                        onSetSubtitleBgOpacity(snapped.coerceIn(0f, 1f))
                                    },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = colors.accent,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusProperties { canFocus = false }
                                        .testTag("settings_sub_opacity_slider")
                                )
                            }
                        }
                    }

                    SettingsRowDivider()

                    // Row 4: Dual Subtitles Mode
                    SettingsSwitchRow(
                        title = "Dual Subtitles Mode",
                        subtitle = "Render a primary and secondary external subtitle track simultaneously.",
                        checked = settings.dualSubtitlesEnabled,
                        onCheckedChange = onSetDualSubtitlesEnabled,
                        testTag = "settings_dual_subtitles_switch"
                    )
                }
            }
        }

        1 -> {
            // TAB 1: Languages & Sync
            item(key = "subtitles_tab1_languages_sync") {
                val selectedLangOption = remember(settings.preferredSubtitleLanguage) {
                    TRACK_LANGUAGE_OPTIONS.firstOrNull {
                        it.first.equals(settings.preferredSubtitleLanguage, ignoreCase = true)
                    } ?: TRACK_LANGUAGE_OPTIONS.first()
                }
                val selectedLangLabel = if (selectedLangOption.first.isEmpty()) {
                    tr("and_off")
                } else {
                    selectedLangOption.second
                }

                SettingsGroupHeader(title = "Languages & Sync", isFirst = true)
                SettingsSurfaceGroup {
                    SettingsInlineControlRow(
                        title = tr("pref_sub_lang"),
                        subtitle = "Click to cycle preferred subtitle track language."
                    ) {
                        SettingsCyclePill(
                            label = selectedLangLabel,
                            onClick = {
                                val next = TRACK_LANGUAGE_OPTIONS.nextCycled(selectedLangOption)
                                onSetPreferredSubtitleLanguage(next.first)
                            },
                            testTag = "pref_sub_${selectedLangOption.first.ifEmpty { "off" }}"
                        )
                    }

                    SettingsRowDivider()

                    SettingsInlineControlRow(
                        title = tr("and_default_encoding"),
                        subtitle = "Character encoding for external .srt / .ass subtitle files."
                    ) {
                        SettingsCyclePill(
                            label = settings.subtitleEncoding.label,
                            onClick = {
                                onSetSubtitleEncoding(
                                    SubtitleEncoding.entries.nextCycled(settings.subtitleEncoding)
                                )
                            },
                            testTag = "sub_enc_${settings.subtitleEncoding.name}"
                        )
                    }

                    SettingsRowDivider()

                    SettingsStepperRow(
                        label = "Default Subtitle Timing Offset",
                        valueText = String.format(Locale.US, "%+.2fs", settings.subtitleOffsetMs / 1000f),
                        onDecrement = {
                            onSetSubtitleOffsetMs((settings.subtitleOffsetMs - 250L).coerceAtLeast(-5000L))
                        },
                        onIncrement = {
                            onSetSubtitleOffsetMs((settings.subtitleOffsetMs + 250L).coerceAtMost(5000L))
                        },
                        sliderValue = settings.subtitleOffsetMs.toFloat(),
                        sliderRange = -5000f..5000f,
                        onSliderChange = { onSetSubtitleOffsetMs((it / 250f).toLong() * 250L) },
                        sliderTestTag = "settings_sub_offset_slider"
                    )
                }
            }
        }

        else -> {
            // TAB 2: Online Search (Free) + Optional OpenSubtitles.com API Key
            item(key = "subtitles_tab2_online_search") {
                var isEditingOpenSubsKey by remember { mutableStateOf(false) }
                var openSubsKeyDraft by remember(settings.openSubtitlesApiKey) {
                    mutableStateOf(settings.openSubtitlesApiKey)
                }
                val hasOpenSubsKey = settings.openSubtitlesApiKey.isNotBlank()

                SettingsGroupHeader(
                    title = "Online Subtitle Providers",
                    isFirst = true
                )
                SettingsSurfaceGroup(modifier = Modifier.testTag("settings_online_subs_panel")) {
                    // Row 1: Free Online Subtitles Fetch (with green Free Active pill when ON)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        val colors = LocalVortixColors.current
                        var isFreeFocused by remember { mutableStateOf(false) }
                        val rowShape = RoundedCornerShape(10.dp)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(
                                    if (isFreeFocused) colors.focusedBorder.copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isFreeFocused) 1.5.dp else 0.dp,
                                    color = if (isFreeFocused) colors.focusedBorder else Color.Transparent,
                                    shape = rowShape
                                )
                                .onFocusChanged { isFreeFocused = it.isFocused }
                                .clickable {
                                    onSetOnlineSubtitlesFreeEnabled(!settings.onlineSubtitlesFreeEnabled)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("settings_online_subs_free_switch")
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Free Online Subtitles Fetch",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (settings.onlineSubtitlesFreeEnabled) {
                                        SettingsStatusPill(text = "Free Active", tint = DrmEmerald)
                                    }
                                }
                                Text(
                                    text = "Search community subtitle catalogs (Wyzie & OpenSubtitles public) with zero API key required.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    ),
                                    color = SettingsEyebrowColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = settings.onlineSubtitlesFreeEnabled,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accent,
                                    uncheckedThumbColor = Color(0xFFCBD5E1),
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
                                    uncheckedBorderColor = Color.White.copy(alpha = 0.20f)
                                )
                            )
                        }
                    }

                    SettingsRowDivider()

                    // Row 2: Auto-Fetch Subtitles on VOD Start
                    SettingsSwitchRow(
                        title = "Auto-Fetch Subtitles on VOD Start",
                        subtitle = "Automatically search and attach matching subtitles when opening a movie or episode.",
                        checked = settings.onlineSubtitlesAutoFetch,
                        onCheckedChange = onSetOnlineSubtitlesAutoFetch,
                        testTag = "settings_online_subs_autofetch_switch"
                    )

                    SettingsRowDivider()

                    // Row 3: OpenSubtitles.com API Key (Optional) — Masked preview + Expandable editor on click
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "OpenSubtitles.com API Key (Optional)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            if (hasOpenSubsKey) {
                                SettingsStatusPill(text = "API Key Set", tint = DrmEmerald)
                            } else {
                                SettingsStatusPill(
                                    text = "Optional — Higher Quota",
                                    tint = SettingsEyebrowColor,
                                    showDot = false
                                )
                            }
                        }

                        Text(
                            text = if (hasOpenSubsKey) {
                                "API Key: ${maskSecretKey(settings.openSubtitlesApiKey)}"
                            } else {
                                "Optional personal REST v1 key for higher daily download limits."
                            },
                            style = if (hasOpenSubsKey) {
                                VortixMonoStyle.copy(fontSize = 11.5.sp)
                            } else {
                                MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp)
                            },
                            color = if (hasOpenSubsKey) Color.White.copy(alpha = 0.88f) else SettingsEyebrowColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (hasOpenSubsKey) {
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(SettingsInputBg)
                                    .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(9.dp))
                                    .padding(horizontal = 11.dp, vertical = 9.dp)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VortixTvButton(
                                label = if (isEditingOpenSubsKey) "Hide Editor" else "Edit API Key",
                                leadingIcon = Icons.Default.Edit,
                                compact = true,
                                onClick = { isEditingOpenSubsKey = !isEditingOpenSubsKey },
                                modifier = Modifier.testTag("settings_opensubs_edit_key_button")
                            )
                            VortixTvButton(
                                label = "Test Subtitle Search",
                                leadingIcon = Icons.Default.Search,
                                primary = true,
                                compact = true,
                                onClick = {
                                    onTestOnlineSubtitles(
                                        settings.onlineSubtitlesFreeEnabled,
                                        openSubsKeyDraft.trim().ifBlank { settings.openSubtitlesApiKey }
                                    )
                                },
                                modifier = Modifier.testTag("settings_opensubs_test_button")
                            )
                        }

                        if (isEditingOpenSubsKey) {
                            SettingsTextField(
                                value = openSubsKeyDraft,
                                onValueChange = { openSubsKeyDraft = it },
                                label = "OpenSubtitles.com API Key",
                                placeholder = "Paste your OpenSubtitles REST v1 API key",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_opensubs_key_input")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VortixTvButton(
                                    label = tr("and_save"),
                                    primary = true,
                                    compact = true,
                                    onClick = {
                                        onSetOpenSubtitlesApiKey(openSubsKeyDraft.trim())
                                        isEditingOpenSubsKey = false
                                    },
                                    modifier = Modifier.testTag("settings_opensubs_save_button")
                                )
                                if (openSubsKeyDraft.isNotBlank() || hasOpenSubsKey) {
                                    VortixTvButton(
                                        label = "Clear",
                                        compact = true,
                                        onClick = {
                                            openSubsKeyDraft = ""
                                            onSetOpenSubtitlesApiKey("")
                                            isEditingOpenSubsKey = false
                                        },
                                        modifier = Modifier.testTag("settings_opensubs_clear_button")
                                    )
                                }
                                VortixTvButton(
                                    label = tr("btn_cancel"),
                                    compact = true,
                                    onClick = {
                                        openSubsKeyDraft = settings.openSubtitlesApiKey
                                        isEditingOpenSubsKey = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// Section 9: PARENTAL (PIN & Locks, Custom Groups, Hidden Channels, Playlist Groups)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.parentalSection(
    settings: VortixSettings,
    categories: List<CategoryEntity>,
    customGroups: List<CustomGroupEntity>,
    hiddenChannels: List<StreamItemEntity>,
    categorySearch: String,
    onCategorySearchChange: (String) -> Unit,
    onOpenPinSetup: () -> Unit,
    onToggleParentalLock: (Boolean) -> Unit,
    onSetRequirePinForSettings: (Boolean) -> Unit,
    onSetRequirePinForChannelOptions: (Boolean) -> Unit,
    onReorderCustomGroup: (CustomGroupEntity, Boolean) -> Unit,
    onToggleCustomGroupHidden: (CustomGroupEntity) -> Unit,
    onToggleCustomGroupLocked: (CustomGroupEntity) -> Unit,
    onDeleteCustomGroup: (Long) -> Unit,
    onUnhideChannel: (StreamItemEntity) -> Unit,
    onUnhideAllChannels: () -> Unit,
    onBulkSetCategoriesHidden: (List<Long>, Boolean, String) -> Unit,
    onReorderCategory: (CategoryEntity, Boolean) -> Unit,
    onToggleCatPin: (CategoryEntity) -> Unit,
    onToggleCatHide: (CategoryEntity) -> Unit,
    onToggleCatLock: (CategoryEntity) -> Unit
) {
    item(key = "parental_pin_locks") {
        SettingsGroupHeader(
            title = "PIN & Locks",
            isFirst = true,
            trailing = {
                VortixTvButton(
                    label = if (settings.parentalPin.isEmpty()) tr("and_set_pin") else tr("and_change_pin"),
                    compact = true,
                    onClick = onOpenPinSetup,
                    modifier = Modifier.testTag("setup_pin_button")
                )
            }
        )
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_require_pin_locked"),
                subtitle = if (settings.parentalPin.length == 4) {
                    "Current PIN verification required to disable or change"
                } else {
                    "Set a 4-digit PIN to protect locked groups"
                },
                checked = settings.parentalLockEnabled,
                onCheckedChange = onToggleParentalLock,
                testTag = "settings_parental_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Require PIN for Settings",
                subtitle = "Prompt for Parental PIN before opening Settings",
                checked = settings.requirePinForSettings,
                onCheckedChange = onSetRequirePinForSettings,
                testTag = "settings_pin_for_settings_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Require PIN for Channel Options",
                subtitle = "Prompt for Parental PIN before editing or hiding channels",
                checked = settings.requirePinForChannelOptions,
                onCheckedChange = onSetRequirePinForChannelOptions,
                testTag = "settings_pin_for_channel_options_switch"
            )
        }
    }

    item(key = "parental_custom_groups") {
        SettingsGroupHeader(title = "Custom Groups (${customGroups.size})")
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_custom_groups_panel")) {
            if (customGroups.isEmpty()) {
                Text(
                    text = "No custom groups yet. Create custom groups from TV Guide channel options.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            } else {
                customGroups.forEachIndexed { idx, group ->
                    if (idx > 0) SettingsRowDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("custom_group_row_${group.id}")
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (group.isHidden) SettingsStatusPill("Hidden", RatingGold, showDot = false)
                                if (group.isLocked) SettingsStatusPill("Locked", DrmEmerald, showDot = false)
                            }
                            Text(
                                text = "Order #${idx + 1}",
                                style = VortixMonoStyle.copy(fontSize = 11.sp),
                                color = SettingsEyebrowColor
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowUpward,
                                contentDescription = "Move ${group.name} up",
                                tint = if (idx > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { if (idx > 0) onReorderCustomGroup(group, true) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_up_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowDownward,
                                contentDescription = "Move ${group.name} down",
                                tint = if (idx < customGroups.lastIndex) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { if (idx < customGroups.lastIndex) onReorderCustomGroup(group, false) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_down_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.VisibilityOff,
                                contentDescription = tr("and_hide_action"),
                                tint = if (group.isHidden) RatingGold else SettingsEyebrowColor,
                                selected = group.isHidden,
                                onClick = { onToggleCustomGroupHidden(group) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_hide_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Lock,
                                contentDescription = tr("and_lock_action"),
                                tint = if (group.isLocked) DrmEmerald else SettingsEyebrowColor,
                                selected = group.isLocked,
                                onClick = { onToggleCustomGroupLocked(group) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_lock_${group.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = "Delete ${group.name}",
                                tint = ErrorRedBright.copy(alpha = 0.90f),
                                onClick = { onDeleteCustomGroup(group.id) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("custom_group_delete_${group.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "parental_hidden_channels") {
        SettingsGroupHeader(
            title = tr("and_hidden_channels_n", "n" to hiddenChannels.size),
            trailing = if (hiddenChannels.isNotEmpty()) {
                {
                    VortixTvButton(
                        label = tr("and_restore_all"),
                        leadingIcon = Icons.Default.Visibility,
                        compact = true,
                        onClick = onUnhideAllChannels,
                        modifier = Modifier.testTag("settings_unhide_all_button")
                    )
                }
            } else null
        )
        SettingsSurfaceGroup {
            if (hiddenChannels.isEmpty()) {
                Text(
                    text = tr("and_no_hidden_channels"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            } else {
                hiddenChannels.take(40).forEachIndexed { idx, ch ->
                    if (idx > 0) SettingsRowDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ch.categoryName.isNotBlank()) {
                                Text(
                                    text = ch.categoryName,
                                    style = VortixMonoStyle.copy(fontSize = 11.sp),
                                    color = SettingsEyebrowColor
                                )
                            }
                        }
                        VortixTvButton(
                            label = tr("and_restore"),
                            leadingIcon = Icons.Default.Visibility,
                            compact = true,
                            onClick = { onUnhideChannel(ch) },
                            modifier = Modifier.testTag("unhide_channel_${ch.id}")
                        )
                    }
                }
            }
        }
    }

    val prefixGroups = QuickCleanPrefixUtil.groupCategoriesByPrefix(categories)
    if (prefixGroups.isNotEmpty()) {
        item(key = "parental_quick_clean_prefixes") {
            SettingsGroupHeader(
                title = tr("and_quick_clean_title"),
                subtitle = tr("and_quick_clean_desc")
            )
            SettingsSurfaceGroup(modifier = Modifier.testTag("settings_quick_clean_panel")) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    prefixGroups.take(24).forEach { group ->
                        val allHidden = group.visibleCount == 0
                        val badgeLabel = if (allHidden) {
                            "${group.prefix} (${group.categoryIds.size} hidden)"
                        } else {
                            "${group.prefix} (${group.visibleCount}/${group.categoryIds.size})"
                        }
                        VortixTvButton(
                            label = badgeLabel,
                            leadingIcon = if (allHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            primary = !allHidden,
                            compact = true,
                            onClick = {
                                onBulkSetCategoriesHidden(
                                    group.categoryIds,
                                    !allHidden,
                                    group.displayLabel
                                )
                            },
                            modifier = Modifier.testTag("quick_clean_prefix_${group.prefix}")
                        )
                    }
                }
            }
        }
    }

    val matchingCats = run {
        val q = categorySearch.trim().lowercase(Locale.US)
        if (q.isEmpty()) categories else categories.filter { it.name.lowercase(Locale.US).contains(q) }
    }
    item(key = "manage_groups_header") {
        SettingsGroupHeader(
            title = tr("and_manage_groups_n", "n" to matchingCats.size),
            subtitle = if (settings.groupsSortMode == LiveSortMode.MANUAL) {
                "Manual sort active — use arrows to reorder playlist categories"
            } else {
                "Tip: switch Groups Sorting to Manual in Appearance to reorder categories"
            }
        )
        if (categories.size > 10 || matchingCats.isEmpty()) {
            SettingsSurfaceGroup {
                if (categories.size > 10) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        SettingsTextField(
                            value = categorySearch,
                            onValueChange = onCategorySearchChange,
                            label = tr("and_search_groups_ph"),
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SettingsEyebrowColor) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (matchingCats.isEmpty()) {
                    if (categories.size > 10) SettingsRowDivider()
                    Text(
                        text = tr("and_no_matching_groups"),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = SettingsEyebrowColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }
            if (matchingCats.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (matchingCats.isNotEmpty()) {
        val isManualOrder = settings.groupsSortMode == LiveSortMode.MANUAL
        itemsIndexed(matchingCats, key = { _, cat -> "manage_cat_${cat.id}" }) { idx, cat ->
            val colors = LocalVortixColors.current
            val isFirstRow = idx == 0
            val isLastRow = idx == matchingCats.lastIndex
            val rowShape = RoundedCornerShape(
                topStart = if (isFirstRow) 14.dp else 0.dp,
                topEnd = if (isFirstRow) 14.dp else 0.dp,
                bottomStart = if (isLastRow) 14.dp else 0.dp,
                bottomEnd = if (isLastRow) 14.dp else 0.dp
            )
            val surfaceAlpha = colors.glassPanel.alpha.coerceAtLeast(0.86f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(SettingsSurfaceBase.copy(alpha = surfaceAlpha))
                    .border(
                        width = if (isFirstRow || isLastRow) 1.dp else 0.dp,
                        color = SettingsHairlineBorder,
                        shape = rowShape
                    )
            ) {
                if (!isFirstRow) SettingsRowDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = cat.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = cat.contentType.label,
                            style = VortixMonoStyle.copy(fontSize = 11.sp),
                            color = SettingsEyebrowColor
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isManualOrder) {
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowUpward,
                                contentDescription = "Move ${cat.name} up",
                                tint = if (idx > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { onReorderCategory(cat, true) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("manage_cat_up_${cat.id}")
                            )
                            VortixTvIconButton(
                                icon = Icons.Default.ArrowDownward,
                                contentDescription = "Move ${cat.name} down",
                                tint = if (idx < matchingCats.lastIndex) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                                onClick = { onReorderCategory(cat, false) },
                                size = 34.dp,
                                iconSize = 17.dp,
                                modifier = Modifier.testTag("manage_cat_down_${cat.id}")
                            )
                        }
                        VortixTvIconButton(
                            icon = Icons.Default.PushPin,
                            contentDescription = tr("and_pin_action"),
                            tint = if (cat.isPinned) colors.accentGlow else SettingsEyebrowColor,
                            selected = cat.isPinned,
                            onClick = { onToggleCatPin(cat) },
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                        VortixTvIconButton(
                            icon = Icons.Default.VisibilityOff,
                            contentDescription = tr("and_hide_action"),
                            tint = if (cat.isHidden) RatingGold else SettingsEyebrowColor,
                            selected = cat.isHidden,
                            onClick = { onToggleCatHide(cat) },
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                        VortixTvIconButton(
                            icon = Icons.Default.Lock,
                            contentDescription = tr("and_lock_action"),
                            tint = if (cat.isLocked) DrmEmerald else SettingsEyebrowColor,
                            selected = cat.isLocked,
                            onClick = { onToggleCatLock(cat) },
                            size = 34.dp,
                            iconSize = 17.dp
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// Section 10: BACKUP (Storage, Local JSON, WebDAV Cloud Sync)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.backupSection(
    settings: VortixSettings,
    offlineStorageMb: Float,
    dvrStorageMb: Float,
    isCloudSyncing: Boolean,
    cloudSyncStatusText: String,
    vtx1GeneratedCode: String,
    onGenerateVtx1SyncCode: () -> Unit,
    onImportVtx1SyncCode: (String) -> Unit,
    onScanVtx1QrCamera: () -> Unit,
    onImportVtx1QrImage: () -> Unit,
    onSaveNasShareConfig: (String, String, String, Boolean, Boolean) -> Unit,
    onTestNasShareConnection: (String, String, String) -> Unit,
    onUploadBackupToNasNow: (String, String, String) -> Unit,
    nasStatusText: String,
    onShowStatus: (String) -> Unit,
    onTriggerExport: () -> Unit,
    onTriggerImport: () -> Unit,
    onSetWebDavAutoSync: (Boolean) -> Unit,
    onTestWebDavConnection: (String, String, String) -> Unit,
    onPushCloudSync: (String, String, String) -> Unit,
    onPullCloudSync: (String, String, String) -> Unit
) {
    item(key = "backup_storage") {
        SettingsGroupHeader(title = tr("and_on_device_storage"), isFirst = true)
        SettingsSurfaceGroup {
            SettingsKeyValueRow(
                keyText = tr("and_offline_downloads"),
                valueText = String.format(Locale.US, "%.1f MB", offlineStorageMb),
                monoValue = true
            )
            SettingsRowDivider()
            SettingsKeyValueRow(
                keyText = tr("and_dvr_recordings"),
                valueText = String.format(Locale.US, "%.1f MB", dvrStorageMb),
                monoValue = true
            )
        }
    }

    item(key = "backup_local_json") {
        SettingsGroupHeader(title = tr("and_set_backup_restore"))
        SettingsSurfaceGroup {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = tr("and_backup_desc"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = SettingsEyebrowColor
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = tr("and_export_json"),
                        leadingIcon = Icons.Default.Backup,
                        primary = true,
                        compact = true,
                        onClick = onTriggerExport,
                        modifier = Modifier.testTag("export_backup_button")
                    )
                    VortixTvButton(
                        label = tr("and_restore_json"),
                        leadingIcon = Icons.Default.Restore,
                        compact = true,
                        onClick = onTriggerImport,
                        modifier = Modifier.testTag("import_backup_button")
                    )
                }
            }
        }
    }

    item(key = "backup_vtx1_sync") {
        val context = LocalContext.current
        val colors = LocalVortixColors.current
        var showImportEditor by remember { mutableStateOf(false) }
        var importCodeDraft by remember { mutableStateOf("") }

        SettingsGroupHeader(
            title = tr("and_vtx1_sync_title"),
            subtitle = tr("and_vtx1_sync_desc")
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_vtx1_sync_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = "Generate VTX1 Code",
                        leadingIcon = Icons.Default.QrCode2,
                        primary = true,
                        compact = true,
                        onClick = onGenerateVtx1SyncCode,
                        modifier = Modifier.testTag("settings_generate_vtx1_button")
                    )
                    if (vtx1GeneratedCode.isNotBlank()) {
                        VortixTvButton(
                            label = "Copy Code",
                            leadingIcon = Icons.Default.Code,
                            compact = true,
                            onClick = {
                                val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("VortixTV VTX1 Sync Code", vtx1GeneratedCode))
                                onShowStatus("Copied VTX1 sync code to clipboard")
                            },
                            modifier = Modifier.testTag("settings_copy_vtx1_button")
                        )
                    }
                    VortixTvButton(
                        label = if (showImportEditor) "Hide Import" else "Import VTX1 Code",
                        leadingIcon = Icons.Default.Restore,
                        compact = true,
                        onClick = { showImportEditor = !showImportEditor },
                        modifier = Modifier.testTag("settings_toggle_import_vtx1_button")
                    )
                    VortixTvButton(
                        label = "Scan VTX1 QR",
                        leadingIcon = Icons.Default.QrCode2,
                        compact = true,
                        onClick = onScanVtx1QrCamera,
                        modifier = Modifier.testTag("settings_scan_vtx1_qr_button")
                    )
                    VortixTvButton(
                        label = "Import QR Image",
                        leadingIcon = Icons.Default.FolderOpen,
                        compact = true,
                        onClick = onImportVtx1QrImage,
                        modifier = Modifier.testTag("settings_import_vtx1_qr_image_button")
                    )
                }

                if (vtx1GeneratedCode.isNotBlank()) {
                    val vtx1Qr = remember(vtx1GeneratedCode) {
                        if (vtx1GeneratedCode.length <= 2400) {
                            runCatching { LanRemoteSetupServer.encodeQrMatrix(vtx1GeneratedCode, 45) }.getOrNull()
                        } else null
                    }
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 420.dp && vtx1Qr != null
                        if (sideBySide) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                QrCodeBox(qrMatrix = vtx1Qr, sizeDp = 136)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Scan from VortixTV on Phone, Windows, or Tizen",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SettingsInputBg)
                                            .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = vtx1GeneratedCode,
                                            style = VortixMonoStyle.copy(fontSize = 11.sp),
                                            color = colors.accentGlow,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("settings_vtx1_code_preview")
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (vtx1Qr != null) {
                                    QrCodeBox(qrMatrix = vtx1Qr, sizeDp = 136)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SettingsInputBg)
                                        .border(1.dp, SettingsHairlineBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = vtx1GeneratedCode,
                                        style = VortixMonoStyle.copy(fontSize = 11.sp),
                                        color = colors.accentGlow,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("settings_vtx1_code_preview")
                                    )
                                }
                            }
                        }
                    }
                }

                if (showImportEditor) {
                    SettingsRowDivider()
                    SettingsTextField(
                        value = importCodeDraft,
                        onValueChange = { importCodeDraft = it },
                        label = "Paste VTX1: Sync Code",
                        placeholder = "VTX1:eJz...",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_import_vtx1_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VortixTvButton(
                            label = "Sync & Import Code",
                            leadingIcon = Icons.Default.Check,
                            primary = true,
                            compact = true,
                            enabled = importCodeDraft.isNotBlank(),
                            onClick = {
                                onImportVtx1SyncCode(importCodeDraft)
                                importCodeDraft = ""
                                showImportEditor = false
                            },
                            modifier = Modifier.testTag("settings_submit_vtx1_button")
                        )
                    }
                }
            }
        }
    }

    item(key = "backup_nas_share") {
        val colors = LocalVortixColors.current
        var showNasEditor by remember { mutableStateOf(false) }
        var nasUrlDraft by remember(settings.nasShareUrl) { mutableStateOf(settings.nasShareUrl) }
        var nasUserDraft by remember(settings.nasShareUsername) { mutableStateOf(settings.nasShareUsername) }
        var nasPassDraft by remember(settings.nasSharePassword) { mutableStateOf(settings.nasSharePassword) }

        SettingsGroupHeader(
            title = tr("and_nas_share_title"),
            subtitle = "Auto-upload DVR recordings & backups to a LAN Synology, QNAP, TrueNAS, or WebDAV/HTTP NAS share",
            trailing = if (settings.nasShareUrl.isNotBlank()) {
                { SettingsStatusPill("Configured", DrmEmerald) }
            } else null
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_nas_share_panel")) {
            SettingsSwitchRow(
                title = tr("and_nas_auto_dvr"),
                subtitle = "Copy finished .ts recordings to VortixTV-DVR/ on your NAS share",
                checked = settings.nasAutoUploadDvr,
                onCheckedChange = { enabled ->
                    onSaveNasShareConfig(
                        nasUrlDraft.trim(),
                        nasUserDraft.trim(),
                        nasPassDraft,
                        enabled,
                        settings.nasAutoUploadBackup
                    )
                },
                testTag = "settings_nas_auto_dvr_switch"
            )
            SettingsRowDivider()
            SettingsSwitchRow(
                title = tr("and_nas_auto_backup"),
                subtitle = "Mirror JSON backups to your configured network share",
                checked = settings.nasAutoUploadBackup,
                onCheckedChange = { enabled ->
                    onSaveNasShareConfig(
                        nasUrlDraft.trim(),
                        nasUserDraft.trim(),
                        nasPassDraft,
                        settings.nasAutoUploadDvr,
                        enabled
                    )
                },
                testTag = "settings_nas_auto_backup_switch"
            )
            SettingsRowDivider()
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (settings.nasShareUrl.isNotBlank() && !showNasEditor) {
                    Text(
                        text = settings.nasShareUrl,
                        style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                        color = colors.accentGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = if (showNasEditor) "Done Editing" else if (settings.nasShareUrl.isBlank()) "Configure NAS Share" else "Edit NAS Share",
                        leadingIcon = Icons.Default.Edit,
                        compact = true,
                        onClick = { showNasEditor = !showNasEditor },
                        modifier = Modifier.testTag("settings_nas_edit_button")
                    )
                    VortixTvButton(
                        label = "Test Share",
                        leadingIcon = Icons.Default.Sync,
                        compact = true,
                        enabled = nasUrlDraft.isNotBlank(),
                        onClick = { onTestNasShareConnection(nasUrlDraft.trim(), nasUserDraft.trim(), nasPassDraft) },
                        modifier = Modifier.testTag("settings_nas_test_button")
                    )
                    VortixTvButton(
                        label = "Upload Backup Now",
                        leadingIcon = Icons.Default.CloudUpload,
                        primary = true,
                        compact = true,
                        enabled = nasUrlDraft.isNotBlank(),
                        onClick = { onUploadBackupToNasNow(nasUrlDraft.trim(), nasUserDraft.trim(), nasPassDraft) },
                        modifier = Modifier.testTag("settings_nas_upload_backup_button")
                    )
                }

                if (showNasEditor) {
                    SettingsTextField(
                        value = nasUrlDraft,
                        onValueChange = { nasUrlDraft = it },
                        label = "NAS WebDAV / HTTP Share URL",
                        placeholder = "http://192.168.1.50:5005/VortixTV/",
                        modifier = Modifier.fillMaxWidth().testTag("settings_nas_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        SettingsTextField(
                            value = nasUserDraft,
                            onValueChange = { nasUserDraft = it },
                            label = tr("username"),
                            modifier = Modifier.weight(1f).testTag("settings_nas_user_input")
                        )
                        SettingsTextField(
                            value = nasPassDraft,
                            onValueChange = { nasPassDraft = it },
                            label = tr("password"),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.weight(1f).testTag("settings_nas_pass_input")
                        )
                    }
                    VortixTvButton(
                        label = "Save NAS Share",
                        leadingIcon = Icons.Default.Check,
                        primary = true,
                        compact = true,
                        onClick = {
                            onSaveNasShareConfig(
                                nasUrlDraft.trim(),
                                nasUserDraft.trim(),
                                nasPassDraft,
                                settings.nasAutoUploadDvr,
                                settings.nasAutoUploadBackup
                            )
                            showNasEditor = false
                        },
                        modifier = Modifier.testTag("settings_nas_save_button")
                    )
                }

                if (nasStatusText.isNotBlank()) {
                    Text(
                        text = nasStatusText,
                        style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                        color = colors.accentGlow,
                        modifier = Modifier.testTag("settings_nas_status_text")
                    )
                }
            }
        }
    }

    item(key = "backup_webdav") {
        val colors = LocalVortixColors.current
        var urlDraft by remember(settings.webdavUrl) { mutableStateOf(settings.webdavUrl) }
        var userDraft by remember(settings.webdavUsername) { mutableStateOf(settings.webdavUsername) }
        var passDraft by remember(settings.webdavPassword) { mutableStateOf(settings.webdavPassword) }
        val lastSyncFormatted = remember(settings.webdavLastSyncMs, settings.use24HourClock) {
            if (settings.webdavLastSyncMs > 0L) {
                val pattern = if (settings.use24HourClock) "MMM d, yyyy • HH:mm" else "MMM d, yyyy • h:mm a"
                SimpleDateFormat(pattern, Locale.getDefault()).format(Date(settings.webdavLastSyncMs))
            } else ""
        }

        SettingsGroupHeader(
            title = tr("and_cloud_sync_title"),
            subtitle = tr("and_cloud_sync_desc"),
            trailing = if (settings.webdavUrl.isNotBlank()) {
                { SettingsStatusPill(tr("status_configured"), DrmEmerald) }
            } else null
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_webdav_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SettingsTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = tr("and_webdav_url"),
                    placeholder = "https://cloud.example.com/dav/VortixTV/",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_webdav_url_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SettingsTextField(
                        value = userDraft,
                        onValueChange = { userDraft = it },
                        label = tr("username"),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_webdav_user_input")
                    )
                    SettingsTextField(
                        value = passDraft,
                        onValueChange = { passDraft = it },
                        label = tr("password"),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_webdav_pass_input")
                    )
                }
            }

            SettingsRowDivider()

            SettingsSwitchRow(
                title = tr("and_auto_sync_launch"),
                checked = settings.webdavAutoSyncEnabled,
                onCheckedChange = onSetWebDavAutoSync,
                testTag = "settings_webdav_autosync_switch"
            )

            SettingsRowDivider()

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VortixTvButton(
                        label = tr("btn_test_connection"),
                        leadingIcon = Icons.Default.Sync,
                        compact = true,
                        enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                        onClick = { onTestWebDavConnection(urlDraft.trim(), userDraft.trim(), passDraft) },
                        modifier = Modifier.testTag("settings_webdav_test_button")
                    )
                    VortixTvButton(
                        label = tr("and_push_backup"),
                        leadingIcon = Icons.Default.CloudUpload,
                        primary = true,
                        compact = true,
                        enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                        onClick = { onPushCloudSync(urlDraft.trim(), userDraft.trim(), passDraft) },
                        modifier = Modifier.testTag("settings_webdav_push_button")
                    )
                    VortixTvButton(
                        label = tr("and_pull_restore"),
                        leadingIcon = Icons.Default.CloudDownload,
                        compact = true,
                        enabled = !isCloudSyncing && urlDraft.isNotBlank(),
                        onClick = { onPullCloudSync(urlDraft.trim(), userDraft.trim(), passDraft) },
                        modifier = Modifier.testTag("settings_webdav_pull_button")
                    )
                }

                if (isCloudSyncing || cloudSyncStatusText.isNotBlank() || lastSyncFormatted.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isCloudSyncing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.accentGlow,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = cloudSyncStatusText.ifBlank { tr("and_syncing_webdav") },
                                    style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                                    color = colors.accentGlow,
                                    modifier = Modifier.testTag("settings_webdav_status_text")
                                )
                            }
                        } else if (cloudSyncStatusText.isNotBlank()) {
                            Text(
                                text = cloudSyncStatusText,
                                style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                                color = colors.accentGlow,
                                modifier = Modifier.testTag("settings_webdav_status_text")
                            )
                        }
                        if (lastSyncFormatted.isNotBlank()) {
                            Text(
                                text = tr("and_last_synced", "time" to lastSyncFormatted),
                                style = VortixMonoStyle.copy(fontSize = 11.sp),
                                color = SettingsEyebrowColor,
                                modifier = Modifier.testTag("settings_webdav_last_sync_text")
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// Section 11: UPDATES
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.updatesSection(
    settings: VortixSettings,
    appUpdateState: AppUpdateState,
    onCheckForUpdates: () -> Unit,
    onInstallDownloadedUpdate: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit
) {
    item(key = "updates_status") {
        val colors = LocalVortixColors.current
        val statusTint = when (appUpdateState.stage) {
            UpdateStage.UPDATE_AVAILABLE, UpdateStage.READY_TO_INSTALL -> DrmEmerald
            UpdateStage.DOWNLOADING, UpdateStage.CHECKING -> colors.accentGlow
            UpdateStage.PERMISSION_REQUIRED -> RatingGold
            UpdateStage.ERROR -> ErrorRedBright
            else -> SettingsEyebrowColor
        }
        val statusLabel = when (appUpdateState.stage) {
            UpdateStage.IDLE -> tr("and_status_ready")
            UpdateStage.CHECKING -> tr("and_status_checking")
            UpdateStage.UP_TO_DATE -> tr("and_status_up_to_date")
            UpdateStage.UPDATE_AVAILABLE -> tr("and_status_update_avail")
            UpdateStage.DOWNLOADING -> tr("and_status_downloading")
            UpdateStage.READY_TO_INSTALL -> tr("and_status_ready_install")
            UpdateStage.PERMISSION_REQUIRED -> tr("and_status_perm_needed")
            UpdateStage.ERROR -> tr("and_status_error")
        }

        SettingsGroupHeader(title = tr("and_app_updates"), isFirst = true)
        SettingsSurfaceGroup {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "VortixTV v${appUpdateState.currentVersion}",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                        SettingsStatusPill(text = statusLabel, tint = statusTint)
                    }
                    Text(
                        text = tr(
                            "and_installed_ver",
                            "ver" to appUpdateState.currentVersion,
                            "build" to appUpdateState.currentVersionCode,
                            "type" to if (appUpdateState.isDebugBuild) "Debug" else "Release"
                        ),
                        style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                        color = SettingsEyebrowColor
                    )
                }
                VortixTvButton(
                    label = if (appUpdateState.stage == UpdateStage.CHECKING) tr("and_checking") else tr("and_check_for_updates"),
                    leadingIcon = Icons.Default.Refresh,
                    primary = appUpdateState.stage != UpdateStage.UPDATE_AVAILABLE && appUpdateState.stage != UpdateStage.READY_TO_INSTALL,
                    compact = true,
                    enabled = appUpdateState.stage != UpdateStage.CHECKING && appUpdateState.stage != UpdateStage.DOWNLOADING,
                    onClick = onCheckForUpdates,
                    modifier = Modifier.testTag("settings_check_updates_button")
                )
            }

            SettingsRowDivider()

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (appUpdateState.stage == UpdateStage.CHECKING) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.accentGlow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("and_contacting_github"),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = SettingsEyebrowColor
                        )
                    }
                } else {
                    Text(
                        text = appUpdateState.message.ifBlank { tr("and_tap_check_releases") },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = if (appUpdateState.stage == UpdateStage.ERROR) ErrorRedBright else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("settings_update_status_text")
                    )
                }

                if (appUpdateState.stage == UpdateStage.DOWNLOADING) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { appUpdateState.downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        val pct = (appUpdateState.downloadProgress * 100f).toInt()
                        val progressLabel = if (appUpdateState.totalBytes > 0L) {
                            "${AppUpdateManager.formatSizeMb(appUpdateState.downloadedBytes)} / ${AppUpdateManager.formatSizeMb(appUpdateState.totalBytes)} ($pct%)"
                        } else {
                            AppUpdateManager.formatSizeMb(appUpdateState.downloadedBytes)
                        }
                        Text(progressLabel, style = VortixMonoStyle, color = colors.accentGlow)
                    }
                }
            }
        }
    }

    val release = appUpdateState.latestRelease
    if (release != null) {
        item(key = "updates_latest_release") {
            val colors = LocalVortixColors.current
            SettingsGroupHeader(title = "Available Release")
            SettingsSurfaceGroup {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                        SettingsStatusPill(release.tagName, DrmEmerald, showDot = false)
                        if (release.publishedAt.isNotBlank()) {
                            Text(release.publishedAt, style = VortixMonoStyle.copy(fontSize = 11.sp), color = SettingsEyebrowColor)
                        }
                    }
                    if (release.apkName.isNotBlank()) {
                        Text(
                            text = "APK: ${release.apkName} (${AppUpdateManager.formatSizeMb(release.apkSizeBytes)})",
                            style = VortixMonoStyle.copy(fontSize = 11.5.sp),
                            color = colors.accentGlow
                        )
                    }
                    if (release.releaseNotes.isNotBlank()) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                            color = SettingsEyebrowColor,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (appUpdateState.stage == UpdateStage.READY_TO_INSTALL || appUpdateState.stage == UpdateStage.PERMISSION_REQUIRED) {
                            VortixTvButton(
                                label = tr("and_install_downloaded_apk"),
                                leadingIcon = Icons.Default.InstallMobile,
                                primary = true,
                                compact = true,
                                onClick = onInstallDownloadedUpdate,
                                modifier = Modifier.testTag("settings_install_update_button")
                            )
                            if (appUpdateState.stage == UpdateStage.PERMISSION_REQUIRED) {
                                VortixTvButton(
                                    label = tr("and_allow_unknown_sources"),
                                    leadingIcon = Icons.Default.Security,
                                    compact = true,
                                    onClick = onOpenUnknownSourcesSettings,
                                    modifier = Modifier.testTag("settings_unknown_sources_button")
                                )
                            }
                        } else if (release.apkDownloadUrl.isNotBlank()) {
                            val isNewer = appUpdateState.stage == UpdateStage.UPDATE_AVAILABLE
                            VortixTvButton(
                                label = if (isNewer) tr("and_download_install_update") else tr("and_reinstall_latest"),
                                leadingIcon = Icons.Default.Download,
                                primary = isNewer,
                                compact = true,
                                enabled = appUpdateState.stage != UpdateStage.DOWNLOADING,
                                onClick = onDownloadAndInstallUpdate,
                                modifier = Modifier.testTag("settings_download_update_button")
                            )
                        }
                        VortixTvButton(
                            label = tr("and_open_release_page"),
                            leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            compact = true,
                            onClick = { onOpenExternalUrl(release.htmlUrl) }
                        )
                    }
                }
            }
        }
    }

    item(key = "updates_channel") {
        SettingsGroupHeader(title = tr("and_release_channel_auto"))
        SettingsSurfaceGroup {
            SettingsSwitchRow(
                title = tr("and_auto_check_24h"),
                checked = settings.autoCheckUpdates,
                onCheckedChange = onSetAutoCheckUpdates,
                testTag = "settings_auto_updates_switch"
            )
            SettingsRowDivider()
            SettingsKeyValueRow("GitHub", "Rusty24h/VortixTV-Android", monoValue = true)
            SettingsRowDivider()
            SettingsKeyValueRow("URL", AppUpdateManager.GITHUB_RELEASES_URL, monoValue = true)
        }
    }
}

// ============================================================================
// Section 12: ABOUT
// ============================================================================

private fun LazyListScope.aboutSection(
    appUpdateState: AppUpdateState,
    onJumpToUpdates: () -> Unit,
    onExportDebugReport: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    item(key = "about_identity") {
        val colors = LocalVortixColors.current
        SettingsSurfaceGroup {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp)
            ) {
                val wide = maxWidth >= 420.dp
                if (wide) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VortixWordmark(markSize = 26.dp)
                                SettingsStatusPill(
                                    text = "v${appUpdateState.currentVersion} • Build ${appUpdateState.currentVersionCode}",
                                    tint = colors.accentGlow,
                                    showDot = false
                                )
                            }
                            Text(
                                text = "By Rusty24h • Android TV, Tablet & Phone",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = SettingsEyebrowColor
                            )
                        }
                        VortixTvButton(
                            label = tr("and_check_updates_short"),
                            leadingIcon = Icons.Default.SystemUpdate,
                            primary = true,
                            compact = true,
                            onClick = onJumpToUpdates,
                            modifier = Modifier.testTag("about_check_updates_button")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        VortixWordmark(markSize = 24.dp)
                        SettingsStatusPill(
                            text = "v${appUpdateState.currentVersion} • Build ${appUpdateState.currentVersionCode}",
                            tint = colors.accentGlow,
                            showDot = false
                        )
                        Text(
                            text = "By Rusty24h • Android TV, Tablet & Phone",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                            color = SettingsEyebrowColor
                        )
                        VortixTvButton(
                            label = tr("and_check_updates_short"),
                            leadingIcon = Icons.Default.SystemUpdate,
                            primary = true,
                            compact = true,
                            onClick = onJumpToUpdates,
                            modifier = Modifier.testTag("about_check_updates_button")
                        )
                    }
                }
            }
        }
    }

    item(key = "about_diagnostics") {
        SettingsGroupHeader(
            title = tr("and_diagnostics_title"),
            subtitle = "Export a sanitized device, DRM, and crash log bundle (all passwords, URLs, tokens, and API keys are automatically redacted)"
        )
        SettingsSurfaceGroup(modifier = Modifier.testTag("about_diagnostics_card")) {
            SettingsActionRow(
                title = tr("and_export_debug_report"),
                subtitle = "Saves a clean .txt bundle ready to attach to GitHub issues",
                trailing = {
                    VortixTvButton(
                        label = tr("and_export_debug_report"),
                        leadingIcon = Icons.Default.Download,
                        compact = true,
                        onClick = onExportDebugReport,
                        modifier = Modifier.testTag("about_export_debug_report_button")
                    )
                }
            )
        }
    }

    item(key = "about_links") {
        val colors = LocalVortixColors.current
        val githubQr = remember {
            runCatching { LanRemoteSetupServer.encodeQrMatrix(AppUpdateManager.GITHUB_REPO_URL, 37) }.getOrNull()
        }
        val kofiQr = remember {
            runCatching { LanRemoteSetupServer.encodeQrMatrix(AppUpdateManager.KOFI_URL, 37) }.getOrNull()
        }

        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 520.dp
            if (sideBySide) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AboutQrLinkCard(
                        title = tr("and_github_repo"),
                        subtitle = tr("and_github_repo_desc"),
                        url = AppUpdateManager.GITHUB_REPO_URL,
                        buttonLabel = tr("and_open_github"),
                        icon = Icons.Default.Code,
                        accentColor = colors.accentGlow,
                        qrMatrix = githubQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.GITHUB_REPO_URL) },
                        cardTag = "about_github_card",
                        buttonTag = "about_open_github_button",
                        modifier = Modifier.weight(1f)
                    )
                    AboutQrLinkCard(
                        title = tr("and_support_kofi"),
                        subtitle = tr("and_support_kofi_desc"),
                        url = AppUpdateManager.KOFI_URL,
                        buttonLabel = tr("and_open_kofi"),
                        icon = Icons.Default.Favorite,
                        accentColor = Color(0xFFFF5E5B),
                        qrMatrix = kofiQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.KOFI_URL) },
                        cardTag = "about_kofi_card",
                        buttonTag = "about_open_kofi_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AboutQrLinkCard(
                        title = tr("and_github_repo"),
                        subtitle = tr("and_github_repo_desc"),
                        url = AppUpdateManager.GITHUB_REPO_URL,
                        buttonLabel = tr("and_open_github"),
                        icon = Icons.Default.Code,
                        accentColor = colors.accentGlow,
                        qrMatrix = githubQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.GITHUB_REPO_URL) },
                        cardTag = "about_github_card",
                        buttonTag = "about_open_github_button"
                    )
                    AboutQrLinkCard(
                        title = tr("and_support_kofi"),
                        subtitle = tr("and_support_kofi_desc"),
                        url = AppUpdateManager.KOFI_URL,
                        buttonLabel = tr("and_open_kofi"),
                        icon = Icons.Default.Favorite,
                        accentColor = Color(0xFFFF5E5B),
                        qrMatrix = kofiQr,
                        onOpen = { onOpenExternalUrl(AppUpdateManager.KOFI_URL) },
                        cardTag = "about_kofi_card",
                        buttonTag = "about_open_kofi_button"
                    )
                }
            }
        }
    }

    item(key = "about_stack") {
        SettingsGroupHeader(title = tr("and_technical_stack"))
        SettingsSurfaceGroup {
            SettingsKeyValueRow(tr("and_protocols"), "M3U / DASH / HLS • Xtream Codes • Stalker MAG")
            SettingsRowDivider()
            SettingsKeyValueRow(tr("and_drm_engine"), "Widevine • PlayReady • ClearKey • HLS AES-128")
            SettingsRowDivider()
            SettingsKeyValueRow(tr("and_media_core"), "AndroidX Media3 + FFmpeg Audio • OkHttp • Room WAL")
        }
    }
}

// ============================================================================
// Supporting Rows, Cards, Drawer & Dialogs
// ============================================================================

@Composable
private fun AboutQrLinkCard(
    title: String,
    subtitle: String,
    url: String,
    buttonLabel: String,
    icon: ImageVector,
    accentColor: Color,
    qrMatrix: Array<BooleanArray>?,
    onOpen: () -> Unit,
    cardTag: String,
    buttonTag: String,
    modifier: Modifier = Modifier
) {
    SettingsSurfaceGroup(
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag(cardTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(19.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = SettingsEyebrowColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            QrCodeBox(qrMatrix = qrMatrix, sizeDp = 132)

            Text(
                text = "\u2066$url\u2069",
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            VortixTvButton(
                label = buttonLabel,
                leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                compact = true,
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().testTag(buttonTag)
            )
        }
    }
}

@Composable
private fun EpgSourceRow(
    index: Int,
    totalCount: Int,
    source: EpgSourceEntity,
    compactRow: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleEnabled: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalVortixColors.current
    val infoContent: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "#${index + 1}",
                    style = VortixMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = colors.accentGlow
                )
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                SettingsStatusPill(
                    text = if (source.isEnabled) tr("and_enabled_badge") else tr("and_paused_badge"),
                    tint = if (source.isEnabled) DrmEmerald else RatingGold,
                    showDot = true
                )
                Text(
                    text = tr("and_n_shows", "n" to source.programCount),
                    style = VortixMonoStyle.copy(fontSize = 11.sp),
                    color = SettingsEyebrowColor
                )
            }
            Text(
                text = source.url,
                style = VortixMonoStyle.copy(fontSize = 11.sp),
                color = SettingsEyebrowColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (source.lastStatus.isNotBlank()) {
                Text(
                    text = source.lastStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    val actionsContent: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            VortixTvIconButton(
                icon = Icons.Default.ArrowUpward,
                contentDescription = "Move EPG source up",
                tint = if (index > 0) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveUp,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_up_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.ArrowDownward,
                contentDescription = "Move EPG source down",
                tint = if (index < totalCount - 1) Color.White else SettingsChevronColor.copy(alpha = 0.4f),
                onClick = onMoveDown,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_down_${source.id}")
            )
            VortixTvIconButton(
                icon = if (source.isEnabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                contentDescription = if (source.isEnabled) "Pause EPG source" else "Enable EPG source",
                tint = if (source.isEnabled) DrmEmerald else RatingGold,
                selected = source.isEnabled,
                onClick = onToggleEnabled,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_toggle_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.Refresh,
                contentDescription = "Refresh EPG source",
                tint = colors.accentGlow,
                onClick = onRefresh,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_refresh_${source.id}")
            )
            VortixTvIconButton(
                icon = Icons.Default.Delete,
                contentDescription = "Delete EPG source",
                tint = ErrorRedBright.copy(alpha = 0.90f),
                onClick = onDelete,
                size = 34.dp,
                iconSize = 17.dp,
                modifier = Modifier.testTag("epg_source_delete_${source.id}")
            )
        }
    }

    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 11.dp)
        .testTag("epg_source_row_${source.id}")

    if (compactRow) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = rowModifier) {
            infoContent(Modifier.fillMaxWidth())
            actionsContent()
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = rowModifier
        ) {
            infoContent(Modifier.weight(1f).padding(end = 10.dp))
            actionsContent()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProviderDialog(
    provider: ProviderEntity,
    onDismiss: () -> Unit,
    onSave: (ProviderEntity, Boolean) -> Unit
) {
    val colors = LocalVortixColors.current
    var name by remember(provider.id) { mutableStateOf(provider.name) }
    var url by remember(provider.id) { mutableStateOf(provider.url) }
    var username by remember(provider.id) { mutableStateOf(provider.username) }
    var password by remember(provider.id) { mutableStateOf(provider.password) }
    var mac by remember(provider.id) { mutableStateOf(provider.macAddress) }
    var stbModel by remember(provider.id) { mutableStateOf(provider.stbModel) }
    var epgUrl by remember(provider.id) { mutableStateOf(provider.epgUrl) }
    var customUa by remember(provider.id) { mutableStateOf(provider.customUserAgent) }

    fun buildUpdated(): ProviderEntity = provider.copy(
        name = name.trim().ifBlank { provider.name },
        url = url.trim().ifBlank { provider.url },
        username = username.trim(),
        password = password.trim(),
        macAddress = mac.trim().uppercase(),
        stbModel = stbModel,
        epgUrl = epgUrl.trim(),
        customUserAgent = customUa.trim()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SettingsSurfaceBase,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("and_edit_playlist"), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                SettingsStatusPill(provider.type.name, colors.accentGlow, showDot = false)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("edit_provider_dialog")
            ) {
                SettingsTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = tr("and_playlist_name"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_name")
                )
                SettingsTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = if (provider.type == ProviderType.M3U) tr("and_playlist_url_short") else tr("and_portal_url_short"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_url")
                )
                if (provider.type == ProviderType.XTREAM) {
                    SettingsTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = tr("username"),
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_username")
                    )
                    SettingsTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = tr("password"),
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_password")
                    )
                }
                if (provider.type == ProviderType.STALKER) {
                    SettingsTextField(
                        value = mac,
                        onValueChange = { mac = it },
                        label = tr("and_mac_address"),
                        modifier = Modifier.fillMaxWidth().testTag("edit_provider_mac")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StbModel.entries.forEach { m ->
                            SettingsSegmentChip(
                                label = m.label,
                                selected = stbModel == m,
                                onClick = { stbModel = m }
                            )
                        }
                    }
                }
                SettingsTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = tr("custom_epg_url"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_epg")
                )
                SettingsTextField(
                    value = customUa,
                    onValueChange = { customUa = it },
                    label = tr("and_per_playlist_ua"),
                    placeholder = tr("ce_ua_ph"),
                    modifier = Modifier.fillMaxWidth().testTag("edit_provider_ua")
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VortixTvButton(
                    label = tr("and_save"),
                    compact = true,
                    onClick = { onSave(buildUpdated(), false) },
                    modifier = Modifier.testTag("edit_provider_save_button")
                )
                VortixTvButton(
                    label = tr("and_save_sync"),
                    leadingIcon = Icons.Default.Refresh,
                    primary = true,
                    compact = true,
                    onClick = { onSave(buildUpdated(), true) },
                    modifier = Modifier.testTag("edit_provider_save_sync_button")
                )
            }
        },
        dismissButton = {
            VortixTvButton(label = tr("btn_cancel"), compact = true, onClick = onDismiss)
        }
    )
}

@Composable
private fun StartupBehaviorDrawer(
    selectedBehavior: StartupBehavior,
    onSelect: (StartupBehavior) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalVortixColors.current
    val focusedFg = settingsFocusedFg(colors.focusedBorder)
    val shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 400.dp)
            .fillMaxWidth(0.88f)
            .clip(shape)
            .background(Color(0xFA0A0E17))
            .border(1.dp, SettingsHairlineBorder, shape)
            .padding(20.dp)
            .testTag("startup_behavior_drawer")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tr("and_startup_destination"),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            VortixTvIconButton(
                icon = Icons.Default.Close,
                contentDescription = tr("btn_close"),
                onClick = onClose,
                size = 36.dp,
                iconSize = 18.dp,
                modifier = Modifier.testTag("startup_behavior_drawer_close")
            )
        }

        HorizontalDivider(color = SettingsRowDividerColor)

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(StartupBehavior.entries) { behavior ->
                val selected = behavior == selectedBehavior
                var isFocused by remember { mutableStateOf(false) }
                val rowShape = RoundedCornerShape(10.dp)
                val rowBg = when {
                    isFocused -> colors.focusedBorder
                    selected -> colors.accent.copy(alpha = 0.20f)
                    else -> Color.White.copy(alpha = 0.035f)
                }
                val fg = if (isFocused) focusedFg else Color.White
                val subFg = if (isFocused) focusedFg.copy(alpha = 0.72f) else SettingsEyebrowColor

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(rowBg)
                        .border(
                            width = if (isFocused) 1.5.dp else 1.dp,
                            color = when {
                                isFocused -> colors.focusedBorder
                                selected -> colors.accent.copy(alpha = 0.65f)
                                else -> SettingsHairlineBorder
                            },
                            shape = rowShape
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .clickable { onSelect(behavior) }
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                        .testTag("startup_behavior_${behavior.name}")
                ) {
                    Icon(
                        imageVector = behavior.icon(),
                        contentDescription = null,
                        tint = when {
                            isFocused -> focusedFg
                            selected -> colors.accentGlow
                            else -> SettingsEyebrowColor
                        },
                        modifier = Modifier.size(19.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = behavior.localizedLabel(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = fg
                        )
                        if (behavior == StartupBehavior.LAST_CHANNEL) {
                            Text(
                                text = behavior.localizedDescription(),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = subFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = tr("and_selected"),
                            tint = if (isFocused) focusedFg else DrmEmerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun StartupBehavior.icon(): ImageVector = when (this) {
    StartupBehavior.HOME -> Icons.Default.Home
    StartupBehavior.LIVE_GUIDE -> Icons.Default.LiveTv
    StartupBehavior.LAST_CHANNEL -> Icons.Default.PlayArrow
    StartupBehavior.MOVIES -> Icons.Default.Movie
    StartupBehavior.SERIES -> Icons.Default.Tv
    StartupBehavior.MULTIVIEW -> Icons.Default.GridView
    StartupBehavior.GLOBAL_SEARCH -> Icons.Default.Search
}

@Composable
private fun RemoteActionPickerDialog(
    key: RemoteButtonKey,
    activeTarget: RemoteActionTarget,
    onDismiss: () -> Unit,
    onSelect: (RemoteActionTarget) -> Unit
) {
    ActionPickerModal(
        title = tr("and_remap_key_title", "key" to key.localizedLabel()),
        subtitle = tr("and_remap_key_desc"),
        listTag = "remote_action_picker_dialog",
        options = RemoteActionTarget.entries,
        activeOption = activeTarget,
        labelOf = { it.localizedLabel() },
        tagOf = { "remote_action_${it.name}" },
        onDismiss = onDismiss,
        onSelect = onSelect
    )
}

@Composable
private fun TvGuideActionPickerDialog(
    key: TvGuideButtonKey,
    activeTarget: TvGuideActionTarget,
    onDismiss: () -> Unit,
    onSelect: (TvGuideActionTarget) -> Unit
) {
    ActionPickerModal(
        title = "TV Guide: ${key.label}",
        subtitle = "Choose what this button does while browsing the Live TV Guide",
        listTag = "tvguide_action_picker_dialog",
        options = TvGuideActionTarget.entries,
        activeOption = activeTarget,
        labelOf = { it.label },
        tagOf = { "tvguide_action_${it.name}" },
        onDismiss = onDismiss,
        onSelect = onSelect
    )
}

@Composable
private fun <T> ActionPickerModal(
    title: String,
    subtitle: String,
    listTag: String,
    options: List<T>,
    activeOption: T,
    labelOf: @Composable (T) -> String,
    tagOf: (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit
) {
    val colors = LocalVortixColors.current
    val focusedFg = settingsFocusedFg(colors.focusedBorder)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SettingsSurfaceBase,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SettingsEyebrowColor)
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .testTag(listTag)
            ) {
                items(options) { option ->
                    val selected = option == activeOption
                    var isFocused by remember { mutableStateOf(false) }
                    val rowShape = RoundedCornerShape(10.dp)
                    val rowBg = when {
                        isFocused -> colors.focusedBorder
                        selected -> colors.accent.copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.035f)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(rowBg)
                            .border(
                                width = if (isFocused) 1.5.dp else 1.dp,
                                color = when {
                                    isFocused -> colors.focusedBorder
                                    selected -> colors.accent.copy(alpha = 0.65f)
                                    else -> SettingsHairlineBorder
                                },
                                shape = rowShape
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .clickable { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag(tagOf(option))
                    ) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isFocused) focusedFg else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = tr("and_selected"),
                                tint = if (isFocused) focusedFg else DrmEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            VortixTvButton(
                label = tr("btn_cancel"),
                compact = true,
                onClick = onDismiss
            )
        }
    )
}
