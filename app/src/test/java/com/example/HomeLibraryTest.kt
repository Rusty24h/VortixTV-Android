package com.example

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.ViewingTransfer
import com.example.data.local.VortixDatabase
import com.example.data.model.*
import com.example.data.parser.M3uPlaylistParser
import com.example.data.repository.VortixRepository
import com.example.player.PlaybackRecovery
import com.example.ui.screens.*
import com.example.ui.theme.VortixTVTheme
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun movie(id: Long) = StreamItemEntity(
    id, 7, "film$id", "films", contentType = ContentType.VOD, title = "Film $id",
    streamUrl = "https://example.invalid/movie/$id", genres = "Drama"
)

private fun episode(number: Int) = EpisodeEntity(
    providerId = 7, seriesExternalId = "series1", externalId = "ep$number",
    seasonNumber = 1, episodeNumber = number, title = "Part $number", streamUrl = "test"
)

class HomeLibraryTest {
    @Test fun titlesOnlyDropTheExactYearAlreadyDisplayedBesideThePoster() {
        val item = movie(1).copy(title = "Film (2024)", year = "2024")
        assertEquals("Film", item.libraryTitle())
        assertEquals("Film", item.copy(contentType = ContentType.SERIES).libraryTitle())
        assertEquals("Film (2024)", item.copy(contentType = ContentType.LIVE).libraryTitle())
        assertEquals("Film (2024)", item.copy(year = "").libraryTitle())
        assertEquals("Film (2024)", item.copy(year = "2025").libraryTitle())
        assertEquals("Custom", item.copy(customTitle = "Custom").libraryTitle())
    }

    @Test fun episodeNamesKeepIntentionalNumbersAndRemoveRepeatedProviderPrefixes() {
        assertEquals("Pilot", episode(1).copy(title = "Episode 1: Pilot").displayName())
        assertEquals("Episode 10: Pilot", episode(1).copy(title = "Episode 10: Pilot").displayName())
        assertEquals("Part 2", episode(2).displayName())
    }

    @Test fun watchPositionIsBoundedEvenForMissingDurationsAndDelayedGuideData() {
        assertEquals(0f, watchedFraction(5L, 0L), 0f)
        assertEquals(0f, watchedFraction(-1L, 100L), 0f)
        assertEquals(0.25f, watchedFraction(15L, 60L), 0f)
        assertEquals(1f, watchedFraction(101L, 100L), 0f)
    }

    @Test fun rollingLiveWindowIsDistinctFromSeekableRecordingsAndMovies() {
        assertFalse(showPlayerSeekBar(true, true, false, 0, 8000))
        assertFalse(showPlayerSeekBar(true, true, true, 0, 8000))
        assertTrue(showPlayerSeekBar(true, true, true, 30, 8000))
        assertTrue(showPlayerSeekBar(true, true, true, 0, 1_800_000))
        assertFalse(showPlayerSeekBar(true, true, false, 30, 1_800_000))
        assertTrue(showPlayerSeekBar(false, false, true, 0, 8000))
        assertFalse(showPlayerSeekBar(false, false, true, 0, 0))
    }

    @Test fun unknownRowsAndDuplicatesCannotBreakLayout() {
        val layout = HomeLayout.decode("-SPORTS,RECENT,RECENT,UNKNOWN,SPORTS")
        assertEquals(listOf(HomeRow.SPORTS, HomeRow.RECENT), layout.order.take(2))
        assertEquals(HomeRow.entries.size, layout.order.size)
        assertEquals(setOf(HomeRow.SPORTS), layout.hidden)
        assertEquals(layout, HomeLayout.decode(layout.encode()))
        assertEquals(HomeRow.entries.toList(), HomeLayout.decode("").order)
    }

    @Test fun discoveryPrefersMatchingGenresAndExcludesFinishedHiddenAndHistory() {
        val old = movie(1).copy(genres = "Drama | Comedy")
        val best = movie(2).copy(genres = "Drama, Comedy")
        val other = movie(3)
        val completed = movie(4).copy(durationMs = 100, resumePositionMs = 90)
        val hidden = movie(5).copy(isHidden = true)
        val result = discoveries(sequenceOf(old, other, best, completed, hidden), listOf(old), emptyList())
        assertEquals(listOf(best, other), result.picks)
        assertTrue(completed.finished())
        assertFalse(completed.copy(resumePositionMs = 89).finished())
        assertTrue(result.genres.values.flatten().none { it == completed || it == hidden })
    }

