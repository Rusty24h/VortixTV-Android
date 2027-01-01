package com.example.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AccentTheme
import com.example.data.model.BufferProfile
import com.example.data.model.CinemaSortMode
import com.example.data.model.DownloadStatus
import com.example.data.model.DvrStatus
import com.example.data.model.RemoteActionTarget
import com.example.data.model.RemoteButtonKey
import com.example.data.model.StartupBehavior
import com.example.data.model.SurfaceStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class VortixLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val rtl: Boolean = false
)

@Immutable
data class VortixI18nState(
    val selectedSetting: String,
    val effectiveCode: String,
    val language: VortixLanguage,
    val strings: Map<String, String>,
    val fallback: Map<String, String>
) {
    val isRtl: Boolean get() = language.rtl
    val isSystemDefault: Boolean get() = selectedSetting == VortixI18n.SYSTEM_LANGUAGE_CODE

    fun format(key: String, vararg args: Pair<String, Any?>): String {
        var result = strings[key] ?: fallback[key] ?: key
        if (args.isNotEmpty()) {
            for ((k, v) in args) {
                result = result.replace("{$k}", v?.toString().orEmpty())
            }
        }
        return result
    }

    companion object {
        val DEFAULT_ENGLISH = VortixLanguage("en", "English", "English", rtl = false)
        val EMPTY = VortixI18nState(
            selectedSetting = VortixI18n.SYSTEM_LANGUAGE_CODE,
            effectiveCode = "en",
            language = DEFAULT_ENGLISH,
            strings = emptyMap(),
            fallback = emptyMap()
        )
    }
}

val LocalVortixI18n = staticCompositionLocalOf { VortixI18nState.EMPTY }

@Composable
fun tr(key: String, vararg args: Pair<String, Any?>): String {
    val state = LocalVortixI18n.current
    return if (state.strings.isNotEmpty() || state.fallback.isNotEmpty()) {
        state.format(key, *args)
    } else {
        VortixI18n.t(key, *args)
    }
}

object VortixI18n {
    const val SYSTEM_LANGUAGE_CODE = "system"

    /** Exact 43 languages matching VortixTV (including 4 RTL languages: he, ar, ur, fa). */
    val SUPPORTED_LANGUAGES: List<VortixLanguage> = listOf(
        VortixLanguage("af", "Afrikaans", "Afrikaans", false),
        VortixLanguage("ca", "Català", "Catalan", false),
        VortixLanguage("cs", "Čeština", "Czech", false),
        VortixLanguage("da", "Dansk", "Danish", false),
        VortixLanguage("de", "Deutsch", "German", false),
        VortixLanguage("en", "English", "English", false),
        VortixLanguage("es", "Español", "Spanish", false),
        VortixLanguage("fr", "Français", "French", false),
        VortixLanguage("it", "Italiano", "Italian", false),
        VortixLanguage("hu", "Magyar", "Hungarian", false),
        VortixLanguage("nl", "Nederlands", "Dutch", false),
        VortixLanguage("no", "Norsk", "Norwegian", false),
        VortixLanguage("pl", "Polski", "Polish", false),
        VortixLanguage("pt-BR", "Português (Brasil)", "Portuguese (Brazil)", false),
        VortixLanguage("pt-PT", "Português (Portugal)", "Portuguese (Portugal)", false),
        VortixLanguage("ro", "Română", "Romanian", false),
        VortixLanguage("sl", "Slovenščina", "Slovenian", false),
        VortixLanguage("fi", "Suomi", "Finnish", false),
        VortixLanguage("sv", "Svenska", "Swedish", false),
        VortixLanguage("vi", "Tiếng Việt", "Vietnamese", false),
        VortixLanguage("tr", "Türkçe", "Turkish", false),
        VortixLanguage("el", "Ελληνικά", "Greek", false),
        VortixLanguage("ru", "Русский", "Russian", false),
        VortixLanguage("sr", "Српски", "Serbian", false),
        VortixLanguage("uk", "Українська", "Ukrainian", false),
        VortixLanguage("he", "עברית", "Hebrew", true),
        VortixLanguage("ar", "العربية", "Arabic", true),
        VortixLanguage("ko", "한국어", "Korean", false),
        VortixLanguage("zh-CN", "中文（中国）", "Chinese (Simplified)", false),
        VortixLanguage("zh-TW", "中文（台灣）", "Chinese (Traditional)", false),
        VortixLanguage("ja", "日本語", "Japanese", false),
        VortixLanguage("hi", "हिन्दी", "Hindi", false),
        VortixLanguage("bn", "বাংলা", "Bengali", false),
        VortixLanguage("ur", "اردو", "Urdu", true),
        VortixLanguage("fa", "فارسی", "Persian", true),
        VortixLanguage("id", "Bahasa Indonesia", "Indonesian", false),
        VortixLanguage("ms", "Bahasa Melayu", "Malay", false),
        VortixLanguage("fil", "Filipino", "Filipino", false),
        VortixLanguage("th", "ไทย", "Thai", false),
        VortixLanguage("bg", "Български", "Bulgarian", false),
        VortixLanguage("hr", "Hrvatski", "Croatian", false),
        VortixLanguage("sk", "Slovenčina", "Slovak", false),
        VortixLanguage("sw", "Kiswahili", "Swahili", false)
    )

