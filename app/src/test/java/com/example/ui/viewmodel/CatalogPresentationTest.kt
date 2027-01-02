package com.example.ui.viewmodel

import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.LiveSortMode
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class CatalogPresentationTest {
    private fun channel(id: Long, name: String) = StreamItemEntity(
        id = id,
        providerId = 1L,
        externalId = id.toString(),
        categoryExternalId = "news",
        contentType = ContentType.LIVE,
        title = name,
        streamUrl = "https://example.invalid/$id"
    )

    private fun category(id: Long, name: String) = CategoryEntity(
        id = id,
        providerId = 1L,
        externalId = id.toString(),
        name = name,
        contentType = ContentType.LIVE
    )

    @Test
    fun profileFavoritesReplacePreviousSelectionsWithoutMutatingTheCatalog() {
        val list = listOf(channel(1, "A").copy(isFavorite = true), channel(2, "B"), channel(3, "C"))
        assertSame(list, applyProfileFavorites(list, setOf(1L)))
        val switched = applyProfileFavorites(list, setOf(2L))
        assertEquals(listOf(false, true, false), switched.map { it.isFavorite })
        assertEquals(listOf(true, false, false), list.map { it.isFavorite })
        assertSame(list[2], switched[2])
    }

    @Test
    fun kidsModeChecksLockedGroupsAndBothStreamLabels() {
        val groups = listOf(category(1, "News"), category(2, "Sports").copy(isLocked = true), category(3, "18+"))
        val streams = listOf(channel(1, "News"), channel(2, "Adult"), channel(3, "Movies").copy(categoryName = "18+"))
        assertEquals(listOf(groups.first()), filterKidsCategories(groups, true))
        assertEquals(listOf(streams.first()), filterKidsStreams(streams, true))
        assertSame(groups, filterKidsCategories(groups, false))
        assertSame(streams, filterKidsStreams(streams, false))
    }

    @Test
    fun pinnedGroupsLeadManualAndAlphabeticalSortsWithStableManualTies() {
        val groups = listOf(category(2, "Alpha"), category(3, "Zulu").copy(isPinned = true), category(1, "Bravo"))
        assertEquals(listOf(3L, 1L, 2L), applyCategorySort(groups, LiveSortMode.MANUAL).map { it.id })
        assertEquals(listOf(3L, 2L, 1L), applyCategorySort(groups, LiveSortMode.ALPHABETICAL).map { it.id })
        assertSame(groups, applyCategorySort(groups, LiveSortMode.PLAYLIST_ORDER))
    }

    @Test
    fun channelOrderUsesManualPositionsThenIdsAndKeepsOriginalPlaylist() {
        val channels = listOf(channel(2, "A"), channel(3, "B").copy(sortOrder = -1), channel(1, "C"))
        val settings = VortixSettings()
        val sorted = applyLiveChannelSort(channels, LiveSortMode.MANUAL, settings)
        assertEquals(listOf(3L, 1L, 2L), sorted.map { it.id })
        assertSame(channels, applyLiveChannelSort(channels, LiveSortMode.PLAYLIST_ORDER, settings))
    }
}