    @Test fun resumeEpisodeTakesPrecedenceOverUnstartedEpisodes() {
        val shows = listOf(episode(1).copy(isCompleted = true), episode(2), episode(3).copy(resumePositionMs = 10))
        assertEquals(3, nextEpisode(shows)?.episodeNumber)
        assertEquals(2, nextEpisode(shows.take(2))?.episodeNumber)
        assertNull(nextEpisode(emptyList()))
    }

    @Test fun malformedXtreamManifestCanFallBackOnlyForPlainLiveChannels() {
        val url = "https://sample.invalid/live/test/test/88.m3u8"
        val live = movie(1).copy(externalId = "xt_live_88", contentType = ContentType.LIVE, streamUrl = url, containerExt = "m3u8")
        val fallback = requireNotNull(PlaybackRecovery.xtreamTransportAlternative(live, url))
        assertEquals("https://sample.invalid/live/test/test/88.ts", fallback.streamUrl)
        assertEquals("ts", fallback.containerExt)
        assertNull(PlaybackRecovery.xtreamTransportAlternative(fallback, fallback.streamUrl))
        assertNull(PlaybackRecovery.xtreamTransportAlternative(live, "$url?expires=123"))
        assertNull(PlaybackRecovery.xtreamTransportAlternative(live.copy(drmScheme = DrmScheme.WIDEVINE), url))
        assertNull(PlaybackRecovery.xtreamTransportAlternative(live.copy(contentType = ContentType.VOD), url))
        assertNull(PlaybackRecovery.xtreamTransportAlternative(live.copy(externalId = "playlist"), url))
    }

    @Test fun initialBufferIsShorterOnlyForLiveLowLatencyAndBalancedProfiles() {
        BufferProfile.entries.forEach { profile ->
            assertEquals(profile.bufferForPlaybackMs, PlaybackRecovery.startBufferMs(profile, live = false))
            val expected = when (profile) {
                BufferProfile.LOW_LATENCY -> 250
                BufferProfile.BALANCED -> 450
                else -> profile.bufferForPlaybackMs
            }
            assertEquals(expected, PlaybackRecovery.startBufferMs(profile, live = true))
        }
    }

