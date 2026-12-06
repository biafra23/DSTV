package com.dreamingspanish.tv.domain.repository

import com.dreamingspanish.tv.domain.model.AuthSession
import com.dreamingspanish.tv.domain.model.DayWatchSummary
import com.dreamingspanish.tv.domain.model.Guide
import com.dreamingspanish.tv.domain.model.LanguageOption
import com.dreamingspanish.tv.domain.model.QueueEntry
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.UserAccount
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoDetail
import com.dreamingspanish.tv.domain.model.VideoFilter
import com.dreamingspanish.tv.domain.model.WatchedProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface TokenStorage {
    fun getAuthToken(): String?
    fun saveAuthToken(token: String?)
    fun getEphemeralToken(): String?
    fun saveEphemeralToken(token: String?)
    fun getActiveLanguage(): String
    fun saveActiveLanguage(language: String)
    fun getHideWatched(): Boolean
    fun saveHideWatched(hideWatched: Boolean)
    fun getShowSubtitles(): Boolean
    fun saveShowSubtitles(showSubtitles: Boolean)
}

interface AuthRepository {
    val session: StateFlow<AuthSession>
    val activeLanguage: StateFlow<String>
    val showSubtitles: StateFlow<Boolean>

    suspend fun ensureSessionInitialized(): AuthSession
    suspend fun requestEmailCode(email: String): Result<Boolean>
    suspend fun verifyEmailCode(email: String, code: String): Result<UserAccount>
    suspend fun refreshUser(): Result<UserAccount?>
    suspend fun setActiveLanguage(language: String)
    suspend fun setShowSubtitles(show: Boolean)
    suspend fun signOut()
}

interface CatalogRepository {
    val videos: StateFlow<List<Video>>
    val guides: StateFlow<List<Guide>>
    val series: StateFlow<List<Series>>
    val languages: StateFlow<List<LanguageOption>>

    suspend fun refreshCatalog(force: Boolean = false): Result<List<Video>>
    suspend fun refreshSeries(): Result<List<Series>>
    suspend fun refreshLanguages(): Result<List<LanguageOption>>
    suspend fun getVideoById(videoId: String): Video?
    suspend fun getVideoDetail(videoId: String): Result<VideoDetail>
    suspend fun getSeriesById(seriesId: String): Series?
    fun filterVideos(
        videos: List<Video>,
        guides: List<Guide>,
        filter: VideoFilter,
        watchedIds: Set<String>
    ): List<Video>
}

interface MyListRepository {
    val savedVideoIds: Flow<Set<String>>
    val savedSeriesIds: Flow<Set<String>>

    fun isVideoSaved(videoId: String): Flow<Boolean>
    fun isSeriesSaved(seriesId: String): Flow<Boolean>
    suspend fun syncFromRemote()
    suspend fun toggleVideo(video: Video)
    suspend fun toggleSeries(series: Series)
}

interface WatchHistoryRepository {
    val history: Flow<List<WatchedProgress>>
    val watchedVideoIds: Flow<Set<String>>

    fun observeProgress(videoId: String): Flow<WatchedProgress?>
    suspend fun syncFromRemote()
    suspend fun recordProgress(
        video: Video,
        positionSeconds: Long,
        durationSeconds: Long,
        watchedDeltaSeconds: Long,
        markCompleted: Boolean
    )
    suspend fun markWatched(video: Video, countWatchTime: Boolean = true)
    suspend fun unmarkWatched(videoId: String)
    suspend fun clearLocalHistory()
}

interface QueueRepository {
    val queue: Flow<List<QueueEntry>>

    fun isInQueue(videoId: String): Flow<Boolean>
    suspend fun addToBeginning(video: Video)
    suspend fun addToEnd(video: Video)
    suspend fun remove(videoId: String)
    suspend fun clear()
}

interface UserProgressRepository {
    val todaySummary: StateFlow<DayWatchSummary>

    suspend fun refreshTodaySummary(): Result<DayWatchSummary>
    suspend fun updateDailyGoal(dailyGoalSeconds: Long): Result<Unit>
}
