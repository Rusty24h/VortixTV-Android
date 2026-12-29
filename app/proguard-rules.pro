# VortixTV Android TV — R8 / ProGuard Production Rules

# Preserve readable stack traces for diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Media3 ExoPlayer & FFmpeg software audio decoder (loaded via reflection by DefaultRenderersFactory)
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class androidx.media3.exoplayer.audio.** { *; }
-keep class androidx.media3.exoplayer.video.** { *; }
-keep class androidx.media3.exoplayer.hls.** { *; }
-keep class androidx.media3.exoplayer.dash.** { *; }
-keep class androidx.media3.exoplayer.smoothstreaming.** { *; }
-keep class androidx.media3.exoplayer.rtsp.** { *; }
-keep class androidx.media3.exoplayer.drm.** { *; }
-keep class androidx.media3.datasource.okhttp.** { *; }
-keepclassmembers class * implements androidx.media3.exoplayer.Renderer {
    public <init>(...);
}
-keepclassmembers class * extends androidx.media3.exoplayer.BaseRenderer {
    public <init>(...);
}

# Room Database, DAOs, TypeConverters & Models
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *

# WorkManager Workers & Android Manifest Receivers
-keep class com.example.data.sync.** { *; }
-keep class com.example.data.tv.** { *; }
-keep class com.example.data.remote.Trakt** { *; }
-keep class com.example.data.remote.CloudSyncClient { *; }
-keep class com.example.data.remote.ChannelLogoResolver { *; }
-keep class com.example.player.ChapterSkipDetector { *; }
-keep class com.example.VortixBootReceiver { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.tvprovider.** { *; }

# OkHttp / Okio / Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
-dontwarn javax.annotation.**
-dontwarn java.lang.invoke.**

# Moshi / JSON reflection safety
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}

# ZXing QR Code encoder
-keep class com.google.zxing.** { *; }
