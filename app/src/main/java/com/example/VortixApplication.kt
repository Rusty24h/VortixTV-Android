package com.example

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.util.DiagnosticLogExporter
import com.example.di.AppContainer
import com.example.i18n.VortixI18n

class VortixApplication : Application(), ImageLoaderFactory {

    val appContainer: AppContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate() {
        super.onCreate()
        com.example.data.util.ExperienceMetrics.start()
        DiagnosticLogExporter.installCrashHandler(applicationContext)
        VortixI18n.init(applicationContext)
    }

    override fun newImageLoader(): ImageLoader {
        val lowRam = getSharedPreferences(RUNTIME_PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_LOW_RAM_MODE, false)
        return ImageLoader.Builder(this)
            .okHttpClient { appContainer.okHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowRam) 0.08 else 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(if (lowRam) 32L * 1024L * 1024L else 100L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(lowRam)
            .crossfade(if (lowRam) 0 else 200)
            .respectCacheHeaders(false)
            .build()
    }

    companion object {
        const val RUNTIME_PREFS = "vortix_runtime_flags"
        const val KEY_LOW_RAM_MODE = "low_ram_mode"

        fun persistLowRamFlag(context: Context, enabled: Boolean) {
            runCatching {
                context.getSharedPreferences(RUNTIME_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_LOW_RAM_MODE, enabled)
                    .apply()
            }
        }
    }
}
