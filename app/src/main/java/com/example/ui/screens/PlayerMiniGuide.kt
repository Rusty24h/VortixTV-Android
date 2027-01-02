package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.parser.XmltvEpgParser
import com.example.data.util.ChannelNameCleaner
import com.example.i18n.tr
import com.example.ui.components.VortixDrmBadge
import com.example.ui.components.VortixGlassCard
import com.example.ui.theme.CatchUpSky
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle

@Composable
internal fun BoxScope.PlayerMiniGuide(
    visible: Boolean,
    settings: VortixSettings,
    categories: List<CategoryEntity>,
    selectedCategoryExtId: String,
    guideChannels: List<StreamItemEntity>,
    streamId: Long,
    epgByChannel: Map<String, List<EpgProgramEntity>>,
    runtimeEpgAliases: Map<String, String>,
    nowBucket30s: Long,
    epgOffsetMs: Long,
    isCompactPhonePlayer: Boolean,
    overlayAlpha: Float,
    miniZapFocusRequester: FocusRequester,
    onSelectCategory: (CategoryEntity?) -> Unit,
    onSwitchChannel: (StreamItemEntity) -> Unit
) {
    val colors = LocalVortixColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .align(Alignment.CenterStart)
            .safeDrawingPadding()
            .padding(14.dp)
    ) {
        PlayerOverlayGlassPanel(
            overlayAlpha = overlayAlpha,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier
                .widthIn(max = if (categories.isNotEmpty()) 510.dp else 300.dp)
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .testTag("mini_zap_drawer")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (categories.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(if (isCompactPhonePlayer) 120.dp else 184.dp).fillMaxHeight()
                    ) {
                        Text(tr("and_groups"), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            item(key = "ov_all") {
                                OverlayGroupItem(
                                    label = tr("vcat_all_channels"),
                                    selected = selectedCategoryExtId.isEmpty(),
                                    onClick = { onSelectCategory(null) },
                                    modifier = Modifier.focusRequester(miniZapFocusRequester)
                                )
                            }
                            items(categories, key = { "ov_cat_${it.id}" }) { cat ->
                                OverlayGroupItem(
                                    label = cat.name,
                                    selected = selectedCategoryExtId == cat.externalId,
                                    onClick = { onSelectCategory(cat) }
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr("channels"), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("${guideChannels.size}", style = VortixMonoStyle, color = colors.textMuted)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(guideChannels, key = { _, ch -> ch.id }) { idx, ch ->
                            val chPrograms = remember(
                                ch.id,
                                ch.epgChannelId,
                                ch.customEpgChannelId,
                                epgByChannel,
                                runtimeEpgAliases
                            ) {
                                XmltvEpgParser.resolveChannelPrograms(ch, epgByChannel, runtimeEpgAliases)
                            }
                            val chEpg = remember(chPrograms, nowBucket30s, epgOffsetMs) {
                                val shiftedNow = (nowBucket30s * 30_000L) - epgOffsetMs
                                chPrograms.firstOrNull { shiftedNow in it.startTimeMs..it.endTimeMs }
                            }
                            VortixGlassCard(
                                onClick = { onSwitchChannel(ch) },
                                selected = ch.id == streamId,
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (categories.isEmpty() && idx == 0) Modifier.focusRequester(miniZapFocusRequester)
                                        else Modifier
                                    )
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val cleanedChTitle = remember(
                                        ch.title,
                                        settings.channelNameEditorEnabled,
                                        settings.channelPrefixesToRemove,
                                        settings.channelSuffixesToRemove
                                    ) {
                                        ChannelNameCleaner.clean(ch.title, settings)
                                    }
                                    val hasCatchUp = ch.catchupDays > 0 || ch.catchupType.isNotBlank() || ch.catchupSource.isNotBlank()
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (settings.showChannelNumbers && ch.channelNumber > 0) "#${ch.channelNumber} $cleanedChTitle" else cleanedChTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (hasCatchUp) {
                                                Icon(
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = tr("and_catchup_badge"),
                                                    tint = CatchUpSky,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                        val subLine = chEpg?.title ?: ch.categoryName
                                        if (subLine.isNotBlank()) {
                                            Text(subLine, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    VortixDrmBadge(ch.drmScheme)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
