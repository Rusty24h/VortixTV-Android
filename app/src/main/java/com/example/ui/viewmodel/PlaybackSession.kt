package com.example.ui.viewmodel

import android.net.Uri
import com.example.data.model.ContentType
import com.example.data.model.EpisodeEntity
import com.example.data.model.ExternalPlayerMode
import com.example.data.model.StreamItemEntity

data class PlaybackSession(
    val stream: StreamItemEntity,
    val resolvedUrl: String,
    val channelList: List<StreamItemEntity> = emptyList(),
    val subtitleTitle: String = "",
    val isCatchUp: Boolean = false,
    val startPositionMs: Long = 0L,
    val nextEpisode: EpisodeEntity? = null,
    val activeEpisode: EpisodeEntity? = null,
    val episodeList: List<EpisodeEntity> = emptyList(),
    val nextStream: StreamItemEntity? = null,
    val isLocalRecording: Boolean = false,
    val localSubtitleUri: Uri? = null,
    val localSubtitleLabel: String = "",
    val requestedAtMs: Long = 0L,
    val channelChange: Boolean = false
)

internal fun shouldUseExternalPlayer(contentType: ContentType, mode: ExternalPlayerMode): Boolean {
    return when (mode) {
        ExternalPlayerMode.OFF -> false
        ExternalPlayerMode.ALWAYS -> true
        ExternalPlayerMode.VOD_ONLY -> contentType == ContentType.VOD || contentType == ContentType.SERIES
        ExternalPlayerMode.LIVE_ONLY -> contentType == ContentType.LIVE
    }
}
