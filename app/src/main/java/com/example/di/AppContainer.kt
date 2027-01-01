package com.example.di

import android.content.Context
import com.example.data.backup.BackupManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.VortixDatabase
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.CloudSyncClient
import com.example.data.remote.NasShareClient
import com.example.data.remote.OnlineSubtitleClient
import com.example.data.remote.TmdbMetadataClient
import com.example.data.remote.TraktSyncClient
import com.example.data.repository.VortixRepository
import com.example.player.DvrRecorderManager
import com.example.player.OfflineDownloadManager
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    // Dedicated high-timeout client for streaming massive 20MB–100MB Xtream / Stalker / XMLTV catalogs
    val syncOkHttpClient: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(180, TimeUnit.SECONDS)
        .build()

    val database: VortixDatabase = VortixDatabase.getInstance(appContext)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(appContext)
    val repository: VortixRepository = VortixRepository(appContext, database, okHttpClient, syncOkHttpClient)
    val dvrRecorderManager: DvrRecorderManager = DvrRecorderManager(appContext, okHttpClient, database.dvrDao())
    val offlineDownloadManager: OfflineDownloadManager = OfflineDownloadManager(appContext, okHttpClient, database.offlineDownloadDao())
    val backupManager: BackupManager = BackupManager(appContext, database, preferencesRepository)
    val appUpdateManager: AppUpdateManager = AppUpdateManager(appContext, syncOkHttpClient)
    val onlineSubtitleClient: OnlineSubtitleClient = OnlineSubtitleClient(appContext, okHttpClient)
    val tmdbMetadataClient: TmdbMetadataClient = TmdbMetadataClient(okHttpClient)
    val traktSyncClient: TraktSyncClient = TraktSyncClient(okHttpClient)
    val cloudSyncClient: CloudSyncClient = CloudSyncClient(syncOkHttpClient)
    val nasShareClient: NasShareClient = NasShareClient(syncOkHttpClient)
}
