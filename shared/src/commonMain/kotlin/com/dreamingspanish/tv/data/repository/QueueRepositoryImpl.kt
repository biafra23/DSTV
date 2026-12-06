package com.dreamingspanish.tv.data.repository

import com.dreamingspanish.tv.data.db.QueueItemDao
import com.dreamingspanish.tv.data.db.QueueItemEntity
import com.dreamingspanish.tv.data.mapper.toDomain
import com.dreamingspanish.tv.domain.model.QueueEntry
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.repository.QueueRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QueueRepositoryImpl(
    private val queueItemDao: QueueItemDao
) : QueueRepository {

    override val queue: Flow<List<QueueEntry>> = queueItemDao.getAll().map { rows ->
        rows.map { it.toDomain() }
    }

    override fun isInQueue(videoId: String): Flow<Boolean> =
        queueItemDao.isInQueue(videoId)

    override suspend fun addToBeginning(video: Video) {
        val minPos = queueItemDao.getMinPosition() ?: 0
        queueItemDao.upsert(video.toQueueEntity(position = minPos - 1))
    }

    override suspend fun addToEnd(video: Video) {
        val maxPos = queueItemDao.getMaxPosition() ?: 0
        queueItemDao.upsert(video.toQueueEntity(position = maxPos + 1))
    }

    override suspend fun remove(videoId: String) {
        queueItemDao.deleteByVideoId(videoId)
    }

    override suspend fun clear() {
        queueItemDao.clearAll()
    }

    private fun Video.toQueueEntity(position: Int): QueueItemEntity = QueueItemEntity(
        videoId = id,
        title = title,
        thumbnailUrl = thumbnailUrl,
        guides = guides.joinToString(", "),
        level = level.apiValue,
        durationSeconds = durationSeconds,
        isPremium = isPremium,
        position = position
    )
}
