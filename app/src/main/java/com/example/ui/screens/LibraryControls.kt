package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ContentType
import com.example.data.model.ProviderEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.effectiveTitle
import com.example.i18n.tr
import com.example.ui.components.VortixTvButton
import com.example.ui.components.formatRatingBadge
import com.example.ui.theme.LocalVortixColors
import com.example.ui.theme.RatingGold

@Composable
internal fun <T> TvChoiceDialog(
    title: String,
    options: List<T>,
    selectedIndex: Int,
    labelOf: @Composable (T) -> String,
    tagOf: ((T) -> String)?,
    onSelect: (T) -> Unit,
    close: () -> Unit
) {
    Dialog(onDismissRequest = close) {
        val colors = LocalVortixColors.current
        val chosen = remember { FocusRequester() }
        var focusPending by remember { mutableStateOf(true) }
        val initialIndex = remember { selectedIndex.coerceAtLeast(0) }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(SettingsSurfaceBase).padding(12.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).semantics { heading() }
            )
            LazyColumn(state = listState, modifier = Modifier.weight(1f, fill = false).selectableGroup()) {
                items(options.size) { index ->
                    val option = options[index]
                    val active = index == selectedIndex
                    var focused by remember { mutableStateOf(false) }
                    val ink = if (focused) settingsFocusedFg(colors.focusedBorder) else Color.White
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(when {
                                focused -> colors.focusedBorder
                                active -> Color.White.copy(alpha = 0.08f)
                                else -> Color.Transparent
                            })
                            .then(if (initialIndex == index) Modifier.focusRequester(chosen) else Modifier)
                            .onFocusChanged { focused = it.isFocused }
                            .selectable(selected = active, role = Role.RadioButton) {
                                onSelect(option)
                                close()
                            }
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .let { if (tagOf != null) it.testTag(tagOf(option)) else it }
                    ) {
                        Text(labelOf(option), color = ink, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (active) Icon(Icons.Default.Check, null, tint = if (focused) ink else colors.accentGlow)
                    }
                    if (index == initialIndex && focusPending) {
                        LaunchedEffect(chosen) {
                            chosen.requestFocus()
                            focusPending = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun <T> LibraryMenu(
    title: String,
    icon: ImageVector,
    options: List<T>,
    selectedIndex: Int,
    labelOf: @Composable (T) -> String,
    tag: String,
    optionTag: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    var restore by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val label = if (selectedIndex in options.indices) labelOf(options[selectedIndex]) else title
    VortixTvButton(
        label = label, leadingIcon = icon, compact = true,
        modifier = modifier.focusRequester(focus).testTag(tag).semantics { contentDescription = title },
        onClick = { open = true }
    )
    if (open) {
        TvChoiceDialog(title, options, selectedIndex, labelOf, optionTag, onSelect) {
            open = false
            restore = true
        }
    } else if (restore) {
        LaunchedEffect(focus) {
            focus.requestFocus()
            restore = false
        }
    }
}

@Composable
internal fun PlaylistMenu(
    providers: List<ProviderEntity>,
    selectedId: Long,
    onSelect: (Long) -> Unit,
    prefix: String,
    modifier: Modifier = Modifier,
    allowAll: Boolean = true
) {
    val options = remember(providers, allowAll) {
        buildList<ProviderEntity?> {
            if (allowAll) add(null)
            addAll(providers)
        }
    }
    LibraryMenu(
        title = tr("and_all_playlists"),
        icon = Icons.AutoMirrored.Filled.List,
        options = options,
        selectedIndex = options.indexOfFirst { (it?.id ?: 0L) == selectedId },
        labelOf = { it?.name ?: tr("and_all_playlists") },
        tag = prefix + "_menu",
        optionTag = { prefix + "_" + (it?.id?.toString() ?: "all") },
        onSelect = { onSelect(it?.id ?: 0L) },
        modifier = modifier.widthIn(max = 180.dp)
    )
}

internal fun StreamItemEntity.libraryTitle(): String {
    val name = effectiveTitle().trim()
    if (year.isBlank() || contentType == ContentType.LIVE || contentType == ContentType.RADIO) return name
    return name.removeSuffix(" ($year)").ifBlank { name }
}

internal fun watchedFraction(position: Long, duration: Long): Float =
    if (duration <= 0L) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)

@Composable
internal fun ViewingProgress(fraction: Float, modifier: Modifier = Modifier) {
    val colors = LocalVortixColors.current
    Box(modifier.height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.24f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(colors.accentGlow))
    }
}

@Composable
internal fun LibraryRating(rating: String, modifier: Modifier = Modifier) {
    val value = formatRatingBadge(rating)
    if (value.isEmpty()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(Icons.Default.Star, null, tint = RatingGold, modifier = Modifier.size(14.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = Color.White)
    }
}
