package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.VortixI18n
import com.example.i18n.VortixI18nState
import com.example.i18n.tr
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale

internal val TRACK_LANGUAGE_OPTIONS = listOf(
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

internal fun LazyListScope.languageSection(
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
