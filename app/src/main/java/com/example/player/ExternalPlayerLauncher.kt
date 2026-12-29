package com.example.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Hands off live or VOD streams to external Android media players (VLC, MX Player, Nova,
 * Just Player, Web Video Caster, BubbleUPnP) or Android's built-in Cast / Wireless Display settings.
 */
object ExternalPlayerLauncher {

    fun buildExternalPlayerIntent(
        streamUrl: String,
        title: String,
        headers: Map<String, String> = emptyMap(),
        positionMs: Long = 0L
    ): Intent {
        val uri = Uri.parse(streamUrl)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            putExtra("title", title)
            putExtra("name", title)
            if (positionMs > 0L) {
                putExtra("position", positionMs.toInt())
                putExtra("return_result", true)
            }
            if (headers.isNotEmpty()) {
                val flatHeaders = ArrayList<String>(headers.size * 2)
                headers.forEach { (k, v) ->
                    flatHeaders.add(k)
                    flatHeaders.add(v)
                }
                putExtra("headers", flatHeaders.toTypedArray())
                headers["User-Agent"]?.let { putExtra("user_agent", it) }
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openInExternalPlayer(
        context: Context,
        streamUrl: String,
        title: String,
        headers: Map<String, String> = emptyMap(),
        positionMs: Long = 0L
    ): Boolean {
        return runCatching {
            val baseIntent = buildExternalPlayerIntent(streamUrl, title, headers, positionMs)
            val chooser = Intent.createChooser(baseIntent, "Open in External Player").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openSystemCastSettings(context: Context): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun copyStreamUrl(context: Context, title: String, streamUrl: String): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            cm.setPrimaryClip(ClipData.newPlainText(title, streamUrl))
            true
        }.getOrDefault(false)
    }
}
