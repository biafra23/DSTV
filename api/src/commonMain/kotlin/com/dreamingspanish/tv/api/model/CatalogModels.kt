package com.dreamingspanish.tv.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class CatalogResponse(
    val videos: List<VideoDto> = emptyList(),
    val guides: List<GuideDto> = emptyList(),
    val nextPublicationTime: String? = null
)

@Serializable
data class VideosResponse(
    val videos: List<VideoDto> = emptyList()
)

@Serializable
data class VideoDto(
    @SerialName("_id")
    val id: String,
    val title: String = "",
    val description: String? = null,
    val level: String = "beginner",
    val duration: Double = 0.0,
    val publishedAt: String? = null,
    val guides: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    @SerialName("private")
    val isPrivate: Boolean = false,
    val endCutout: Double = 0.0,
    val difficultyScore: Double? = null,
    val soundQuality: String? = null,
    val seriesId: String? = null,
    val episodeNumber: Int? = null,
    val language: String = "es"
)

@Serializable
data class GuideDto(
    val name: String,
    val country: String? = null,
    val isMainTeacher: Boolean = false,
    val language: String = "es"
)

@Serializable
data class VideoDetailResponse(
    val video: VideoDetailDto
)

@Serializable
data class VideoDetailDto(
    @SerialName("_id")
    val id: String,
    val title: String = "",
    val description: String? = null,
    val level: String = "beginner",
    val duration: Double = 0.0,
    val publishedAt: String? = null,
    val guides: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    @SerialName("private")
    val isPrivate: Boolean = false,
    val endCutout: Double = 0.0,
    val difficultyScore: Double? = null,
    val soundQuality: String? = null,
    val seriesId: String? = null,
    val episodeNumber: Int? = null,
    val language: String = "es",
    val sources: VideoSourcesDto? = null,
    val subtitles: JsonElement? = null
)

@Serializable
data class VideoSourcesDto(
    val bunny: String? = null,
    val cloudflare: String? = null,
    val youtube: String? = null,
    val youtubeId: String? = null,
    val url: String? = null
)

@Serializable
data class SeriesListResponse(
    val series: List<SeriesDto> = emptyList()
)

@Serializable
data class SeriesDto(
    @SerialName("_id")
    val id: String,
    val title: String = "",
    val description: String? = null,
    val level: String? = null,
    val language: String = "es",
    val episodes: List<String> = emptyList(),
    val numberOfEpisodes: Int? = null,
    val totalDuration: Double? = null,
    @SerialName("private")
    val isPrivate: Boolean = false,
    val publishedAt: String? = null,
    val category: String? = null,
    val isFeatured: Boolean = false
)

@Serializable
data class LanguagesResponse(
    val languages: List<LanguageDto> = emptyList()
)

@Serializable
data class LanguageDto(
    val code: String,
    val name: String,
    val flags: LanguageFlagsDto? = null,
    val levelEvaluation: JsonElement? = null
)

@Serializable
data class LanguageFlagsDto(
    val enableSeries: Boolean = true,
    val enableCourse: Boolean = false
)

data class CatalogFetchResult(
    val catalog: CatalogResponse?,
    val lastModified: String?,
    val notModified: Boolean = false
)