    private val languagesByCode: Map<String, VortixLanguage> =
        SUPPORTED_LANGUAGES.associateBy { it.code }
    private val languagesByLower: Map<String, VortixLanguage> =
        SUPPORTED_LANGUAGES.associateBy { it.code.lowercase(Locale.US) }

    @Volatile
    private var appContext: Context? = null

    private val bundleCache = ConcurrentHashMap<String, Map<String, String>>()
    private val _state = MutableStateFlow(VortixI18nState.EMPTY)
    val state: StateFlow<VortixI18nState> = _state.asStateFlow()

    fun init(context: Context, savedSetting: String = SYSTEM_LANGUAGE_CODE) {
        appContext = context.applicationContext
        // Pre-warm English fallback immediately
        loadBundle("en")
        setLanguage(savedSetting)
    }

    fun setLanguage(setting: String, systemLocale: Locale = Locale.getDefault()): VortixI18nState {
        val cleanSetting = setting.trim().ifBlank { SYSTEM_LANGUAGE_CODE }
        val normalizedSetting = if (cleanSetting.equals(SYSTEM_LANGUAGE_CODE, ignoreCase = true)) {
            SYSTEM_LANGUAGE_CODE
        } else {
            normalizeLanguageCode(cleanSetting, systemLocale)
        }
        val effectiveCode = if (normalizedSetting == SYSTEM_LANGUAGE_CODE) {
            resolveSystemLanguage(systemLocale)
        } else {
            normalizedSetting
        }
        val meta = getLanguageMeta(effectiveCode)
        val fallback = loadBundle("en")
        val strings = if (effectiveCode == "en") fallback else loadBundle(effectiveCode)
        val next = VortixI18nState(
            selectedSetting = normalizedSetting,
            effectiveCode = effectiveCode,
            language = meta,
            strings = strings,
            fallback = fallback
        )
        _state.value = next
        return next
    }

    fun resolveSystemLanguage(locale: Locale = Locale.getDefault()): String {
        val tag = locale.toLanguageTag()
        if (tag.isNotBlank() && !tag.equals("und", ignoreCase = true)) {
            return normalizeLanguageCode(tag, locale)
        }
        val lang = locale.language.orEmpty()
        val country = locale.country.orEmpty()
        val combined = if (country.isNotBlank()) "$lang-$country" else lang
        return normalizeLanguageCode(combined, locale)
    }

    fun normalizeLanguageCode(raw: String?, systemLocale: Locale = Locale.getDefault()): String {
        val s = raw?.trim().orEmpty().replace('_', '-')
        if (s.isEmpty() || s.equals(SYSTEM_LANGUAGE_CODE, ignoreCase = true)) {
            return resolveSystemLanguage(systemLocale)
        }
        val lower = s.lowercase(Locale.US)
        languagesByLower[lower]?.let { return it.code }

        // Special regional / legacy ISO-639 mappings
        when {
            lower == "iw" || lower.startsWith("iw-") || lower.startsWith("he-") -> return "he"
            lower == "in" || lower.startsWith("in-") || lower.startsWith("id-") -> return "id"
            lower == "nb" || lower.startsWith("nb-") || lower == "nn" || lower.startsWith("nn-") || lower.startsWith("no-") -> return "no"
            lower == "tl" || lower.startsWith("tl-") || lower.startsWith("fil-") -> return "fil"
            lower.startsWith("pt-pt") -> return "pt-PT"
            lower.startsWith("pt") -> return "pt-BR"
            lower.startsWith("zh-tw") || lower.startsWith("zh-hk") || lower.startsWith("zh-mo") || lower.contains("hant") -> return "zh-TW"
            lower.startsWith("zh") -> return "zh-CN"
        }

        val primary = lower.substringBefore('-')
        languagesByLower[primary]?.let { return it.code }
        return "en"
    }

