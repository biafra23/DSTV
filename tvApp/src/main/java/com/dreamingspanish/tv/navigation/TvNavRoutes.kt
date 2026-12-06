package com.dreamingspanish.tv.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data object SearchRoute : NavKey

@Serializable
data object SeriesRoute : NavKey

@Serializable
data object MyListRoute : NavKey

@Serializable
data object HistoryRoute : NavKey

@Serializable
data object QueueRoute : NavKey

@Serializable
data object ProgressRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data class SeriesDetailRoute(val seriesId: String) : NavKey

@Serializable
data class VideoDetailRoute(val videoId: String) : NavKey

@Serializable
data class PlayerRoute(
    val videoId: String,
    val videoUrl: String,
    val title: String = "",
    val guides: String = "",
    val level: String = "",
    val durationSeconds: Long = 0L,
    val endCutoutSeconds: Int = 0
) : NavKey
