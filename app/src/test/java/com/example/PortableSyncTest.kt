package com.example

import com.example.data.sync.Vtx1ProviderEntry
import com.example.data.sync.Vtx1SyncCodec
import com.example.data.sync.Vtx1SyncPayload
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.zip.DeflaterOutputStream
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PortableSyncTest {
    private val profiles = listOf(
        Vtx1ProviderEntry("Télé", "M3U", "https://tv.invalid/tv.m3u", epgUrl = "https://tv.invalid/list.xml"),
        Vtx1ProviderEntry("Lab", "XTREAM", "https://xc.invalid", "test-user", "a+b/c="),
        Vtx1ProviderEntry("Studio", "STALKER", "https://test.invalid/c", macAddress = "02:00:00:00:00:01", stbModel = "MAG322")
    )
    private val sample = Vtx1SyncPayload(providers = profiles, accentTheme = "ROYAL_PURPLE", favoriteTitles = listOf("ABC"))

    @Test fun portableFormatAndEarlierAndroidImports() {
        val code = Vtx1SyncCodec.encode(sample)
        val root = JSONObject(String(Base64.getDecoder().decode(code.removePrefix("VTX1:")), Charsets.UTF_8))
        assertEquals("purple", root.getString("theme"))
        val entries = root.getJSONArray("profiles")
        assertEquals(root.getString("activeProfileId"), entries.getJSONObject(0).getString("id"))
        assertEquals(profiles[0].url, entries.getJSONObject(0).getString("m3uUrl"))
        assertEquals(profiles[1].password, entries.getJSONObject(1).getString("xtreamPass"))
        assertEquals(profiles[2].stbModel, entries.getJSONObject(2).getString("magModel"))
        assertEquals(sample, Vtx1SyncCodec.decode(code).getOrThrow())
        val old = """{"providers":[{"name":"Old","type":"M3U","url":"https://old.invalid/list"}]}"""
        val bytes = ByteArrayOutputStream()
        DeflaterOutputStream(bytes).use { it.write(old.toByteArray()) }
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray())
        assertEquals("Old", Vtx1SyncCodec.decode("VTX1:" + encoded).getOrThrow().providers.single().name)
    }

    @Test fun roundTripThroughWindowsSource() {
        assumeTrue(!System.getenv("VORTIX_WINDOWS_CODEC").isNullOrBlank())
        // Pass only fake data. Exercise Windows import, then export only native Windows fields.
        val script = """
            import { readFileSync } from 'node:fs';
            import { pathToFileURL } from 'node:url';
            import assert from 'node:assert/strict';
            const lib = await import(pathToFileURL(process.env.VORTIX_WINDOWS_CODEC));
            const result = lib.validateAndImportVtxSyncCode(readFileSync(0, 'utf8'));
            assert.equal(result.restoredProfiles, 3);
            const {profiles, activeProfileId, theme} = result.payload;
            assert.equal(activeProfileId, profiles[0].id);
            assert.equal(theme, 'purple');
            assert.deepEqual(profiles.map(p => p.type), ['m3u','xtream','stalker']);
            const clean = profiles.map(({id,name,type,m3uUrl,epgUrl,xtreamUrl,xtreamUser,xtreamPass,portal,mac,magModel}) =>
                ({id,name,type,m3uUrl,epgUrl,xtreamUrl,xtreamUser,xtreamPass,portal,mac,magModel}));
            const out = lib.buildVortixBackupPayload({profiles:clean,activeProfileId,theme:'green'});
            process.stdout.write(lib.encodeVtxSyncCode(out));
        """.trimIndent()
        val node = ProcessBuilder("node", "--input-type=module", "-e", script).start()
        try {
            node.outputStream.use { it.write(Vtx1SyncCodec.encode(sample).toByteArray()) }
            assertTrue(node.waitFor(25, TimeUnit.SECONDS))
            assertEquals(node.errorStream.bufferedReader().readText(), 0, node.exitValue())
            val imported = Vtx1SyncCodec.decode(node.inputStream.bufferedReader().readText()).getOrThrow()
            assertEquals(profiles, imported.providers)
            assertEquals("EMERALD_GREEN", imported.accentTheme)
        } finally {
            node.destroyForcibly()
        }
    }
}
