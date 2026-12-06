package com.dreamingspanish.tv.data.repository

import com.dreamingspanish.tv.api.DreamingSpanishUserActivityApi
import com.dreamingspanish.tv.api.model.DeleteWatchedVideoRequest
import com.dreamingspanish.tv.api.model.UpsertWatchedVideoRequest
import com.dreamingspanish.tv.data.db.WatchProgressDao
import com.dreamingspanish.tv.data.db.WatchProgressEntity
import com.dreamingspanish.tv.data.mapper.toDomain
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.WatchedProgress
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class WatchHistoryRepositoryImpl(
    private val watchProgressDao: WatchProgressDao,
    private val activityApi: DreamingSpanishUserActivityApi,
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository
) : WatchHistoryRepository {

    override val history: Flow<List<WatchedProgress>> = watchProgressDao.getAll().map { rows ->
        rows.map { it.toDomain() }
    }

    override val watchedVideoIds: Flow<Set<String>> = watchProgressDao.getAll().map { rows ->
        rows.filter { it.isWatched }.map { it.videoId }.toSet()
    }

    override fun observeProgress(videoId: String): Flow<WatchedProgress?> =
        watchProgressDao.observeByVideoId(videoId).map { it?.toDomain() }

    override suspend fun syncFromRemote() {
        if (!authRepository.session.value.isSignedIn) return
        runCatching {
            val catalogById = catalogRepository.videos.value.associateBy { it.id }
            val watchedResponse = activityApi.getWatchedVideos()
            val now = Clock.System.now().toEpochMilliseconds()
            val entities = watchedResponse.watchedVideos.mapIndexed { idx, item ->
                val video = catalogById[item.videoId]
                val existing = watchProgressDao.getByVideoId(item.videoId)
                WatchProgressEntity(
                    videoId = item.videoId,
                    positionSeconds = item.watchPosition.toLong().coerceAtLeast(existing?.positionSeconds ?: 0L),
                    durationSeconds = video?.durationSeconds ?: existing?.durationSeconds ?: 0L,
                    isWatched = item.watched || item.markedAsWatched,
                    lastWatchedMillis = existing?.lastWatchedMillis ?: (now - idx * 1000L),
                    title = video?.title ?: existing?.title ?: "",
                    thumbnailUrl = video?.thumbnailUrl ?: existing?.thumbnailUrl ?: "",
                    guides = video?.guides?.joinToString(", ") ?: existing?.guides ?: "",
                    level = video?.level?.apiValue ?: existing?.level ?: "beginner"
                )
            }
            if (entities.isNotEmpty()) {
                watchProgressDao.upsertAll(entities)
            }
        }
    }

    override suspend fun recordProgress(
        video: Video,
        positionSeconds: Long,
        durationSeconds: Long,
        watchedDeltaSeconds: Long,
        markCompleted: Boolean
    ) {
        val effectiveDuration = if (durationSeconds > 0) durationSeconds else video.durationSeconds
        val effectiveEnd = (effectiveDuration - video.endCutoutSeconds).coerceAtLeast(1L)
        val completed = markCompleted || (effectiveDuration > 0 && positionSeconds >= effectiveEnd - 15L)
        val nowInstant = Clock.System.now()
        val nowMillis = nowInstant.toEpochMilliseconds()

        watchProgressDao.upsert(
            WatchProgressEntity(
                videoId = video.id,
                positionSeconds = positionSeconds.coerceAtLeast(0L),
                durationSeconds = effectiveDuration,
                isWatched = completed,
                lastWatchedMillis = nowMillis,
                title = video.title,
                thumbnailUrl = video.thumbnailUrl,
                guides = video.guides.joinToString(", "),
                level = video.level.apiValue
            )
        )

        if (authRepository.session.value.isSignedIn && watchedDeltaSeconds > 0L) {
            val today = todayIsoDate()
            val request = UpsertWatchedVideoRequest(
                videoId = video.id,
                watchPosition = positionSeconds.coerceAtLeast(0L),
                watchTime = watchedDeltaSeconds,
                lastWatched = nowInstant.toString(),
                watched = completed,
                markedAsWatched = false,
                today = today,
                idempotencyKey = "prog-${video.id}-$nowMillis"
            )
            runCatching {
                activityApi.updateWatchedVideo(
                    request = request,
                    language = authRepository.activeLanguage.value
                )
            }
        }
    }

    override suspend fun markWatched(video: Video, countWatchTime: Boolean) {
        val nowInstant = Clock.System.now()
        val nowMillis = nowInstant.toEpochMilliseconds()
        watchProgressDao.upsert(
            WatchProgressEntity(
                videoId = video.id,
                positionSeconds = video.durationSeconds,
                durationSeconds = video.durationSeconds,
                isWatched = true,
                lastWatchedMillis = nowMillis,
                title = video.title,
                thumbnailUrl = video.thumbnailUrl,
                guides = video.guides.joinToString(", "),
                level = video.level.apiValue
            )
        )
        if (authRepository.session.value.isSignedIn) {
            val watchTimeSeconds = if (countWatchTime) {
                (video.durationSeconds - video.endCutoutSeconds).coerceAtLeast(0L)
            } else {
                0L
            }
            val request = UpsertWatchedVideoRequest(
                videoId = video.id,
                watchPosition = video.durationSeconds,
                watchTime = watchTimeSeconds,
                lastWatched = nowInstant.toString(),
                watched = true,
                markedAsWatched = true,
                today = todayIsoDate(),
                idempotencyKey = "mark-${video.id}-$nowMillis"
            )
            runCatching {
                activityApi.createWatchedVideo(request)
            }
        }
    }

    override suspend fun unmarkWatched(videoId: String) {
        watchProgressDao.deleteByVideoId(videoId)
        if (authRepository.session.value.isSignedIn) {
            val nowMillis = Clock.System.now().toEpochMilliseconds()
            runCatching {
                activityApi.deleteWatchedVideo(
                    DeleteWatchedVideoRequest(
                        videoId = videoId,
                        idempotencyKey = "unmark-$videoId-$nowMillis"
                    )
                )
            }
        }
    }

    override suspend fun clearLocalHistory() {
        watchProgressDao.clearAll()
    }

    private fun todayIsoDate(): String {
        val local = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        return local.toString()
    }
}
