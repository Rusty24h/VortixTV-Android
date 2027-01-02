package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.example.data.model.ContentType
import com.example.data.model.EpgProgramEntity
import com.example.data.model.StreamItemEntity
import com.example.data.model.VortixSettings
import com.example.ui.screens.GuideWindow
import com.example.ui.screens.LiveEpgScreen
import com.example.ui.theme.VortixTVTheme
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class GuideWindowTest {
    @Test
    fun rulerAndProgramsShareCoordinatesAcrossOffsetsGapsAndClipping() {
        val window = GuideWindow(0)
        val unit = GuideWindow.HALF_HOUR
        fun listing(start: Long, end: Long) = EpgProgramEntity(providerId = 1, epgChannelId = "one",
            title = "Test", startTimeMs = start * unit, endTimeMs = end * unit)
        val cells = window.cells(listOf(listing(3, 4), listing(-10, -5), listing(-2, 1),
            listing(-2, 1), listing(12, 20), listing(21, 23)), unit)
        assertEquals(4, cells.size)
        assertEquals(window.start, cells.first().start)
        assertEquals(window.end, cells.last().end)
        assertEquals(-unit, cells[1].start)
        assertEquals(360f, window.x(cells[1].end) - window.x(cells[1].start), 0.01f)
        assertEquals(240f, window.x(cells[2].start) - window.x(cells[1].end), 0.01f)
        assertEquals(0f, window.x(0) - window.initialScrollDp, 0.01f)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-xhdpi")
class TvGuideTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun dpadRestoresOffscreenChannelAndReturnsFromGroupsAndPlayback() {
        val channels = (1L..40L).map { id ->
            StreamItemEntity(id = id, providerId = 1, externalId = "$id", categoryExternalId = "tv",
                contentType = ContentType.LIVE, title = "Station $id", streamUrl = "", epgChannelId = "station$id")
        }
        val visible = mutableStateOf(channels)
        val client = OkHttpClient()
        val watching = mutableStateOf<Long?>(null)
        val now = System.currentTimeMillis()
        val shows = listOf(EpgProgramEntity(id = 700, providerId = 1, epgChannelId = "station32",
            title = "Now", startTimeMs = now - 900000, endTimeMs = now + 900000))
        rule.setContent {
            val holder = rememberSaveableStateHolder()
            if (watching.value == null) holder.SaveableStateProvider("tv") {
                VortixTVTheme {
                    LiveEpgScreen(
                        categories = emptyList(), categoryCounts = emptyMap(), selectedCategoryExtId = "",
                        channels = visible.value, totalLiveCount = channels.size, favoriteChannels = emptyList(),
                        recentChannels = emptyList(), providers = emptyList(), selectedProviderFilter = 0,
                        epgPrograms = shows, activeRecordings = emptyMap(), isTelevision = true,
                        settings = VortixSettings(lastPlayedChannelId = 31, showEpgPreview = false),
                        searchQuery = "", okHttpClient = client, resolvePlayableUrl = { "" },
                        onHydrateShortEpg = {}, onSelectProviderFilter = {}, onSearchChange = {},
                        onSelectCategory = {}, onPlayChannel = { ch, _ -> watching.value = ch.id },
                        onPlayCatchUp = { _, _ -> }, onToggleFavorite = {}, onAddToMultiView = {},
                        onToggleRecord = { _, _ -> }, onAddSource = {}
                    )
                }
            }
        }
        fun press(tag: String, key: Key) {
            rule.onNodeWithTag(tag).assertIsFocused().performKeyInput { pressKey(key) }
            rule.waitForIdle()
        }
        press("epg_channel_31", Key.DirectionDown)
        press("epg_channel_32", Key.DirectionRight)
        press("epg_prog_700", Key.DirectionLeft)
        press("epg_channel_32", Key.DirectionLeft)
        rule.onNodeWithTag("cat_all_live").performClick()
        press("epg_channel_32", Key.DirectionCenter)
        assertEquals(32L, watching.value)
        rule.runOnIdle { watching.value = null }
        rule.onNodeWithTag("epg_channel_32").assertIsFocused()
        // The old and new categories can share their first channel.
        press("epg_channel_32", Key.DirectionLeft)
        rule.onNodeWithTag("cat_all_live").performClick()
        rule.runOnIdle { visible.value = channels.take(3) }
        rule.onNodeWithTag("epg_channel_1").assertIsFocused()
    }
}
