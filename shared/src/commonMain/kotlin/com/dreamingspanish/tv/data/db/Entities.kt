package com.dreamingspanish.tv.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val videoId: String,
    val positionSeconds: Long,
    val durationSeconds: Long,
    val isWatched: Boolean,
    val lastWatchedMillis: Long,
    val title: String,
    val thumbnailUrl: String,
    val guides: String,
    val level: String
)

@Entity(tableName = "saved_list")
data class SavedListEntity(
    @PrimaryKey val itemKey: String,
    val itemId: String,
    val itemType: String, // "video" or "series"
    val addedAtMillis: Long
)

@Entity(tableName = "queue_items")
data class QueueItemEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val thumbnailUrl: String,
    val guides: String,
    val level: String,
    val durationSeconds: Long,
    val isPremium: Boolean,
    val position: Int
)
