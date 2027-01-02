package com.example.ui.viewmodel

import com.example.data.model.CategoryEntity
import com.example.data.model.CinemaSortMode
import com.example.data.model.CustomGroupEntity
import com.example.data.model.LiveSortMode
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.data.util.ChannelNameCleaner
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal data class LiveFilterKey(
    val category: String,
    val query: String,
    val kidsMode: Boolean,
    val providerId: Long,
    val hideSeparators: Boolean
)

internal fun filterKidsCategories(list: List<CategoryEntity>, kidsMode: Boolean): List<CategoryEntity> {
    if (!kidsMode) return list
    return list.filterNot { it.isLocked || isAdultTitle(it.name) }
}

internal fun filterKidsStreams(list: List<StreamItemEntity>, kidsMode: Boolean): List<StreamItemEntity> {
    if (!kidsMode) return list
    return list.filterNot { isAdultTitle(it.categoryName) || isAdultTitle(it.title) }
}

internal fun applyProfileFavorites(list: List<StreamItemEntity>, favIds: Set<Long>): List<StreamItemEntity> {
    var updated: MutableList<StreamItemEntity>? = null
    list.forEachIndexed { index, item ->
        val favorite = item.id in favIds
        if (favorite != item.isFavorite) {
            val copy = updated ?: list.toMutableList().also { updated = it }
            copy[index] = item.copy(isFavorite = favorite)
        }
    }
    return updated ?: list
}

internal fun applyCinemaSort(list: List<StreamItemEntity>, mode: CinemaSortMode): List<StreamItemEntity> {
    return when (mode) {
        CinemaSortMode.DEFAULT -> list
        CinemaSortMode.RATING_DESC -> list.sortedByDescending {
            it.rating.trim().replace(",", ".").toDoubleOrNull() ?: -1.0
        }
        CinemaSortMode.YEAR_DESC -> list.sortedByDescending {
            it.year.trim().take(4).toIntOrNull() ?: 0
        }
        CinemaSortMode.TITLE_ASC -> list.sortedBy { it.title.lowercase(java.util.Locale.US) }
    }
}

internal fun applyCategorySort(list: List<CategoryEntity>, mode: LiveSortMode): List<CategoryEntity> {
    return when (mode) {
        LiveSortMode.PLAYLIST_ORDER -> list
        LiveSortMode.ALPHABETICAL -> list.sortedWith(
            compareByDescending<CategoryEntity> { it.isPinned }
                .thenBy { it.name.lowercase(Locale.US) }
        )
        LiveSortMode.MANUAL -> list.sortedWith(
            compareByDescending<CategoryEntity> { it.isPinned }
                .thenBy { it.sortOrder }
                .thenBy { it.id }
        )
    }
}

internal fun applyCustomGroupSort(list: List<CustomGroupEntity>, mode: LiveSortMode): List<CustomGroupEntity> {
    return when (mode) {
        LiveSortMode.PLAYLIST_ORDER -> list
        LiveSortMode.ALPHABETICAL -> list.sortedBy { it.name.lowercase(Locale.US) }
        LiveSortMode.MANUAL -> list.sortedWith(compareBy<CustomGroupEntity> { it.sortOrder }.thenBy { it.id })
    }
}

internal fun applyLiveChannelSort(
    list: List<StreamItemEntity>,
    mode: LiveSortMode,
    cfg: VortixSettings
): List<StreamItemEntity> {
    return when (mode) {
        LiveSortMode.PLAYLIST_ORDER -> list
        LiveSortMode.ALPHABETICAL -> list
            .map { it to ChannelNameCleaner.clean(it.title, cfg).lowercase(Locale.US) }
            .sortedBy { it.second }
            .map { it.first }
        LiveSortMode.MANUAL -> list.sortedWith(compareBy<StreamItemEntity> { it.sortOrder }.thenBy { it.id })
    }
}

internal fun isAdultTitle(text: String): Boolean {
    val lower = text.lowercase()
    return lower.contains("adult") || lower.contains("xxx") || lower.contains("18+") || lower.contains("nsfw") || lower.contains("porn")
}
