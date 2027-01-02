package com.example.data.repository

import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.DrmScheme
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.StreamItemEntity
import com.example.data.model.SyncProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * Loads legal, royalty-free public HLS, MPEG-DASH, Widevine, ClearKey, VOD, Series,
 * Radio, and 2D EPG test streams (Google Shaka / Blender Foundation / Dash-IF)
 * when the user explicitly clicks "Load Open-Stream Demo".
 */
internal suspend fun VortixRepository.loadDemoCatalog(progress: MutableStateFlow<SyncProgress>) = withContext(Dispatchers.IO) {
    progress.value = SyncProgress(true, "Open-Stream Demo", "Preparing public HLS, DASH & DRM test streams…", 0.35f)
    val existing = database.providerDao().getAll().firstOrNull { it.url == "https://vortixtv.demo/open-streams.m3u8" }
    if (existing != null) {
        deleteProvider(existing.id)
    }

    val providerId = database.providerDao().insert(
        ProviderEntity(
            name = "Public Open-Stream Lab (HLS • DASH • DRM)",
            type = ProviderType.M3U,
            url = "https://vortixtv.demo/open-streams.m3u8",
            isActive = true,
            lastSyncedAt = System.currentTimeMillis(),
            channelCount = 10,
            vodCount = 4,
            seriesCount = 2
        )
    )

    val categories = listOf(
        CategoryEntity(providerId = providerId, externalId = "demo_drm", name = "DRM Reference (Widevine & ClearKey)", contentType = ContentType.LIVE, sortOrder = 0, isPinned = true),
        CategoryEntity(providerId = providerId, externalId = "demo_uhd", name = "4K UHD & Live Broadcast", contentType = ContentType.LIVE, sortOrder = 1),
        CategoryEntity(providerId = providerId, externalId = "demo_movies", name = "Open Cinema 4K", contentType = ContentType.VOD, sortOrder = 0, isPinned = true),
        CategoryEntity(providerId = providerId, externalId = "demo_series", name = "Open Animation Series", contentType = ContentType.SERIES, sortOrder = 0),
        CategoryEntity(providerId = providerId, externalId = "demo_radio", name = "Ambient & Hi-Fi Radio", contentType = ContentType.RADIO, sortOrder = 0)
    )
    database.categoryDao().insertAll(categories)

    val streams = listOf(
        // DRM Widevine & ClearKey Reference Channels
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_wv_1",
            categoryExternalId = "demo_drm",
            categoryName = "DRM Reference (Widevine & ClearKey)",
            contentType = ContentType.LIVE,
            title = "Shaka Angel One (Widevine DASH)",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one-widevine/dash.mpd",
            epgChannelId = "epg.shaka.wv",
            channelNumber = 101,
            drmScheme = DrmScheme.WIDEVINE,
            drmLicenseUri = "https://cwip-shaka-proxy.appspot.com/no_auth",
            drmMultiSession = true,
            catchupType = "default",
            catchupDays = 3,
            containerExt = "mpd",
            isFavorite = true,
            sortOrder = 1
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_wv_2",
            categoryExternalId = "demo_drm",
            categoryName = "DRM Reference (Widevine & ClearKey)",
            contentType = ContentType.LIVE,
            title = "Sintel 4K (Widevine Multi-Track)",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/sintel-widevine/dash.mpd",
            epgChannelId = "epg.sintel.wv",
            channelNumber = 102,
            drmScheme = DrmScheme.WIDEVINE,
            drmLicenseUri = "https://cwip-shaka-proxy.appspot.com/no_auth",
            drmMultiSession = true,
            catchupType = "default",
            catchupDays = 3,
            containerExt = "mpd",
            sortOrder = 2
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_ck_1",
            categoryExternalId = "demo_drm",
            categoryName = "DRM Reference (Widevine & ClearKey)",
            contentType = ContentType.LIVE,
            title = "Angel One (ClearKey Inline JWK)",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one-clearkey/dash.mpd",
            epgChannelId = "epg.clearkey.1",
            channelNumber = 103,
            drmScheme = DrmScheme.CLEARKEY,
            drmClearKeyJson = "4d97930a3d7b55fa81d0028653f5e499:429ec76475e7a952d224d8ef867f12b6",
            drmMultiSession = true,
            containerExt = "mpd",
            isFavorite = true,
            sortOrder = 3
        ),
        // Clear HLS & DASH Live Broadcast Reference
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_hls_1",
            categoryExternalId = "demo_uhd",
            categoryName = "4K UHD & Live Broadcast",
            contentType = ContentType.LIVE,
            title = "Mux Broadcast Test (HLS 1080p)",
            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            epgChannelId = "epg.mux.hd",
            channelNumber = 201,
            catchupType = "default",
            catchupDays = 7,
            containerExt = "m3u8",
            isFavorite = true,
            sortOrder = 4
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_hls_2",
            categoryExternalId = "demo_uhd",
            categoryName = "4K UHD & Live Broadcast",
            contentType = ContentType.LIVE,
            title = "Apple BipBop Advanced (HLS)",
            streamUrl = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
            epgChannelId = "epg.apple.bipbop",
            channelNumber = 202,
            catchupType = "default",
            catchupDays = 5,
            containerExt = "m3u8",
            sortOrder = 5
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_dash_1",
            categoryExternalId = "demo_uhd",
            categoryName = "4K UHD & Live Broadcast",
            contentType = ContentType.LIVE,
            title = "Shaka Tears of Steel (DASH 4K)",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/tos-ttml/dash.mpd",
            epgChannelId = "epg.tos.4k",
            channelNumber = 203,
            catchupType = "default",
            catchupDays = 2,
            containerExt = "mpd",
            sortOrder = 6
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_dash_2",
            categoryExternalId = "demo_uhd",
            categoryName = "4K UHD & Live Broadcast",
            contentType = ContentType.LIVE,
            title = "Dash-IF Live Clock Reference",
            streamUrl = "https://livesim2.dashif.org/livesim2/testpic_2s/Manifest.mpd",
            epgChannelId = "epg.dashif.live",
            channelNumber = 204,
            containerExt = "mpd",
            sortOrder = 7
        ),
        // Cinema VOD
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_vod_1",
            categoryExternalId = "demo_movies",
            categoryName = "Open Cinema 4K",
            contentType = ContentType.VOD,
            title = "Tears of Steel",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/tos-ttml/dash.mpd",
            year = "2012",
            rating = "8.1",
            plot = "In an apocalyptic Amsterdam, a group of warriors and scientists gather at the Oude Kerk to stage a desperate technological experiment to rescue the world from destructive robots.",
            genres = "Sci-Fi, Action, Cyberpunk",
            director = "Ian Hubert",
            cast = "Derek de Lint, Sergio Hasselbaink, Rogier Schippers",
            trailerUrl = "https://www.youtube.com/watch?v=R6MlUcmOul8",
            containerExt = "mpd",
            sortOrder = 1
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_vod_2",
            categoryExternalId = "demo_movies",
            categoryName = "Open Cinema 4K",
            contentType = ContentType.VOD,
            title = "Sintel",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/sintel-mp4-only/dash.mpd",
            year = "2010",
            rating = "8.5",
            plot = "A lonely young woman named Sintel searches relentlessly for a baby dragon she rescued and named Scales, uncovering a haunting truth at the end of her journey.",
            genres = "Fantasy, Adventure, Animation",
            director = "Colin Levy",
            cast = "Halina Reijn, Thom Hoffman",
            trailerUrl = "https://www.youtube.com/watch?v=eRsGyueVLvQ",
            containerExt = "mpd",
            sortOrder = 2
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_vod_3",
            categoryExternalId = "demo_movies",
            categoryName = "Open Cinema 4K",
            contentType = ContentType.VOD,
            title = "Big Buck Bunny",
            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            year = "2008",
            rating = "7.9",
            plot = "A giant, gentle rabbit deals with three mischievous forest rodents who relentlessly bully the woodland creatures around his burrow.",
            genres = "Comedy, Family, Animation",
            director = "Sacha Goedegebure",
            cast = "Blender Open Movie Studio",
            trailerUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
            containerExt = "m3u8",
            sortOrder = 3
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_vod_4",
            categoryExternalId = "demo_movies",
            categoryName = "Open Cinema 4K",
            contentType = ContentType.VOD,
            title = "Angel One (Multi-Language)",
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd",
            year = "2015",
            rating = "7.7",
            plot = "Reference multi-audio and multi-subtitle sci-fi broadcast showcase designed for validating track switching, captions, and adaptive bitrate transitions.",
            genres = "Sci-Fi, Showcase",
            director = "Shaka Reference Studio",
            cast = "Reference Broadcast Cast",
            containerExt = "mpd",
            sortOrder = 4
        ),
        // Series
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_series_1",
            categoryExternalId = "demo_series",
            categoryName = "Open Animation Series",
            contentType = ContentType.SERIES,
            title = "Blender Open Anthology",
            streamUrl = "",
            year = "2024",
            rating = "8.7",
            plot = "Curated multi-season showcase of open cinema shorts and technical HDR/DASH reference episodes with Up-Next countdown and Skip-Intro support.",
            genres = "Sci-Fi, Fantasy, Anthology",
            director = "Blender Studio Collective",
            cast = "Open Cinema Creators",
            trailerUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
            sortOrder = 1
        ),
        // Radio
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_radio_1",
            categoryExternalId = "demo_radio",
            categoryName = "Ambient & Hi-Fi Radio",
            contentType = ContentType.RADIO,
            title = "SomaFM Groove Salad (Ambient)",
            streamUrl = "https://ice2.somafm.com/groovesalad-128-mp3",
            channelNumber = 901,
            containerExt = "mp3",
            sortOrder = 1
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_radio_2",
            categoryExternalId = "demo_radio",
            categoryName = "Ambient & Hi-Fi Radio",
            contentType = ContentType.RADIO,
            title = "SomaFM Drone Zone (Atmospheric)",
            streamUrl = "https://ice2.somafm.com/dronezone-128-mp3",
            channelNumber = 902,
            containerExt = "mp3",
            sortOrder = 2
        ),
        StreamItemEntity(
            providerId = providerId,
            externalId = "demo_radio_3",
            categoryExternalId = "demo_radio",
            categoryName = "Ambient & Hi-Fi Radio",
            contentType = ContentType.RADIO,
            title = "SomaFM DEF CON Radio (Synth)",
            streamUrl = "https://ice2.somafm.com/defcon-128-mp3",
            channelNumber = 903,
            containerExt = "mp3",
            sortOrder = 3
        )
    )
    database.streamDao().insertChunked(streams)

    val demoEpisodes = listOf(
        EpisodeEntity(
            providerId = providerId,
            seriesExternalId = "demo_series_1",
            externalId = "ep_s1e1",
            seasonNumber = 1,
            episodeNumber = 1,
            title = "Episode 1: Angel One Pilot",
            plot = "Multi-track audio and subtitle showcase episode.",
            durationSec = 60,
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd",
            containerExt = "mpd"
        ),
        EpisodeEntity(
            providerId = providerId,
            seriesExternalId = "demo_series_1",
            externalId = "ep_s1e2",
            seasonNumber = 1,
            episodeNumber = 2,
            title = "Episode 2: Big Buck Bunny",
            plot = "High-bitrate HLS animation episode.",
            durationSec = 596,
            streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
            containerExt = "m3u8"
        ),
        EpisodeEntity(
            providerId = providerId,
            seriesExternalId = "demo_series_1",
            externalId = "ep_s2e1",
            seasonNumber = 2,
            episodeNumber = 1,
            title = "Episode 1: Tears of Steel",
            plot = "Cyberpunk VFX live-action short in MPEG-DASH.",
            durationSec = 734,
            streamUrl = "https://storage.googleapis.com/shaka-demo-assets/tos-ttml/dash.mpd",
            containerExt = "mpd"
        )
    )
    database.episodeDao().insertAll(demoEpisodes)

    // Generate real-time 2D EPG timeline entries spanning past (Catch-Up) -> now -> +6h
    val now = System.currentTimeMillis()
    val hourMs = 3_600_000L
    val baseHour = (now / hourMs) * hourMs
    val channelEpgPairs = listOf(
        "epg.shaka.wv" to listOf("Widevine L1 Encryption Lab", "Adaptive 4K Streaming Live", "DRM Key Rotation Deep Dive", "HDR10 Broadcast Mastering", "Late Night Cinema Feed"),
        "epg.sintel.wv" to listOf("Sintel Director Commentary", "Multi-Audio Track Showcase", "4K Fantasy Feature Replay", "Behind the Render Farm", "Open Cinema Spotlight"),
        "epg.clearkey.1" to listOf("W3C ClearKey Inline JWK", "CENC Decryption Telemetry", "Low-Latency DASH Lab", "Subtitle Styling Demo", "Midnight Broadcast Test"),
        "epg.mux.hd" to listOf("Global News & Tech Live", "Mux Broadcast Hour", "Live Sports Telemetry", "Evening Documentary", "Overnight World Feed"),
        "epg.apple.bipbop" to listOf("fMP4 Low-Latency Broadcast", "Audio Sync & Closed Captions", "Adaptive Bitrate Stress Test", "Studio Control Live", "Nightly Signal Check"),
        "epg.tos.4k" to listOf("Sci-Fi Cinema Classics", "Tears of Steel 4K Feature", "Cyberpunk Visual Effects", "Director Q&A Archive", "Future Vision Marathon"),
        "epg.dashif.live" to listOf("UTC Sync Reference Feed", "Live Segment Clock", "DASH-IF Interop Stream", "Frame-Accurate Sync", "Continuous Live Signal")
    )

    val epgItems = ArrayList<EpgProgramEntity>()
    channelEpgPairs.forEach { (epgId, titles) ->
        titles.forEachIndexed { idx, showTitle ->
            val start = baseHour + (idx - 2) * hourMs
            val end = start + hourMs
            epgItems.add(
                EpgProgramEntity(
                    providerId = providerId,
                    epgChannelId = epgId,
                    title = showTitle,
                    description = "Live adaptive stream showcase on VortixTV with telemetry HUD and instant Catch-Up archive support.",
                    category = if (epgId.contains("wv") || epgId.contains("clearkey")) "DRM Reference" else "Broadcast",
                    startTimeMs = start,
                    endTimeMs = end,
                    hasArchive = end <= now
                )
            )
        }
    }
    database.epgDao().insertChunked(epgItems)
    progress.value = SyncProgress(false, "Ready", "Open-Stream Lab loaded (Widevine, ClearKey, HLS, DASH, EPG)", 1f)
}
