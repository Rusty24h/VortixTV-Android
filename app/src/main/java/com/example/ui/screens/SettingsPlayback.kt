package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BufferProfile
import com.example.data.model.ExternalPlayerMode
import com.example.data.model.StreamOutputFormat
import com.example.data.model.UserAgentPreset
import com.example.data.model.VortixSettings
import com.example.data.remote.SpeedDiagnosticReport
import com.example.i18n.localizedName
import com.example.i18n.tr
import com.example.player.DeviceDrmCapabilities
import com.example.player.VideoAspectMode
import com.example.player.VortixPlayerFactory
import com.example.ui.components.VortixTvButton
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.playbackSection(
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
    item(key = "playback_streaming_buffers") {
        val externalModes = remember {
            listOf(
                ExternalPlayerMode.OFF to "Off",
                ExternalPlayerMode.ALWAYS to "Always",
                ExternalPlayerMode.VOD_ONLY to "Movies and series",
                ExternalPlayerMode.LIVE_ONLY to "Live TV"
            )
        }

        SettingsGroupHeader(title = tr("streaming_buffering"), isFirst = true)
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
                title = tr("and_external_player"),
                options = externalModes,
                selected = externalModes.firstOrNull { it.first == settings.externalPlayerMode } ?: externalModes.first(),
                isSelectedPredicate = { pair, _ -> pair.first == settings.externalPlayerMode },
                labelOf = { it.second },
                tagOf = { "external_player_${it.first.name}" },
                onSelect = { onSetExternalPlayerMode(it.first) }
            )
        }
    }

    item(key = "playback_engine_status") {
        val ffmpegReady = remember { VortixPlayerFactory.detectFfmpegAudioAvailable() }
        SettingsGroupHeader(title = tr("and_video_decoder_drm"))
        SettingsSurfaceGroup {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (ffmpegReady) "FFmpeg audio" else "Android audio",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("settings_ffmpeg_status")
                    )
                    val formats = if (drmCapabilities.isProbed) buildList {
                        add("Widevine " + drmCapabilities.widevineSecurityLevel)
                        if (drmCapabilities.playReadySupported) add("PlayReady")
                        if (drmCapabilities.clearKeySupported) add("ClearKey")
                    }.joinToString(", ") else if (ffmpegReady) "AC-3, E-AC-3, DTS, TrueHD, FLAC" else ""
                    if (formats.isNotBlank()) {
                        Text(formats, style = MaterialTheme.typography.bodyMedium, color = SettingsEyebrowColor)
                    }
                }
                VortixTvButton(
                    label = if (drmCapabilities.isProbed) tr("and_recheck_drm") else tr("and_check_drm"),
                    compact = true,
                    onClick = onProbeHardwareDrm,
                    modifier = Modifier.testTag("probe_drm_button")
                )
            }
            SettingsRowDivider()
            SettingsSwitchRow(
                title = "Audio passthrough",
                subtitle = "Send Dolby Digital and DTS audio to a connected receiver",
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
        }
    }

    item(key = "playback_behavior") {
        SettingsGroupHeader(title = "While watching")
        SettingsSurfaceGroup {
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
                            text = "Testing your connection…",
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
                                label = "Use recommendation",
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
        SettingsGroupHeader(title = "Audio and tracks")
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
        SettingsGroupHeader(title = "Recordings")
        SettingsSurfaceGroup(modifier = Modifier.testTag("settings_dvr_panel")) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Recordings folder",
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
                        label = "Use internal storage",
                        compact = true,
                        enabled = settings.dvrFolderTreeUri.isNotBlank(),
                        onClick = onResetDvrFolder,
                        modifier = Modifier.testTag("settings_dvr_reset_folder_button")
                    )
                }
            }
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Start recording early",
                options = listOf(0, 1, 2, 3, 5, 10),
                selected = settings.dvrStartPaddingMinutes,
                labelOf = { "${it}m" },
                tagOf = { "dvr_start_pad_$it" },
                onSelect = onSetDvrStartPaddingMinutes
            )
            SettingsRowDivider()
            SettingsChoiceRow(
                title = "Stop recording late",
                options = listOf(0, 2, 5, 10, 15, 30),
                selected = settings.dvrEndPaddingMinutes,
                labelOf = { "${it}m" },
                tagOf = { "dvr_end_pad_$it" },
                onSelect = onSetDvrEndPaddingMinutes
            )
        }
    }
}
