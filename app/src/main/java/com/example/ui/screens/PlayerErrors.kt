package com.example.ui.screens

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import com.example.i18n.VortixI18n

@OptIn(UnstableApi::class)
internal fun extractHttpStatusCode(error: PlaybackException): Int {
    var cause: Throwable? = error.cause
    while (cause != null) {
        if (cause is HttpDataSource.InvalidResponseCodeException) {
            return cause.responseCode
        }
        cause = cause.cause
    }
    return -1
}

@OptIn(UnstableApi::class)
internal fun formatPlaybackError(error: PlaybackException): Pair<String, String> {
    val httpCode = extractHttpStatusCode(error)
    return when {
        httpCode == 450 || httpCode == 451 ->
            "Geo-Blocked / Region Restricted (HTTP $httpCode)" to
                "This stream CDN restricts playback to a specific country/region or blocks VPN/datacenter IPs (HTTP $httpCode). Connect from an allowed region/ISP, or try another link."
        httpCode == 458 ->
            VortixI18n.t("and_err_458_title") to VortixI18n.t("and_err_458_msg")
        httpCode == 401 || httpCode == 403 ->
            VortixI18n.t("and_err_auth_title", "code" to httpCode) to VortixI18n.t("and_err_auth_msg")
        httpCode == 404 || httpCode == 410 ->
            VortixI18n.t("and_err_offline_title", "code" to httpCode) to VortixI18n.t("and_err_offline_msg")
        httpCode >= 500 ->
            VortixI18n.t("and_err_server_title", "code" to httpCode) to VortixI18n.t("and_err_server_msg", "code" to httpCode)
        error.errorCode in PlaybackException.ERROR_CODE_DRM_UNSPECIFIED..PlaybackException.ERROR_CODE_DRM_LICENSE_EXPIRED -> {
            val fallback = "${VortixI18n.t("and_check_drm")} (${VortixI18n.t("settings_title")} → ${VortixI18n.t("settings_cat_playback")})"
            VortixI18n.t("and_err_drm_title") to
                "${error.errorCodeName}: ${error.cause?.localizedMessage ?: error.localizedMessage ?: fallback}"
        }
        else ->
            VortixI18n.t("and_err_interrupted_title") to
                "${error.errorCodeName}: ${error.cause?.localizedMessage ?: error.localizedMessage ?: VortixI18n.t("and_mv_stream_failed")}"
    }
}
