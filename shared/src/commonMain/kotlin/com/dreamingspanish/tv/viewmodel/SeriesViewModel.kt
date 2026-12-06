package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SeriesUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val selectedLevel: VideoLevel? = null,
    val allSeries: List<Series> = emptyList(),
    val filteredSeries: List<Series> = emptyList()
)

class SeriesViewModel(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val selectedLevelFlow = MutableStateFlow<VideoLevel?>(null)
    private val _uiState = MutableStateFlow(SeriesUiState())
    val uiState: StateFlow<SeriesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(catalogRepository.series, selectedLevelFlow) { list, level ->
                val filtered = if (level == null) list else list.filter { it.level == level }
                _uiState.value.copy(
                    selectedLevel = level,
                    allSeries = list,
                    filteredSeries = filtered
                )
            }.collect { _uiState.value = it }
        }
        refresh()
    }

    fun selectLevel(level: VideoLevel?) {
        selectedLevelFlow.value = if (selectedLevelFlow.value == level) null else level
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.allSeries.isEmpty(), errorMessage = null) }
            val result = catalogRepository.refreshSeries()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message?.takeIf { _ -> it.allSeries.isEmpty() }
                )
            }
        }
    }
}

data class SeriesDetailUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val series: Series? = null,
    val episodes: List<Video> = emptyList(),
    val watchedVideoIds: Set<String> = emptySet(),
    val isInMyList: Boolean = false
)

class SeriesDetailViewModel(
    private val seriesId: String,
    private val catalogRepository: CatalogRepository,
    private val myListRepository: MyListRepository,
    private val watchHistoryRepository: WatchHistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SeriesDetailUiState())
    val uiState: StateFlow<SeriesDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                catalogRepository.series,
                catalogRepository.videos,
                watchHistoryRepository.watchedVideoIds,
                myListRepository.isSeriesSaved(seriesId)
            ) { allSeries, allVideos, watchedIds, saved ->
                val series = allSeries.firstOrNull { it.id == seriesId }
                val videosById = allVideos.associateBy { it.id }
                val episodes = when {
                    series != null && series.episodeIds.isNotEmpty() ->
                        series.episodeIds.mapNotNull { videosById[it] }
                    else ->
                        allVideos.filter { it.seriesId == seriesId }.sortedBy { it.publishedAt ?: "" }
                }
                _uiState.value.copy(
                    series = series,
                    episodes = episodes,
                    watchedVideoIds = watchedIds,
                    isInMyList = saved
                )
            }.collect { _uiState.value = it }
        }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.series == null, errorMessage = null) }
            if (catalogRepository.videos.value.isEmpty()) catalogRepository.refreshCatalog()
            if (catalogRepository.series.value.isEmpty()) catalogRepository.refreshSeries()
            val found = catalogRepository.getSeriesById(seriesId)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    series = found ?: it.series,
                    errorMessage = if (found == null && it.episodes.isEmpty()) "Series not found" else null
                )
            }
        }
    }

    fun toggleMyList() {
        val current = _uiState.value.series ?: return
        viewModelScope.launch {
            myListRepository.toggleSeries(current)
        }
    }
}
