package com.dreamingspanish.tv.api

/**
 * Dreaming Spanish backend & CDN endpoints extracted from the official mobile client.
 */
object DreamingSpanishEndpoints {
    const val PUBLIC_BASE_URL = "https://app.dreaming.com"
    const val API_BASE_URL = "$PUBLIC_BASE_URL/api"
    const val STATIC_VIDEOS_BASE_URL = "$PUBLIC_BASE_URL/videos/prod"
    const val REMOTE_ASSETS_BASE_URL = "https://d36f3pr6g3yfev.cloudfront.net"
    const val DEFAULT_LANGUAGE = "es"
    const val USER_AGENT = "DreamingSpanishTV/1.0 (AndroidTV)"

    fun staticCatalogUrl(language: String = DEFAULT_LANGUAGE): String =
        "$STATIC_VIDEOS_BASE_URL/$language.json"

    fun videoThumbnailUrl(videoId: String): String =
        "$REMOTE_ASSETS_BASE_URL/$videoId.jpg"

    fun seriesHorizontalBannerUrl(seriesId: String): String =
        "$REMOTE_ASSETS_BASE_URL/series-$seriesId-horizontal.jpg"

    fun seriesVerticalPosterUrl(seriesId: String): String =
        "$REMOTE_ASSETS_BASE_URL/series-$seriesId-vertical.jpg"

    fun hlsPlaylistUrl(bunnyBaseUrl: String): String {
        val trimmed = bunnyBaseUrl.trimEnd('/')
        return if (trimmed.endsWith(".m3u8")) trimmed else "$trimmed/playlist.m3u8"
    }

    fun subtitlesWebVttUrl(bunnyBaseUrl: String): String {
        val trimmed = bunnyBaseUrl.trimEnd('/')
        return "$trimmed/subtitles.webvtt"
    }
}
