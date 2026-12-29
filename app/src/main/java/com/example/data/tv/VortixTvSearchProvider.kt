package com.example.data.tv

import android.app.SearchManager
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.BaseColumns
import com.example.data.local.VortixDatabase
import com.example.data.model.ContentType
import com.example.data.model.StreamItemEntity
import com.example.data.remote.ChannelLogoResolver

/**
 * Android TV Global Voice Search & Google Assistant ContentProvider.
 * Exposes live channels, movies, and series directly to the Android TV Launcher search bar
 * and launches playback via `vortixtv://play/<streamId>`.
 */
class VortixTvSearchProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val rawQuery = (selectionArgs?.firstOrNull() ?: uri.lastPathSegment ?: "").trim()
        val cursor = MatrixCursor(SUGGEST_COLUMNS)
        if (rawQuery.length < 2) return cursor

        val ctx = context ?: return cursor
        val matches = runCatching {
            val db = VortixDatabase.getInstance(ctx.applicationContext)
            db.streamDao().searchForTvGlobalSync(rawQuery, limit = 20)
        }.getOrDefault(emptyList())

        matches.forEach { item ->
            cursor.addRow(buildSuggestionRow(item))
        }
        return cursor
    }

    override fun getType(uri: Uri): String = SearchManager.SUGGEST_MIME_TYPE
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        const val AUTHORITY = "com.rusty24h.vortixtv.tvsearch"

        val SUGGEST_COLUMNS = arrayOf(
            BaseColumns._ID,
            SearchManager.SUGGEST_COLUMN_TEXT_1,
            SearchManager.SUGGEST_COLUMN_TEXT_2,
            SearchManager.SUGGEST_COLUMN_RESULT_CARD_IMAGE,
            SearchManager.SUGGEST_COLUMN_CONTENT_TYPE,
            SearchManager.SUGGEST_COLUMN_INTENT_DATA_ID,
            SearchManager.SUGGEST_COLUMN_PRODUCTION_YEAR
        )

        fun buildSuggestionRow(item: StreamItemEntity): Array<Any?> {
            val typeLabel = when (item.contentType) {
                ContentType.LIVE -> if (item.channelNumber > 0) "Live TV • #${item.channelNumber}" else "Live TV"
                ContentType.VOD -> listOf("Movie", item.year.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" • ")
                ContentType.SERIES -> listOf("Series", item.year.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" • ")
                ContentType.RADIO -> "Radio"
            }
            val subtitle = listOf(typeLabel, item.categoryName.takeIf { it.isNotBlank() })
                .filterNotNull()
                .joinToString(" • ")
            val artwork = ChannelLogoResolver.resolveLogoUrl(item)
            val yearInt = item.year.trim().take(4).toIntOrNull() ?: 0
            return arrayOf(
                item.id,
                item.title,
                subtitle,
                artwork,
                "video/*",
                item.id.toString(),
                yearInt
            )
        }
    }
}
