package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.AuthSession
import com.dreamingspanish.tv.domain.model.DayWatchSummary
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.model.WatchedProgress
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val session: AuthSession = AuthSession(),
    val todaySummary: DayWatchSummary? = null,
    val continueWatching: List<WatchedProgress> = emptyList(),
    val latestVideos: List<Video> = emptyList(),
    val superbeginnerVideos: List<Video> = emptyList(),
    val beginnerVideos: List<Video> = emptyList(),
    val intermediateVideos: List<Video> = emptyList(),
    val advancedVideos: List<Video> = emptyList(),
    val featuredSeries: List<Series> = emptyList(),
    val watchedVideoIds: Set<String> = emptySet(),
    val totalCatalogCount: Int = 0,
    val unwatchedCatalogCount: Int = 0
)

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val myListRepository: MyListRepository,
    private val userProgressRepository: UserProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeData()
        loadInitialData()
    }

    private data class HomeDataSnapshot(
        val session: AuthSession,
        val todaySummary: DayWatchSummary?,
        val continueWatching: List<WatchedProgress>,
        val latestVideos: List<Video>,
        val superbeginnerVideos: List<Video>,
        val beginnerVideos: List<Video>,
        val intermediateVideos: List<Video>,
        val advancedVideos: List<Video>,
        val featuredSeries: List<Series>,
        val watchedVideoIds: Set<String>,
        val totalCatalogCount: Int,
        val unwatchedCatalogCount: Int
    )

    private fun observeData() {
        viewModelScope.launch {
            combine(
                catalogRepository.videos,
                catalogRepository.series,
                watchHistoryRepository.history,
                authRepository.session,
                userProgressRepository.todaySummary
            ) { videos, seriesList, history, session, todaySummary ->
                val watchedIds = history.filter { it.isWatched }.map { it.videoId }.toSet()
                val continueWatching = history.filter { !it.isWatched && it.positionSeconds > 5L }.take(15)
                val unwatchedVideos = videos.filter { it.id !in watchedIds }
                val byLevel = unwatchedVideos.groupBy { it.level }
                val unwatchedSeries = seriesList.filter { series ->
                    series.episodeIds.isEmpty() || series.episodeIds.any { it !in watchedIds }
                }

                HomeDataSnapshot(
                    session = session,
                    todaySummary = todaySummary,
                    continueWatching = continueWatching,
                    latestVideos = unwatchedVideos.take(20),
                    superbeginnerVideos = byLevel[VideoLevel.SUPERBEGINNER].orEmpty().take(20),
                    beginnerVideos = byLevel[VideoLevel.BEGINNER].orEmpty().take(20),
                    intermediateVideos = byLevel[VideoLevel.INTERMEDIATE].orEmpty().take(20),
                    advancedVideos = byLevel[VideoLevel.ADVANCED].orEmpty().take(20),
                    featuredSeries = unwatchedSeries.take(15),
                    watchedVideoIds = watchedIds,
                    totalCatalogCount = videos.size,
                    unwatchedCatalogCount = unwatchedVideos.size
                )
            }.collect { snapshot ->
                _uiState.update { current ->
                    current.copy(
                        session = snapshot.session,
                        todaySummary = snapshot.todaySummary,
                        continueWatching = snapshot.continueWatching,
                        latestVideos = snapshot.latestVideos,
                        superbeginnerVideos = snapshot.superbeginnerVideos,
                        beginnerVideos = snapshot.beginnerVideos,
                        intermediateVideos = snapshot.intermediateVideos,
                        advancedVideos = snapshot.advancedVideos,
                        featuredSeries = snapshot.featuredSeries,
                        watchedVideoIds = snapshot.watchedVideoIds,
                        totalCatalogCount = snapshot.totalCatalogCount,
                        unwatchedCatalogCount = snapshot.unwatchedCatalogCount
                    )
                }
            }
        }
    }

    fun loadInitialData(force: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.totalCatalogCount == 0, errorMessage = null) }
            val catalogResult = coroutineScope {
                val sessionDeferred = async { authRepository.ensureSessionInitialized() }
                val catalogDeferred = async { catalogRepository.refreshCatalog(force = force) }
                val languagesDeferred = async { catalogRepository.refreshLanguages() }
                sessionDeferred.await()
                languagesDeferred.await()
                val catalogRes = catalogDeferred.await()

                // Fire secondary authenticated syncs in parallel
                val seriesDeferred = async { catalogRepository.refreshSeries() }
                val historyDeferred = async { watchHistoryRepository.syncFromRemote() }
                val myListDeferred = async { myListRepository.syncFromRemote() }
                val progressDeferred = async { userProgressRepository.refreshTodaySummary() }

                seriesDeferred.await()
                historyDeferred.await()
                myListDeferred.await()
                progressDeferred.await()
                catalogRes
            }
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    errorMessage = catalogResult.exceptionOrNull()?.message
                        ?.takeIf { state.totalCatalogCount == 0 }
                )
            }
        }
    }
}
