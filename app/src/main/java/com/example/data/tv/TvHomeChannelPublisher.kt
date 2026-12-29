package com.example.data.tv

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.tvprovider.media.tv.Channel
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import com.example.data.model.ContentType
import com.example.data.model.StreamItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Publishes VortixTV Favorites & Live channels onto the Android TV / Google TV launcher
 * Home Screen ("VortixTV Favorites") and pushes Continue Watching items into the Android TV
 * "Watch Next" row via TvContractCompat, using deep-link URIs (`vortixtv://play/<streamId>`).
 */
object TvHomeChannelPublisher {
    private const val PREFS_NAME = "vortix_tv_home_channels"
    private const val KEY_CHANNEL_ID = "favorites_channel_id"
    private const val INTERNAL_CHANNEL_ID = "vortixtv_favorites_home"

    fun buildDeepLinkUri(streamId: Long): Uri = Uri.parse("vortixtv://play/$streamId")

    fun parseStreamIdFromDeepLink(uri: Uri?): Long? {
        if (uri == null) return null
        if (!uri.scheme.equals("vortixtv", ignoreCase = true)) return null
        if (!uri.host.equals("play", ignoreCase = true)) return null
        return uri.lastPathSegment?.toLongOrNull()
    }

    fun isAndroidTvDevice(context: Context): Boolean {
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }

    suspend fun publishFavoritesChannel(
        context: Context,
        items: List<StreamItemEntity>
    ): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@withContext false
        if (!isAndroidTvDevice(context) || items.isEmpty()) return@withContext false

        runCatching {
            val resolver = context.contentResolver
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var channelId = prefs.getLong(KEY_CHANNEL_ID, -1L)

            if (channelId <= 0L) {
                val channel = Channel.Builder()
                    .setType(TvContractCompat.Channels.TYPE_PREVIEW)
                    .setDisplayName("VortixTV Favorites")
                    .setInternalProviderId(INTERNAL_CHANNEL_ID)
                    .setAppLinkIntentUri(Uri.parse("vortixtv://play/0"))
                    .build()
                val uri = resolver.insert(TvContractCompat.Channels.CONTENT_URI, channel.toContentValues())
                channelId = uri?.lastPathSegment?.toLongOrNull() ?: -1L
                if (channelId > 0L) {
                    prefs.edit().putLong(KEY_CHANNEL_ID, channelId).apply()
                    runCatching { TvContractCompat.requestChannelBrowsable(context, channelId) }
                }
            }

            if (channelId <= 0L) return@runCatching false

            // Replace preview programs cleanly with latest favorites (up to 16 tiles)
            runCatching {
                resolver.delete(
                    TvContractCompat.PreviewPrograms.CONTENT_URI,
                    "${TvContractCompat.PreviewPrograms.COLUMN_CHANNEL_ID} = ?",
                    arrayOf(channelId.toString())
                )
            }

            items.take(16).forEachIndexed { idx, item ->
                val progType = when (item.contentType) {
                    ContentType.VOD -> TvContractCompat.PreviewPrograms.TYPE_MOVIE
                    ContentType.SERIES -> TvContractCompat.PreviewPrograms.TYPE_TV_SERIES
                    else -> TvContractCompat.PreviewPrograms.TYPE_CHANNEL
                }
                val builder = PreviewProgram.Builder()
                    .setChannelId(channelId)
                    .setType(progType)
                    .setTitle(item.title)
                    .setDescription(item.categoryName.ifBlank { item.plot.take(120) })
                    .setIntentUri(buildDeepLinkUri(item.id))
                    .setInternalProviderId("vortix_fav_${item.id}")
                    .setWeight(100 - idx)
                    .setLive(item.contentType == ContentType.LIVE)
                    .setPosterArtAspectRatio(TvContractCompat.PreviewPrograms.ASPECT_RATIO_16_9)

                val art = item.backdropUrl.ifBlank { item.logoUrl }
                if (art.startsWith("http")) {
                    builder.setPosterArtUri(Uri.parse(art))
                }
                resolver.insert(TvContractCompat.PreviewPrograms.CONTENT_URI, builder.build().toContentValues())
            }
            true
        }.getOrDefault(false)
    }

    suspend fun publishWatchNext(
        context: Context,
        item: StreamItemEntity,
        positionMs: Long,
        durationMs: Long
    ): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@withContext false
        if (!isAndroidTvDevice(context) || item.id <= 0L) return@withContext false

        runCatching {
            val resolver = context.contentResolver
            val providerId = "vortix_wn_${item.id}"
            // Remove older entry for same item before upserting
            runCatching {
                resolver.delete(
                    TvContractCompat.WatchNextPrograms.CONTENT_URI,
                    "${TvContractCompat.WatchNextPrograms.COLUMN_INTERNAL_PROVIDER_ID} = ?",
                    arrayOf(providerId)
                )
            }

            val type = when (item.contentType) {
                ContentType.VOD -> TvContractCompat.WatchNextPrograms.TYPE_MOVIE
                ContentType.SERIES -> TvContractCompat.WatchNextPrograms.TYPE_TV_EPISODE
                else -> TvContractCompat.WatchNextPrograms.TYPE_CHANNEL
            }
            val builder = WatchNextProgram.Builder()
                .setType(type)
                .setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
                .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
                .setTitle(item.title)
                .setDescription(item.categoryName.ifBlank { item.plot.take(120) })
                .setIntentUri(buildDeepLinkUri(item.id))
                .setInternalProviderId(providerId)
                .setPosterArtAspectRatio(TvContractCompat.WatchNextPrograms.ASPECT_RATIO_16_9)

            if (durationMs > 0L) {
                builder.setDurationMillis(durationMs.toInt())
                builder.setLastPlaybackPositionMillis(positionMs.coerceIn(0L, durationMs).toInt())
            }
            val art = item.backdropUrl.ifBlank { item.logoUrl }
            if (art.startsWith("http")) {
                builder.setPosterArtUri(Uri.parse(art))
            }
            resolver.insert(TvContractCompat.WatchNextPrograms.CONTENT_URI, builder.build().toContentValues())
            true
        }.getOrDefault(false)
    }
}
