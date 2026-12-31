package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CategoryEntity
import com.example.data.model.ContentType
import com.example.data.model.DownloadStatus
import com.example.data.model.DrmScheme
import com.example.data.model.DvrRecordingEntity
import com.example.data.model.DvrStatus
import com.example.data.model.EpgChannelAliasEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.EpgSourceEntity
import com.example.data.model.EpisodeEntity
import com.example.data.model.OfflineDownloadEntity
import com.example.data.model.ProfileStreamStateEntity
import com.example.data.model.ProgramReminderEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.ProviderType
import com.example.data.model.ScheduledDvrEntity
import com.example.data.model.StbModel
import com.example.data.model.StreamItemEntity
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.flow.Flow

class VortixTypeConverters {
    @TypeConverter fun fromProviderType(v: ProviderType): String = v.name
    @TypeConverter fun toProviderType(v: String): ProviderType = runCatching { ProviderType.valueOf(v) }.getOrDefault(ProviderType.M3U)
    @TypeConverter fun fromContentType(v: ContentType): String = v.name
    @TypeConverter fun toContentType(v: String): ContentType = runCatching { ContentType.valueOf(v) }.getOrDefault(ContentType.LIVE)
    @TypeConverter fun fromStbModel(v: StbModel): String = v.name
    @TypeConverter fun toStbModel(v: String): StbModel = runCatching { StbModel.valueOf(v) }.getOrDefault(StbModel.MAG254)
    @TypeConverter fun fromDrmScheme(v: DrmScheme): String = v.name
    @TypeConverter fun toDrmScheme(v: String): DrmScheme = runCatching { DrmScheme.valueOf(v) }.getOrDefault(DrmScheme.NONE)
    @TypeConverter fun fromDvrStatus(v: DvrStatus): String = v.name
    @TypeConverter fun toDvrStatus(v: String): DvrStatus = runCatching { DvrStatus.valueOf(v) }.getOrDefault(DvrStatus.COMPLETED)
    @TypeConverter fun fromDownloadStatus(v: DownloadStatus): String = v.name
    @TypeConverter fun toDownloadStatus(v: String): DownloadStatus = runCatching { DownloadStatus.valueOf(v) }.getOrDefault(DownloadStatus.QUEUED)
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles ORDER BY isDefault DESC, id ASC")
    fun observeAll(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles ORDER BY isDefault DESC, id ASC")
    suspend fun getAll(): List<UserProfileEntity>

    @Query("SELECT * FROM user_profiles WHERE id = :id")
    suspend fun getById(id: Long): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: UserProfileEntity): Long

    @Update
    suspend fun update(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProfileStreamStateDao {
    @Query(
        "SELECT s.* FROM stream_items s " +
            "INNER JOIN profile_stream_state p ON s.id = p.streamId " +
            "WHERE p.profileId = :profileId AND p.isFavorite = 1 AND s.isHidden = 0 " +
            "ORDER BY s.favoriteSortOrder ASC, s.contentType ASC, s.title ASC LIMIT 200"
    )
    fun observeFavoritesForProfile(profileId: Long): Flow<List<StreamItemEntity>>

    @Query(
        "SELECT s.* FROM stream_items s " +
            "INNER JOIN profile_stream_state p ON s.id = p.streamId " +
            "WHERE p.profileId = :profileId AND p.lastWatchedAt > 0 " +
            "ORDER BY p.lastWatchedAt DESC LIMIT 30"
    )
    fun observeContinueWatchingForProfile(profileId: Long): Flow<List<StreamItemEntity>>

    @Query("SELECT streamId FROM profile_stream_state WHERE profileId = :profileId AND isFavorite = 1")
    fun observeFavoriteIds(profileId: Long): Flow<List<Long>>

    @Query("SELECT * FROM profile_stream_state WHERE profileId = :profileId AND streamId = :streamId")
    suspend fun getState(profileId: Long, streamId: Long): ProfileStreamStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ProfileStreamStateEntity)

    @Query("DELETE FROM profile_stream_state WHERE profileId = :profileId")
    suspend fun deleteForProfile(profileId: Long)
}

@Dao
interface OfflineDownloadDao {
    @Query("SELECT * FROM offline_downloads ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<OfflineDownloadEntity>>

    @Query("SELECT * FROM offline_downloads WHERE id = :id")
    suspend fun getById(id: Long): OfflineDownloadEntity?

    @Query("SELECT * FROM offline_downloads WHERE streamId = :streamId AND episodeId = :episodeId LIMIT 1")
    suspend fun findExisting(streamId: Long, episodeId: Long = 0L): OfflineDownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: OfflineDownloadEntity): Long

