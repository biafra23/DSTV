package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoFilter
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.model.VideoSort
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.TokenStorage
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val filter: VideoFilter = VideoFilter(),
    val results: List<Video> = emptyList(),
    val totalMatches: Int = 0,
    val availableGuides: List<String> = emptyList(),
    val availableCountries: List<String> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val watchedVideoIds: Set<String> = emptySet()
)

class SearchViewModel(
    private val catalogRepository: CatalogRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val tokenStorage: TokenStorage
) : ViewModel() {

    private val filterFlow = MutableStateFlow(
        VideoFilter(hideWatched = tokenStorage.getHideWatched())
    )
    private val _uiState = MutableStateFlow(SearchUiState(filter = filterFlow.value))
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        observeFilteredCatalog()
        ensureCatalogLoaded()
    }

    private fun ensureCatalogLoaded() {
        if (catalogRepository.videos.value.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = catalogRepository.refreshCatalog()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    private fun observeFilteredCatalog() {
        viewModelScope.launch {
            combine(
                catalogRepository.videos,
                catalogRepository.guides,
                watchHistoryRepository.watchedVideoIds,
                filterFlow
            ) { videos, guides, watchedIds, filter ->
                val filtered = catalogRepository.filterVideos(videos, guides, filter, watchedIds)
                val topGuides = guides
                    .sortedWith(compareByDescending<com.dreamingspanish.tv.domain.model.Guide> { it.isMainTeacher }.thenBy { it.name })
                    .map { it.name }
                    .distinct()
                    .take(20)
                val countries = guides
                    .mapNotNull { it.country?.takeIf { c -> c.isNotBlank() } }
                    .distinct()
                    .sorted()
                val topTags = videos
                    .flatMap { it.tags }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(20)
                    .map { it.key }

                _uiState.value.copy(
                    filter = filter,
                    results = filtered.take(120),
                    totalMatches = filtered.size,
                    availableGuides = topGuides,
                    availableCountries = countries,
                    availableTags = topTags,
                    watchedVideoIds = watchedIds
                )
            }.collect { updated ->
                _uiState.value = updated
            }
        }
    }

    fun onQueryChanged(query: String) {
        filterFlow.update { it.copy(query = query) }
    }

    fun toggleLevel(level: VideoLevel) {
        filterFlow.update { it.copy(level = if (it.level == level) null else level) }
    }

    fun toggleGuide(guide: String) {
        filterFlow.update { it.copy(guide = if (it.guide == guide) null else guide) }
    }

    fun toggleCountry(country: String) {
        filterFlow.update { it.copy(country = if (it.country == country) null else country) }
    }

    fun toggleTag(tag: String) {
        filterFlow.update { it.copy(tag = if (it.tag == tag) null else tag) }
    }

    fun selectSort(sort: VideoSort) {
        filterFlow.update { it.copy(sort = sort) }
    }

    fun toggleHideWatched() {
        val next = !filterFlow.value.hideWatched
        tokenStorage.saveHideWatched(next)
        filterFlow.update { it.copy(hideWatched = next) }
    }

    fun toggleFreeOnly() {
        filterFlow.update { it.copy(freeOnly = !it.freeOnly) }
    }

    fun clearFilters() {
        filterFlow.value = VideoFilter(hideWatched = tokenStorage.getHideWatched())
    }
}
