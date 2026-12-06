package com.dreamingspanish.tv.data.repository

import com.dreamingspanish.tv.api.DreamingSpanishUserActivityApi
import com.dreamingspanish.tv.api.model.UpdatePlaylistRequest
import com.dreamingspanish.tv.data.db.SavedListDao
import com.dreamingspanish.tv.data.db.SavedListEntity
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class MyListRepositoryImpl(
    private val savedListDao: SavedListDao,
    private val activityApi: DreamingSpanishUserActivityApi,
    private val authRepository: AuthRepository
) : MyListRepository {

    override val savedVideoIds: Flow<Set<String>> = savedListDao.getAll().map { rows ->
        rows.filter { it.itemType == TYPE_VIDEO }.map { it.itemId }.toSet()
    }

    override val savedSeriesIds: Flow<Set<String>> = savedListDao.getAll().map { rows ->
        rows.filter { it.itemType == TYPE_SERIES }.map { it.itemId }.toSet()
    }

    override fun isVideoSaved(videoId: String): Flow<Boolean> =
        savedListDao.exists(videoKey(videoId))

    override fun isSeriesSaved(seriesId: String): Flow<Boolean> =
        savedListDao.exists(seriesKey(seriesId))

    override suspend fun syncFromRemote() {
        if (!authRepository.session.value.isSignedIn) return
        runCatching {
            val response = activityApi.getPlaylist()
            val now = Clock.System.now().toEpochMilliseconds()
            val videoEntities = (response.playlist.mapNotNull { it.videoId } + response.videos)
                .distinct()
                .mapIndexed { idx, id ->
                    SavedListEntity(
                        itemKey = videoKey(id),
                        itemId = id,
                        itemType = TYPE_VIDEO,
                        addedAtMillis = now - idx
                    )
                }
            val seriesEntities = (response.playlist.mapNotNull { it.seriesId } + response.series)
                .distinct()
                .mapIndexed { idx, id ->
                    SavedListEntity(
                        itemKey = seriesKey(id),
                        itemId = id,
                        itemType = TYPE_SERIES,
                        addedAtMillis = now - idx
                    )
                }
            savedListDao.deleteByType(TYPE_VIDEO)
            savedListDao.deleteByType(TYPE_SERIES)
            if (videoEntities.isNotEmpty()) savedListDao.upsertAll(videoEntities)
            if (seriesEntities.isNotEmpty()) savedListDao.upsertAll(seriesEntities)
        }
    }

    override suspend fun toggleVideo(video: Video) {
        val key = videoKey(video.id)
        val currentlySaved = savedListDao.existsOnce(key)
        val nowInstant = Clock.System.now()
        if (currentlySaved) {
            savedListDao.deleteByKey(key)
            if (authRepository.session.value.isSignedIn) {
                runCatching {
                    activityApi.updatePlaylist(
                        UpdatePlaylistRequest(
                            videoId = video.id,
                            idempotencyKey = "del-v-${video.id}-${nowInstant.toEpochMilliseconds()}",
                            action = "delete"
                        )
                    )
                }
            }
        } else {
            savedListDao.upsert(
                SavedListEntity(
                    itemKey = key,
                    itemId = video.id,
                    itemType = TYPE_VIDEO,
                    addedAtMillis = nowInstant.toEpochMilliseconds()
                )
            )
            if (authRepository.session.value.isSignedIn) {
                runCatching {
                    activityApi.updatePlaylist(
                        UpdatePlaylistRequest(
                            videoId = video.id,
                            addedDate = nowInstant.toString(),
                            idempotencyKey = "add-v-${video.id}-${nowInstant.toEpochMilliseconds()}"
                        )
                    )
                }
            }
        }
    }

    override suspend fun toggleSeries(series: Series) {
        val key = seriesKey(series.id)
        val currentlySaved = savedListDao.existsOnce(key)
        val nowInstant = Clock.System.now()
        if (currentlySaved) {
            savedListDao.deleteByKey(key)
            if (authRepository.session.value.isSignedIn) {
                runCatching {
                    activityApi.updatePlaylist(
                        UpdatePlaylistRequest(
                            seriesId = series.id,
                            idempotencyKey = "del-s-${series.id}-${nowInstant.toEpochMilliseconds()}",
                            action = "delete"
                        )
                    )
                }
            }
        } else {
            savedListDao.upsert(
                SavedListEntity(
                    itemKey = key,
                    itemId = series.id,
                    itemType = TYPE_SERIES,
                    addedAtMillis = nowInstant.toEpochMilliseconds()
                )
            )
            if (authRepository.session.value.isSignedIn) {
                runCatching {
                    activityApi.updatePlaylist(
                        UpdatePlaylistRequest(
                            seriesId = series.id,
                            addedDate = nowInstant.toString(),
                            idempotencyKey = "add-s-${series.id}-${nowInstant.toEpochMilliseconds()}"
                        )
                    )
                }
            }
        }
    }

    companion object {
        private const val TYPE_VIDEO = "video"
        private const val TYPE_SERIES = "series"
        private fun videoKey(id: String) = "$TYPE_VIDEO:$id"
        private fun seriesKey(id: String) = "$TYPE_SERIES:$id"
    }
}