    @Update
    suspend fun update(entity: OfflineDownloadEntity)

    @Query("UPDATE offline_downloads SET bytesDownloaded = :bytes, totalBytes = :total, status = :status WHERE id = :id")
    suspend fun updateProgress(id: Long, bytes: Long, total: Long, status: DownloadStatus)

    @Query("DELETE FROM offline_downloads WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY id DESC")
    fun observeAll(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM providers ORDER BY id DESC")
    suspend fun getAll(): List<ProviderEntity>

    @Query("SELECT * FROM providers WHERE id = :id")
    suspend fun getById(id: Long): ProviderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(provider: ProviderEntity): Long

    @Update
    suspend fun update(provider: ProviderEntity)

    @Query("DELETE FROM providers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CategoryDao {
    @Query(
        "SELECT * FROM categories WHERE contentType = :type AND (:includeHidden = 1 OR isHidden = 0) " +
            "ORDER BY isPinned DESC, sortOrder ASC, name ASC"
    )
    fun observeByType(type: ContentType, includeHidden: Boolean = false): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY contentType ASC, isPinned DESC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE categories SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Query("UPDATE categories SET isLocked = :locked WHERE id = :id")
    suspend fun setLocked(id: Long, locked: Boolean)

    @Query("SELECT * FROM categories WHERE providerId = :providerId AND contentType = :type ORDER BY sortOrder ASC")
    suspend fun getForProviderAndType(providerId: Long, type: ContentType): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE externalId = :externalId AND contentType = :type LIMIT 1")
    suspend fun findByExternalId(externalId: String, type: ContentType): CategoryEntity?

    @Query("SELECT * FROM categories WHERE isHidden = 0 AND name LIKE '%' || :query || '%' ORDER BY isPinned DESC, name ASC LIMIT :limit")
    suspend fun searchByName(query: String, limit: Int = 40): List<CategoryEntity>

    @Query("DELETE FROM categories WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)
}

data class CategoryStreamCount(
    val categoryExternalId: String,
    val count: Int
)

@Dao
interface StreamDao {
    @Query(
        "SELECT * FROM stream_items WHERE contentType = :type AND isHidden = 0 " +
            "AND (:providerId = 0 OR providerId = :providerId) " +
            "ORDER BY CASE WHEN contentType != 'LIVE' AND (year != '' OR (rating != '' AND rating != '0' AND rating != '0.0')) THEN 0 ELSE 1 END, " +
            "providerId ASC, sortOrder ASC, id ASC LIMIT :limit"
    )
    fun observeByType(type: ContentType, providerId: Long = 0L, limit: Int = 800): Flow<List<StreamItemEntity>>

    @Query(
        "SELECT * FROM stream_items WHERE contentType = :type AND isHidden = 0 AND categoryExternalId = :categoryExtId " +
            "AND (:providerId = 0 OR providerId = :providerId) " +
            "ORDER BY providerId ASC, sortOrder ASC, id ASC LIMIT :limit"
    )
    fun observeByTypeAndCategory(type: ContentType, categoryExtId: String, providerId: Long = 0L, limit: Int = 1500): Flow<List<StreamItemEntity>>

    @Query(
        "SELECT * FROM stream_items WHERE contentType = :type AND isHidden = 0 " +
            "AND (:providerId = 0 OR providerId = :providerId) " +
            "AND (title LIKE '%' || :query || '%' OR categoryName LIKE '%' || :query || '%' OR genres LIKE '%' || :query || '%') " +
            "ORDER BY sortOrder ASC, id ASC LIMIT :limit"
    )
    fun searchByType(type: ContentType, query: String, providerId: Long = 0L, limit: Int = 300): Flow<List<StreamItemEntity>>

    @Query(
        "SELECT * FROM stream_items WHERE contentType = :type AND isHidden = 0 AND categoryExternalId = :categoryExtId " +
            "AND (:providerId = 0 OR providerId = :providerId) " +
            "AND (title LIKE '%' || :query || '%' OR genres LIKE '%' || :query || '%') " +
            "ORDER BY sortOrder ASC, id ASC LIMIT :limit"
    )
    fun searchByTypeAndCategory(type: ContentType, categoryExtId: String, query: String, providerId: Long = 0L, limit: Int = 300): Flow<List<StreamItemEntity>>

    @Query("SELECT categoryExternalId, COUNT(*) as count FROM stream_items WHERE contentType = :type GROUP BY categoryExternalId")
    fun observeCategoryCounts(type: ContentType): Flow<List<CategoryStreamCount>>

    @Query("SELECT COUNT(*) FROM stream_items WHERE contentType = :type AND categoryExternalId = :categoryExtId")
    suspend fun countInCategory(type: ContentType, categoryExtId: String): Int

    @Query("SELECT COUNT(*) FROM stream_items WHERE providerId = :providerId AND contentType = :type")
    suspend fun countByProviderAndType(providerId: Long, type: ContentType): Int

    @Query("SELECT * FROM stream_items WHERE contentType = :type AND channelNumber = :channelNumber LIMIT 1")
    suspend fun findByChannelNumber(type: ContentType, channelNumber: Int): StreamItemEntity?

    @Query("DELETE FROM stream_items WHERE providerId = :providerId AND contentType = :type AND categoryExternalId = :categoryExtId")
    suspend fun deleteForCategory(providerId: Long, type: ContentType, categoryExtId: String)

    @Query("SELECT * FROM stream_items WHERE isFavorite = 1 AND isHidden = 0 ORDER BY favoriteSortOrder ASC, contentType ASC, title ASC LIMIT 200")
    fun observeFavorites(): Flow<List<StreamItemEntity>>

    @Query("SELECT * FROM stream_items WHERE lastWatchedAt > 0 AND isHidden = 0 AND isWatched = 0 ORDER BY lastWatchedAt DESC LIMIT 30")
    fun observeContinueWatching(): Flow<List<StreamItemEntity>>

    @Query("SELECT * FROM stream_items WHERE isInWatchlist = 1 AND isHidden = 0 ORDER BY id DESC LIMIT 200")
    fun observeWatchlist(): Flow<List<StreamItemEntity>>

    @Query("SELECT * FROM stream_items WHERE isInWatchlist = 1")
    suspend fun getWatchlistItems(): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE isWatched = 1 AND contentType IN ('VOD', 'SERIES')")
    suspend fun getWatchedCinemaItems(): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE contentType = 'LIVE' AND isHidden = 0 AND drmScheme != 'NONE' ORDER BY sortOrder ASC LIMIT 100")
    fun observeDrmChannels(): Flow<List<StreamItemEntity>>

    @Query("SELECT * FROM stream_items WHERE isHidden = 1 ORDER BY title ASC LIMIT 200")
    fun observeHiddenChannels(): Flow<List<StreamItemEntity>>

    @Query(
        "SELECT * FROM stream_items WHERE isHidden = 0 " +
            "AND (title LIKE '%' || :query || '%' OR categoryName LIKE '%' || :query || '%' OR genres LIKE '%' || :query || '%') " +
            "ORDER BY CASE WHEN title LIKE :query || '%' THEN 0 ELSE 1 END, isFavorite DESC, id ASC LIMIT :limit"
    )
    fun searchForTvGlobalSync(query: String, limit: Int = 20): List<StreamItemEntity>

    @Query("SELECT DISTINCT customGroupName FROM stream_items WHERE isHidden = 0 AND customGroupName != '' ORDER BY customGroupName ASC")
    fun observeCustomGroupNames(): Flow<List<String>>

    @Query("SELECT * FROM stream_items WHERE isHidden = 0 AND customGroupName = :groupName ORDER BY favoriteSortOrder ASC, sortOrder ASC LIMIT 500")
    fun observeByCustomGroup(groupName: String): Flow<List<StreamItemEntity>>

    @Query("SELECT * FROM stream_items WHERE isHidden = 1 OR customEpgChannelId != '' OR customGroupName != '' OR favoriteSortOrder != 0")
    suspend fun getCustomizedItems(): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE id = :id")
    suspend fun getById(id: Long): StreamItemEntity?

    @Query("SELECT * FROM stream_items WHERE contentType = :type ORDER BY sortOrder ASC, id ASC LIMIT :limit")
    suspend fun getByType(type: ContentType, limit: Int = 500): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE isFavorite = 1")
    suspend fun getFavorites(): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE title = :title AND streamUrl = :streamUrl")
    suspend fun findByTitleAndUrl(title: String, streamUrl: String): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE externalId = :externalId AND contentType = :contentType")
    suspend fun findByExternalIdAndType(externalId: String, contentType: ContentType): List<StreamItemEntity>

    @Query(
        "SELECT * FROM stream_items WHERE isHidden = 0 AND " +
            "(title LIKE '%' || :query || '%' OR categoryName LIKE '%' || :query || '%' " +
            "OR genres LIKE '%' || :query || '%' OR `cast` LIKE '%' || :query || '%' OR director LIKE '%' || :query || '%') " +
            "ORDER BY contentType ASC, sortOrder ASC LIMIT :limit"
    )
    suspend fun searchAllContent(query: String, limit: Int = 250): List<StreamItemEntity>

    @Query("SELECT * FROM stream_items WHERE contentType = 'LIVE' AND epgChannelId IN (:epgIds) LIMIT 200")
    suspend fun findLiveByEpgChannelIds(epgIds: List<String>): List<StreamItemEntity>

    @Query("SELECT COUNT(*) FROM stream_items WHERE contentType = :type")
    fun observeCount(type: ContentType): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StreamItemEntity>)

    @Query("UPDATE stream_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE stream_items SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Query("UPDATE stream_items SET isHidden = 0")
    suspend fun unhideAll()

    @Query("UPDATE stream_items SET isInWatchlist = :inWatchlist WHERE id = :id")
    suspend fun setInWatchlist(id: Long, inWatchlist: Boolean)

    @Query("UPDATE stream_items SET isWatched = :watched, resumePositionMs = CASE WHEN :watched = 1 THEN 0 ELSE resumePositionMs END WHERE id = :id")
    suspend fun setWatched(id: Long, watched: Boolean)

    @Query("UPDATE stream_items SET customLogoUrl = :logoUrl WHERE id = :id")
    suspend fun setCustomLogoUrl(id: Long, logoUrl: String)

    @Query("UPDATE stream_items SET customEpgChannelId = :epgId WHERE id = :id")
    suspend fun setCustomEpgChannelId(id: Long, epgId: String)

    @Query("UPDATE stream_items SET customGroupName = :groupName WHERE id = :id")
    suspend fun setCustomGroupName(id: Long, groupName: String)

    @Query("UPDATE stream_items SET favoriteSortOrder = :sortOrder WHERE id = :id")
    suspend fun setFavoriteSortOrder(id: Long, sortOrder: Int)

    @Query(
        "UPDATE stream_items SET logoUrl = :logoUrl, backdropUrl = :backdropUrl, plot = :plot, " +
            "rating = :rating, year = :year, genres = :genres, director = :director, `cast` = :cast, trailerUrl = :trailerUrl " +
            "WHERE id = :id"
    )
    suspend fun updateMetadata(
        id: Long,
        logoUrl: String,
        backdropUrl: String,
        plot: String,
        rating: String,
        year: String,
        genres: String,
        director: String,
        cast: String,
        trailerUrl: String
    )

    @Query("SELECT * FROM stream_items WHERE providerId = :providerId AND contentType = :type")
    suspend fun getByProviderAndType(providerId: Long, type: ContentType): List<StreamItemEntity>

    @Query(
        "UPDATE stream_items SET streamUrl = :streamUrl, httpHeadersJson = :httpHeadersJson, " +
            "drmLicenseUri = :drmLicenseUri, drmHeadersJson = :drmHeadersJson, drmClearKeyJson = :drmClearKeyJson " +
            "WHERE id = :id"
    )
    suspend fun updateStreamCredentials(
        id: Long,
        streamUrl: String,
        httpHeadersJson: String,
        drmLicenseUri: String,
        drmHeadersJson: String,
        drmClearKeyJson: String
    )

    @Query("UPDATE stream_items SET lastWatchedAt = :timestamp, resumePositionMs = :positionMs, durationMs = :durationMs WHERE id = :id")
    suspend fun updateWatchProgress(id: Long, timestamp: Long, positionMs: Long, durationMs: Long)

    @Query("DELETE FROM stream_items WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)

    @Transaction
    suspend fun insertChunked(items: List<StreamItemEntity>, chunkSize: Int = 1000) {
        items.chunked(chunkSize).forEach { insertAll(it) }
    }
}

@Dao
interface EpisodeDao {
    @Query("SELECT * FROM episodes WHERE providerId = :providerId AND seriesExternalId = :seriesExternalId ORDER BY seasonNumber ASC, episodeNumber ASC")
    fun observeForSeries(providerId: Long, seriesExternalId: String): Flow<List<EpisodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(episodes: List<EpisodeEntity>)

    @Query("UPDATE episodes SET resumePositionMs = :positionMs, isCompleted = :completed WHERE id = :id")
    suspend fun updateProgress(id: Long, positionMs: Long, completed: Boolean)

    @Query("UPDATE episodes SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM episodes WHERE providerId = :providerId AND seriesExternalId = :seriesExternalId")
    suspend fun deleteForSeries(providerId: Long, seriesExternalId: String)

    @Query("DELETE FROM episodes WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)
}

@Dao
interface EpgDao {
    @Query("SELECT * FROM epg_programs WHERE startTimeMs <= :windowEndMs AND endTimeMs >= :windowStartMs ORDER BY epgChannelId ASC, startTimeMs ASC LIMIT 12000")
    fun observeWindow(windowStartMs: Long, windowEndMs: Long): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM epg_programs WHERE epgChannelId = :epgChannelId ORDER BY startTimeMs ASC")
    fun observeForChannel(epgChannelId: String): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM epg_programs WHERE hasArchive = 1 AND endTimeMs <= :nowMs ORDER BY startTimeMs DESC LIMIT 120")
    fun observeCatchUpPrograms(nowMs: Long): Flow<List<EpgProgramEntity>>

    @Query(
        "SELECT * FROM epg_programs WHERE endTimeMs >= :nowMs " +
            "AND (title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%') " +
            "ORDER BY startTimeMs ASC LIMIT :limit"
    )
    suspend fun searchPrograms(query: String, nowMs: Long, limit: Int = 120): List<EpgProgramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)

    @Query("DELETE FROM epg_programs")
    suspend fun clearAll()

    @Transaction
    suspend fun insertChunked(programs: List<EpgProgramEntity>, chunkSize: Int = 2000) {
        programs.chunked(chunkSize).forEach { insertAll(it) }
    }
}

@Dao
interface EpgAliasDao {
    @Query("SELECT * FROM epg_channel_aliases")
    fun observeAll(): Flow<List<EpgChannelAliasEntity>>

    @Query("SELECT * FROM epg_channel_aliases")
    suspend fun getAll(): List<EpgChannelAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(aliases: List<EpgChannelAliasEntity>)

    @Query("DELETE FROM epg_channel_aliases WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)

    @Query("DELETE FROM epg_channel_aliases")
    suspend fun clearAll()

    @Transaction
    suspend fun insertChunked(aliases: List<EpgChannelAliasEntity>, chunkSize: Int = 2000) {
        aliases.chunked(chunkSize).forEach { insertAll(it) }
    }
}

@Dao
interface DvrDao {
    @Query("SELECT * FROM dvr_recordings ORDER BY startedAtMs DESC")
    fun observeAll(): Flow<List<DvrRecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: DvrRecordingEntity): Long

    @Update
    suspend fun update(recording: DvrRecordingEntity)

    @Query("DELETE FROM dvr_recordings WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScheduledDvrDao {
    @Query("SELECT * FROM scheduled_dvr ORDER BY startTimeMs ASC")
    fun observeAll(): Flow<List<ScheduledDvrEntity>>

    @Query("SELECT * FROM scheduled_dvr WHERE id = :id")
    suspend fun getById(id: Long): ScheduledDvrEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScheduledDvrEntity): Long

    @Query("UPDATE scheduled_dvr SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: DvrStatus)

    @Query("DELETE FROM scheduled_dvr WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProgramReminderDao {
    @Query("SELECT * FROM program_reminders WHERE isTriggered = 0 AND endTimeMs >= :nowMs ORDER BY startTimeMs ASC")
    fun observeUpcoming(nowMs: Long = System.currentTimeMillis()): Flow<List<ProgramReminderEntity>>

    @Query("SELECT * FROM program_reminders WHERE isTriggered = 0 AND startTimeMs <= :horizonMs AND endTimeMs >= :nowMs ORDER BY startTimeMs ASC")
    suspend fun getDueReminders(horizonMs: Long, nowMs: Long = System.currentTimeMillis()): List<ProgramReminderEntity>

    @Query("SELECT * FROM program_reminders ORDER BY startTimeMs ASC")
    suspend fun getAll(): List<ProgramReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ProgramReminderEntity): Long

    @Query("UPDATE program_reminders SET isTriggered = 1 WHERE id = :id")
    suspend fun markTriggered(id: Long)

    @Query("DELETE FROM program_reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface EpgSourceDao {
    @Query("SELECT * FROM epg_sources ORDER BY priority ASC, id ASC")
    fun observeAll(): Flow<List<EpgSourceEntity>>

    @Query("SELECT * FROM epg_sources ORDER BY priority ASC, id ASC")
    suspend fun getAll(): List<EpgSourceEntity>

    @Query("SELECT * FROM epg_sources WHERE isEnabled = 1 ORDER BY priority ASC, id ASC")
    suspend fun getEnabled(): List<EpgSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(source: EpgSourceEntity): Long

    @Update
    suspend fun update(source: EpgSourceEntity)

    @Query("UPDATE epg_sources SET programCount = :count, lastSyncedAt = :syncedAt, lastStatus = :status WHERE id = :id")
    suspend fun updateSyncResult(id: Long, count: Int, syncedAt: Long, status: String)

    @Query("DELETE FROM epg_sources WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        UserProfileEntity::class,
        ProfileStreamStateEntity::class,
        OfflineDownloadEntity::class,
        ProviderEntity::class,
        CategoryEntity::class,
        StreamItemEntity::class,
        EpisodeEntity::class,
        EpgProgramEntity::class,
        EpgChannelAliasEntity::class,
        DvrRecordingEntity::class,
        ScheduledDvrEntity::class,
        ProgramReminderEntity::class,
        EpgSourceEntity::class
    ],
    version = 11,
    exportSchema = false
)
@TypeConverters(VortixTypeConverters::class)
abstract class VortixDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun profileStreamStateDao(): ProfileStreamStateDao
    abstract fun offlineDownloadDao(): OfflineDownloadDao
    abstract fun providerDao(): ProviderDao
    abstract fun categoryDao(): CategoryDao
    abstract fun streamDao(): StreamDao
    abstract fun episodeDao(): EpisodeDao
    abstract fun epgDao(): EpgDao
    abstract fun epgAliasDao(): EpgAliasDao
    abstract fun dvrDao(): DvrDao
    abstract fun scheduledDvrDao(): ScheduledDvrDao
    abstract fun programReminderDao(): ProgramReminderDao
    abstract fun epgSourceDao(): EpgSourceDao

    companion object {
        @Volatile
        private var INSTANCE: VortixDatabase? = null

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE providers ADD COLUMN customUserAgent TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `epg_channel_aliases` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`providerId` INTEGER NOT NULL, " +
                        "`aliasKey` TEXT NOT NULL, " +
                        "`epgChannelId` TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_epg_channel_aliases_aliasKey` ON `epg_channel_aliases` (`aliasKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_epg_channel_aliases_providerId` ON `epg_channel_aliases` (`providerId`)")
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stream_items ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stream_items ADD COLUMN customEpgChannelId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stream_items ADD COLUMN favoriteSortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stream_items ADD COLUMN customGroupName TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `scheduled_dvr` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`channelId` INTEGER NOT NULL, " +
                        "`channelTitle` TEXT NOT NULL, " +
                        "`programTitle` TEXT NOT NULL, " +
                        "`startTimeMs` INTEGER NOT NULL, " +
                        "`endTimeMs` INTEGER NOT NULL, " +
                        "`workRequestId` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL)"
                )
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stream_items ADD COLUMN isInWatchlist INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stream_items ADD COLUMN isWatched INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stream_items ADD COLUMN customLogoUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stream_items ADD COLUMN traktId TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_categories_contentType_isHidden_isPinned_sortOrder` " +
                        "ON `categories` (`contentType`, `isHidden`, `isPinned`, `sortOrder`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_isInWatchlist` " +
                        "ON `stream_items` (`isInWatchlist`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_isWatched` " +
                        "ON `stream_items` (`isWatched`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_isHidden` " +
                        "ON `stream_items` (`isHidden`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_customGroupName` " +
                        "ON `stream_items` (`customGroupName`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_isFavorite_isHidden` " +
                        "ON `stream_items` (`isFavorite`, `isHidden`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_isHidden_isWatched_lastWatchedAt` " +
                        "ON `stream_items` (`isHidden`, `isWatched`, `lastWatchedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_contentType_channelNumber` " +
                        "ON `stream_items` (`contentType`, `channelNumber`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_contentType_isHidden_providerId_sortOrder` " +
                        "ON `stream_items` (`contentType`, `isHidden`, `providerId`, `sortOrder`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_stream_items_contentType_isHidden_categoryExternalId_sortOrder` " +
                        "ON `stream_items` (`contentType`, `isHidden`, `categoryExternalId`, `sortOrder`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_epg_programs_providerId` " +
                        "ON `epg_programs` (`providerId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_epg_programs_startTimeMs_endTimeMs` " +
                        "ON `epg_programs` (`startTimeMs`, `endTimeMs`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_epg_programs_hasArchive_endTimeMs` " +
                        "ON `epg_programs` (`hasArchive`, `endTimeMs`)"
                )
            }
        }

        val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `program_reminders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`channelId` INTEGER NOT NULL, " +
                        "`channelTitle` TEXT NOT NULL, " +
                        "`programTitle` TEXT NOT NULL, " +
                        "`startTimeMs` INTEGER NOT NULL, " +
                        "`endTimeMs` INTEGER NOT NULL, " +
                        "`isTriggered` INTEGER NOT NULL, " +
                        "`createdAtMs` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_program_reminders_startTimeMs` " +
                        "ON `program_reminders` (`startTimeMs`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `epg_sources` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`url` TEXT NOT NULL, " +
                        "`priority` INTEGER NOT NULL, " +
                        "`isEnabled` INTEGER NOT NULL, " +
                        "`programCount` INTEGER NOT NULL, " +
                        "`lastSyncedAt` INTEGER NOT NULL, " +
                        "`lastStatus` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `idx_epg_sources_priority` " +
                        "ON `epg_sources` (`priority`)"
                )
            }
        }

        fun getInstance(context: Context): VortixDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VortixDatabase::class.java,
                    "vortix_tv.db"
                ).setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3, 4, 5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
