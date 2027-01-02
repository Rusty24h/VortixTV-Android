package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.*
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.VortixTvIconButton
import com.example.ui.theme.LocalVortixColors
import java.util.Date

internal enum class HomeRow(val label: String) {
    CONTINUE("vcat_continue_watching"), FAVORITES("vcat_favorites"), RECENT("and_recent"),
    PICKS("vod_details_more_like_this"), MOVIES("mode_vod"), SPORTS("home_sports_shelf_title"), LIST("and_my_list"),
    LIVE("mode_live"), SERIES("mode_series"), HISTORY("vcat_history"),
    GENRES("vod_details_genres"), DRM("and_protected_channels")
}

internal data class HomeLayout(val order: List<HomeRow>, val hidden: Set<HomeRow>) {
    fun encode() = order.joinToString(",") { if (it in hidden) "-${it.name}" else it.name }

    companion object {
        fun decode(raw: String): HomeLayout {
            val seen = linkedSetOf<HomeRow>()
            val hidden = mutableSetOf<HomeRow>()
            for (entry in raw.split(',')) {
                val row = HomeRow.entries.find { it.name == entry.removePrefix("-") } ?: continue
                if (seen.add(row) && entry.startsWith("-")) hidden += row
            }
            seen.addAll(HomeRow.entries)
            return HomeLayout(seen.toList(), hidden)
        }
    }
}

internal fun StreamItemEntity.finished() =
    isWatched || (contentType == ContentType.VOD && durationMs > 0 && resumePositionMs >= durationMs * 0.9)

internal fun nextEpisode(episodes: List<EpisodeEntity>): EpisodeEntity? =
    episodes.lastOrNull { !it.isCompleted && it.resumePositionMs > 0 }
        ?: episodes.firstOrNull { !it.isCompleted } ?: episodes.firstOrNull()

internal data class Discoveries(
    val picks: List<StreamItemEntity> = emptyList(),
    val genres: Map<String, List<StreamItemEntity>> = emptyMap()
)

internal fun discoveries(
    cinema: Sequence<StreamItemEntity>,
    history: List<StreamItemEntity>,
    favorites: List<StreamItemEntity>
): Discoveries {
    fun genres(item: StreamItemEntity) = item.genres.split(',', '|', '/')
        .map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    val seeds = (history + favorites).filter { it.contentType == ContentType.VOD || it.contentType == ContentType.SERIES }
    val watched = history.mapTo(hashSetOf()) { it.id }
    val weights = mutableMapOf<String, Int>()
    for (item in seeds.take(30)) {
        for (genre in genres(item)) weights.merge(genre.lowercase(), 3, Int::plus)
        if (item.categoryName.isNotBlank()) weights.merge("cat:${item.categoryName}", 1, Int::plus)
    }
    val groups = linkedMapOf<String, MutableList<StreamItemEntity>>()
    val scored = mutableListOf<Pair<Int, StreamItemEntity>>()
    for (item in cinema) {
        if (item.isHidden || item.finished()) continue
        val tags = genres(item)
        for (tag in tags) {
            val group = groups.getOrPut(tag) { mutableListOf() }
            if (group.size < 18) group.add(item)
        }
        if (item.id in watched) continue
        val score = tags.sumOf { weights[it.lowercase()] ?: 0 } + (weights["cat:${item.categoryName}"] ?: 0)
        if (score > 0) scored += score to item
    }
    return Discoveries(
        scored.sortedByDescending { it.first }.take(18).map { it.second },
        groups.entries.filter { it.value.size >= 2 }.sortedByDescending { weights[it.key.lowercase()] ?: 0 }
            .take(3).associate { it.key to it.value }
    )
}