    fun getLanguageMeta(code: String): VortixLanguage {
        return languagesByCode[code]
            ?: languagesByLower[code.lowercase(Locale.US)]
            ?: VortixI18nState.DEFAULT_ENGLISH
    }

    fun isRtl(code: String): Boolean = getLanguageMeta(code).rtl

    fun t(key: String, vararg args: Pair<String, Any?>): String {
        val cur = _state.value
        if (cur.strings.isNotEmpty() || cur.fallback.isNotEmpty()) {
            return cur.format(key, *args)
        }
        // Lazy load fallback for pure JVM tests that didn't call init()
        val fallback = loadBundle("en")
        var result = fallback[key] ?: key
        if (args.isNotEmpty()) {
            for ((k, v) in args) {
                result = result.replace("{$k}", v?.toString().orEmpty())
            }
        }
        return result
    }

    internal fun loadBundle(code: String): Map<String, String> {
        bundleCache[code]?.let { return it }
        val loaded = readAssetJson("i18n/$code.json")
        if (loaded.isNotEmpty()) {
            bundleCache[code] = loaded
        }
        return loaded
    }

    private fun readAssetJson(assetPath: String): Map<String, String> {
        val rawText = runCatching {
            appContext?.assets?.open(assetPath)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull() ?: runCatching {
            // Fallback for pure JVM unit tests running from project or module directory
            val candidates = listOf(
                File("app/src/main/assets/$assetPath"),
                File("src/main/assets/$assetPath")
            )
            candidates.firstOrNull { it.isFile }?.readText(Charsets.UTF_8)
        }.getOrNull() ?: return emptyMap()

        return runCatching {
            val obj = JSONObject(rawText)
            val map = HashMap<String, String>(obj.length() * 2)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            map
        }.getOrDefault(emptyMap())
    }
}

// ---------------------------------------------------------------------------
// Localized display helpers for VortixModels enums
// ---------------------------------------------------------------------------

@Composable
fun AccentTheme.localizedName(): String = when (this) {
    AccentTheme.CLASSIC_BLUE -> tr("theme_blue")
    AccentTheme.ROYAL_PURPLE -> tr("theme_purple")
    AccentTheme.CYBER_CYAN -> tr("theme_cyan")
    AccentTheme.EMERALD_GREEN -> tr("theme_emerald")
    AccentTheme.CRIMSON_RED -> tr("theme_crimson")
    AccentTheme.GOLD_AMBER -> tr("theme_amber")
    AccentTheme.ROSE_QUARTZ -> tr("theme_rose")
}

@Composable
fun SurfaceStyle.localizedName(): String = when (this) {
    SurfaceStyle.LIQUID_GLASS -> tr("ui_style_liquid_glass")
    SurfaceStyle.CLASSIC_DARK -> tr("ui_style_classic")
    SurfaceStyle.BLACK_OLED -> "Black OLED"
}

@Composable
fun BufferProfile.localizedName(): String = when (this) {
    BufferProfile.NONE -> displayName
    BufferProfile.LOW_LATENCY -> tr("and_buf_small")
    BufferProfile.BALANCED -> tr("and_buf_normal")
    BufferProfile.HIGH_STABILITY -> tr("and_buf_large")
    BufferProfile.VERY_LARGE -> tr("and_buf_vlarge")
}

@Composable
fun StartupBehavior.localizedLabel(): String = when (this) {
    StartupBehavior.HOME -> tr("and_startup_home_lbl")
    StartupBehavior.LIVE_GUIDE -> tr("and_startup_guide_lbl")
    StartupBehavior.LAST_CHANNEL -> tr("and_startup_last_lbl")
    StartupBehavior.MOVIES -> tr("mode_vod")
    StartupBehavior.SERIES -> tr("mode_series")
    StartupBehavior.MULTIVIEW -> tr("qa_multiview")
    StartupBehavior.GLOBAL_SEARCH -> tr("and_global_search")
}

@Composable
fun StartupBehavior.localizedDescription(): String = when (this) {
    StartupBehavior.HOME -> tr("and_startup_home_desc")
    StartupBehavior.LIVE_GUIDE -> tr("and_startup_guide_desc")
    StartupBehavior.LAST_CHANNEL -> tr("and_startup_last_desc")
    StartupBehavior.MOVIES -> tr("and_startup_movies_desc")
    StartupBehavior.SERIES -> tr("and_startup_series_desc")
    StartupBehavior.MULTIVIEW -> tr("and_startup_mv_desc")
    StartupBehavior.GLOBAL_SEARCH -> tr("and_startup_search_desc")
}

@Composable
fun CinemaSortMode.localizedLabel(): String = when (this) {
    CinemaSortMode.DEFAULT -> tr("and_sort_default")
    CinemaSortMode.RATING_DESC -> tr("and_sort_top_rated")
    CinemaSortMode.YEAR_DESC -> tr("and_sort_newest")
    CinemaSortMode.TITLE_ASC -> tr("and_sort_az")
}

@Composable
fun DownloadStatus.localizedLabel(): String = when (this) {
    DownloadStatus.QUEUED -> tr("and_dl_queued")
    DownloadStatus.DOWNLOADING -> tr("and_dl_downloading")
    DownloadStatus.PAUSED -> tr("and_dl_paused")
    DownloadStatus.COMPLETED -> tr("and_dl_downloaded")
    DownloadStatus.FAILED -> tr("and_dl_failed")
}

@Composable
fun DvrStatus.localizedLabel(): String = when (this) {
    DvrStatus.SCHEDULED -> tr("and_rec_scheduled")
    DvrStatus.RECORDING -> tr("and_rec_recording")
    DvrStatus.COMPLETED -> tr("and_rec_recorded")
    DvrStatus.FAILED -> tr("and_rec_failed")
}

@Composable
fun RemoteButtonKey.localizedLabel(): String = when (this) {
    RemoteButtonKey.DPAD_UP -> tr("and_key_dpad_up")
    RemoteButtonKey.DPAD_DOWN -> tr("and_key_dpad_down")
    RemoteButtonKey.DPAD_LEFT -> tr("and_key_dpad_left")
    RemoteButtonKey.DPAD_RIGHT -> tr("and_key_dpad_right")
    RemoteButtonKey.LONG_OK -> tr("and_key_long_ok")
    RemoteButtonKey.MENU_KEY -> tr("and_key_menu")
    RemoteButtonKey.RED_KEY -> tr("and_key_red")
    RemoteButtonKey.GREEN_KEY -> tr("and_key_green")
    RemoteButtonKey.YELLOW_KEY -> tr("and_key_yellow")
    RemoteButtonKey.BLUE_KEY -> tr("and_key_blue")
    RemoteButtonKey.LONG_UP,
    RemoteButtonKey.LONG_DOWN,
    RemoteButtonKey.LONG_LEFT,
    RemoteButtonKey.LONG_RIGHT,
    RemoteButtonKey.BACK_KEY,
    RemoteButtonKey.LONG_BACK -> label
}

@Composable
fun RemoteActionTarget.localizedLabel(): String = when (this) {
    RemoteActionTarget.DEFAULT -> tr("and_sort_default")
    RemoteActionTarget.SHOW_OSD -> tr("and_act_show_osd")
    RemoteActionTarget.CHANNEL_UP -> tr("and_act_next_ch")
    RemoteActionTarget.CHANNEL_DOWN -> tr("and_act_prev_ch")
    RemoteActionTarget.MINI_ZAP -> tr("and_act_groups_ov")
    RemoteActionTarget.TRACKS_PANEL -> tr("and_act_audio_subs")
    RemoteActionTarget.TELEMETRY -> tr("and_act_telemetry")
    RemoteActionTarget.TOGGLE_FAVORITE -> tr("and_act_favorite")
    RemoteActionTarget.ASPECT_MODE -> tr("and_act_aspect")
    RemoteActionTarget.TIMESHIFT_REWIND -> tr("and_act_rewind10")
    RemoteActionTarget.MULTI_VIEW -> tr("and_act_multiview")
    RemoteActionTarget.MINIMIZE_MINI_PLAYER -> tr("and_act_miniplayer")
    RemoteActionTarget.RECORD_DVR -> tr("and_act_dvr")
    RemoteActionTarget.PREVIOUS_CHANNEL,
    RemoteActionTarget.OPEN_SEARCH,
    RemoteActionTarget.CORNER_PROGRAM_INFO,
    RemoteActionTarget.CHANNELS_PREVIEW_LIST,
    RemoteActionTarget.CATCHUP_HISTORY,
    RemoteActionTarget.OPEN_EPG,
    RemoteActionTarget.VIDEO_QUALITY,
    RemoteActionTarget.EXTERNAL_PLAYER,
    RemoteActionTarget.PIP_MODE -> label
}
