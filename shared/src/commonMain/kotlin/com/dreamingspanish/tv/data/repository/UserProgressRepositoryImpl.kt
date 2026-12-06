package com.dreamingspanish.tv.data.repository

import com.dreamingspanish.tv.api.DreamingSpanishUserActivityApi
import com.dreamingspanish.tv.domain.model.DayWatchSummary
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class UserProgressRepositoryImpl(
    private val activityApi: DreamingSpanishUserActivityApi,
    private val authRepository: AuthRepository
) : UserProgressRepository {

    private val _todaySummary = MutableStateFlow(
        DayWatchSummary(
            dateIso = todayIsoDate(),
            watchedSeconds = 0L,
            dailyGoalSeconds = 900L
        )
    )
    override val todaySummary: StateFlow<DayWatchSummary> = _todaySummary.asStateFlow()

    override suspend fun refreshTodaySummary(): Result<DayWatchSummary> = runCatching {
        val today = todayIsoDate()
        val goal = authRepository.session.value.user?.dailyGoalSeconds ?: 900L
        if (!authRepository.session.value.isSignedIn) {
            val summary = DayWatchSummary(today, 0L, goal)
            _todaySummary.value = summary
            return@runCatching summary
        }
        val response = activityApi.getDayWatchedTime(today)
        val dto = response.dayWatchedTime
        val summary = DayWatchSummary(
            dateIso = dto?.date?.takeIf { it.isNotBlank() } ?: today,
            watchedSeconds = dto?.timeSeconds?.toLong() ?: 0L,
            dailyGoalSeconds = dto?.goalSeconds?.toLong() ?: goal
        )
        _todaySummary.value = summary
        summary
    }

    override suspend fun updateDailyGoal(dailyGoalSeconds: Long): Result<Unit> = runCatching {
        if (authRepository.session.value.isSignedIn) {
            activityApi.setDailyGoal(
                dailyGoalSeconds = dailyGoalSeconds,
                language = authRepository.activeLanguage.value
            )
            authRepository.refreshUser()
        }
        _todaySummary.value = _todaySummary.value.copy(dailyGoalSeconds = dailyGoalSeconds)
    }

    private fun todayIsoDate(): String =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
}
