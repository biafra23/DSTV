package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.AuthSession
import com.dreamingspanish.tv.domain.model.DayWatchSummary
import com.dreamingspanish.tv.domain.model.RoadmapLevel
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ProgressUiState(
    val session: AuthSession = AuthSession(),
    val todaySummary: DayWatchSummary = DayWatchSummary("", 0L, 900L),
    val totalInputHours: Double = 0.0,
    val platformHours: Double = 0.0,
    val externalHours: Double = 0.0,
    val watchedVideoCount: Int = 0,
    val currentLevel: RoadmapLevel = RoadmapLevel.levels.first(),
    val hoursToNextLevel: Double? = 50.0,
    val levelProgressFraction: Float = 0f
)

class ProgressViewModel(
    private val authRepository: AuthRepository,
    private val userProgressRepository: UserProgressRepository,
    private val watchHistoryRepository: WatchHistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                authRepository.session,
                userProgressRepository.todaySummary,
                watchHistoryRepository.watchedVideoIds
            ) { session, today, watchedIds ->
                val user = session.user
                val totalHours = user?.totalInputHours ?: 0.0
                val platformHours = (user?.watchTimeSeconds ?: 0L) / 3600.0
                val externalHours = (user?.externalTimeSeconds ?: 0L) / 3600.0
                val level = RoadmapLevel.forHours(totalHours)
                val nextTarget = level.nextLevelHours
                val toNext = nextTarget?.let { (it - totalHours).coerceAtLeast(0.0) }
                val levelFraction = if (nextTarget != null && nextTarget > level.minHours) {
                    ((totalHours - level.minHours) / (nextTarget - level.minHours)).toFloat().coerceIn(0f, 1f)
                } else 1f

                ProgressUiState(
                    session = session,
                    todaySummary = today,
                    totalInputHours = totalHours,
                    platformHours = platformHours,
                    externalHours = externalHours,
                    watchedVideoCount = watchedIds.size,
                    currentLevel = level,
                    hoursToNextLevel = toNext,
                    levelProgressFraction = levelFraction
                )
            }.collect { _uiState.value = it }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            authRepository.refreshUser()
            userProgressRepository.refreshTodaySummary()
        }
    }

    fun setDailyGoalMinutes(minutes: Int) {
        viewModelScope.launch {
            userProgressRepository.updateDailyGoal(minutes * 60L)
        }
    }
}
