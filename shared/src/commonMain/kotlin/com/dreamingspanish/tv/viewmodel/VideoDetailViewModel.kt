package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.api.DreamingSpanishApiException
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoDetail
import com.dreamingspanish.tv.domain.model.WatchedProgress
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import com.dreamingspanish.tv.domain.repository.QueueRepository
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VideoDetailUiState(
    val isLoading: Boolean = true,
    val isResolvingStream: Boolean = false,
    val errorMessage: String? = null,
    val requiresPremiumSignIn: Boolean = false,
    val video: Video? = null,
    val detail: VideoDetail? = null,
    val progress: WatchedProgress? = null,
    val isInMyList: Boolean = false,
    val isInQueue: Boolean = false,
    val isSignedIn: Boolean = false,
    val isUserPremium: Boolean = false,
    val showSubtitles: Boolean = false
) {
    val playableHlsUrl: String? get() = detail?.hlsUrl
    val playableSubtitlesUrl: String? get() = if (showSubtitles) detail?.subtitlesUrl else null
    val savedPositionSeconds: Long get() = progress?.positionSeconds ?: 0L
    val isWatched: Boolean get() = progress?.isWatched == true
}

class VideoDetailViewModel(
    private val videoId: String,
    private val catalogRepository: CatalogRepository,
    private val authRepository: AuthRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val myListRepository: MyListRepository,
    private val queueRepository: QueueRepository,
    private val userProgressRepository: UserProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VideoDetailUiState())
    val uiState: StateFlow<VideoDetailUiState> = _uiState.asStateFlow()

    init {
        observeState()
        loadVideoDetail()
    }

    private fun observeState() {
        viewModelScope.launch {
            combine(
                watchHistoryRepository.observeProgress(videoId),
                myListRepository.isVideoSaved(videoId),
                queueRepository.isInQueue(videoId),
                authRepository.session,
                authRepository.showSubtitles
            ) { progress, inMyList, inQueue, session, showSubs ->
                _uiState.value.copy(
                    progress = progress,
                    isInMyList = inMyList,
                    isInQueue = inQueue,
                    isSignedIn = session.isSignedIn,
                    isUserPremium = session.user?.isPremium == true,
                    showSubtitles = showSubs
                )
            }.collect { _uiState.value = it }
        }
    }

    fun loadVideoDetail() {
        viewModelScope.launch {
            val cachedVideo = catalogRepository.getVideoById(videoId)
            _uiState.update {
                it.copy(
                    isLoading = cachedVideo == null,
                    isResolvingStream = true,
                    errorMessage = null,
                    requiresPremiumSignIn = false,
                    video = cachedVideo ?: it.video
                )
            }

            val detailResult = catalogRepository.getVideoDetail(videoId)
            detailResult.onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isResolvingStream = false,
                        video = detail.video,
                        detail = detail,
                        requiresPremiumSignIn = detail.hlsUrl == null && detail.video.isPremium && !it.isUserPremium,
                        errorMessage = if (detail.hlsUrl == null && (!detail.video.isPremium || it.isUserPremium)) {
                            "No playable HLS stream was returned for this video."
                        } else null
                    )
                }
            }.onFailure { err ->
                val isAuthOrPremium = err is DreamingSpanishApiException.Unauthorized ||
                    err is DreamingSpanishApiException.Forbidden ||
                    (cachedVideo?.isPremium == true && !_uiState.value.isUserPremium)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isResolvingStream = false,
                        requiresPremiumSignIn = isAuthOrPremium,
                        errorMessage = if (isAuthOrPremium) {
                            "Sign in with a Dreaming Spanish Premium account in Account & Settings to stream this video."
                        } else {
                            err.message ?: "Failed to load video stream."
                        }
                    )
                }
            }
        }
    }

    fun toggleMyList() {
        val video = _uiState.value.video ?: return
        viewModelScope.launch {
            myListRepository.toggleVideo(video)
        }
    }

    fun markWatched(countWatchTime: Boolean) {
        val video = _uiState.value.video ?: return
        viewModelScope.launch {
            watchHistoryRepository.markWatched(video, countWatchTime = countWatchTime)
            if (countWatchTime) {
                userProgressRepository.refreshTodaySummary()
            }
        }
    }

    fun unmarkWatched() {
        val video = _uiState.value.video ?: return
        viewModelScope.launch {
            watchHistoryRepository.unmarkWatched(video.id)
        }
    }

    fun toggleWatched() {
        if (_uiState.value.isWatched) {
            unmarkWatched()
        } else {
            markWatched(countWatchTime = true)
        }
    }

    fun addToQueueBeginning() {
        val video = _uiState.value.video ?: return
        viewModelScope.launch { queueRepository.addToBeginning(video) }
    }

    fun addToQueueEnd() {
        val video = _uiState.value.video ?: return
        viewModelScope.launch { queueRepository.addToEnd(video) }
    }

    fun removeFromQueue() {
        viewModelScope.launch { queueRepository.remove(videoId) }
    }

    fun recordPlaybackProgress(
        positionSeconds: Long,
        durationSeconds: Long,
        watchedDeltaSeconds: Long,
        markCompleted: Boolean = false
    ) {
        val video = _uiState.value.video ?: return
        viewModelScope.launch {
            watchHistoryRepository.recordProgress(
                video = video,
                positionSeconds = positionSeconds,
                durationSeconds = durationSeconds,
                watchedDeltaSeconds = watchedDeltaSeconds,
                markCompleted = markCompleted
            )
            if (watchedDeltaSeconds > 0L) {
                userProgressRepository.refreshTodaySummary()
            }
        }
    }
}
