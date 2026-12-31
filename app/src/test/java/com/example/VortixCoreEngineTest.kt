package com.example

import com.example.data.model.DrmScheme
import com.example.data.parser.M3uPlaylistParser
import com.example.data.remote.StalkerPortalClient
import com.example.player.VortixDrmEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VortixCoreEngineTest {

    @Test
    fun parsesWidevinePlayReadyAndClearKeyM3uDirectives() {
        val sampleM3u = """
            #EXTM3U url-tvg="https://epg.example.com/guide.xml.gz"
            #EXTINF:-1 tvg-id="ch.wv" tvg-chno="101" group-title="Sports UHD" catchup="default" catchup-days="5" catchup-source="https://cdn.example.com/archive/{utc}.m3u8",Sports 4K Widevine
            #KODIPROP:inputstream.adaptive.license_type=com.widevine.alpha
            #KODIPROP:inputstream.adaptive.license_key=https://license.example.com/wv|Authorization=Bearer123
            #EXTVLCOPT:http-user-agent=VortixTestUA/2.0
            https://cdn.example.com/live/sports.mpd|Referer=https://portal.example.com
            #EXTINF:-1 tvg-id="ch.ck" group-title="DRM Lab",Cinema ClearKey
            #KODIPROP:inputstream.adaptive.license_type=clearkey
            #KODIPROP:inputstream.adaptive.license_key=4d97930a3d7b55fa81d0028653f5e499:429ec76475e7a952d224d8ef867f12b6
            https://cdn.example.com/live/clearkey.mpd
            #EXTINF:-1 tvg-id="ch.pr" group-title="DRM Lab",Broadcast PlayReady
            #KODIPROP:inputstream.adaptive.license_type=com.microsoft.playready
            #KODIPROP:inputstream.adaptive.license_key=https://license.example.com/pr
            https://cdn.example.com/live/playready.ism/manifest
        """.trimIndent()

        val result = M3uPlaylistParser.parse(ByteArrayInputStream(sampleM3u.toByteArray()), providerId = 1L)

        assertEquals("https://epg.example.com/guide.xml.gz", result.detectedEpgUrl)
        assertEquals(3, result.items.size)

        val wv = result.items[0]
        assertEquals(DrmScheme.WIDEVINE, wv.drmScheme)
        assertEquals("https://license.example.com/wv", wv.drmLicenseUri)
        val drmHeaders = VortixDrmEngine.parseJsonMap(wv.drmHeadersJson)
        val httpHeaders = VortixDrmEngine.parseJsonMap(wv.httpHeadersJson)
        assertEquals("Bearer123", drmHeaders["Authorization"])
        assertEquals("VortixTestUA/2.0", httpHeaders["User-Agent"])
        assertEquals("https://portal.example.com", httpHeaders["Referer"])
        assertEquals(5, wv.catchupDays)

        val ck = result.items[1]
        assertEquals(DrmScheme.CLEARKEY, ck.drmScheme)
        val jwk = VortixDrmEngine.buildClearKeyJwkJson(ck.drmClearKeyJson)
        assertTrue(jwk.contains("\"kty\":\"oct\""))
        assertTrue(jwk.contains("\"type\":\"temporary\""))

        val pr = result.items[2]
        assertEquals(DrmScheme.PLAYREADY, pr.drmScheme)
        assertEquals("https://license.example.com/pr", pr.drmLicenseUri)
    }

    @Test
    fun parsesAllSixteenDrmAndFailoverCasesFromDemoPlaylist() {
        val stream = javaClass.classLoader?.getResourceAsStream("demo-drm.m3u") ?: return
        val parsed = stream.use { M3uPlaylistParser.parse(it, providerId = 1L) }

        // 17 raw entries -> Entry 15 has 2 links merged into 1 channel with 2 failover candidates
        assertEquals(16, parsed.items.size)

        // Entry 01: ClearKey hex
        assertEquals(DrmScheme.CLEARKEY, parsed.items[0].drmScheme)
        assertTrue(VortixDrmEngine.buildClearKeyJwkJson(parsed.items[0].drmClearKeyJson).contains("QGCoZYh4Qmecv5GuW64ecg"))

        // Entry 02: Multi-Key 3 pairs
        val multiJwk = VortixDrmEngine.buildClearKeyJwkJson(parsed.items[1].drmClearKeyJson)
        assertEquals(3, JSONObject(multiJwk).getJSONArray("keys").length())

        // Entry 03: Inline W3C JWK
        assertEquals(DrmScheme.CLEARKEY, parsed.items[2].drmScheme)
        assertTrue(VortixDrmEngine.buildClearKeyJwkJson(parsed.items[2].drmClearKeyJson).contains("_DU0CDcxDMD7U96X4ipp4A"))

        // Entry 04: Kodi 21 drm_legacy ClearKey
        assertEquals(DrmScheme.CLEARKEY, parsed.items[3].drmScheme)
        assertTrue(VortixDrmEngine.buildClearKeyJwkJson(parsed.items[3].drmClearKeyJson).contains("\"kty\":\"oct\""))

        // Entry 05: Remote ClearKey License Server
        assertEquals(DrmScheme.CLEARKEY, parsed.items[4].drmScheme)
        assertTrue(parsed.items[4].drmLicenseUri.startsWith("https://cwip-shaka-proxy.appspot.com/clearkey"))

        // Entry 06: Manifest + Pipe Headers
        val hdr6 = VortixDrmEngine.parseJsonMap(parsed.items[5].httpHeadersJson)
        assertEquals("https://demo.axinom.com/", hdr6["Referer"])
        assertTrue(hdr6["User-Agent"]?.contains("Tizen") == true)

        // Entry 10: Widevine custom JWT header X-AxDRM-Message
        assertEquals(DrmScheme.WIDEVINE, parsed.items[9].drmScheme)
        assertTrue(VortixDrmEngine.parseJsonMap(parsed.items[9].drmHeadersJson)["X-AxDRM-Message"]?.startsWith("eyJ") == true)

        // Entry 11: Kodi 21 drm_legacy Widevine + license_headers
        assertEquals(DrmScheme.WIDEVINE, parsed.items[10].drmScheme)
        assertEquals("https://drm-widevine-licensing.axtest.net/AcquireLicense", parsed.items[10].drmLicenseUri)
        assertTrue(VortixDrmEngine.parseJsonMap(parsed.items[10].drmHeadersJson)["X-AxDRM-Message"]?.startsWith("eyJ") == true)

        // Entry 12: PlayReady with X-AxDRM-Message
        assertEquals(DrmScheme.PLAYREADY, parsed.items[11].drmScheme)
        assertTrue(VortixDrmEngine.parseJsonMap(parsed.items[11].drmHeadersJson)["X-AxDRM-Message"]?.startsWith("eyJ") == true)

        // Entry 15: Multi-Link Failover grouped (Dead Link 1 -> Working Axinom ClearKey Link 2)
        val candidates = VortixDrmEngine.extractFailoverCandidates(parsed.items[14])
        assertEquals(2, candidates.size)
        assertTrue(candidates[0].streamUrl.contains("invalid.example.invalid"))
        assertTrue(candidates[1].streamUrl.contains("media.axprod.net"))
        assertEquals(DrmScheme.CLEARKEY, candidates[1].drmScheme)
    }

    @Test
    fun togglesStalkerHlsTsFailoverCorrectly() {
        assertEquals(
            "http://iptv.example.com/live/123.ts",
            StalkerPortalClient.toggleHlsTsFailover("http://iptv.example.com/live/123.m3u8")
        )
        assertEquals(
            "http://iptv.example.com/live/123.m3u8",
            StalkerPortalClient.toggleHlsTsFailover("http://iptv.example.com/live/123.ts")
        )
    }

    @Test
    fun encodesQrMatrixAndInfersLocalSubtitleMimeTypes() {
        val matrix = com.example.data.remote.LanRemoteSetupServer.encodeQrMatrix("http://192.168.1.50:8765/", 33)
        assertTrue(matrix.isNotEmpty())
        assertTrue(matrix.any { row -> row.any { it } })

        assertEquals(androidx.media3.common.MimeTypes.APPLICATION_SUBRIP, VortixDrmEngine.inferSubtitleMimeType("content://docs/movie.srt"))
        assertEquals(androidx.media3.common.MimeTypes.TEXT_VTT, VortixDrmEngine.inferSubtitleMimeType("content://docs/movie.vtt"))
        assertEquals(androidx.media3.common.MimeTypes.TEXT_SSA, VortixDrmEngine.inferSubtitleMimeType("content://docs/anime.ass"))
        assertEquals(androidx.media3.common.MimeTypes.APPLICATION_TTML, VortixDrmEngine.inferSubtitleMimeType("content://docs/caption.ttml"))
    }

    @Test
    fun lanRemoteSetupServerEnforcesPinAndReceivesPayload() {
        var received: com.example.data.remote.RemoteSourcePayload? = null
        val receivedLatch = java.util.concurrent.CountDownLatch(1)
        val server = com.example.data.remote.LanRemoteSetupServer(onSourceReceived = { payload ->
            received = payload
            receivedLatch.countDown()
        })
        server.start(preferredPort = 0)
        try {
            var waited = 0
            while (!server.state.value.isRunning && waited < 40) {
                Thread.sleep(50)
                waited++
            }
            val state = server.state.value
            assertTrue(state.isRunning)
            assertEquals(4, state.sessionPin.length)

            val port = state.portalUrl.substringAfterLast(':').substringBefore('/').toInt()
            val client = okhttp3.OkHttpClient()

            // GET / returns mobile setup HTML
            val htmlResp = client.newCall(okhttp3.Request.Builder().url("http://127.0.0.1:$port/").build()).execute()
            assertEquals(200, htmlResp.code)
            assertTrue(htmlResp.body?.string()?.contains("VORTIX TV") == true)
            htmlResp.close()

            // Wrong PIN is rejected with 403
            val jsonMedia = okhttp3.MediaType.Companion.run { "application/json".toMediaType() }
            val badPinCode = if (state.sessionPin == "0000") "9999" else "0000"
            val badReq = okhttp3.Request.Builder()
                .url("http://127.0.0.1:$port/api/source")
                .post(
                    okhttp3.RequestBody.Companion.run {
                        """{"pin":"$badPinCode","type":"M3U","name":"Test","url":"https://example.com/list.m3u"}""".toRequestBody(jsonMedia)
                    }
                ).build()
            val badResp = client.newCall(badReq).execute()
            assertEquals(403, badResp.code)
            badResp.close()

            // Valid PIN succeeds and invokes callback
            val okReq = okhttp3.Request.Builder()
                .url("http://127.0.0.1:$port/api/source")
                .post(
                    okhttp3.RequestBody.Companion.run {
                        """{"pin":"${state.sessionPin}","type":"XTREAM","name":"LivingRoom","url":"http://demo.test","username":"u1","password":"p1"}""".toRequestBody(jsonMedia)
                    }
                ).build()
            val okResp = client.newCall(okReq).execute()
            assertEquals(200, okResp.code)
            okResp.close()
            assertTrue(receivedLatch.await(3, java.util.concurrent.TimeUnit.SECONDS))
            assertEquals("LivingRoom", received?.name)
            assertEquals("u1", received?.username)
        } finally {
            server.stop()
        }
    }

    @Test
    fun stripsUtf8BomAndRejectsNonUrlGarbageLinesInM3uParser() {
        val dirtyM3u = "\uFEFF#EXTM3U url-tvg=\"https://epg.test/guide.xml\"\n" +
            "not-a-valid-url-line\n" +
            "{\"value\":\"bad-json-wrapper\"}\n" +
            "#EXTINF:-1 tvg-id=\"ch.valid\" group-title=\"News\",Valid Channel\n" +
            "https://cdn.test/live/news.m3u8\n"

        val parsed = M3uPlaylistParser.parse(ByteArrayInputStream(dirtyM3u.toByteArray(Charsets.UTF_8)), providerId = 2L)
        assertEquals("https://epg.test/guide.xml", parsed.detectedEpgUrl)
        assertEquals(1, parsed.items.size)
        assertEquals("Valid Channel", parsed.items.first().title)
        assertEquals("https://cdn.test/live/news.m3u8", parsed.items.first().streamUrl)
    }

    @Test
    fun cyclesVideoAspectModesCleanly() {
        val fit = com.example.player.VideoAspectMode.FIT
        val fill = fit.next()
        val zoom = fill.next()
        val backToFit = zoom.next()
        assertEquals(com.example.player.VideoAspectMode.FILL, fill)
        assertEquals(com.example.player.VideoAspectMode.ZOOM, zoom)
        assertEquals(fit, backToFit)
    }

    @Test
    fun detectsSeparatorBannerTitlesCleanly() {
        assertTrue(com.example.ui.viewmodel.VortixViewModel.isSeparatorBanner("##### FRANCE 4K #####"))
        assertTrue(com.example.ui.viewmodel.VortixViewModel.isSeparatorBanner("===== SPORTS UHD ====="))
        assertTrue(com.example.ui.viewmodel.VortixViewModel.isSeparatorBanner("***** VIP CINEMA *****"))
        assertTrue(!com.example.ui.viewmodel.VortixViewModel.isSeparatorBanner("BBC One HD"))
        assertTrue(!com.example.ui.viewmodel.VortixViewModel.isSeparatorBanner("TF1 4K"))
        assertTrue(!com.example.ui.viewmodel.VortixViewModel.isSeparatorBanner("#1 News Live"))
    }

    @Test
    fun stalkerToggleHlsTsHandlesQueryExtensionParam() {
        assertEquals(
            "http://portal.test/play/live.php?stream=123&extension=m3u8&token=abc",
            StalkerPortalClient.toggleHlsTsFailover("http://portal.test/play/live.php?stream=123&extension=ts&token=abc")
        )
        assertEquals(
            "http://portal.test/play/live.php?stream=123&extension=ts&token=abc",
            StalkerPortalClient.toggleHlsTsFailover("http://portal.test/play/live.php?stream=123&extension=m3u8&token=abc")
        )
    }

    @Test
    fun drmEngineForcesDefaultLicenseUriForRemoteServers() {
        val wvItem = com.example.data.model.StreamItemEntity(
            id = 10L,
            providerId = 1L,
            externalId = "wv_test",
            categoryExternalId = "drm",
            contentType = com.example.data.model.ContentType.LIVE,
            title = "Axinom Widevine",
            streamUrl = "https://media.axprod.net/TestVectors/v7-MultiDRM-SingleKey/Manifest.mpd",
            drmScheme = DrmScheme.WIDEVINE,
            drmLicenseUri = "https://drm-widevine-licensing.axtest.net/AcquireLicense",
            drmHeadersJson = """{"X-AxDRM-Message":"token123"}"""
        )
        val mediaItem = VortixDrmEngine.buildMediaItem(wvItem, wvItem.streamUrl)
        val drmCfg = mediaItem.localConfiguration?.drmConfiguration
        assertTrue(drmCfg != null)
        assertEquals(true, drmCfg?.forceDefaultLicenseUri)
        assertEquals("token123", drmCfg?.licenseRequestHeaders?.get("X-AxDRM-Message"))
    }

    @Test
    fun pipeHeadersPreserveAmpersandInRefererPlusInTokensAndEncodedPipeInQuery() {
        // 1. Preserves & inside Referer URL and + inside Base64 Cookie & Authorization
        val parsed = M3uPlaylistParser.splitM3uPipeHeaders(
            "https://cdn.example.com/live/index.mpd|Referer=https://portal.example.com/watch?id=10&token=abc+def&Cookie=__hdnea__=st=1~hmac=ab+cd/ef==&Authorization=Bearer tok+en=="
        )
        assertEquals("https://cdn.example.com/live/index.mpd", parsed.url)
        assertEquals("https://portal.example.com/watch?id=10&token=abc+def", parsed.headers["Referer"])
        assertEquals("__hdnea__=st=1~hmac=ab+cd/ef==", parsed.headers["Cookie"])
        assertEquals("Bearer tok+en==", parsed.headers["Authorization"])

        // 2. Preserves %7C inside CDN query token (MUST NOT truncate manifest URL)
        val tokenUrl = "https://cdn.example/live/manifest.mpd?token=abc%7Cdef%7C999&exp=1799999999"
        val resToken = M3uPlaylistParser.splitM3uPipeHeaders(tokenUrl)
        assertEquals(tokenUrl, resToken.url)
        assertTrue(resToken.headers.isEmpty())

        // 3. Splits %7C when followed by a known header key
        val encodedPipe = "https://cdn.example/live/manifest.mpd%7CUser-Agent=ExoPlayerLib%2F2.18.1&Cookie=hdnts=123"
        val resEnc = M3uPlaylistParser.splitM3uPipeHeaders(encodedPipe)
        assertEquals("https://cdn.example/live/manifest.mpd", resEnc.url)
        assertEquals("ExoPlayerLib/2.18.1", resEnc.headers["User-Agent"])
        assertEquals("hdnts=123", resEnc.headers["Cookie"])

        // 4. Re-attaches edge-* params to clean URL and parses inline drmScheme/drmLicense
        val edgeInline = "https://cdn.example/live/ch.mpd|edge-token=xyz&drmScheme=clearkey&drmLicense=00112233445566778899aabbccddeeff:ffeeddccbbaa99887766554433221100"
        val resEdge = M3uPlaylistParser.splitM3uPipeHeaders(edgeInline)
        assertEquals("https://cdn.example/live/ch.mpd?edge-token=xyz", resEdge.url)
        assertEquals(DrmScheme.CLEARKEY, resEdge.inlineDrmScheme)
        assertTrue(resEdge.inlineDrmLicense.contains(":"))
    }

    @Test
    fun parsesKodi21LegacyServerCertCustomDataWrappedClearKeyAndPreservesEncodedCookies() {
        val sampleCertB64 = android.util.Base64.encodeToString(
            "ANDROID-WV-CERT-01".toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        val kidHex = "0123456789abcdef0123456789abcdef"
        val keyHex = "fedcba9876543210fedcba9876543210"
        val kidB64Url = VortixDrmEngine.hexToBase64Url(kidHex)
        val keyB64Url = VortixDrmEngine.hexToBase64Url(keyHex)

        val m3u = """
            #EXTM3U
            x-tvg-url="https://epg1.example/feed.xml.gz?cats=1,2,3,https://epg2.example/epg.xml"
            #KODIPROP:inputstream.adaptive.license_type=clearkey
            #KODIPROP:inputstream.adaptive.license_key=00112233445566778899aabbccddeeff:ffeeddccbbaa99887766554433221100
            #EXTINF:-1 group-title="Sports",Abandoned Broken Channel
            # https://broken.example/disabled.mpd
            #EXTINF:-1 group-title="Sports",Clean Plain Channel
            https://cdn.example/live/clean.m3u8
            #KODIPROP:inputstream.adaptive.manifest_type=dash
            #KODIPROP:inputstream.adaptive.license_type=clearkey
            #KODIPROP:inputstream.adaptive.license_key={"base64":{"keys":[{"kty":"oct","kid":"$kidB64Url","k":"$keyB64Url"}],"type":"temporary"}}
            #EXTINF:-1 tvg-id="156" group-title="Movies",Star Gold HD
            #EXTHTTP:{"Origin":"https://www.hotstar.com","Cookie":"hdntl=exp=1796779342~acl=%2f*~hmac=abc"}
            #EXTVLCOPT:http-cookie=hdntl=exp=1796779342~acl=/*~hmac=abc
            #KODIPROP:http-cookie=hdntl=exp=1796779342~acl=/*~hmac=abc
            #EXTVLCOPT:http-extra-headers=Referer: https://www.hotstar.com/; X-Platform: AndroidTV
            #EXTVLCOPT:http-authorization=Bearer secretToken+123==
            https://livetv.hotstar.com/stream/index?id=55
            #EXTINF:-1 group-title="DRM Lab",Kodi21 Widevine Cert
            #KODIPROP:inputstream.adaptive.drm_legacy=com.widevine.alpha|https://lic.example/wv|X-AxDRM-Message=tok1|r{SSM}|
            #KODIPROP:inputstream.adaptive.license_headers=X-Lic-Auth=secret+1
            #KODIPROP:inputstream.adaptive.server_certificate=$sampleCertB64
            #KODIPROP:inputstream.adaptive.license_data=custom_auth_blob
            https://cdn.example/wv/stream.mpd?sig=a%7Cb
            #EXTINF:-1 group-title="DRM Lab",Quoted Single JWK
            #KODIPROP:inputstream.adaptive.license_type=clearkey
            #KODIPROP:inputstream.adaptive.license_key='{"kid":"$kidB64Url","k":"$keyB64Url"}'
            https://cdn.example/ck/quoted.mpd
            #EXTINF:-1 group-title="DRM Lab",Inferred ClearKey Server
            #KODIPROP:inputstream.adaptive.license_key=https://relay.example/api/clearkey/get?id=5|X-App=TV|B{SSM}|
            https://cdn.example/ck/inferred.mpd
            #EXTINF:-1 group-title="Movies",Inception (2010)
            http://provider.example/movie/user/pass/999.mp4
        """.trimIndent()

        val parsed = M3uPlaylistParser.parse(ByteArrayInputStream(m3u.toByteArray(Charsets.UTF_8)), providerId = 7L)

        // Multi-URL bare x-tvg-url with comma inside query string
        assertEquals(
            listOf("https://epg1.example/feed.xml.gz?cats=1,2,3", "https://epg2.example/epg.xml"),
            parsed.detectedEpgUrls
        )
        assertEquals(6, parsed.items.size)

        // 1. Abandoned DRM did NOT leak to Clean Plain Channel
        val clean = parsed.items[0]
        assertEquals("Clean Plain Channel", clean.title)
        assertEquals(DrmScheme.NONE, clean.drmScheme)
        assertEquals("", clean.drmClearKeyJson)

        // 2. Pre-#EXTINF #KODIPROP + manifest_type=dash + wrapped base64.keys + Hotstar percent-encoded Cookie preserved + Movies group stays LIVE!
        val star = parsed.items[1]
        assertEquals("Star Gold HD", star.title)
        assertEquals(com.example.data.model.ContentType.LIVE, star.contentType)
        assertEquals("mpd", star.containerExt)
        assertEquals(DrmScheme.CLEARKEY, star.drmScheme)
        assertTrue(star.drmClearKeyJson.contains(kidB64Url))
        val starHdrs = VortixDrmEngine.parseJsonMap(star.httpHeadersJson)
        assertEquals("hdntl=exp=1796779342~acl=%2f*~hmac=abc", starHdrs["Cookie"])
        assertEquals("https://www.hotstar.com", starHdrs["Origin"])
        assertEquals("https://www.hotstar.com/", starHdrs["Referer"])
        assertEquals("AndroidTV", starHdrs["X-Platform"])
        assertEquals("Bearer secretToken+123==", starHdrs["Authorization"])

        // 3. Kodi 21 drm_legacy Widevine + r{SSM} ignored + license_data -> drmCustomData + server_certificate + %7C preserved in URL
        val wv = parsed.items[2]
        assertEquals(DrmScheme.WIDEVINE, wv.drmScheme)
        assertEquals("https://lic.example/wv", wv.drmLicenseUri)
        assertEquals("https://cdn.example/wv/stream.mpd?sig=a%7Cb", wv.streamUrl)
        val wvDrmHdrs = VortixDrmEngine.parseJsonMap(wv.drmHeadersJson)
        assertEquals("tok1", wvDrmHdrs["X-AxDRM-Message"])
        assertEquals("secret+1", wvDrmHdrs["X-Lic-Auth"])
        assertEquals("custom_auth_blob", wv.drmCustomData)
        assertEquals(sampleCertB64, wv.drmServerCert)
        assertEquals("ANDROID-WV-CERT-01", VortixDrmEngine.decodeServerCertificateBytes(wv.drmServerCert)?.toString(Charsets.UTF_8))

        // 4. Quoted single JWK object
        val quoted = parsed.items[3]
        assertEquals(DrmScheme.CLEARKEY, quoted.drmScheme)
        assertTrue(quoted.drmClearKeyJson.contains(keyB64Url))

        // 5. Inferred ClearKey license server + B{SSM} ignored
        val inferred = parsed.items[4]
        assertEquals(DrmScheme.CLEARKEY, inferred.drmScheme)
        assertEquals("https://relay.example/api/clearkey/get?id=5", inferred.drmLicenseUri)
        assertEquals("", inferred.drmCustomData)
        assertEquals("TV", VortixDrmEngine.parseJsonMap(inferred.drmHeadersJson)["X-App"])

        // 6. Actual VOD .mp4 movie stays ContentType.VOD
        val vod = parsed.items[5]
        assertEquals(com.example.data.model.ContentType.VOD, vod.contentType)
    }

    @Test
    fun parsesDirectHlsMasterAndMediaManifestsWithRelativePaths() {
        val hlsMaster = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360
            url_2/360p.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2800000,RESOLUTION=1280x720
            /hd/720p/index.m3u8
        """.trimIndent()
        val masterRes = M3uPlaylistParser.parse(
            ByteArrayInputStream(hlsMaster.toByteArray(Charsets.UTF_8)),
            providerId = 1L,
            sourceUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
        )
        assertEquals(3, masterRes.items.size)
        assertEquals("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8", masterRes.items[0].streamUrl)
        assertEquals("https://test-streams.mux.dev/x36xhzz/url_2/360p.m3u8", masterRes.items[1].streamUrl)
        assertEquals("https://test-streams.mux.dev/hd/720p/index.m3u8", masterRes.items[2].streamUrl)

        val hlsMedia = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:6
            #EXTINF:6.006,
            seg_100.ts
        """.trimIndent()
        val mediaRes = M3uPlaylistParser.parse(
            ByteArrayInputStream(hlsMedia.toByteArray(Charsets.UTF_8)),
            providerId = 1L,
            sourceUrl = "https://cdn.example.com/live/sports_hd/chunklist.m3u8"
        )
        assertEquals(1, mediaRes.items.size)
        assertEquals("https://cdn.example.com/live/sports_hd/chunklist.m3u8", mediaRes.items[0].streamUrl)
    }

    @Test
    fun normalizesAllClearKeyFormatsAndDetectsDummyPayloads() {
        val kidHex = "00112233445566778899aabbccddeeff"
        val keyHex = "ffeeddccbbaa99887766554433221100"
        val kidB64 = VortixDrmEngine.hexToBase64Url(kidHex)
        val keyB64 = VortixDrmEngine.hexToBase64Url(keyHex)

        // 1. UUID with hyphens + Base64URL pair
        val uuidNorm = VortixDrmEngine.normalizeClearKeyLicenseJson("00112233-4455-6677-8899-aabbccddeeff:$keyB64")
        assertTrue(uuidNorm != null && uuidNorm.contains(kidB64) && uuidNorm.contains(keyB64))

        // 2. PlayIndia wrapped base64.keys with extra expire field
        val playIndia = """{"base64":{"keys":[{"kty":"oct","k":"snl85eQD7iLY42xtXytmMA","kid":"6xkRPBHOXPuAyJaWdloBhw"}],"type":"temporary"},"expire":1795642057}"""
        val unwrapped = JSONObject(VortixDrmEngine.normalizeClearKeyLicenseJson(playIndia)!!)
        assertEquals("temporary", unwrapped.getString("type"))
        assertEquals("6xkRPBHOXPuAyJaWdloBhw", unwrapped.getJSONArray("keys").getJSONObject(0).getString("kid"))
        assertEquals("snl85eQD7iLY42xtXytmMA", unwrapped.getJSONArray("keys").getJSONObject(0).getString("k"))

        // 3. Flat hex JSON map
        val flat = VortixDrmEngine.normalizeClearKeyLicenseJson("""{"$kidHex":"$keyHex"}""")
        assertTrue(flat != null && flat.contains(kidB64) && flat.contains(keyB64))

        // 4. Dummy placeholder AAA:AAA detected and NOT treated as valid ClearKey
        val dummy = """{"base64":{"keys":[{"kty":"oct","k":"AAA","kid":"AAA"}],"type":"temporary"}}"""
        assertEquals(null, VortixDrmEngine.normalizeClearKeyLicenseJson(dummy))
        assertTrue(VortixDrmEngine.isDummyClearKeyPayload(dummy))
    }

    @Test
    fun authQueryAndCookieRulesMatchHotstarJioAndRedirectCapture() {
        val jioRedir = "https://jiotvpllive.cdn.jio.com/bpk-tv/DD_News_BTS/WDVLive/index.mpd?__hdnea__=st=1~exp=2~hmac=abc&__hdnea__=dup&foo=bar"
        val authQ = VortixDrmEngine.extractAuthQueryFromUrl(jioRedir)
        assertEquals("__hdnea__=st=1~exp=2~hmac=abc", authQ)

        // Appends when missing, skips when already present
        assertEquals(
            "https://jiotvpllive.cdn.jio.com/seg_1.m4s?__hdnea__=st=1~exp=2~hmac=abc",
            VortixDrmEngine.appendAuthQueryIfMissing("https://jiotvpllive.cdn.jio.com/seg_1.m4s", authQ)
        )
        assertEquals(
            "https://jiotvpllive.cdn.jio.com/seg_1.m4s?__hdnea__=already",
            VortixDrmEngine.appendAuthQueryIfMissing("https://jiotvpllive.cdn.jio.com/seg_1.m4s?__hdnea__=already", authQ)
        )

        // Hotstar rule: never append duplicate &hdntl= when URL already has ?cookie=hdntl%3D...
        val hotstarUrl = "https://jcevents.hotstar.com/bpk-tv/abc/index.m3u8?cookie=hdntl%3Dexp%3D1796995408~hmac%3Dabc123"
        assertEquals(
            hotstarUrl,
            VortixDrmEngine.appendAuthQueryIfMissing(hotstarUrl, "hdntl=exp=1796995408~hmac=abc123")
        )

        // Cookie merge: fresh Set-Cookie overrides stale cookie while preserving other pairs
        val mergedCookies = VortixDrmEngine.mergeCookieStrings(
            "hdntl=old; other=keep",
            "HDNTL=fresh; extra=1"
        )
        assertEquals("HDNTL=fresh; other=keep; extra=1", mergedCookies)

        // Live OkHttp interceptor test: redirect captures auth query & Set-Cookie and propagates to subsequent segment
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        var capturedSegQuery = ""
        var capturedSegCookie = ""
        server.createContext("/start.mpd") { ex ->
            ex.responseHeaders.add("Set-Cookie", "cdn_tok=fresh_cookie; Path=/")
            ex.responseHeaders.add("Location", "/cdn/index.mpd?__hdnea__=st=1~exp=9~hmac=redir")
            ex.sendResponseHeaders(302, -1)
            ex.close()
        }
        server.createContext("/cdn/index.mpd") { ex ->
            val body = "<MPD/>".toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/cdn/seg1.m4s") { ex ->
            capturedSegQuery = ex.requestURI.rawQuery.orEmpty()
            capturedSegCookie = ex.requestHeaders.getFirst("Cookie").orEmpty()
            val body = byteArrayOf(1, 2, 3, 4)
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val port = server.address.port
            val session = com.example.player.StreamSessionState()
            val client = VortixDrmEngine.buildStreamOkHttpClient(okhttp3.OkHttpClient(), session, propagateAuthQuery = true)

            client.newCall(
                okhttp3.Request.Builder()
                    .url("http://127.0.0.1:$port/start.mpd")
                    .header("Cookie", "cdn_tok=stale; explicit=yes")
                    .build()
            ).execute().close()

            client.newCall(
                okhttp3.Request.Builder()
                    .url("http://127.0.0.1:$port/cdn/seg1.m4s")
                    .header("Cookie", "cdn_tok=stale; explicit=yes")
                    .build()
            ).execute().close()

            assertEquals("__hdnea__=st=1~exp=9~hmac=redir", capturedSegQuery)
            assertTrue(capturedSegCookie.contains("cdn_tok=fresh_cookie"))
            assertTrue(capturedSegCookie.contains("explicit=yes"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun clearKeyCallbackRetriesGetOn405AndUnwrapsPlayIndiaResponse() {
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        var sawPostUa = ""
        var sawGetHeader = ""
        server.createContext("/ck") { ex ->
            if (ex.requestMethod == "POST") {
                sawPostUa = ex.requestHeaders.getFirst("User-Agent").orEmpty()
                ex.sendResponseHeaders(405, -1)
                ex.close()
            } else {
                sawGetHeader = ex.requestHeaders.getFirst("X-Custom-Data").orEmpty()
                val respJson = """{"base64":{"keys":[{"kty":"oct","k":"snl85eQD7iLY42xtXytmMA","kid":"6xkRPBHOXPuAyJaWdloBhw"}],"type":"temporary"}}"""
                val bytes = respJson.toByteArray(Charsets.UTF_8)
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, bytes.size.toLong())
                ex.responseBody.use { it.write(bytes) }
            }
        }
        server.start()
        try {
            val port = server.address.port
            val cb = com.example.player.VortixClearKeyDrmCallback(
                defaultLicenseUrl = "http://127.0.0.1:$port/ck",
                okHttpClient = okhttp3.OkHttpClient(),
                headers = mapOf("X-Custom-Data" to "tok+abc==")
            )
            val keyReq = androidx.media3.exoplayer.drm.ExoMediaDrm.KeyRequest(
                """{"kids":["6xkRPBHOXPuAyJaWdloBhw"],"type":"temporary"}""".toByteArray(Charsets.UTF_8),
                ""
            )
            val respBytes = cb.executeKeyRequest(androidx.media3.common.C.CLEARKEY_UUID, keyReq)
            val parsed = JSONObject(respBytes.toString(Charsets.UTF_8))
            assertEquals("ExoPlayerLib/2.18.1", sawPostUa)
            assertEquals("tok+abc==", sawGetHeader)
            assertEquals("6xkRPBHOXPuAyJaWdloBhw", parsed.getJSONArray("keys").getJSONObject(0).getString("kid"))
            assertEquals("snl85eQD7iLY42xtXytmMA", parsed.getJSONArray("keys").getJSONObject(0).getString("k"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun sanitizesUnquotedHlsKeyAndMapUrisForMedia3() {
        val raw = """
            #EXTM3U
            #EXT-X-VERSION:7
            #EXT-X-KEY:METHOD=AES-128,URI=key0.bin,IV=0x0001
            #EXT-X-MAP:URI=init.mp4
            #EXT-X-KEY:METHOD=AES-128,URI="already_quoted.key"
            seg0.m4s
        """.trimIndent()
        val fixed = VortixDrmEngine.sanitizeHlsManifestText(raw)
        assertTrue(fixed.contains("""#EXT-X-KEY:METHOD=AES-128,URI="key0.bin",IV=0x0001"""))
        assertTrue(fixed.contains("""#EXT-X-MAP:URI="init.mp4""""))
        assertTrue(fixed.contains("""#EXT-X-KEY:METHOD=AES-128,URI="already_quoted.key""""))
    }

    @Test
    fun appUpdateManagerComparesVersionsPicksMatchingApkAndDownloadsSafely() = kotlinx.coroutines.runBlocking {
        val mgr = com.example.data.remote.AppUpdateManager
        assertTrue(mgr.isNewerVersion("v1.1.0", "1.0"))
        assertTrue(mgr.isNewerVersion("2.0", "1.9.9"))
        assertTrue(!mgr.isNewerVersion("v1.0.0", "1.0"))
        assertTrue(!mgr.isNewerVersion("v0.9.5", "1.0"))

        val sampleRelease = """
            {
              "tag_name": "v2.1.0",
              "name": "VortixTV v2.1.0",
              "body": "DRM engine upgrades & TiviMate UX",
              "html_url": "https://github.com/Rusty24h/VortixTV-Android/releases/tag/v2.1.0",
              "published_at": "2026-12-28T10:00:00Z",
              "assets": [
                {"name": "VortixTV-debug.apk", "size": 123456, "browser_download_url": "https://example.com/VortixTV-debug.apk"},
                {"name": "VortixTV-release.apk", "size": 234567, "browser_download_url": "https://example.com/VortixTV-release.apk"}
              ]
            }
        """.trimIndent()
        val relInfo = mgr.parseReleaseJson(sampleRelease, preferDebug = false)
        assertEquals("VortixTV-release.apk", relInfo?.apkName)
        assertEquals("2026-12-28", relInfo?.publishedAt)
        val dbgInfo = mgr.parseReleaseJson(sampleRelease, preferDebug = true)
        assertEquals("VortixTV-debug.apk", dbgInfo?.apkName)

        // End-to-end loopback HTTP check + PKZIP APK download + invalid HTML rejection
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        val fakeApkBytes = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00) + ByteArray(256) { 0x41 }
        server.createContext("/releases/latest") { ex ->
            val json = """
                {
                  "tag_name": "v2.5.0",
                  "name": "VortixTV v2.5.0",
                  "body": "Live self-update verification build",
                  "html_url": "https://github.com/Rusty24h/VortixTV-Android/releases/tag/v2.5.0",
                  "published_at": "2026-12-29T00:00:00Z",
                  "assets": [
                    {"name": "VortixTV-debug.apk", "size": ${fakeApkBytes.size}, "browser_download_url": "http://127.0.0.1:$port/VortixTV-debug.apk"}
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            ex.responseHeaders.add("Content-Type", "application/json")
            ex.sendResponseHeaders(200, json.size.toLong())
            ex.responseBody.use { it.write(json) }
        }
        server.createContext("/VortixTV-debug.apk") { ex ->
            ex.responseHeaders.add("Content-Type", "application/vnd.android.package-archive")
            ex.sendResponseHeaders(200, fakeApkBytes.size.toLong())
            ex.responseBody.use { it.write(fakeApkBytes) }
        }
        server.createContext("/bad.apk") { ex ->
            val html = "<html>Not an APK</html>".toByteArray(Charsets.UTF_8)
            ex.sendResponseHeaders(200, html.size.toLong())
            ex.responseBody.use { it.write(html) }
        }
        server.start()
        try {
            val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            val updater = com.example.data.remote.AppUpdateManager(ctx, okhttp3.OkHttpClient())
            val found = updater.checkForUpdates(
                latestApiUrl = "http://127.0.0.1:$port/releases/latest",
                listApiUrl = "",
                currentVersionOverride = "1.0",
                preferDebug = true
            ).getOrThrow()
            assertEquals("v2.5.0", found?.tagName)
            assertEquals(com.example.data.remote.UpdateStage.UPDATE_AVAILABLE, updater.state.value.stage)

            val apkFile = updater.downloadUpdate(found!!).getOrThrow()
            assertTrue(apkFile.exists())
            assertEquals(fakeApkBytes.size.toLong(), apkFile.length())
            assertEquals(com.example.data.remote.UpdateStage.READY_TO_INSTALL, updater.state.value.stage)

            // Non-PKZIP file must be rejected cleanly
            val badRes = updater.downloadUpdate(found.copy(apkDownloadUrl = "http://127.0.0.1:$port/bad.apk"))
            assertTrue(badRes.isFailure)
            assertEquals(com.example.data.remote.UpdateStage.ERROR, updater.state.value.stage)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun xmltvFuzzyAliasMatcherResolvesCountryPrefixesQualityBadgesAndUtcOffsets() {
        val nowMs = System.currentTimeMillis()
        val utcFmt = java.text.SimpleDateFormat("yyyyMMddHHmmss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val startStr = utcFmt.format(java.util.Date(nowMs - 600_000L)) + " +0000"
        val stopStr = utcFmt.format(java.util.Date(nowMs + 3_000_000L)) + " +0000"

        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <channel id="StarPlus.in">
                <display-name>Star Plus HD</display-name>
              </channel>
              <channel id="ts24.tataplay">
                <display-name>Sony Sab</display-name>
              </channel>
              <programme channel="StarPlus.in" start="$startStr" stop="$stopStr">
                <title>Evening Drama Special</title>
                <desc>Live prime time episode</desc>
              </programme>
              <programme channel="ts24.tataplay" start="$startStr" stop="$stopStr">
                <title>Comedy Night</title>
              </programme>
            </tv>
        """.trimIndent()

        val parsed = com.example.data.parser.XmltvEpgParser.parseWithAliases(
            ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)),
            providerId = 1L
        )
        assertEquals(2, parsed.programs.size)
        assertTrue(parsed.aliases.isNotEmpty())

        val epgByChannel = parsed.programs.groupBy { it.epgChannelId }
        val aliasMap = parsed.aliases.associate { it.aliasKey to it.epgChannelId }
        val runtimeMap = com.example.data.parser.XmltvEpgParser.buildRuntimeAliasMap(epgByChannel, aliasMap)

        // Match via country prefix + quality suffix stripping ("[IN] Star Plus FHD" -> "StarPlus.in")
        val chStar = com.example.data.model.StreamItemEntity(
            id = 1L, providerId = 1L, externalId = "1", categoryExternalId = "in",
            contentType = com.example.data.model.ContentType.LIVE,
            title = "[IN] Star Plus FHD", streamUrl = "https://example.com/1.m3u8", epgChannelId = ""
        )
        val starProgs = com.example.data.parser.XmltvEpgParser.resolveChannelPrograms(chStar, epgByChannel, runtimeMap)
        assertEquals(1, starProgs.size)
        assertEquals("Evening Drama Special", starProgs.first().title)

        // Match via numeric prefix ("ts24.tataplay" -> tvg-id="24")
        val chTs24 = com.example.data.model.StreamItemEntity(
            id = 2L, providerId = 1L, externalId = "2", categoryExternalId = "in",
            contentType = com.example.data.model.ContentType.LIVE,
            title = "Channel 24", streamUrl = "https://example.com/2.m3u8", epgChannelId = "24"
        )
        val ts24Progs = com.example.data.parser.XmltvEpgParser.resolveChannelPrograms(chTs24, epgByChannel, runtimeMap)
        assertEquals(1, ts24Progs.size)
        assertEquals("Comedy Night", ts24Progs.first().title)

        // Verify UTC+0530 & GMT-04:00 offset parsing
        val tPlus = com.example.data.parser.XmltvEpgParser.parseXmltvTime("20260715120000 UTC+0530")
        val tMinus = com.example.data.parser.XmltvEpgParser.parseXmltvTime("20260715120000 GMT-04:00")
        assertTrue(tPlus > 0L && tMinus > tPlus)
        assertEquals(9L * 3_600_000L + 30L * 60_000L, tMinus - tPlus)
    }

    @Test
    fun globalSearchScoresExactPrefixWordAndSecondaryMatchesCorrectly() {
        val scorer = com.example.data.repository.GlobalSearchEngine
        assertEquals(1000, scorer.scoreMatch("HBO", "HBO"))
        assertEquals(800, scorer.scoreMatch("HBO", "HBO Max HD"))
        assertEquals(650, scorer.scoreMatch("HBO", "US | HBO | 4K"))
        assertEquals(500, scorer.scoreMatch("port", "beIN Sports 1"))
        assertEquals(220, scorer.scoreMatch("nolan", "Inception", "Christopher Nolan Sci-Fi"))
        assertEquals(0, scorer.scoreMatch("zzzz", "BBC One HD", "News"))
    }

    @Test
    fun onlineSubtitleClientCleansTitlesParsesSchemasAndDecodesBomCharsets() {
        val cls = com.example.data.remote.OnlineSubtitleClient
        assertEquals("Inception", cls.cleanMediaTitleForSearch("EN | Inception (2010) [4K] WEB-DL"))
        assertEquals("Breaking Bad", cls.cleanMediaTitleForSearch("Breaking Bad • S01E01 Pilot [1080p]"))

        val osJson = """[{"IDSubtitleFile":"991","SubFileName":"Inception.2010.srt","ISO639":"en","LanguageName":"English","SubFormat":"srt","SubDownloadLink":"https://sub.test/991.gz","SubHearingImpaired":"0"}]"""
        val osList = cls.parseSearchResultsJson(osJson, "OpenSubtitles")
        assertEquals(1, osList.size)
        assertEquals("en", osList.first().languageCode)
        assertEquals("https://sub.test/991.gz", osList.first().downloadUrl)

        val wyzieJson = """[{"id":"w1","fileName":"Sintel.ar.vtt","language":"ar","display":"Arabic","format":"vtt","url":"https://sub.wyzie.ru/dl/w1.vtt"}]"""
        val wyzieList = cls.parseSearchResultsJson(wyzieJson, "Wyzie")
        assertEquals(1, wyzieList.size)
        assertEquals("ar", wyzieList.first().languageCode)
        assertEquals("vtt", wyzieList.first().format)

        val bomUtf8 = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "1\n00:00:01,000 --> 00:00:03,000\nHello".toByteArray(Charsets.UTF_8)
        assertTrue(cls.decodeSubtitleBytes(bomUtf8).startsWith("1\n"))
    }

    @Test
    fun lanCompanionServerHandlesRemoteKeysSearchAndBackupRestoreWithPin() {
        val keyLatch = java.util.concurrent.CountDownLatch(1)
        val searchLatch = java.util.concurrent.CountDownLatch(1)
        var capturedKey = ""
        var capturedSearch = ""
        var restoredRaw = ""

        val server = com.example.data.remote.LanRemoteSetupServer(
            onSourceReceived = {},
            onRemoteCommand = { cmd ->
                when (cmd) {
                    is com.example.data.remote.LanRemoteCommand.KeyPress -> {
                        capturedKey = cmd.key
                        keyLatch.countDown()
                    }
                    is com.example.data.remote.LanRemoteCommand.SearchText -> {
                        capturedSearch = cmd.query
                        searchLatch.countDown()
                    }
                }
            },
            onExportBackupJson = { """{"schemaVersion":3,"app":"VortixTV-Android"}""" },
            onRestoreBackupJson = { raw ->
                restoredRaw = raw
                true to "Restored OK"
            }
        )
        server.start(preferredPort = 0)
        try {
            var waited = 0
            while (!server.state.value.isRunning && waited < 40) {
                Thread.sleep(50)
                waited++
            }
            val st = server.state.value
            val port = st.portalUrl.substringAfterLast(':').substringBefore('/').toInt()
            val client = okhttp3.OkHttpClient()
            val jsonType = okhttp3.MediaType.Companion.run { "application/json".toMediaType() }

            // 1. Remote key press
            val keyResp = client.newCall(
                okhttp3.Request.Builder()
                    .url("http://127.0.0.1:$port/api/remote")
                    .post(okhttp3.RequestBody.Companion.run { """{"pin":"${st.sessionPin}","action":"key","key":"ch_up"}""".toRequestBody(jsonType) })
                    .build()
            ).execute()
            assertEquals(200, keyResp.code)
            keyResp.close()
            assertTrue(keyLatch.await(3, java.util.concurrent.TimeUnit.SECONDS))
            assertEquals("ch_up", capturedKey)

            // 2. Phone search keyboard
            val searchResp = client.newCall(
                okhttp3.Request.Builder()
                    .url("http://127.0.0.1:$port/api/remote")
                    .post(okhttp3.RequestBody.Companion.run { """{"pin":"${st.sessionPin}","action":"search","query":"Champions League"}""".toRequestBody(jsonType) })
                    .build()
            ).execute()
            assertEquals(200, searchResp.code)
            searchResp.close()
            assertTrue(searchLatch.await(3, java.util.concurrent.TimeUnit.SECONDS))
            assertEquals("Champions League", capturedSearch)

            // 3. Backup download rejects bad PIN, allows valid PIN
            val badPin = if (st.sessionPin == "0000") "9999" else "0000"
            val badBackup = client.newCall(okhttp3.Request.Builder().url("http://127.0.0.1:$port/api/backup?pin=$badPin").build()).execute()
            assertEquals(403, badBackup.code)
            badBackup.close()

            val okBackup = client.newCall(okhttp3.Request.Builder().url("http://127.0.0.1:$port/api/backup?pin=${st.sessionPin}").build()).execute()
            assertEquals(200, okBackup.code)
            assertTrue(okBackup.body?.string()?.contains("VortixTV-Android") == true)
            okBackup.close()

            // 4. Restore upload
            val restoreResp = client.newCall(
                okhttp3.Request.Builder()
                    .url("http://127.0.0.1:$port/api/restore")
                    .post(okhttp3.RequestBody.Companion.run { """{"pin":"${st.sessionPin}","backupJson":"{\"schemaVersion\":3}"}""".toRequestBody(jsonType) })
                    .build()
            ).execute()
            assertEquals(200, restoreResp.code)
            restoreResp.close()
            assertTrue(restoredRaw.contains("schemaVersion"))
        } finally {
            server.stop()
        }
    }

    @Test
    fun roomMigration6To7PreservesProvidersAndCreatesEpgAliasesTable() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = ctx.getDatabasePath("migration_test_v6_v7.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            val helper = object : android.database.sqlite.SQLiteOpenHelper(ctx, dbFile.name, null, 6) {
                override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE providers (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "name TEXT NOT NULL, type TEXT NOT NULL, url TEXT NOT NULL, " +
                            "username TEXT NOT NULL, password TEXT NOT NULL, macAddress TEXT NOT NULL, " +
                            "stbModel TEXT NOT NULL, epgUrl TEXT NOT NULL, stalkerToken TEXT NOT NULL, " +
                            "portalEndpoint TEXT NOT NULL, accountStatus TEXT NOT NULL, expiryDate TEXT NOT NULL, " +
                            "maxConnections TEXT NOT NULL, isActive INTEGER NOT NULL, lastSyncedAt INTEGER NOT NULL, " +
                            "channelCount INTEGER NOT NULL, vodCount INTEGER NOT NULL, seriesCount INTEGER NOT NULL)"
                    )
                    db.execSQL(
                        "INSERT INTO providers (name,type,url,username,password,macAddress,stbModel,epgUrl,stalkerToken,portalEndpoint,accountStatus,expiryDate,maxConnections,isActive,lastSyncedAt,channelCount,vodCount,seriesCount) " +
                            "VALUES ('My Live IPTV','M3U','https://example.com/list.m3u','','','','MAG254','','','','Active','','',1,1000,42,0,0)"
                    )
                }
                override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
            val rawDb = helper.writableDatabase
            val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
            rawDb.close()
            helper.close()

            val cfg = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.name)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        com.example.data.local.VortixDatabase.MIGRATION_6_7.migrate(db)
                    }
                })
                .build()
            val migrated = supportDb.create(cfg).writableDatabase
            migrated.query("SELECT name, customUserAgent, channelCount FROM providers").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("My Live IPTV", c.getString(0))
                assertEquals("", c.getString(1))
                assertEquals(42, c.getInt(2))
            }
            migrated.execSQL("INSERT INTO epg_channel_aliases (providerId, aliasKey, epgChannelId) VALUES (1, 'starplus', 'StarPlus.in')")
            migrated.query("SELECT epgChannelId FROM epg_channel_aliases WHERE aliasKey = 'starplus'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("StarPlus.in", c.getString(0))
            }
            migrated.close()
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun roomMigration7To8PreservesStreamsAndCreatesScheduledDvrTable() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = ctx.getDatabasePath("migration_test_v7_v8.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            val helper = object : android.database.sqlite.SQLiteOpenHelper(ctx, dbFile.name, null, 7) {
                override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE stream_items (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "providerId INTEGER NOT NULL, externalId TEXT NOT NULL, categoryExternalId TEXT NOT NULL, " +
                            "categoryName TEXT NOT NULL, contentType TEXT NOT NULL, title TEXT NOT NULL, " +
                            "streamUrl TEXT NOT NULL, logoUrl TEXT NOT NULL, backdropUrl TEXT NOT NULL, " +
                            "epgChannelId TEXT NOT NULL, channelNumber INTEGER NOT NULL, isFavorite INTEGER NOT NULL, " +
                            "drmScheme TEXT NOT NULL, drmLicenseUrl TEXT NOT NULL, clearKeyIdHex TEXT NOT NULL, " +
                            "clearKeyHex TEXT NOT NULL, httpHeadersJson TEXT NOT NULL, containerExt TEXT NOT NULL, " +
                            "catchupType TEXT NOT NULL, catchupSource TEXT NOT NULL, catchupDays INTEGER NOT NULL, " +
                            "plot TEXT NOT NULL, rating TEXT NOT NULL, year TEXT NOT NULL, genres TEXT NOT NULL, " +
                            "director TEXT NOT NULL, `cast` TEXT NOT NULL, trailerUrl TEXT NOT NULL, " +
                            "resumePositionMs INTEGER NOT NULL, durationMs INTEGER NOT NULL, " +
                            "lastWatchedAt INTEGER NOT NULL, backupLinksJson TEXT NOT NULL)"
                    )
                    db.execSQL(
                        "INSERT INTO stream_items (providerId,externalId,categoryExternalId,categoryName,contentType,title,streamUrl,logoUrl,backdropUrl,epgChannelId,channelNumber,isFavorite,drmScheme,drmLicenseUrl,clearKeyIdHex,clearKeyHex,httpHeadersJson,containerExt,catchupType,catchupSource,catchupDays,plot,rating,year,genres,director,`cast`,trailerUrl,resumePositionMs,durationMs,lastWatchedAt,backupLinksJson) " +
                            "VALUES (1,'ch1','sports','Sports','LIVE','ESPN HD','https://example.com/espn.m3u8','','','espn.us',10,1,'NONE','','','','{}','m3u8','','',0,'','','','','','','',0,0,0,'[]')"
                    )
                }
                override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
            helper.writableDatabase.close()
            helper.close()

            val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
            val cfg = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.name)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        com.example.data.local.VortixDatabase.MIGRATION_7_8.migrate(db)
                    }
                })
                .build()
            val migrated = supportDb.create(cfg).writableDatabase
            migrated.query("SELECT title, isHidden, customEpgChannelId, favoriteSortOrder, customGroupName FROM stream_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("ESPN HD", c.getString(0))
                assertEquals(0, c.getInt(1))
                assertEquals("", c.getString(2))
                assertEquals(0, c.getInt(3))
                assertEquals("", c.getString(4))
            }
            migrated.execSQL(
                "INSERT INTO scheduled_dvr (channelId, channelTitle, programTitle, startTimeMs, endTimeMs, workRequestId, status) " +
                    "VALUES (1, 'ESPN HD', 'Champions Final', 2000000, 5600000, 'work-1', 'SCHEDULED')"
            )
            migrated.query("SELECT programTitle, status FROM scheduled_dvr WHERE workRequestId = 'work-1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Champions Final", c.getString(0))
                assertEquals("SCHEDULED", c.getString(1))
            }
            migrated.close()
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun tmdbAndCinemetaMetadataParsersExtractPostersBackdropsCreditsAndTrailers() {
        val tmdbSearchJson = """
            {
              "results": [
                {
                  "id": 27205,
                  "poster_path": "/inception_poster.jpg",
                  "backdrop_path": "/inception_bg.jpg",
                  "overview": "A thief steals corporate secrets via dreams.",
                  "vote_average": 8.4,
                  "release_date": "2010-07-16"
                }
              ]
            }
        """.trimIndent()
        val parsedSearch = com.example.data.remote.TmdbMetadataClient.parseTmdbSearchJson(tmdbSearchJson, isSeries = false)
        assertNotNull(parsedSearch)
        assertEquals(27205, parsedSearch!!.first)
        assertEquals("https://image.tmdb.org/t/p/w500/inception_poster.jpg", parsedSearch.second.posterUrl)
        assertEquals("https://image.tmdb.org/t/p/w1280/inception_bg.jpg", parsedSearch.second.backdropUrl)
        assertEquals("8.4", parsedSearch.second.rating)
        assertEquals("2010", parsedSearch.second.year)

        val tmdbDetailsJson = """
            {
              "overview": "Detailed dream heist plot.",
              "genres": [{"name": "Sci-Fi"}, {"name": "Action"}],
              "credits": {
                "cast": [{"name": "Leonardo DiCaprio"}, {"name": "Elliot Page"}],
                "crew": [{"job": "Director", "name": "Christopher Nolan"}]
              },
              "videos": {
                "results": [{"site": "YouTube", "type": "Trailer", "key": "YoHD9XEInc0"}]
              }
            }
        """.trimIndent()
        val enriched = com.example.data.remote.TmdbMetadataClient.parseTmdbDetailsJson(tmdbDetailsJson, parsedSearch.second)
        assertEquals("Sci-Fi, Action", enriched.genres)
        assertEquals("Christopher Nolan", enriched.director)
        assertEquals("Leonardo DiCaprio, Elliot Page", enriched.cast)
        assertEquals("https://www.youtube.com/watch?v=YoHD9XEInc0", enriched.trailerUrl)

        val cinemetaJson = """
            {
              "metas": [
                {
                  "name": "Tears of Steel",
                  "poster": "https://images.metahub.space/poster/small/tt2285752/img",
                  "background": "https://images.metahub.space/background/medium/tt2285752/img",
                  "description": "In an apocalyptic Amsterdam, warriors battle robots.",
                  "imdbRating": "5.7",
                  "releaseInfo": "2012",
                  "genres": ["Sci-Fi", "Short"],
                  "cast": ["Derek de Lint", "Sergio Hasselbaink"]
                }
              ]
            }
        """.trimIndent()
        val cinemeta = com.example.data.remote.TmdbMetadataClient.parseCinemetaCatalogJson(cinemetaJson, yearHint = "2012")
        assertNotNull(cinemeta)
        assertEquals("2012", cinemeta!!.year)
        assertEquals("5.7", cinemeta.rating)
        assertTrue(cinemeta.posterUrl.contains("tt2285752"))
        assertTrue(cinemeta.genres.contains("Sci-Fi"))
    }

    @Test
    fun tvDeepLinkExternalPlayerAudioSyncAndCustomEpgOverrideWorkCorrectly() {
        // 1. Android TV Home Channel deep link round-trip
        val deepUri = com.example.data.tv.TvHomeChannelPublisher.buildDeepLinkUri(42L)
        assertEquals("vortixtv://play/42", deepUri.toString())
        assertEquals(42L, com.example.data.tv.TvHomeChannelPublisher.parseStreamIdFromDeepLink(deepUri))
        assertNull(com.example.data.tv.TvHomeChannelPublisher.parseStreamIdFromDeepLink(android.net.Uri.parse("https://example.com/play/42")))

        // 2. External Player intent extras & headers
        val extIntent = com.example.player.ExternalPlayerLauncher.buildExternalPlayerIntent(
            streamUrl = "https://cdn.example.com/live.m3u8",
            title = "Sky Sports 4K",
            headers = mapOf("User-Agent" to "VortixTV/1.1", "Referer" to "https://cdn.example.com"),
            positionMs = 15_000L
        )
        assertEquals("video/*", extIntent.type)
        assertEquals("Sky Sports 4K", extIntent.getStringExtra("title"))
        assertEquals(15_000, extIntent.getIntExtra("position", 0))
        assertEquals("VortixTV/1.1", extIntent.getStringExtra("user_agent"))
        val flatHeaders = extIntent.getStringArrayExtra("headers")
        assertNotNull(flatHeaders)
        assertEquals(4, flatHeaders!!.size)

        // 3. AudioSyncOffsetProcessor PCM silence delay & leading trim
        val processor = com.example.player.AudioSyncOffsetProcessor(initialOffsetMs = 100L)
        assertEquals(100L, processor.getOffsetMs())
        processor.setOffsetMs(999L)
        assertEquals(500L, processor.getOffsetMs()) // clamped
        processor.setOffsetMs(10L) // 10ms delay @ 48kHz stereo 16-bit = 48*4*10 = 1920 bytes silence
        val fmt = androidx.media3.common.audio.AudioProcessor.AudioFormat(48_000, 2, androidx.media3.common.C.ENCODING_PCM_16BIT)
        processor.configure(fmt)
        processor.flush()
        val inputPcm = java.nio.ByteBuffer.allocateDirect(400).apply {
            repeat(400) { put(0x2A.toByte()) }
            flip()
        }
        processor.queueInput(inputPcm)
        val delayedOut = processor.output
        assertEquals(1920 + 400, delayedOut.remaining())
        assertEquals(0.toByte(), delayedOut.get(0)) // leading silence
        assertEquals(0x2A.toByte(), delayedOut.get(1920)) // shifted audio sample

        // Negative offset trims leading frames
        processor.setOffsetMs(-5L) // 5ms = 960 bytes dropped
        processor.flush()
        val inputTrim = java.nio.ByteBuffer.allocateDirect(1200).apply {
            repeat(1200) { put(0x55.toByte()) }
            flip()
        }
        processor.queueInput(inputTrim)
        val trimmedOut = processor.output
        assertEquals(1200 - 960, trimmedOut.remaining())

        // 4. Custom EPG Channel ID override takes priority over playlist tvg-id
        val epgByChannel = mapOf(
            "wrong.id" to listOf(
                com.example.data.model.EpgProgramEntity(
                    id = 1L, providerId = 1L, epgChannelId = "wrong.id",
                    title = "Wrong Show", startTimeMs = 1000L, endTimeMs = 2000L
                )
            ),
            "manual.override.id" to listOf(
                com.example.data.model.EpgProgramEntity(
                    id = 2L, providerId = 1L, epgChannelId = "manual.override.id",
                    title = "Correct Overridden Show", startTimeMs = 1000L, endTimeMs = 2000L
                )
            )
        )
        val ch = com.example.data.model.StreamItemEntity(
            id = 5L, providerId = 1L, externalId = "5", categoryExternalId = "news",
            contentType = com.example.data.model.ContentType.LIVE,
            title = "Channel 5", streamUrl = "https://example.com/5.m3u8",
            epgChannelId = "wrong.id",
            customEpgChannelId = "manual.override.id"
        )
        val resolved = com.example.data.parser.XmltvEpgParser.resolveChannelPrograms(ch, epgByChannel, emptyMap())
        assertEquals(1, resolved.size)
        assertEquals("Correct Overridden Show", resolved.first().title)

        // 5. Rating badge formatting hides zero/invalid and rounds floats to 1 decimal
        assertEquals("7.6", com.example.ui.components.formatRatingBadge("7.649"))
        assertEquals("8.1", com.example.ui.components.formatRatingBadge("8.146"))
        assertEquals("8", com.example.ui.components.formatRatingBadge("8.00"))
        assertEquals("", com.example.ui.components.formatRatingBadge("0"))
        assertEquals("", com.example.ui.components.formatRatingBadge("0.0"))
        assertEquals("", com.example.ui.components.formatRatingBadge("N/A"))
    }

    @Test
    fun roomMigration8To9PreservesStreamsAndAddsWatchlistWatchedLogoTraktColumns() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = ctx.getDatabasePath("migration_test_v8_v9.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            val helper = object : android.database.sqlite.SQLiteOpenHelper(ctx, dbFile.name, null, 8) {
                override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE stream_items (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "providerId INTEGER NOT NULL, externalId TEXT NOT NULL, categoryExternalId TEXT NOT NULL, " +
                            "categoryName TEXT NOT NULL, contentType TEXT NOT NULL, title TEXT NOT NULL, " +
                            "streamUrl TEXT NOT NULL, logoUrl TEXT NOT NULL, backdropUrl TEXT NOT NULL, " +
                            "epgChannelId TEXT NOT NULL, channelNumber INTEGER NOT NULL, isFavorite INTEGER NOT NULL, " +
                            "drmScheme TEXT NOT NULL, drmLicenseUrl TEXT NOT NULL, clearKeyIdHex TEXT NOT NULL, " +
                            "clearKeyHex TEXT NOT NULL, httpHeadersJson TEXT NOT NULL, containerExt TEXT NOT NULL, " +
                            "catchupType TEXT NOT NULL, catchupSource TEXT NOT NULL, catchupDays INTEGER NOT NULL, " +
                            "plot TEXT NOT NULL, rating TEXT NOT NULL, year TEXT NOT NULL, genres TEXT NOT NULL, " +
                            "director TEXT NOT NULL, `cast` TEXT NOT NULL, trailerUrl TEXT NOT NULL, " +
                            "resumePositionMs INTEGER NOT NULL, durationMs INTEGER NOT NULL, " +
                            "lastWatchedAt INTEGER NOT NULL, backupLinksJson TEXT NOT NULL, " +
                            "isHidden INTEGER NOT NULL DEFAULT 0, customEpgChannelId TEXT NOT NULL DEFAULT '', " +
                            "favoriteSortOrder INTEGER NOT NULL DEFAULT 0, customGroupName TEXT NOT NULL DEFAULT '')"
                    )
                    db.execSQL(
                        "INSERT INTO stream_items (providerId,externalId,categoryExternalId,categoryName,contentType,title,streamUrl,logoUrl,backdropUrl,epgChannelId,channelNumber,isFavorite,drmScheme,drmLicenseUrl,clearKeyIdHex,clearKeyHex,httpHeadersJson,containerExt,catchupType,catchupSource,catchupDays,plot,rating,year,genres,director,`cast`,trailerUrl,resumePositionMs,durationMs,lastWatchedAt,backupLinksJson) " +
                            "VALUES (1,'vod1','movies','Movies','VOD','Interstellar','https://example.com/movie.mp4','','','',0,0,'NONE','','','','{}','mp4','','',0,'','8.7','2014','','','','',0,0,0,'[]')"
                    )
                }
                override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
            helper.writableDatabase.close()
            helper.close()

            val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
            val cfg = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.name)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(9) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        com.example.data.local.VortixDatabase.MIGRATION_8_9.migrate(db)
                    }
                })
                .build()
            val migrated = supportDb.create(cfg).writableDatabase
            migrated.query("SELECT title, isInWatchlist, isWatched, customLogoUrl, traktId FROM stream_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Interstellar", c.getString(0))
                assertEquals(0, c.getInt(1))
                assertEquals(0, c.getInt(2))
                assertEquals("", c.getString(3))
                assertEquals(0, c.getInt(4))
            }
            migrated.close()
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun channelLogoResolverChapterDetectorAndTraktClientWorkEndToEnd() = kotlinx.coroutines.runBlocking {
        // 1. ChannelLogoResolver priority: customLogoUrl -> logoUrl -> community tv-logos CDN
        val resolver = com.example.data.remote.ChannelLogoResolver
        assertEquals("espn", resolver.normalizeChannelSlug("US| ESPN 4K HEVC (RAW)"))
        assertEquals("bbc-one", resolver.normalizeChannelSlug("[UK] BBC One FHD"))
        assertTrue(resolver.buildCommunityLogoUrl("US | CNN 4K").endsWith("united-states/cnn-us.png"))
        val chCustom = com.example.data.model.StreamItemEntity(
            providerId = 1L, externalId = "1", categoryExternalId = "s",
            contentType = com.example.data.model.ContentType.LIVE,
            title = "US | ESPN 4K", streamUrl = "https://example.com/1.m3u8",
            logoUrl = "https://provider.test/espn.png",
            customLogoUrl = "https://custom.test/my-espn.png"
        )
        assertEquals("https://custom.test/my-espn.png", resolver.resolveLogoUrl(chCustom))
        assertEquals("https://provider.test/espn.png", resolver.resolveLogoUrl(chCustom.copy(customLogoUrl = "")))
        assertTrue(resolver.resolveLogoUrl(chCustom.copy(customLogoUrl = "", logoUrl = "")).contains("espn-us.png"))

        // 2. ChapterSkipDetector extracts ID3 ChapterFrame TIT2 intro/recap & credits windows
        val introFrame = androidx.media3.extractor.metadata.id3.ChapterFrame(
            "ch1", 15_000, 105_000, 0L, 0L,
            arrayOf(androidx.media3.extractor.metadata.id3.TextInformationFrame("TIT2", null, listOf("Opening Credits")))
        )
        val creditsFrame = androidx.media3.extractor.metadata.id3.ChapterFrame(
            "ch4", 2_500_000, 2_700_000, 0L, 0L,
            arrayOf(androidx.media3.extractor.metadata.id3.TextInformationFrame("TIT2", null, listOf("End Credits")))
        )
        val chapters = com.example.player.ChapterSkipDetector.extractChaptersFromMetadata(
            androidx.media3.common.Metadata(introFrame, creditsFrame)
        )
        assertEquals(2, chapters.size)
        val windows = com.example.player.ChapterSkipDetector.detectSkipWindows(chapters, durationMs = 2_700_000L)
        assertTrue(windows.hasIntroChapter)
        assertEquals(15_000L, windows.introStartMs)
        assertEquals(105_000L, windows.introEndMs)
        assertEquals("Skip Intro", windows.introLabel)
        assertTrue(windows.hasCreditsChapter)
        assertEquals(2_500_000L, windows.creditsStartMs)

        // 3. TraktSyncClient Device OAuth + Scrobble + Bidirectional Sync over loopback HTTP
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        var sawScrobbleBody = ""
        server.createContext("/oauth/device/code") { ex ->
            val b = """{"device_code":"dev123","user_code":"VORTIX99","verification_url":"https://trakt.tv/activate","expires_in":600,"interval":3}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/oauth/device/token") { ex ->
            val b = """{"access_token":"tok_abc","refresh_token":"ref_xyz"}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/users/settings") { ex ->
            val b = """{"user":{"username":"rusty24h"}}""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/scrobble/start") { ex ->
            sawScrobbleBody = ex.requestBody.bufferedReader().readText()
            val b = """{"id":1}""".toByteArray()
            ex.sendResponseHeaders(201, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/sync/history") { ex ->
            val b = """{"added":{"movies":1}}""".toByteArray()
            ex.sendResponseHeaders(201, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/sync/watchlist") { ex ->
            val b = if (ex.requestMethod == "POST") """{"added":{"movies":1}}""".toByteArray()
            else """[{"movie":{"title":"Dune: Part Two"}}]""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/sync/watched/movies") { ex ->
            val b = """[{"movie":{"title":"Inception"}}]""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.createContext("/sync/watched/shows") { ex ->
            val b = """[{"show":{"title":"Breaking Bad"}}]""".toByteArray()
            ex.sendResponseHeaders(200, b.size.toLong())
            ex.responseBody.use { it.write(b) }
        }
        server.start()
        try {
            val port = server.address.port
            val trakt = com.example.data.remote.TraktSyncClient(okhttp3.OkHttpClient(), baseUrl = "http://127.0.0.1:$port")
            val code = trakt.requestDeviceCode("cid_1").getOrThrow()
            assertEquals("VORTIX99", code.userCode)
            val auth = trakt.pollDeviceToken("cid_1", "sec_1", code.deviceCode) as com.example.data.remote.TraktPollResult.Authorized
            assertEquals("rusty24h", auth.username)

            val sampleMovie = com.example.data.model.StreamItemEntity(
                providerId = 1L, externalId = "m1", categoryExternalId = "vod",
                contentType = com.example.data.model.ContentType.VOD,
                title = "EN | Interstellar (2014) [4K]", year = "2014", streamUrl = "https://example.com/m1.mp4"
            )
            assertTrue(trakt.scrobble("cid_1", auth.accessToken, "start", sampleMovie, 12.5f))
            assertTrue(sawScrobbleBody.contains("Interstellar"))

            val sync = trakt.syncWatchedAndWatchlist("cid_1", auth.accessToken, listOf(sampleMovie), listOf(sampleMovie)).getOrThrow()
            assertEquals(1, sync.pushedWatchedCount)
            assertTrue(sync.remoteWatchedTitles.contains("inception"))
            assertTrue(sync.remoteWatchedTitles.contains("breaking bad"))
            assertTrue(sync.remoteWatchlistTitles.contains("dune: part two"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun roomMigration9To10SubtitleTimestampShiftAndDrmQuoteGuardWorkCleanly() {
        // 1. Subtitle timestamp shifting (SRT + WebVTT + clamp >= 0)
        val srt = "1\n00:00:01,500 --> 00:00:04,250\nHello World\n"
        val shiftedPlus = com.example.data.remote.OnlineSubtitleClient.shiftSubtitleTimestamps(srt, 1_750L)
        assertTrue(shiftedPlus.contains("00:00:03,250 --> 00:00:06,000"))
        val shiftedMinus = com.example.data.remote.OnlineSubtitleClient.shiftSubtitleTimestamps(srt, -3_000L)
        assertTrue(shiftedMinus.contains("00:00:00,000 --> 00:00:01,250"))

        val vtt = "WEBVTT\n\n00:59:59.000 --> 01:00:02.500\nLine\n"
        val shiftedVtt = com.example.data.remote.OnlineSubtitleClient.shiftSubtitleTimestamps(vtt, 2_000L)
        assertTrue(shiftedVtt.contains("01:00:01.000 --> 01:00:04.500"))

        // 2. Single-quote input must never throw StringIndexOutOfBoundsException
        assertNull(VortixDrmEngine.normalizeClearKeyLicenseJson("\""))
        assertNull(VortixDrmEngine.normalizeClearKeyLicenseJson("'"))

        // 3. Room MIGRATION_9_10 adds all 13 performance indexes cleanly
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = ctx.getDatabasePath("migration_test_v9_v10.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            val helper = object : android.database.sqlite.SQLiteOpenHelper(ctx, dbFile.name, null, 9) {
                override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                    db.execSQL("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, providerId INTEGER NOT NULL, externalId TEXT NOT NULL, name TEXT NOT NULL, contentType TEXT NOT NULL, isPinned INTEGER NOT NULL, isHidden INTEGER NOT NULL, isLocked INTEGER NOT NULL, sortOrder INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE stream_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, providerId INTEGER NOT NULL, externalId TEXT NOT NULL, categoryExternalId TEXT NOT NULL, contentType TEXT NOT NULL, title TEXT NOT NULL, isFavorite INTEGER NOT NULL, isHidden INTEGER NOT NULL, isInWatchlist INTEGER NOT NULL, isWatched INTEGER NOT NULL, customGroupName TEXT NOT NULL, channelNumber INTEGER NOT NULL, lastWatchedAt INTEGER NOT NULL, sortOrder INTEGER NOT NULL DEFAULT 0)")
                    db.execSQL("CREATE TABLE epg_programs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, providerId INTEGER NOT NULL, epgChannelId TEXT NOT NULL, title TEXT NOT NULL, startTimeMs INTEGER NOT NULL, endTimeMs INTEGER NOT NULL, hasArchive INTEGER NOT NULL)")
                }
                override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
            helper.writableDatabase.close()
            helper.close()

            val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
            val cfg = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.name)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        com.example.data.local.VortixDatabase.MIGRATION_9_10.migrate(db)
                    }
                })
                .build()
            val migrated = supportDb.create(cfg).writableDatabase
            val indexNames = mutableSetOf<String>()
            migrated.query("SELECT name FROM sqlite_master WHERE type='index'").use { c ->
                while (c.moveToNext()) indexNames += c.getString(0)
            }
            assertTrue("Expected idx_stream_watchlist in $indexNames", indexNames.any { it.contains("watchlist", ignoreCase = true) })
            assertTrue("Expected epg provider index in $indexNames", indexNames.any { it.contains("epg", ignoreCase = true) && it.contains("provider", ignoreCase = true) })
            migrated.close()
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun roomMigration10To11RemoteBindingsTvVoiceSearchAndWebDavCloudSyncWorkEndToEnd() = kotlinx.coroutines.runBlocking {
        // 1. RemoteKeyBindings encode/parse/resolve round-trip
        val encoded = com.example.data.model.RemoteKeyBindings.encode(
            mapOf(
                com.example.data.model.RemoteButtonKey.RED_KEY to com.example.data.model.RemoteActionTarget.RECORD_DVR,
                com.example.data.model.RemoteButtonKey.BLUE_KEY to com.example.data.model.RemoteActionTarget.MINIMIZE_MINI_PLAYER,
                com.example.data.model.RemoteButtonKey.MENU_KEY to com.example.data.model.RemoteActionTarget.DEFAULT
            )
        )
        val parsed = com.example.data.model.RemoteKeyBindings.parse(encoded)
        assertEquals(com.example.data.model.RemoteActionTarget.RECORD_DVR, com.example.data.model.RemoteKeyBindings.resolve(com.example.data.model.RemoteButtonKey.RED_KEY, parsed))
        assertEquals(com.example.data.model.RemoteActionTarget.MINIMIZE_MINI_PLAYER, com.example.data.model.RemoteKeyBindings.resolve(com.example.data.model.RemoteButtonKey.BLUE_KEY, parsed))
        assertEquals(com.example.data.model.RemoteActionTarget.DEFAULT, com.example.data.model.RemoteKeyBindings.resolve(com.example.data.model.RemoteButtonKey.MENU_KEY, parsed))

        // 2. VortixTvSearchProvider suggestion row formatting
        val sampleCh = com.example.data.model.StreamItemEntity(
            id = 42L, providerId = 1L, externalId = "42", categoryExternalId = "sports",
            categoryName = "Sports UHD", contentType = com.example.data.model.ContentType.LIVE,
            title = "ESPN 4K", channelNumber = 101, streamUrl = "https://example.com/espn.m3u8"
        )
        val row = com.example.data.tv.VortixTvSearchProvider.buildSuggestionRow(sampleCh)
        assertEquals(42L, row[0])
        assertEquals("ESPN 4K", row[1])
        assertTrue(row[2].toString().contains("Live TV") && row[2].toString().contains("#101"))
        assertEquals("42", row[5])

        // 3. Room MIGRATION_10_11 creates program_reminders and epg_sources tables & indexes
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbFile = ctx.getDatabasePath("migration_test_v10_v11.db")
        if (dbFile.exists()) dbFile.delete()
        try {
            val helper = object : android.database.sqlite.SQLiteOpenHelper(ctx, dbFile.name, null, 10) {
                override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                    db.execSQL("CREATE TABLE dummy (id INTEGER PRIMARY KEY)")
                }
                override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }
            helper.writableDatabase.close()
            helper.close()

            val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
            val cfg = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(ctx)
                .name(dbFile.name)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        com.example.data.local.VortixDatabase.MIGRATION_10_11.migrate(db)
                    }
                })
                .build()
            val migrated = supportDb.create(cfg).writableDatabase
            migrated.execSQL(
                "INSERT INTO program_reminders (channelId, channelTitle, programTitle, startTimeMs, endTimeMs, isTriggered, createdAtMs) " +
                    "VALUES (10, 'ESPN', 'Finals Live', 5000, 9000, 0, 1000)"
            )
            migrated.execSQL(
                "INSERT INTO epg_sources (name, url, priority, isEnabled, programCount, lastSyncedAt, lastStatus) " +
                    "VALUES ('EPGShare US', 'https://epg.example/us.xml.gz', 0, 1, 2500, 1000, 'OK')"
            )
            migrated.query("SELECT programTitle FROM program_reminders").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Finals Live", c.getString(0))
            }
            migrated.query("SELECT name, programCount FROM epg_sources").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("EPGShare US", c.getString(0))
                assertEquals(2500, c.getInt(1))
            }
            migrated.close()
        } finally {
            dbFile.delete()
        }

        // 4. WebDAV CloudSyncClient PROPFIND + PUT + GET with Basic Auth over loopback HTTP
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        var storedJson = ""
        var sawAuth = ""
        server.createContext("/dav/") { ex ->
            sawAuth = ex.requestHeaders.getFirst("Authorization").orEmpty()
            when (ex.requestMethod) {
                "PROPFIND" -> {
                    val xml = "<multistatus/>".toByteArray()
                    ex.sendResponseHeaders(207, xml.size.toLong())
                    ex.responseBody.use { it.write(xml) }
                }
                "PUT" -> {
                    storedJson = ex.requestBody.bufferedReader().readText()
                    ex.sendResponseHeaders(201, -1)
                    ex.close()
                }
                "GET" -> {
                    val bytes = storedJson.toByteArray(Charsets.UTF_8)
                    ex.sendResponseHeaders(200, bytes.size.toLong())
                    ex.responseBody.use { it.write(bytes) }
                }
                else -> {
                    ex.sendResponseHeaders(405, -1)
                    ex.close()
                }
            }
        }
        server.start()
        try {
            val port = server.address.port
            val cloud = com.example.data.remote.CloudSyncClient(okhttp3.OkHttpClient())
            val url = "http://127.0.0.1:$port/dav"
            val testMsg = cloud.testConnection(url, "alice", "secret123").getOrThrow()
            assertTrue(testMsg.contains("207"))
            assertTrue(sawAuth.startsWith("Basic "))

            val sampleBackup = """{"schemaVersion":6,"app":"VortixTV-Android"}"""
            cloud.pushBackupJson(url, "alice", "secret123", sampleBackup).getOrThrow()
            val pulled = cloud.pullBackupJson(url, "alice", "secret123").getOrThrow()
            assertEquals(sampleBackup, pulled)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun sonyAndStarTokenExpiryCookieOnlyCleanUrlAndCoalesced403RecoveryWorkEndToEnd() = kotlinx.coroutines.runBlocking {
        // 1. Token expiry parsing & expiry detection (Akamai exp=, percent-encoded exp, Max-Age, Expires)
        val nowMs = 1_798_750_000_000L // epoch sec = 1798750000
        assertEquals(
            1_798_750_929L,
            VortixDrmEngine.parseTokenExpiryEpochSec(
                "__hdnea__=st=1798729329~exp=1798750929~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=585b",
                nowMs
            )
        )
        assertEquals(
            1_798_777_905L,
            VortixDrmEngine.parseTokenExpiryEpochSec(
                "https://dishmt.slivcdn.com/hls/live/2011741/SonyPalSD/master.m3u8?hdnea=exp=1798777905~acl=/*~hmac=69f9",
                nowMs
            )
        )
        assertTrue(
            VortixDrmEngine.isTokenExpiredOrExpiringSoon(
                streamUrl = "https://jiotvpllive.cdn.jio.com/bpk-tv/Star_Plus_HD_BTS/WDVLive/index.mpd",
                httpHeadersJson = """{"Cookie":"__hdnea__=st=1700000000~exp=1798750060~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=abc"}""",
                leadSeconds = 120L,
                nowMs = nowMs
            )
        )
        org.junit.Assert.assertFalse(
            VortixDrmEngine.isTokenExpiredOrExpiringSoon(
                streamUrl = "https://jiotvpllive.cdn.jio.com/bpk-tv/Star_Plus_HD_BTS/WDVLive/index.mpd",
                httpHeadersJson = """{"Cookie":"__hdnea__=st=1798729329~exp=1798750929~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=abc"}""",
                leadSeconds = 120L,
                nowMs = nowMs
            )
        )

        // 2. replaceAuthQueryInUrl replaces stale query & Akamai path hdntl while preserving other params
        assertEquals(
            "https://dishmt.slivcdn.com/hls/live/2011741/SonyPalSD/master.m3u8?hdnea=exp=2999999999~hmac=new&foo=1",
            VortixDrmEngine.replaceAuthQueryInUrl(
                "https://dishmt.slivcdn.com/hls/live/2011741/SonyPalSD/master.m3u8?hdnea=exp=1600000000~hmac=old&foo=1",
                "hdnea=exp=2999999999~hmac=new"
            )
        )
        assertEquals(
            "https://dishmt.slivcdn.com/hls/live/hdntl=exp=2999999999~hmac=new/index.m3u8",
            VortixDrmEngine.replaceAuthQueryInUrl(
                "https://dishmt.slivcdn.com/hls/live/hdntl=exp=1600000000~hmac=old/index.m3u8",
                "hdntl=exp=2999999999~hmac=new"
            )
        )

        // 3. Expired carried cookies are pruned automatically and host-scoped
        val sessCheck = com.example.player.StreamSessionState(entryUrl = "https://dishmt.slivcdn.com/master.m3u8")
        sessCheck.mergeCarriedCookies(
            extraCookies = "hdntl=exp=1600000000~hmac=expired; _alid_=keep_me",
            nowMs = nowMs
        )
        val activeCk = sessCheck.getActiveCarriedCookies(nowMs = nowMs)
        org.junit.Assert.assertFalse("Expired hdntl cookie must be pruned", activeCk.contains("hdntl="))
        assertTrue(activeCk.contains("_alid_=keep_me"))
        assertTrue(sessCheck.isHostMatchingSession("edge2.slivcdn.com"))
        org.junit.Assert.assertFalse(sessCheck.isHostMatchingSession("btskeys.streamxwala.workers.dev"))

        // 4. Live mock-server test:
        //    (A) Star Plus HD (#EXTHTTP cookie-only) sends CLEAN URL without unsolicited ?__hdnea__= mutation
        //    (B) Sony Pal 302 worker -> Akamai mid-stream HTTP 403 auto-recovers in-place via coalesced CDN re-probe
        //    (C) M3U playlist credential refresh updates Room DB with fresh Star Plus HD cookie
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        var starRequestedQuery: String? = "UNSET"
        var starRequestedCookie = ""
        var sonyProbeGeneration = 0
        var playlistFetchCount = 0

        server.createContext("/bpk-tv/Star_Plus_HD_BTS/WDVLive/index.mpd") { ex ->
            starRequestedQuery = ex.requestURI.rawQuery
            starRequestedCookie = ex.requestHeaders.getFirst("Cookie").orEmpty()
            // Strict JioTV+ BTS rule: reject if unsolicited query params were appended OR cookie is stale
            val ok = starRequestedQuery.isNullOrEmpty() && starRequestedCookie.contains("hmac=fresh_star")
            val body = if (ok) "<MPD/>".toByteArray() else "Forbidden".toByteArray()
            ex.sendResponseHeaders(if (ok) 200 else 403, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }

        server.createContext("/sonypal.m3u8") { ex ->
            sonyProbeGeneration++
            val tok = if (sonyProbeGeneration == 1) "exp=1600000000~hmac=v1" else "exp=2999999999~hmac=v2"
            ex.responseHeaders.add("Location", "/sony/master.m3u8?hdnea=$tok")
            ex.sendResponseHeaders(302, -1)
            ex.close()
        }
        server.createContext("/sony/master.m3u8") { ex ->
            val isV2 = ex.requestURI.rawQuery.orEmpty().contains("hmac=v2")
            val sc = if (isV2) "hdntl=exp=2999999999~hmac=ck2; Path=/" else "hdntl=exp=1600000000~hmac=ck1; Path=/"
            ex.responseHeaders.add("Set-Cookie", sc)
            val body = "#EXTM3U\n#EXT-X-VERSION:3\nseg1.ts\n".toByteArray()
            ex.sendResponseHeaders(200, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }
        server.createContext("/sony/seg1.ts") { ex ->
            val q = ex.requestURI.rawQuery.orEmpty()
            val ck = ex.requestHeaders.getFirst("Cookie").orEmpty()
            // Reject v1 token with HTTP 403; accept refreshed v2 token + fresh cookie with HTTP 200
            val ok = q.contains("hmac=v2") && ck.contains("hmac=ck2")
            val body = if (ok) byteArrayOf(0x47, 0x40, 0x11, 0x10) else "403".toByteArray()
            ex.sendResponseHeaders(if (ok) 200 else 403, body.size.toLong())
            ex.responseBody.use { it.write(body) }
        }

        server.createContext("/playlist.m3u") { ex ->
            playlistFetchCount++
            val hmac = if (playlistFetchCount == 1) "expired_star" else "fresh_star"
            val exp = if (playlistFetchCount == 1) "1600000000" else "2999999999"
            val m3u = """
                #EXTM3U
                #EXTINF:-1 tvg-id="1132" group-title="JioTV+ | Entertainment",Star Plus HD
                #KODIPROP:inputstream.adaptive.manifest_type=mpd
                #KODIPROP:inputstream.adaptive.license_type=clearkey
                #KODIPROP:inputstream.adaptive.license_key=https://btskeys.streamxwala.workers.dev/key/1132
                #EXTHTTP:{"User-Agent":"Pixel9/15","cookie":"__hdnea__=st=1798729329~exp=$exp~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=$hmac"}
                http://127.0.0.1:${ex.localAddress.port}/bpk-tv/Star_Plus_HD_BTS/WDVLive/index.mpd
            """.trimIndent().toByteArray(Charsets.UTF_8)
            ex.sendResponseHeaders(200, m3u.size.toLong())
            ex.responseBody.use { it.write(m3u) }
        }

        server.start()
        try {
            val port = server.address.port
            val baseOk = okhttp3.OkHttpClient()

            // (A) Star Plus HD cookie-only request must keep URL unmodified (no ?__hdnea__= appended)
            val starUrl = "http://127.0.0.1:$port/bpk-tv/Star_Plus_HD_BTS/WDVLive/index.mpd"
            val starSession = com.example.player.StreamSessionState(
                initialAuthQuery = VortixDrmEngine.extractAuthQueryFromUrl(starUrl),
                initialCookies = "__hdnea__=st=1798729329~exp=2999999999~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=fresh_star",
                entryUrl = starUrl,
                streamHeaders = mapOf("Cookie" to "__hdnea__=st=1798729329~exp=2999999999~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=fresh_star"),
                isCookieOnlyInitially = true
            )
            val starClient = VortixDrmEngine.buildStreamOkHttpClient(baseOk, starSession, propagateAuthQuery = true)
            starClient.newCall(
                okhttp3.Request.Builder()
                    .url(starUrl)
                    .header("Cookie", "__hdnea__=st=1798729329~exp=2999999999~acl=/bpk-tv/Star_Plus_HD_BTS/WDVLive/*~hmac=fresh_star")
                    .build()
            ).execute().use { resp ->
                assertEquals(200, resp.code)
                assertTrue("Cookie-only JioTV+ BTS URL must not have ?__hdnea__= appended", starRequestedQuery.isNullOrEmpty())
                assertTrue(starRequestedCookie.contains("hmac=fresh_star"))
            }

            // (B) Sony Pal 302 -> Akamai mid-stream HTTP 403 auto-recovers in-place with fresh token + cookie
            val sonyEntry = "http://127.0.0.1:$port/sonypal.m3u8"
            val sonySession = com.example.player.StreamSessionState(
                initialAuthQuery = "",
                entryUrl = sonyEntry,
                streamHeaders = mapOf("User-Agent" to "Mozilla/5.0")
            )
            val sonyClient = VortixDrmEngine.buildStreamOkHttpClient(baseOk, sonySession, propagateAuthQuery = true, userAgent = "Mozilla/5.0")
            sonyClient.newCall(okhttp3.Request.Builder().url(sonyEntry).build()).execute().use { resp ->
                assertEquals(200, resp.code)
            }
            sonyClient.newCall(okhttp3.Request.Builder().url("http://127.0.0.1:$port/sony/seg1.ts?hdnea=exp=1600000000~hmac=v1").build()).execute().use { resp ->
                assertEquals(200, resp.code)
                assertTrue("403 must trigger coalesced CDN re-probe to obtain fresh v2 token", sonyProbeGeneration >= 2)
            }

            // (C) VortixRepository.refreshStreamCredentials re-fetches M3U and updates expired Star Plus HD cookie in Room DB
            val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
            val memDb = androidx.room.Room.inMemoryDatabaseBuilder(ctx, com.example.data.local.VortixDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = com.example.data.repository.VortixRepository(ctx, memDb, baseOk, baseOk)
                val prov = repo.addAndSyncProvider(
                    com.example.data.model.ProviderEntity(
                        name = "StreamX India",
                        type = com.example.data.model.ProviderType.M3U,
                        url = "http://127.0.0.1:$port/playlist.m3u"
                    )
                ).getOrThrow()
                val stored = memDb.streamDao().getByProviderAndType(prov.id, com.example.data.model.ContentType.LIVE).first()
                assertTrue(stored.httpHeadersJson.contains("hmac=expired_star"))
                assertTrue(VortixDrmEngine.isTokenExpiredOrExpiringSoon(stored.streamUrl, stored.httpHeadersJson))

                val (refreshedItem, refreshedUrl) = repo.refreshStreamCredentials(stored, forcePlaylistFetch = true)
                assertEquals(starUrl, refreshedUrl)
                assertTrue(refreshedItem.httpHeadersJson.contains("hmac=fresh_star"))
                val reloadedFromDb = memDb.streamDao().getById(stored.id)!!
                assertTrue(reloadedFromDb.httpHeadersJson.contains("hmac=fresh_star"))
            } finally {
                memDb.close()
            }

            // (D) ClearKey MediaItem must NOT force DRM sessions on clear audio/video tracks (fixes 121 clear HLS JioTV+ channels)
            val clearHlsJio = com.example.data.model.StreamItemEntity(
                providerId = 1L,
                externalId = "b4u",
                categoryExternalId = "movies",
                categoryName = "JioTV+ | Movies",
                contentType = com.example.data.model.ContentType.LIVE,
                title = "B4U Movies",
                streamUrl = "https://jiotvmblive.cdn.jio.com/bpk-tv/b4u_movies/HLSPartner/index.m3u8",
                drmScheme = DrmScheme.CLEARKEY,
                drmLicenseUri = "https://mobkeys.streamxwala.workers.dev/key/182",
                containerExt = "m3u8"
            )
            val ckItem = VortixDrmEngine.buildMediaItem(clearHlsJio, clearHlsJio.streamUrl)
            val drmCfg = ckItem.localConfiguration?.drmConfiguration
            assertNotNull(drmCfg)
            assertTrue(
                "ClearKey MediaItem must not force DRM sessions on clear content",
                drmCfg!!.forcedSessionTrackTypes.isEmpty()
            )
            assertTrue(
                VortixDrmEngine.isDummyClearKeyPayload(
                    """{"base64":{"keys":[{"kty":"oct","k":"AAA","kid":"AAA"}],"type":"temporary"}}"""
                )
            )
        } finally {
            server.stop(0)
        }
    }
}
