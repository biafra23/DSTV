package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.QueueEntry
import com.dreamingspanish.tv.domain.model.WatchedProgress
import com.dreamingspanish.tv.domain.repository.QueueRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val watchHistoryRepository: WatchHistoryRepository
) : ViewModel() {

    val history: StateFlow<List<WatchedProgress>> = watchHistoryRepository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            watchHistoryRepository.syncFromRemote()
        }
    }

    fun removeEntry(videoId: String) {
        viewModelScope.launch {
            watchHistoryRepository.unmarkWatched(videoId)
        }
    }

    fun clearLocalHistory() {
        viewModelScope.launch {
            watchHistoryRepository.clearLocalHistory()
        }
    }
}

class QueueViewModel(
    private val queueRepository: QueueRepository
) : ViewModel() {

    val queue: StateFlow<List<QueueEntry>> = queueRepository.queue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun remove(videoId: String) {
        viewModelScope.launch { queueRepository.remove(videoId) }
    }

    fun clear() {
        viewModelScope.launch { queueRepository.clear() }
    }
}
