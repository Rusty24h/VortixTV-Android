package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsSelected
import com.example.data.model.StreamOutputFormat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.VortixDatabase
import com.example.data.model.ContentType
import com.example.data.model.DownloadStatus
import com.example.data.model.DvrStatus
import com.example.data.model.StreamItemEntity
import com.example.data.model.UserProfileEntity
import com.example.data.parser.M3uPlaylistParser
import com.example.data.parser.XmltvEpgParser
import com.example.di.AppContainer
import com.example.player.DvrRecorderManager
import com.example.player.OfflineDownloadManager
import com.example.ui.viewmodel.VortixDestination
import com.example.ui.viewmodel.VortixViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStreamReader
import java.net.ServerSocket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h720dp-xhdpi")
class VortixLiveCujTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun liveUiNavigatesAllTabsSettingsSectionsAndDialogsWithoutCrash() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        val viewModel = VortixViewModel(
            repository = container.repository,
            preferencesRepository = container.preferencesRepository,
            dvrRecorderManager = container.dvrRecorderManager,
            offlineDownloadManager = container.offlineDownloadManager,
            backupManager = container.backupManager
        )

        composeRule.setContent {
            VortixTVRoot(viewModel = viewModel)
        }
        composeRule.waitForIdle()

        // 1. Sidebar is present on TV landscape layout
        composeRule.onNodeWithTag("vortix_collapsible_sidebar").assertIsDisplayed()

        // 2. Navigate across all 8 top-level screens live
        for (dest in VortixDestination.entries) {
            composeRule.onNodeWithTag("nav_rail_${dest.name}").performClick()
            composeRule.waitForIdle()
            assertEquals(dest, viewModel.currentDestination.value)
        }

        // 3. We are now on SETTINGS: exercise all Settings sections including Startup & Sync, Updates & About
        for (sectionName in listOf("SOURCES", "PLAYBACK", "EPG", "SUBTITLES", "REMOTE", "PARENTAL", "APPEARANCE", "LANGUAGE", "STARTUP", "SERVICES", "BACKUP", "UPDATES", "ABOUT")) {
            composeRule.onNodeWithTag("settings_section_$sectionName").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("about_github_card").assertIsDisplayed()
        composeRule.onNodeWithTag("about_kofi_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_section_STARTUP").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("startup_behavior_drawer_trigger").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("startup_behavior_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_behavior_LAST_CHANNEL").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_section_PLAYBACK").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_ffmpeg_status").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_stream_fmt_HLS").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("stream_fmt_HLS").assertIsSelected()
        composeRule.onNodeWithTag("stream_fmt_MPEG_TS").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            viewModel.settings.value.preferredStreamFormat == StreamOutputFormat.MPEG_TS
        }
        composeRule.onNodeWithTag("picker_stream_fmt_MPEG_TS").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("stream_fmt_MPEG_TS").assertIsSelected()
        composeRule.onNodeWithTag("stream_fmt_HLS").performClick()
        composeRule.onNodeWithTag("settings_section_UPDATES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_check_updates_button").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_section_SERVICES").performClick()
        composeRule.onNodeWithTag("settings_trakt_panel").assertIsDisplayed()

        // 4. Open Add Source dialog via Settings -> Sources
        composeRule.onNodeWithTag("settings_section_SOURCES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_add_source").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("source_name_input").assertIsDisplayed()
        viewModel.openAddSourceSheet(false)
        composeRule.waitForIdle()

        // 5. Open Profile Switcher dialog via Sidebar and verify Create Profile form
        composeRule.onNodeWithTag("sidebar_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_toggle_create_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_name_input").assertIsDisplayed()
        viewModel.openProfileSwitcher(false)
        composeRule.waitForIdle()

        // 6. Open QR Remote Setup dialog via Settings -> Phone QR button
        composeRule.onNodeWithTag("settings_qr_setup").performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.showQrRemoteSetup.value)
        viewModel.openQrRemoteSetup(false)
        composeRule.waitForIdle()
        assertFalse(viewModel.showQrRemoteSetup.value)
    }

    @Test
    fun offlineDownloadPauseHaltsImmediatelyAndRangeResumesToCompletion() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VortixDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val payload = ByteArray(128 * 1024) { idx -> ((idx * 31) and 0xFF).toByte() }
        val requestCount = AtomicInteger(0)
        val executor = Executors.newCachedThreadPool()
        val server = ServerSocket(0)
        val port = server.localPort

        val acceptTask = executor.submit {
            while (!server.isClosed) {
                val socket = try { server.accept() } catch (_: Exception) { break }
                executor.submit {
                    socket.use { s ->
                        val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                        var rangeStart = 0
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.startsWith("Range:", ignoreCase = true)) {
                                val raw = line.substringAfter("bytes=").substringBefore("-").trim()
                                rangeStart = raw.toIntOrNull() ?: 0
                            }
                        }
                        val reqNum = requestCount.incrementAndGet()
                        val out = s.getOutputStream()
                        val remaining = payload.size - rangeStart
                        if (rangeStart > 0) {
                            val hdr = "HTTP/1.1 206 Partial Content\r\n" +
                                "Content-Length: $remaining\r\n" +
                                "Content-Range: bytes $rangeStart-${payload.size - 1}/${payload.size}\r\n" +
                                "Connection: close\r\n\r\n"
                            out.write(hdr.toByteArray())
                        } else {
                            val hdr = "HTTP/1.1 200 OK\r\n" +
                                "Content-Length: ${payload.size}\r\n" +
                                "Accept-Ranges: bytes\r\n" +
                                "Connection: close\r\n\r\n"
                            out.write(hdr.toByteArray())
                        }
                        out.flush()

                        var offset = rangeStart
                        val chunkSize = 8192
                        while (offset < payload.size) {
                            val len = minOf(chunkSize, payload.size - offset)
                            try {
                                out.write(payload, offset, len)
                                out.flush()
                            } catch (_: Exception) {
                                break
                            }
                            offset += len
                            // Throttle first request so pause hits mid-transfer reliably
                            if (reqNum == 1) Thread.sleep(60)
                        }
                    }
                }
            }
        }

        try {
            val client = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            val manager = OfflineDownloadManager(context, client, db.offlineDownloadDao())

            manager.startOrResumeDownload(
                streamId = 77L,
                episodeId = 0L,
                title = "LiveResumeTest",
                sourceUrl = "http://127.0.0.1:$port/movie.mp4"
            )

            // Wait until partial file exists with > 0 bytes written
            var entity = waitForCondition(3000L) {
                val item = db.offlineDownloadDao().findExisting(77L, 0L)
                if (item != null && File(item.filePath).let { it.exists() && it.length() >= 8192L }) item else null
            }
            assertNotNull("Expected partial download to start writing bytes", entity)

            // Pause immediately and confirm PAUSED persists reliably (regression test for NonCancellable + Call cancel)
            manager.pauseDownload(entity!!.id)
            val paused = waitForCondition(3000L) {
                val item = db.offlineDownloadDao().getById(entity.id)
                if (item != null && item.status == DownloadStatus.PAUSED) item else null
            }
            assertNotNull("Download should transition to PAUSED promptly", paused)
            assertTrue("Partial bytes should be preserved on disk", paused!!.bytesDownloaded in 1 until payload.size.toLong())

            // Resume via HTTP Range and verify byte-exact completion
            manager.resumeById(entity.id)
            val completed = waitForCondition(5000L) {
                val item = db.offlineDownloadDao().getById(entity.id)
                if (item != null && item.status == DownloadStatus.COMPLETED) item else null
            }
            assertNotNull("Resumed download should reach COMPLETED", completed)
            assertEquals(payload.size.toLong(), completed!!.bytesDownloaded)
            assertArrayEquals(payload, File(completed.filePath).readBytes())

            // Clean up file
            File(completed.filePath).delete()
        } finally {
            server.close()
            acceptTask.cancel(true)
            executor.shutdownNow()
            db.close()
        }
        }
    }

    @Test
    fun dvrRecorderStopsCleanlyAndPersistsCompletedStatus() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VortixDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val executor = Executors.newCachedThreadPool()
        val server = ServerSocket(0)
        val port = server.localPort
        val tsChunk = ByteArray(4096) { 0x47 } // MPEG-TS sync byte pattern

        val acceptTask = executor.submit {
            while (!server.isClosed) {
                val socket = try { server.accept() } catch (_: Exception) { break }
                executor.submit {
                    socket.use { s ->
                        val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val out = s.getOutputStream()
                        out.write("HTTP/1.1 200 OK\r\nContent-Type: video/mp2t\r\n\r\n".toByteArray())
                        out.flush()
                        repeat(200) {
                            try {
                                out.write(tsChunk)
                                out.flush()
                                Thread.sleep(25)
                            } catch (_: Exception) {
                                return@submit
                            }
                        }
                    }
                }
            }
        }

        try {
            val client = OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            val dvr = DvrRecorderManager(context, client, db.dvrDao())
            val channel = StreamItemEntity(
                id = 505L,
                providerId = 1L,
                externalId = "live_505",
                categoryExternalId = "sports",
                categoryName = "Sports",
                contentType = ContentType.LIVE,
                title = "Live Arena HD",
                streamUrl = "http://127.0.0.1:$port/live.ts"
            )

            dvr.startRecording(channel, channel.streamUrl, "Championship Final")
            // Immediate guard prevents duplicate concurrent recordings of the same channel
            assertTrue("isRecordingChannel must be true immediately", dvr.isRecordingChannel(channel.id))
            dvr.startRecording(channel, channel.streamUrl, "Duplicate Ignored")

            // Wait until active recording row exists and has written bytes
            val active = waitForCondition(8000L) {
                val recs = db.dvrDao().observeAll().first()
                val rec = recs.firstOrNull()
                if (rec != null && File(rec.filePath).let { it.exists() && it.length() >= 4096L }) rec else null
            }
            assertNotNull("Expected DVR recording file to accumulate bytes", active)
            assertEquals(1, db.dvrDao().observeAll().first().size)

            // Stop recording and verify NonCancellable DB finalization writes COMPLETED
            dvr.stopRecordingByChannel(channel.id)
            val finished = waitForCondition(8000L) {
                val rec = db.dvrDao().observeAll().first().firstOrNull { it.id == active!!.id }
                if (rec != null && rec.status == DvrStatus.COMPLETED) rec else null
            }
            assertNotNull("Stopped DVR recording must transition to COMPLETED in Room", finished)
            assertTrue("Recorded file should have non-zero byte size", finished!!.fileSizeBytes >= 4096L)
            assertFalse("Channel should no longer report active recording after stop", dvr.isRecordingChannel(channel.id))
            waitForCondition(2000L) { if (dvr.activeRecordings.value.isEmpty()) true else null }

            File(finished.filePath).delete()
        } finally {
            server.close()
            acceptTask.cancel(true)
            executor.shutdownNow()
            db.close()
        }
        }
    }

    @Test
    fun backupManagerV2RoundTripsAutoFrameRateAndUserProfiles() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VortixDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = PreferencesRepository(context)
        val backup = BackupManager(context, db, prefs)

        try {
            prefs.update {
                it.copy(
                    autoFrameRateEnabled = false,
                    skipIntroSeconds = 45,
                    oledIdleMinutes = 10,
                    startupBehavior = com.example.data.model.StartupBehavior.LAST_CHANNEL,
                    autoStartOnBoot = true,
                    preferredAudioLanguage = "ar",
                    preferredSubtitleLanguage = "en",
                    autoCheckUpdates = false,
                    autoRotatePlayerLandscape = false,
                    audioSyncOffsetMs = 125L,
                    timeshiftBufferMinutes = 15,
                    traktClientId = "trakt_cid_99",
                    traktAutoScrobble = false,
                    minimizeToMiniPlayerOnBack = true,
                    remoteKeyBindingsJson = """{"RED_KEY":"RECORD_DVR"}""",
                    webdavUrl = "https://cloud.example/dav/",
                    webdavUsername = "rusty",
                    webdavAutoSyncEnabled = true,
                    tmdbApiKey = "tmdb_demo_key_123",
                    tmdbEnrichmentEnabled = false,
                    appLanguage = "ar"
                )
            }
            db.epgSourceDao().insert(
                com.example.data.model.EpgSourceEntity(
                    name = "EPGShare Global",
                    url = "https://epg.example/global.xml.gz",
                    priority = 0
                )
            )
            db.userProfileDao().insert(UserProfileEntity(name = "Main", isDefault = true))
            val kidsId = db.userProfileDao().insert(
                UserProfileEntity(name = "Junior", avatarColorHex = 0xFF10B981L, pin = "", isKidsMode = true)
            )
            db.providerDao().insert(
                com.example.data.model.ProviderEntity(
                    name = "Custom UA Playlist",
                    type = com.example.data.model.ProviderType.M3U,
                    url = "https://example.com/custom.m3u",
                    customUserAgent = "CustomAgent/3.0"
                )
            )

            val json = backup.exportToJson()
            assertTrue("Schema v6 must serialize autoFrameRateEnabled", json.contains("\"autoFrameRateEnabled\""))
            assertTrue("Schema v6 must serialize startupBehavior", json.contains("\"LAST_CHANNEL\""))
            assertTrue("Schema v6 must serialize audioSyncOffsetMs", json.contains("\"audioSyncOffsetMs\""))
            assertTrue("Schema v6 must serialize timeshiftBufferMinutes", json.contains("\"timeshiftBufferMinutes\""))
            assertTrue("Schema v6 must serialize traktClientId", json.contains("\"trakt_cid_99\""))
            assertTrue("Schema v6 must serialize minimizeToMiniPlayerOnBack", json.contains("\"minimizeToMiniPlayerOnBack\""))
            assertTrue("Schema v6 must serialize remoteKeyBindingsJson", json.contains("RECORD_DVR"))
            assertTrue("Schema v6 must serialize webdavUrl", json.contains("cloud.example"))
            assertTrue("Schema v6 must serialize epgSources", json.contains("EPGShare Global"))
            assertTrue("Schema v6 must serialize tmdbApiKey", json.contains("\"tmdb_demo_key_123\""))
            assertTrue("Schema v6 must serialize appLanguage", json.contains("\"appLanguage\"") && json.contains("\"ar\""))
            assertTrue("Schema v6 must serialize customUserAgent", json.contains("\"customUserAgent\"") && json.contains("CustomAgent"))
            assertTrue("Schema v6 must serialize custom profiles", json.contains("\"Junior\""))

            // Wipe state to simulate fresh device restore
            prefs.update {
                it.copy(
                    autoFrameRateEnabled = true,
                    skipIntroSeconds = 85,
                    oledIdleMinutes = 5,
                    startupBehavior = com.example.data.model.StartupBehavior.HOME,
                    autoStartOnBoot = false,
                    preferredAudioLanguage = "",
                    preferredSubtitleLanguage = "",
                    autoCheckUpdates = true,
                    autoRotatePlayerLandscape = true,
                    audioSyncOffsetMs = 0L,
                    timeshiftBufferMinutes = 0,
                    traktClientId = "",
                    traktAutoScrobble = true,
                    minimizeToMiniPlayerOnBack = false,
                    remoteKeyBindingsJson = "",
                    webdavUrl = "",
                    webdavUsername = "",
                    webdavAutoSyncEnabled = false,
                    tmdbApiKey = "",
                    tmdbEnrichmentEnabled = true,
                    appLanguage = "system"
                )
            }
            db.userProfileDao().deleteById(kidsId)
            db.epgSourceDao().getAll().forEach { db.epgSourceDao().deleteById(it.id) }
            assertEquals(1, db.userProfileDao().getAll().size)

            val summary = backup.importFromJson(json)
            assertTrue(summary.settingsRestored)
            val restoredSettings = prefs.getCurrent()
            assertFalse(restoredSettings.autoFrameRateEnabled)
            assertEquals(45, restoredSettings.skipIntroSeconds)
            assertEquals(10, restoredSettings.oledIdleMinutes)
            assertEquals(com.example.data.model.StartupBehavior.LAST_CHANNEL, restoredSettings.startupBehavior)
            assertTrue(restoredSettings.autoStartOnBoot)
            assertEquals("ar", restoredSettings.preferredAudioLanguage)
            assertEquals("en", restoredSettings.preferredSubtitleLanguage)
            assertFalse(restoredSettings.autoCheckUpdates)
            assertFalse(restoredSettings.autoRotatePlayerLandscape)
            assertEquals(125L, restoredSettings.audioSyncOffsetMs)
            assertEquals(15, restoredSettings.timeshiftBufferMinutes)
            assertEquals("trakt_cid_99", restoredSettings.traktClientId)
            assertFalse(restoredSettings.traktAutoScrobble)
            assertTrue(restoredSettings.minimizeToMiniPlayerOnBack)
            assertTrue(restoredSettings.remoteKeyBindingsJson.contains("RECORD_DVR"))
            assertEquals("https://cloud.example/dav/", restoredSettings.webdavUrl)
            assertEquals("rusty", restoredSettings.webdavUsername)
            assertTrue(restoredSettings.webdavAutoSyncEnabled)
            assertEquals("tmdb_demo_key_123", restoredSettings.tmdbApiKey)
            assertEquals("ar", restoredSettings.appLanguage)
            assertFalse(restoredSettings.tmdbEnrichmentEnabled)

            val restoredProfiles = db.userProfileDao().getAll()
            assertTrue(restoredProfiles.any { it.name == "Junior" && it.isKidsMode })
            val restoredProviders = db.providerDao().getAll()
            assertTrue(restoredProviders.any { it.customUserAgent == "CustomAgent/3.0" })
            val restoredEpgSources = db.epgSourceDao().getAll()
            assertTrue(restoredEpgSources.any { it.name == "EPGShare Global" })
        } finally {
            db.close()
        }
        }
    }

    @Test
    fun parsesTenThousandM3uChannelsAndTenThousandXmltvProgramsFastAndThreadSafe() {
        runBlocking {
        // 1. Stress benchmark: 10,000 M3U channels
        val m3uBuilder = StringBuilder(1_200_000)
        m3uBuilder.append("#EXTM3U url-tvg=\"https://epg.vortix.test/guide.xml\"\n")
        for (i in 1..10_000) {
            m3uBuilder.append("#EXTINF:-1 tvg-id=\"ch.$i\" tvg-chno=\"$i\" group-title=\"Group ${i % 25}\",Channel $i HD\n")
            m3uBuilder.append("https://stream.vortix.test/live/$i.m3u8\n")
        }
        val m3uBytes = m3uBuilder.toString().toByteArray(Charsets.UTF_8)
        val m3uStart = System.nanoTime()
        val m3uResult = M3uPlaylistParser.parse(ByteArrayInputStream(m3uBytes), providerId = 1L)
        val m3uElapsedMs = (System.nanoTime() - m3uStart) / 1_000_000L

        assertEquals(10_000, m3uResult.items.size)
        assertEquals(25, m3uResult.categories.size)
        assertTrue("10k M3U parse took ${m3uElapsedMs}ms (budget < 4000ms)", m3uElapsedMs < 4000L)

        // 2. Stress benchmark + accuracy: 10,000 XMLTV EPG programmes with our zero-alloc timestamp parser
        val nowMs = System.currentTimeMillis()
        val utcFmt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val xmlBuilder = StringBuilder(2_000_000)
        xmlBuilder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?><tv>")
        for (i in 0 until 10_000) {
            val start = nowMs + (i % 12) * 3_600_000L
            val stop = start + 3_600_000L
            xmlBuilder.append("<programme channel=\"ch.${(i % 200) + 1}\" start=\"")
                .append(utcFmt.format(Date(start))).append(" +0000\" stop=\"")
                .append(utcFmt.format(Date(stop))).append(" +0000\">")
                .append("<title>Show $i</title></programme>")
        }
        xmlBuilder.append("</tv>")
        val xmlBytes = xmlBuilder.toString().toByteArray(Charsets.UTF_8)

        val epgStart = System.nanoTime()
        val programs = XmltvEpgParser.parse(ByteArrayInputStream(xmlBytes), providerId = 1L, maxPrograms = 15_000)
        val epgElapsedMs = (System.nanoTime() - epgStart) / 1_000_000L

        assertEquals(10_000, programs.size)
        assertTrue("10k XMLTV parse took ${epgElapsedMs}ms (budget < 4000ms)", epgElapsedMs < 4000L)

        // 3. Thread-safety check for XmltvEpgParser.parseXmltvTime across 8 concurrent workers
        val expectedUtc = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US).parse("20260715143000 +0200")!!.time
        assertEquals(expectedUtc, XmltvEpgParser.parseXmltvTime("20260715143000 +0200"))

        val results = (1..8).map {
            async(Dispatchers.Default) {
                repeat(1000) {
                    assertEquals(expectedUtc, XmltvEpgParser.parseXmltvTime("20260715143000 +0200"))
                }
                true
            }
        }.awaitAll()
        assertTrue(results.all { it })
        }
    }

    private suspend fun <T> waitForCondition(timeoutMs: Long, check: suspend () -> T?): T? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val res = check()
            if (res != null) return res
            kotlinx.coroutines.delay(50L)
        }
        return check()
    }
}
