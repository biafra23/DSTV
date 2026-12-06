package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class MyListUiState(
    val videos: List<Video> = emptyList(),
    val series: List<Series> = emptyList(),
    val isLoading: Boolean = false
)

class MyListViewModel(
    private val myListRepository: MyListRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyListUiState(isLoading = true))
    val uiState: StateFlow<MyListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                myListRepository.savedVideoIds,
                myListRepository.savedSeriesIds,
                catalogRepository.videos,
                catalogRepository.series
            ) { videoIds, seriesIds, allVideos, allSeries ->
                val videoMap = allVideos.associateBy { it.id }
                val seriesMap = allSeries.associateBy { it.id }
                MyListUiState(
                    videos = videoIds.mapNotNull { videoMap[it] },
                    series = seriesIds.mapNotNull { seriesMap[it] },
                    isLoading = false
                )
            }.collect { _uiState.value = it }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (catalogRepository.videos.value.isEmpty()) catalogRepository.refreshCatalog()
            if (catalogRepository.series.value.isEmpty()) catalogRepository.refreshSeries()
            myListRepository.syncFromRemote()
        }
    }

    fun removeVideo(video: Video) {
        viewModelScope.launch { myListRepository.toggleVideo(video) }
    }
}
