package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EpisodeEntity
import com.example.i18n.tr
import com.example.ui.components.VortixGlassCard
import com.example.ui.components.VortixPillChip
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.DrmEmerald
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.VortixMonoStyle
import java.util.Locale
import kotlinx.coroutines.isActive

private fun formatEpisodeDuration(durationSec: Int): String {
    if (durationSec <= 0) return ""
    val hrs = durationSec / 3600
    val mins = (durationSec % 3600) / 60
    return when {
        hrs > 0 -> String.format(Locale.US, "%dh %02dm", hrs, mins)
        mins > 0 -> "${mins}m"
        else -> "${durationSec}s"
    }
}

private fun isSameEpisode(candidate: EpisodeEntity, active: EpisodeEntity?): Boolean {
    if (active == null) return false
    if (candidate.id != 0L && active.id != 0L) return candidate.id == active.id
    if (candidate.externalId.isNotBlank() && active.externalId.isNotBlank()) {
        return candidate.externalId == active.externalId
    }
    return candidate.seasonNumber == active.seasonNumber && candidate.episodeNumber == active.episodeNumber
}

@Composable
internal fun EpisodesDrawerOverlay(
    episodes: List<EpisodeEntity>,
    activeEpisode: EpisodeEntity?,
    overlayAlpha: Float,
    focusRequester: FocusRequester,
    onSelectEpisode: (EpisodeEntity) -> Unit,
    onClose: () -> Unit,
    isCompactPhone: Boolean = false
) {
    val colors = LocalVortixColors.current
    val seasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted()
    }
    var selectedSeason by remember(episodes, activeEpisode?.seasonNumber) {
        mutableIntStateOf(
            activeEpisode?.seasonNumber?.takeIf { it in seasons }
                ?: seasons.firstOrNull()
                ?: 1
        )
    }
    val seasonCounts = remember(episodes) {
        episodes.groupingBy { it.seasonNumber }.eachCount()
    }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        episodes
            .filter { it.seasonNumber == selectedSeason }
            .sortedBy { it.episodeNumber }
    }
    val activeIdxInSeason = remember(seasonEpisodes, activeEpisode?.id, activeEpisode?.externalId, activeEpisode?.seasonNumber, activeEpisode?.episodeNumber) {
        seasonEpisodes.indexOfFirst { isSameEpisode(it, activeEpisode) }
    }
    val episodeListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (activeIdxInSeason - 1).coerceAtLeast(0)
    )

    LaunchedEffect(selectedSeason, activeIdxInSeason) {
        if (activeIdxInSeason >= 0) {
            runCatching { episodeListState.scrollToItem((activeIdxInSeason - 1).coerceAtLeast(0)) }
        } else if (seasonEpisodes.isNotEmpty()) {
            runCatching { episodeListState.scrollToItem(0) }
        }
    }

    PlayerOverlayGlassPanel(
        overlayAlpha = overlayAlpha,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(if (isCompactPhone) 12.dp else 14.dp),
        modifier = Modifier
            .then(
                if (isCompactPhone) Modifier.fillMaxWidth(0.92f)
                else Modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
            )
            .fillMaxHeight(0.88f)
            .semantics {
                contentDescription = "Episodes drawer, ${episodes.size} episodes across ${seasons.size.coerceAtLeast(1)} seasons"
            }
            .testTag("episodes_drawer_overlay")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr("osd_qa_episodes"),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${episodes.size}",
                        style = VortixMonoStyle,
                        color = colors.textMuted
                    )
                }
                VortixTvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = tr("btn_close"),
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onClose,
                    modifier = Modifier
                        .then(if (seasonEpisodes.isEmpty()) Modifier.focusRequester(focusRequester) else Modifier)
                        .testTag("episodes_drawer_close_button")
                )
            }

            // Season Filter Chips
            if (seasons.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(seasons, key = { "ep_season_$it" }) { seasonNum ->
                        val count = seasonCounts[seasonNum] ?: 0
                        VortixPillChip(
                            label = tr("vod_type_season") + " " + seasonNum,
                            badgeText = if (count > 0) "$count" else null,
                            selected = selectedSeason == seasonNum,
                            compact = true,
                            onClick = { selectedSeason = seasonNum },
                            modifier = Modifier.testTag("episodes_season_chip_$seasonNum")
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Episodes List
            val targetFocusIdx = if (activeIdxInSeason >= 0) activeIdxInSeason else 0
            LazyColumn(
                state = episodeListState,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                itemsIndexed(
                    seasonEpisodes,
                    key = { idx, ep -> "ep_drawer_${ep.id}_${ep.externalId}_${ep.seasonNumber}_${ep.episodeNumber}_$idx" }
                ) { idx, ep ->
                    val isActive = isSameEpisode(ep, activeEpisode)
                    val epCode = String.format(Locale.US, "S%02dE%02d", ep.seasonNumber, ep.episodeNumber)
                    val epHeading = listOf(epCode, ep.displayName()).filter { it.isNotBlank() }.joinToString("   ")
                    val durationText = formatEpisodeDuration(ep.durationSec)
                    val progressFraction = if (!ep.isCompleted && ep.resumePositionMs > 0L && ep.durationSec > 0) {
                        watchedFraction(ep.resumePositionMs, ep.durationSec * 1000L)
                    } else 0f

                    VortixGlassCard(
                        onClick = { onSelectEpisode(ep) },
                        selected = isActive,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == targetFocusIdx) Modifier.focusRequester(focusRequester) else Modifier)
                            .testTag("episodes_drawer_item_${ep.seasonNumber}_${ep.episodeNumber}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = epHeading,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (isActive) colors.accentGlow else Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isActive) {
                                    Text(tr("and_playing"), style = MaterialTheme.typography.bodyMedium, color = colors.accentGlow)
                                }
                                if (ep.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = tr("pill_watched"),
                                        tint = DrmEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (durationText.isNotBlank() || progressFraction > 0f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (durationText.isNotBlank()) {
                                        Text(
                                            text = durationText,
                                            style = VortixMonoStyle,
                                            color = colors.textMuted
                                        )
                                    }
                                    if (progressFraction > 0f) {
                                        Text(
                                            text = tr("pill_resume") + " " + formatMillis(ep.resumePositionMs),
                                            style = VortixMonoStyle,
                                            color = colors.accentGlow
                                        )
                                    }
                                }
                            }
                            if (ep.plot.isNotBlank()) {
                                Text(
                                    text = ep.plot,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (progressFraction > 0f) {
                                ViewingProgress(progressFraction, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}

// Only strip a provider prefix when it repeats this episode’s actual number.
internal fun EpisodeEntity.displayName(): String {
    val name = title.trim()
    val prefix = "Episode $episodeNumber:"
    return if (name.startsWith(prefix, ignoreCase = true)) name.drop(prefix.length).trim().ifBlank { name } else name
}
