package com.dreamingspanish.tv.api.model

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistResponse(
    val playlist: List<PlaylistItemDto> = emptyList(),
    val videos: List<String> = emptyList(),
    val series: List<String> = emptyList()
)

@Serializable
data class PlaylistItemDto(
    val videoId: String? = null,
    val seriesId: String? = null,
    val addedDate: String? = null
)

@Serializable
data class UpdatePlaylistRequest(
    val videoId: String? = null,
    val seriesId: String? = null,
    val addedDate: String? = null,
    val idempotencyKey: String,
    val action: String? = null
)

@Serializable
data class HistoryResponse(
    val history: List<HistoryEntryDto> = emptyList()
)

@Serializable
data class HistoryEntryDto(
    val videoId: String,
    val lastWatched: String? = null,
    val watchPosition: Double = 0.0,
    val watchTime: Double = 0.0,
    val watched: Boolean = false
)

@Serializable
data class WatchedVideosResponse(
    val watchedVideos: List<WatchedVideoDto> = emptyList()
)

@Serializable
data class WatchedVideoDto(
    val videoId: String,
    val watchPosition: Double = 0.0,
    val watchTime: Double = 0.0,
    val lastWatched: String? = null,
    val watched: Boolean = false,
    val markedAsWatched: Boolean = false
)

@Serializable
data class UpsertWatchedVideoRequest(
    val videoId: String,
    val watchPosition: Long,
    val watchTime: Long,
    val lastWatched: String,
    val watched: Boolean,
    val markedAsWatched: Boolean = false,
    val today: String,
    val idempotencyKey: String,
    val type: String = "video",
    val player: String = "androidtv",
    val watchedInBackground: Boolean = false,
    val watchedOffline: Boolean = false
)

@Serializable
data class DeleteWatchedVideoRequest(
    val videoId: String,
    val idempotencyKey: String
)

@Serializable
data class DayWatchedTimeResponse(
    val dayWatchedTime: DayWatchedTimeDto? = null
)

@Serializable
data class DayWatchedTimeDto(
    val date: String = "",
    val timeSeconds: Double = 0.0,
    val goalSeconds: Double? = null
)

@Serializable
data class DailyWatchedTimesResponse(
    val dayWatchedTimes: List<DayWatchedTimeDto> = emptyList()
)

@Serializable
data class SetDailyGoalRequest(
    val dailyGoalSeconds: Long,
    val language: String = "es"
)

@Serializable
data class SaveRatingRequest(
    val videoId: String,
    val rating: String
)
