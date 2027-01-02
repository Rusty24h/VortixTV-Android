package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.i18n.VortixI18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VortixI18nTest {

    private val placeholderRegex = Regex("""\{[a-zA-Z0-9_]+\}""")

    @Before
    fun setupI18n() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        VortixI18n.init(ctx, "en")
    }

    @Test
    fun all43LanguagesPresentWithExactKeyAndPlaceholderParity() {
        assertEquals("Expected exactly 43 supported languages", 43, VortixI18n.SUPPORTED_LANGUAGES.size)
        val distinctCodes = VortixI18n.SUPPORTED_LANGUAGES.map { it.code }.toSet()
        assertEquals(43, distinctCodes.size)

        val enBundle = VortixI18n.loadBundle("en")
        assertTrue("English bundle should have > 1000 keys", enBundle.size >= 1000)

        val assetsDir = listOf(
            File("app/src/main/assets/i18n"),
            File("src/main/assets/i18n")
        ).first { it.isDirectory }
        val jsonFiles = assetsDir.listFiles { f -> f.extension == "json" }?.map { it.nameWithoutExtension }?.toSet().orEmpty()
        assertEquals("Asset folder must contain exact 43 JSON bundles", distinctCodes, jsonFiles)

        for (lang in VortixI18n.SUPPORTED_LANGUAGES) {
            val bundle = VortixI18n.loadBundle(lang.code)
            assertEquals("Key count mismatch for ${lang.code}", enBundle.size, bundle.size)
            assertEquals("Key set mismatch for ${lang.code}", enBundle.keys, bundle.keys)
            for ((k, enVal) in enBundle) {
                val localized = bundle[k].orEmpty()
                assertTrue("Empty translation for ${lang.code}.$k", localized.isNotBlank())
                if (k.startsWith("and_") || k.startsWith("settings_")) {
                    val expectedPh = placeholderRegex.findAll(enVal).map { it.value }.sorted().toList()
                    val actualPh = placeholderRegex.findAll(localized).map { it.value }.sorted().toList()
                    assertEquals("Placeholder mismatch for ${lang.code}.$k", expectedPh, actualPh)
                }
            }
        }
    }

    @Test
    fun rtlFlagsAndLocaleNormalizationWorkAccurately() {
        val rtlCodes = VortixI18n.SUPPORTED_LANGUAGES.filter { it.rtl }.map { it.code }.toSet()
        assertEquals(setOf("ar", "he", "ur", "fa"), rtlCodes)

        assertEquals("he", VortixI18n.normalizeLanguageCode("iw"))
        assertEquals("he", VortixI18n.normalizeLanguageCode("iw-IL"))
        assertEquals("id", VortixI18n.normalizeLanguageCode("in-ID"))
        assertEquals("no", VortixI18n.normalizeLanguageCode("nb-NO"))
        assertEquals("fil", VortixI18n.normalizeLanguageCode("tl-PH"))
        assertEquals("pt-BR", VortixI18n.normalizeLanguageCode("pt-BR"))
        assertEquals("pt-PT", VortixI18n.normalizeLanguageCode("pt-PT"))
        assertEquals("pt-BR", VortixI18n.normalizeLanguageCode("pt"))
        assertEquals("zh-CN", VortixI18n.normalizeLanguageCode("zh-CN"))
        assertEquals("zh-TW", VortixI18n.normalizeLanguageCode("zh-TW"))
        assertEquals("zh-TW", VortixI18n.normalizeLanguageCode("zh-Hant-HK"))
        assertEquals("en", VortixI18n.normalizeLanguageCode("zz-ZZ"))
        assertEquals("ar", VortixI18n.normalizeLanguageCode("system", Locale.forLanguageTag("ar-EG")))
        assertEquals("ja", VortixI18n.normalizeLanguageCode("system", Locale.JAPAN))
    }

    @Test
    fun runtimeLanguageSwitchingFormatsPlaceholdersAndTracksRtl() {
        val arState = VortixI18n.setLanguage("ar")
        assertTrue(arState.isRtl)
        assertEquals("ar", arState.effectiveCode)
        assertFalse(arState.isSystemDefault)
        assertNotEquals("Settings", arState.format("settings_title"))
        assertTrue(arState.format("and_connected_playlists_n", "n" to 3).contains("3"))

        val jaState = VortixI18n.setLanguage("ja")
        assertFalse(jaState.isRtl)
        assertEquals("ja", jaState.effectiveCode)
        assertNotEquals("Settings", jaState.format("settings_title"))

        val enState = VortixI18n.setLanguage("en")
        assertFalse(enState.isRtl)
        assertEquals("Settings", enState.format("settings_title"))
        assertEquals("Playlists (4)", enState.format("and_connected_playlists_n", "n" to 4))

        // Restore system default so subsequent tests see clean English under JVM default locale
        VortixI18n.setLanguage(VortixI18n.SYSTEM_LANGUAGE_CODE, Locale.US)
    }
}