@Composable
internal fun HomeEditor(initial: HomeLayout, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val colors = LocalVortixColors.current
    var order by remember { mutableStateOf(initial.order) }
    var hidden by remember { mutableStateOf(initial.hidden) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.width(448.dp).fillMaxHeight(0.90f)
            .background(colors.glassSurfaceElevated.copy(alpha = 1f), RoundedCornerShape(16.dp))
            .padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("mode_home"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
            val list = rememberLazyListState()
            val first = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                first.requestFocus()
            }
            LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(order, key = { _, row -> row.name }) { index, row ->
                    val enabled = row !in hidden
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VortixTvButton(label = tr(row.label), compact = true,
                            leadingIcon = if (enabled) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            onClick = { hidden = if (enabled) hidden + row else hidden - row },
                            modifier = Modifier.weight(1f).then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                                .testTag("home_toggle_${row.name}"))
                        for (step in listOf(-1, 1)) {
                            val to = index + step
                            VortixTvIconButton(
                                icon = if (step < 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                contentDescription = tr(if (step < 0) "and_move_up" else "and_move_down"),
                                size = 36.dp, tint = if (to in order.indices) Color.White else colors.textMuted.copy(alpha = 0.35f),
                                onClick = {
                                    if (to in order.indices) {
                                        // Pin the viewport by index. Following the previous first key can
                                        // scroll the moved button offscreen and drop D-pad focus.
                                        val firstVisible = list.firstVisibleItemIndex
                                        val lastVisible = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: to
                                        val start = when {
                                            to <= firstVisible -> to
                                            to >= lastVisible -> firstVisible + (to - lastVisible) + 1
                                            else -> firstVisible
                                        }
                                        list.requestScrollToItem(start.coerceIn(order.indices))
                                        order = order.toMutableList().apply { add(to, removeAt(index)) }
                                    }
                                }, modifier = Modifier.testTag("home_move_${row.name}_$step"))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                VortixTvButton(tr("btn_reset"), compact = true, onClick = {
                    list.requestScrollToItem(0)
                    order = HomeRow.entries.toList()
                    hidden = emptySet()
                })
                VortixTvButton(tr("and_done"), primary = true, compact = true, onClick = {
                    onSave(HomeLayout(order, hidden).encode())
                }, modifier = Modifier.testTag("home_save"))
            }
        }
    }
}

// Missing station logos use the same channel number as direct remote entry.
@Composable
internal fun SignalArtwork(item: StreamItemEntity?, modifier: Modifier, hero: Boolean = false, showNumbers: Boolean = true) {
    val colors = LocalVortixColors.current
    val name = item?.effectiveTitle().orEmpty()
    Box(modifier.background(if (hero) colors.canvasBackground else colors.glassSurfaceElevated)) {
        if (hero || item?.contentType == ContentType.VOD || item?.contentType == ContentType.SERIES) {
            AsyncImage(model = R.drawable.vortix_studio_backdrop, contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        }
        val initials = remember(name) { name.split(' ', '-', '|').filter { it.firstOrNull()?.isLetter() == true }
            .take(3).joinToString("") { it.take(1) }.uppercase().ifBlank { name.take(2) } }
        if (item != null) {
            val live = item.contentType == ContentType.LIVE || item.contentType == ContentType.RADIO
            val logo = if (live) item.customLogoUrl.ifBlank { item.logoUrl } else ""
            var loaded by remember(logo) { mutableStateOf(false) }
            Box(Modifier.align(if (hero) Alignment.CenterEnd else Alignment.Center)
                .fillMaxWidth(if (hero) 0.44f else if (live) 0.8f else 1f)
                .fillMaxHeight(if (hero || live) 0.58f else 0.8f), contentAlignment = Alignment.Center) {
                if (!loaded && !live && !hero) {
                    val title = item.libraryTitle()
                    Text(
                        title, color = Color.White, maxLines = 5,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (title.length > 24) 14.sp else 17.sp,
                            lineHeight = if (title.length > 24) 20.sp else 24.sp,
                            lineBreak = LineBreak.Heading
                        ),
                        textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                } else if (!loaded && live) {
                    val identity = item.channelNumber.takeIf { showNumbers && it > 0 }?.toString() ?: initials
                    val large = if (identity.length > 4) 56.sp else 80.sp
                    val small = if (identity.length > 4) 26.sp else 36.sp
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (hero) 8.dp else 4.dp)
                    ) {
                        Text(
                            identity, maxLines = 1,
                            color = Color.White.copy(alpha = if (hero) 0.82f else 0.94f),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = if (hero) large else small,
                                lineHeight = if (hero) 88.sp else 40.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Box(Modifier.width(if (hero) 64.dp else 32.dp).height(if (hero) 4.dp else 2.dp)
                            .background(colors.accentGlow))
                    }
                }
                if (logo.isNotBlank()) AsyncImage(model = logo, contentDescription = null, contentScale = ContentScale.Fit,
                    onSuccess = { loaded = true }, onError = { loaded = false }, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
internal fun CinemaArtwork(item: StreamItemEntity?, modifier: Modifier, hero: Boolean = false, poster: Boolean = false, showNumbers: Boolean = true,
    onMissing: ((StreamItemEntity) -> Unit)? = null, onArtVisible: ((Boolean) -> Unit)? = null) {
    val url = item?.let {
        if (poster) it.logoUrl.ifBlank { it.backdropUrl }
        else it.backdropUrl.ifBlank { if (it.contentType == ContentType.LIVE) "" else it.logoUrl }
    }.orEmpty()
    var loaded by remember(url, item?.backdropUrl) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(url.isBlank()) }
    LaunchedEffect(item?.id, failed) {
        if (failed && item != null && onMissing != null) {
            kotlinx.coroutines.delay(450L)
            onMissing(item)
        }
    }
    val alt = if (poster && failed) item?.backdropUrl.orEmpty() else ""
    val image = alt.ifBlank { url }
    Box(modifier) {
        if (!loaded) SignalArtwork(item, Modifier.matchParentSize(), hero, showNumbers)
        if (image.isNotBlank()) AsyncImage(model = image, contentDescription = null, contentScale = ContentScale.Crop,
            onSuccess = {
                loaded = true
                onArtVisible?.invoke(true)
            }, onError = {
                loaded = false
                failed = true
                onArtVisible?.invoke(false)
            }, modifier = Modifier.matchParentSize())
    }
}

@Composable
internal fun PreloadPosters(items: List<StreamItemEntity>, lowRam: Boolean) {
    val context = LocalContext.current
    val urls = items.take(6).map { it.logoUrl }.filter { it.isNotBlank() }.distinct()
    DisposableEffect(context, urls, lowRam) {
        val requests = if (lowRam) emptyList() else urls.map { url ->
            context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).size(360, 540).build())
        }
        onDispose { requests.forEach { it.dispose() } }
    }
}

// Only display technical details actually reported by the decoder for this item.
internal data class PlaybackFacts(val video: String, val hdr: String, val audio: String, val subtitles: Int)
internal object PlaybackFactsCache {
    private val recent = android.util.LruCache<Triple<Long, ContentType, String>, PlaybackFacts>(128)
    private fun key(item: StreamItemEntity) = Triple(item.providerId, item.contentType, item.externalId)
    fun remember(item: StreamItemEntity, facts: PlaybackFacts) {
        if (item.externalId.isNotBlank() && item.contentType == ContentType.VOD) recent.put(key(item), facts)
    }
    fun forItem(item: StreamItemEntity): PlaybackFacts? = recent.get(key(item))
}

@Composable
internal fun artworkShade(base: Color): Brush {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember(base, rtl) {
        val stops = arrayOf(0f to base.copy(alpha = 0.98f), 0.4f to base.copy(alpha = 0.78f),
            0.86f to Color.Transparent)
        Brush.horizontalGradient(colorStops = if (rtl) {
            stops.reversed().map { (x, shade) -> 1f - x to shade }.toTypedArray()
        } else stops)
    }
}

@Composable
internal fun ProgramTiming(
    program: EpgProgramEntity,
    nowMs: Long,
    offsetMs: Long,
    clock: java.text.DateFormat,
    modifier: Modifier = Modifier
) {
    val start = program.startTimeMs + offsetMs
    val end = program.endTimeMs + offsetMs
    if (end <= start) return
    val style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(clock.format(Date(start)), color = Color.White, style = style)
        ViewingProgress(watchedFraction(nowMs - start, end - start), Modifier.weight(1f))
        Text(clock.format(Date(end)), color = Color.White, style = style)
    }
}
