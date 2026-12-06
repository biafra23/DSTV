package com.dreamingspanish.tv.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchProgressDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WatchProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WatchProgressEntity>)

    @Query("SELECT * FROM watch_progress ORDER BY lastWatchedMillis DESC")
    fun getAll(): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress WHERE videoId = :videoId LIMIT 1")
    fun observeByVideoId(videoId: String): Flow<WatchProgressEntity?>

    @Query("SELECT * FROM watch_progress WHERE videoId = :videoId LIMIT 1")
    suspend fun getByVideoId(videoId: String): WatchProgressEntity?

    @Query("DELETE FROM watch_progress WHERE videoId = :videoId")
    suspend fun deleteByVideoId(videoId: String)

    @Query("DELETE FROM watch_progress")
    suspend fun clearAll()
}

@Dao
interface SavedListDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedListEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavedListEntity>)

    @Query("DELETE FROM saved_list WHERE itemKey = :itemKey")
    suspend fun deleteByKey(itemKey: String)

    @Query("DELETE FROM saved_list WHERE itemType = :itemType")
    suspend fun deleteByType(itemType: String)

    @Query("SELECT * FROM saved_list ORDER BY addedAtMillis DESC")
    fun getAll(): Flow<List<SavedListEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_list WHERE itemKey = :itemKey)")
    fun exists(itemKey: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_list WHERE itemKey = :itemKey)")
    suspend fun existsOnce(itemKey: String): Boolean
}

@Dao
interface QueueItemDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QueueItemEntity)

    @Query("SELECT * FROM queue_items ORDER BY position ASC")
    fun getAll(): Flow<List<QueueItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM queue_items WHERE videoId = :videoId)")
    fun isInQueue(videoId: String): Flow<Boolean>

    @Query("SELECT MIN(position) FROM queue_items")
    suspend fun getMinPosition(): Int?

    @Query("SELECT MAX(position) FROM queue_items")
    suspend fun getMaxPosition(): Int?

    @Query("DELETE FROM queue_items WHERE videoId = :videoId")
    suspend fun deleteByVideoId(videoId: String)

    @Query("DELETE FROM queue_items")
    suspend fun clearAll()
}
