package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Display
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.example.data.model.VortixSettings
import kotlin.math.abs

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun selectBestDisplayRefreshRate(videoFps: Float, availableRates: List<Float>): Float? {
    if (!videoFps.isFinite() || videoFps <= 1f || availableRates.isEmpty()) return null
    val toleranceHz = 0.15f
    var bestRate: Float? = null
    var bestNormalizedDiff = Float.MAX_VALUE
    var bestMultiplier = Int.MAX_VALUE

    for (rate in availableRates) {
        if (!rate.isFinite() || rate <= 1f) continue
        for (mult in 1..2) {
            val target = videoFps * mult
            val diff = abs(rate - target)
            if (diff <= toleranceHz) {
                val normalizedDiff = diff / mult
                val isBetter = normalizedDiff + 0.0005f < bestNormalizedDiff ||
                    (abs(normalizedDiff - bestNormalizedDiff) <= 0.0005f && mult < bestMultiplier)
                if (isBetter) {
                    bestNormalizedDiff = normalizedDiff
                    bestMultiplier = mult
                    bestRate = rate
                }
            }
        }
    }
    return bestRate
}

@Composable
internal fun PlayerDisplayMode(context: Context, detectedVideoFrameRate: Float, settings: VortixSettings) {
    // Non-Seamless HDMI Auto Frame Rate: match Activity display mode to active video fps and restore on exit
    LaunchedEffect(detectedVideoFrameRate, settings.autoFrameRateEnabled, settings.nonSeamlessAutoFrameRate) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return@LaunchedEffect
        val act = context.findActivity() ?: return@LaunchedEffect
        if (!settings.autoFrameRateEnabled || !settings.nonSeamlessAutoFrameRate) {
            runCatching {
                val lp = act.window.attributes
                if (lp.preferredDisplayModeId != 0) {
                    act.window.attributes = lp.apply { preferredDisplayModeId = 0 }
                }
            }
            return@LaunchedEffect
        }
        if (detectedVideoFrameRate <= 1f) return@LaunchedEffect
        runCatching {
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                act.display
            } else {
                @Suppress("DEPRECATION")
                act.windowManager.defaultDisplay
            }
            val currentMode = display?.mode ?: return@runCatching
            val sameResModes = display.supportedModes.filter { mode ->
                mode.physicalWidth == currentMode.physicalWidth &&
                    mode.physicalHeight == currentMode.physicalHeight
            }
            val bestRate = selectBestDisplayRefreshRate(
                videoFps = detectedVideoFrameRate,
                availableRates = sameResModes.map { it.refreshRate }
            ) ?: return@runCatching
            val bestMode = sameResModes.minByOrNull { abs(it.refreshRate - bestRate) } ?: return@runCatching
            if (act.window.attributes.preferredDisplayModeId != bestMode.modeId) {
                act.window.attributes = act.window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    DisposableEffect(context) {
        val act = context.findActivity()
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && act != null) {
                runCatching {
                    val lp = act.window.attributes
                    if (lp.preferredDisplayModeId != 0) {
                        act.window.attributes = lp.apply { preferredDisplayModeId = 0 }
                    }
                }
            }
        }
    }
}