    @Test fun recoveryIsBoundedAndPreservesOnlySeekablePlayback() {
        assertEquals(listOf(750L, 1500L, 3000L, null), (0..3).map(PlaybackRecovery::delayMs))
        assertEquals(20L, PlaybackRecovery.resumeAt(false, 10, 20, true))
        assertEquals(10L, PlaybackRecovery.resumeAt(false, 10, 20, false))
        assertEquals(0L, PlaybackRecovery.resumeAt(true, 10, 20, true))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-xhdpi")
class HomeRemoteTest {
    @get:Rule val rule = createComposeRule()

    @Test fun dvrFocusStartsOnSectionsAndHistoryRequiresExplicitConfirmation() {
        var clears = 0
        val history = ProgramWatchHistoryEntity(id = 1, channelId = 7, channelTitle = "TV",
            programTitle = "Film", startTimeMs = 10L, endTimeMs = 20L)
        rule.setContent {
            VortixTVTheme(lowRamMode = true) {
                DvrAndCatchUpScreen(
                    activeRecordings = emptyMap(), recordings = emptyList(), offlineDownloads = emptyList(),
                    catchUpPrograms = emptyList(), liveChannels = emptyList(), programWatchHistory = listOf(history),
                    onStopRecording = {}, onPlayRecording = {}, onDeleteRecording = {}, onPauseDownload = {},
                    onResumeDownload = {}, onPlayOfflineDownload = {}, onDeleteOfflineDownload = {},
                    onPlayCatchUp = { _, _ -> }, onClearProgramHistory = { clears++ }, isTelevision = true
                )
            }
        }
        rule.onNodeWithTag("dvr_section_tabs").assertIsFocused()
        rule.onNodeWithTag("dvr_clear_history_button").performClick()
        rule.onNodeWithTag("dvr_clear_cancel").assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.runOnIdle { assertEquals(0, clears) }
        rule.onNodeWithTag("dvr_clear_history_button").performClick()
        rule.onNodeWithTag("dvr_clear_confirm").performClick()
        rule.runOnIdle { assertEquals(1, clears) }
    }

    @Test fun changingPlaylistByRemoteRestoresFocusAndReopensAtTheSavedSelection() {
        val selected = mutableStateOf(7L)
        val providers = listOf(7L, 8L).map {
            ProviderEntity(it, "Demo $it", ProviderType.M3U, "https://example.invalid/list/$it")
        }
        rule.setContent {
            VortixTVTheme(lowRamMode = true) {
                PlaylistMenu(providers, selected.value, { selected.value = it }, "filter")
            }
        }
        rule.onNodeWithTag("filter_menu").performClick()
        rule.onNodeWithTag("filter_7").assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        rule.onNodeWithTag("filter_8").assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.runOnIdle { assertEquals(8L, selected.value) }
        rule.onNodeWithTag("filter_menu").assertIsFocused().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.onNodeWithTag("filter_8").assertIsFocused()
        rule.onNodeWithTag("filter_all").performClick()
        rule.runOnIdle { assertEquals(0L, selected.value) }
        rule.onNodeWithTag("filter_menu").assertIsFocused()
    }

    @Test fun lateLibraryFocusAndLowRamEditorAreRemoteAccessible() {
        val library = mutableStateOf(emptyList<StreamItemEntity>())
        val layout = mutableStateOf("")
        val addingSource = mutableStateOf(false)
        rule.setContent {
            VortixTVTheme(lowRamMode = true) {
                HomeScreen(
                    providers = listOf(ProviderEntity(7, "Demo", ProviderType.M3U, "https://example.invalid/list")),
                    activeProfile = UserProfileEntity(1, "Main"),
                    continueWatching = emptyList(), favorites = emptyList(), drmChannels = emptyList(),
                    liveChannels = emptyList(), vodItems = library.value, seriesItems = emptyList(),
                    syncProgress = SyncProgress(), isWideLayout = true, isTelevision = true,
                    sourceDialogOpen = addingSource.value,
                    layoutCsv = layout.value, onLayoutChange = { layout.value = it },
                    hasLoadedLibrary = library.value.isNotEmpty(), onAddSource = {},
                    onOpenProfileSwitcher = {}, onNavigate = {}, onPlayStream = {}, onOpenCinema = {}
                )
            }
        }
        rule.runOnIdle { library.value = listOf(movie(1), movie(2)) }
        fun press(tag: String, key: Key) {
            rule.onNodeWithTag(tag).assertIsFocused().performKeyInput { pressKey(key) }
            rule.waitForIdle()
        }
        press("hero_play_button", Key.DirectionRight)
        rule.onNodeWithTag("hero_secondary_button").assertIsFocused()
        rule.runOnIdle { addingSource.value = true }
        rule.runOnIdle { addingSource.value = false }
        press("hero_play_button", Key.DirectionRight)
        press("hero_secondary_button", Key.DirectionLeft)
        press("hero_play_button", Key.DirectionUp)
        press("home_edit", Key.DirectionCenter)
        press("home_toggle_CONTINUE", Key.DirectionDown)
        press("home_toggle_FAVORITES", Key.DirectionCenter)
        press("home_toggle_FAVORITES", Key.DirectionRight)
        press("home_move_FAVORITES_-1", Key.DirectionCenter)
        rule.onNodeWithTag("home_move_FAVORITES_-1").assertIsFocused()
        rule.onNodeWithTag("home_save").performClick()
        rule.onNodeWithTag("home_edit").assertIsFocused()
        rule.runOnIdle {
            val saved = HomeLayout.decode(layout.value)
            assertEquals(HomeRow.FAVORITES, saved.order.first())
            assertEquals(setOf(HomeRow.FAVORITES), saved.hidden)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewingTransferTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun database() = Room.inMemoryDatabaseBuilder(context, VortixDatabase::class.java)
        .allowMainThreadQueries().build()

    private inline fun <T> withDatabase(block: (VortixDatabase) -> T): T {
        val db = database()
        return try { block(db) } finally { db.close() }
    }

    @Test fun portableViewingMergesBySourceWithoutReplacingNewerProgressOrFavorites() = runBlocking {
        val source = ProviderEntity(7, "Demo", ProviderType.M3U, "https://example.invalid/list")
        val profile = UserProfileEntity(3, "Viewer")
        val rows = withDatabase { db ->
            db.streamDao().insertAll(listOf(movie(1).copy(isInWatchlist = true), movie(2), movie(3)))
            db.profileStreamStateDao().upsertAll((1L..3L).map {
                ProfileStreamStateEntity(3, it, lastWatchedAt = 20, resumePositionMs = 200, durationMs = 999)
            })
            ViewingTransfer.export(db, listOf(source), listOf(profile))
        }
        assertFalse(rows.toString().contains("https://"))
        withDatabase { db ->
            val remapped = (1L..3L).map { movie(it).copy(id = it + 10, providerId = 99, externalId = "m3u_99_$it") }
            db.streamDao().insertAll(remapped + remapped.last().copy(id = 14) + movie(1).copy(id = 15))
            val states = db.profileStreamStateDao()
            states.upsert(ProfileStreamStateEntity(8, 11, isFavorite = true))
            states.upsert(ProfileStreamStateEntity(8, 12, lastWatchedAt = 30, resumePositionMs = 400))
            ViewingTransfer.merge(db, rows, mapOf(0 to 99L), mapOf(0 to 8L))
            assertEquals(200L, states.getState(8, 11)?.resumePositionMs)
            assertTrue(states.getState(8, 11)!!.isFavorite)
            assertTrue(db.streamDao().getById(11)!!.isInWatchlist)
            assertEquals(400L, states.getState(8, 12)?.resumePositionMs)
            assertNull(states.getState(8, 13))
            assertNull(states.getState(8, 15))
            assertNull(states.getState(3, 11))
        }
    }

    @Test fun episodeRefreshKeepsProgressWhenProviderRenamesTheEpisode() = runBlocking {
        withDatabase { db ->
            val dao = db.episodeDao()
            dao.insertAll(listOf(episode(1).copy(isCompleted = true), episode(2).copy(resumePositionMs = 130L)))
            dao.refresh(7, "series1", listOf(episode(1), episode(2).copy(title = "Renamed"), episode(3)))
            val episodes = dao.forSeries(7, "series1").sortedBy { it.episodeNumber }
            assertTrue(episodes.first().isCompleted)
            assertEquals(130L, episodes[1].resumePositionMs)
            assertEquals("Renamed", episodes[1].title)
            assertEquals(3, episodes.size)
        }
    }

    @Test fun largePlaylistKeepsThePrefixAndLastEntrySearchable() = runBlocking {
        val count = if (System.getenv("VORTIX_STRESS") == "1") 100_000 else 1_000
        val input = buildString {
            appendLine("#EXTM3U")
            for (n in 1..count) {
                appendLine("#EXTINF:-1 group-title=\"News\",Channel $n")
                appendLine("https://example.invalid/live/$n.ts")
            }
        }.byteInputStream()
        val start = System.nanoTime()
        val parsed = M3uPlaylistParser.parse(input, 7)
        val parsedMs = (System.nanoTime() - start) / 1_000_000
        assertEquals(count, parsed.items.size)
        assertEquals("Channel 1", parsed.items.first().title)
        assertEquals("Channel $count", parsed.items.last().title)
        withDatabase { db ->
            parsed.items.chunked(1000).forEach { db.streamDao().insertAll(it) }
            val client = OkHttpClient()
            val repo = VortixRepository(context, db, client, client)
            val queryStart = System.nanoTime()
            val hit = repo.searchLocalCatalog("Channel $count").liveChannels.single()
            val queryMs = (System.nanoTime() - queryStart) / 1_000_000
            assertEquals("Channel $count", hit.title)
            val rankedStart = System.nanoTime()
            val reference = db.streamDao().observeByType(ContentType.LIVE, 7L).first()
            val indexedStart = System.nanoTime()
            val firstPage = repo.observeStreams(ContentType.LIVE, providerId = 7L).first()
            val indexedMs = (System.nanoTime() - indexedStart) / 1_000_000
            val rankedMs = (indexedStart - rankedStart) / 1_000_000
            assertEquals(800, firstPage.size)
            assertEquals(reference, firstPage)
            assertTrue(repo.observeStreams(ContentType.LIVE, providerId = 9L).first().isEmpty())
            println("Live first page ranked ${rankedMs}ms, indexed ${indexedMs}ms")
            println("Local synthetic playlist $count items, parse ${parsedMs}ms, Room search ${queryMs}ms")
        }
    }
}
