package com.dreamingspanish.tv.data.mapper

import com.dreamingspanish.tv.api.DreamingSpanishEndpoints
import com.dreamingspanish.tv.api.model.GuideDto
import com.dreamingspanish.tv.api.model.LanguageDto
import com.dreamingspanish.tv.api.model.SeriesDto
import com.dreamingspanish.tv.api.model.UserDto
import com.dreamingspanish.tv.api.model.VideoDetailDto
import com.dreamingspanish.tv.api.model.VideoDto
import com.dreamingspanish.tv.data.db.QueueItemEntity
import com.dreamingspanish.tv.data.db.WatchProgressEntity
import com.dreamingspanish.tv.domain.model.Guide
import com.dreamingspanish.tv.domain.model.LanguageOption
import com.dreamingspanish.tv.domain.model.QueueEntry
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.UserAccount
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoDetail
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.model.WatchedProgress

fun VideoDto.toDomain(): Video = Video(
    id = id,
    title = title,
    description = description,
    level = VideoLevel.fromApi(level),
    durationSeconds = duration.toLong(),
    publishedAt = publishedAt,
    guides = guides,
    tags = tags,
    isPremium = isPrivate,
    endCutoutSeconds = endCutout.toInt(),
    difficultyScore = difficultyScore?.toInt(),
    soundQuality = soundQuality,
    seriesId = seriesId,
    language = language,
    thumbnailUrl = DreamingSpanishEndpoints.videoThumbnailUrl(id)
)

fun VideoDetailDto.toDomain(): VideoDetail {
    val bunny = sources?.bunny?.takeIf { it.isNotBlank() }
    val cloudflare = sources?.cloudflare?.takeIf { it.isNotBlank() }
    val hlsUrl = when {
        bunny != null -> DreamingSpanishEndpoints.hlsPlaylistUrl(bunny)
        cloudflare != null -> "${cloudflare.trimEnd('/')}/manifest/video.m3u8"
        !sources?.url.isNullOrBlank() -> sources?.url
        else -> null
    }
    val subtitlesUrl = bunny?.let { DreamingSpanishEndpoints.subtitlesWebVttUrl(it) }
    val video = Video(
        id = id,
        title = title,
        description = description,
        level = VideoLevel.fromApi(level),
        durationSeconds = duration.toLong(),
        publishedAt = publishedAt,
        guides = guides,
        tags = tags,
        isPremium = isPrivate,
        endCutoutSeconds = endCutout.toInt(),
        difficultyScore = difficultyScore?.toInt(),
        soundQuality = soundQuality,
        seriesId = seriesId,
        language = language,
        thumbnailUrl = DreamingSpanishEndpoints.videoThumbnailUrl(id)
    )
    return VideoDetail(
        video = video,
        hlsUrl = hlsUrl,
        subtitlesUrl = subtitlesUrl,
        youtubeId = sources?.youtube ?: sources?.youtubeId
    )
}

fun GuideDto.toDomain(): Guide = Guide(
    name = name,
    country = country,
    isMainTeacher = isMainTeacher,
    language = language
)

fun SeriesDto.toDomain(): Series = Series(
    id = id,
    title = title,
    description = description,
    level = level?.let { VideoLevel.fromApi(it) },
    language = language,
    episodeIds = episodes,
    episodeCount = numberOfEpisodes ?: episodes.size,
    totalDurationSeconds = totalDuration?.toLong() ?: 0L,
    isPremium = isPrivate,
    horizontalBannerUrl = DreamingSpanishEndpoints.seriesHorizontalBannerUrl(id),
    verticalPosterUrl = DreamingSpanishEndpoints.seriesVerticalPosterUrl(id)
)

fun LanguageDto.toDomain(): LanguageOption = LanguageOption(
    code = code,
    name = name,
    enableSeries = flags?.enableSeries ?: true
)

fun UserDto.toDomain(activeLanguage: String): UserAccount = UserAccount(
    id = resolvedId,
    email = email,
    name = name,
    username = username,
    pictureUrl = pictureUrl,
    isPremium = hasActivePremium,
    watchTimeSeconds = (cumulativeWatchTimes?.get(activeLanguage)
        ?: watchTimes?.get(activeLanguage)
        ?: watchTime).toLong(),
    externalTimeSeconds = (externalTimeSummary?.get(activeLanguage)?.timeSeconds
        ?: externalTimeSeconds).toLong(),
    dailyGoalSeconds = (dailyGoals?.get(activeLanguage) ?: dailyGoalSeconds).toLong(),
    activeLanguage = activeLanguage
)

fun WatchProgressEntity.toDomain(): WatchedProgress = WatchedProgress(
    videoId = videoId,
    positionSeconds = positionSeconds,
    durationSeconds = durationSeconds,
    isWatched = isWatched,
    lastWatchedMillis = lastWatchedMillis,
    title = title,
    thumbnailUrl = thumbnailUrl,
    guides = guides,
    level = VideoLevel.fromApi(level)
)

fun QueueItemEntity.toDomain(): QueueEntry = QueueEntry(
    videoId = videoId,
    title = title,
    thumbnailUrl = thumbnailUrl,
    guides = guides,
    level = VideoLevel.fromApi(level),
    durationSeconds = durationSeconds,
    isPremium = isPremium,
    position = position
)
