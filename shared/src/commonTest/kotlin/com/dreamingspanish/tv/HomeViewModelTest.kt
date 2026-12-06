package com.dreamingspanish.tv

import com.dreamingspanish.tv.domain.model.AuthSession
import com.dreamingspanish.tv.domain.model.DayWatchSummary
import com.dreamingspanish.tv.domain.model.Guide
import com.dreamingspanish.tv.domain.model.LanguageOption
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.UserAccount
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoDetail
import com.dreamingspanish.tv.domain.model.VideoFilter
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.model.WatchedProgress
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import com.dreamingspanish.tv.viewmodel.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeAuthRepository : AuthRepository {
        override val session: StateFlow<AuthSession> = MutableStateFlow(AuthSession(isSignedIn = true))
        override val activeLanguage: StateFlow<String> = MutableStateFlow("es")
        override val showSubtitles: StateFlow<Boolean> = MutableStateFlow(false)
        override suspend fun ensureSessionInitialized(): AuthSession = session.value
        override suspend fun requestEmailCode(email: String): Result<Boolean> = Result.success(true)
        override suspend fun verifyEmailCode(email: String, code: String): Result<UserAccount> =
            Result.failure(UnsupportedOperationException())
        override suspend fun refreshUser(): Result<UserAccount?> = Result.success(null)
        override suspend fun setActiveLanguage(language: String) = Unit
        override suspend fun setShowSubtitles(show: Boolean) = Unit
        override suspend fun signOut() = Unit
    }

    private class FakeCatalogRepository(
        initialVideos: List<Video> = emptyList(),
        initialSeries: List<Series> = emptyList()
    ) : CatalogRepository {
        override val videos = MutableStateFlow(initialVideos)
        override val guides = MutableStateFlow<List<Guide>>(emptyList())
        override val series = MutableStateFlow(initialSeries)
        override val languages = MutableStateFlow<List<LanguageOption>>(emptyList())

        override suspend fun refreshCatalog(force: Boolean): Result<List<Video>> = Result.success(videos.value)
        override suspend fun refreshSeries(): Result<List<Series>> = Result.success(series.value)
        override suspend fun refreshLanguages(): Result<List<LanguageOption>> = Result.success(languages.value)
        override suspend fun getVideoById(videoId: String): Video? = videos.value.firstOrNull { it.id == videoId }
        override suspend fun getVideoDetail(videoId: String): Result<VideoDetail> =
            Result.failure(UnsupportedOperationException())
        override suspend fun getSeriesById(seriesId: String): Series? = series.value.firstOrNull { it.id == seriesId }
        override fun filterVideos(
            videos: List<Video>,
            guides: List<Guide>,
            filter: VideoFilter,
            watchedIds: Set<String>
        ): List<Video> = videos
    }

    private class FakeWatchHistoryRepository(
        initialHistory: List<WatchedProgress> = emptyList()
    ) : WatchHistoryRepository {
        val historyFlow = MutableStateFlow(initialHistory)
        override val history: Flow<List<WatchedProgress>> = historyFlow
        override val watchedVideoIds: Flow<Set<String>> =
            historyFlow.map { rows -> rows.filter { it.isWatched }.map { it.videoId }.toSet() }

        override fun observeProgress(videoId: String): Flow<WatchedProgress?> =
            historyFlow.map { rows -> rows.firstOrNull { it.videoId == videoId } }
        override suspend fun syncFromRemote() = Unit
        override suspend fun recordProgress(
            video: Video,
            positionSeconds: Long,
            durationSeconds: Long,
            watchedDeltaSeconds: Long,
            markCompleted: Boolean
        ) = Unit
        override suspend fun markWatched(video: Video, countWatchTime: Boolean) = Unit
        override suspend fun unmarkWatched(videoId: String) = Unit
        override suspend fun clearLocalHistory() = Unit
    }

    private class FakeMyListRepository : MyListRepository {
        override val savedVideoIds: Flow<Set<String>> = MutableStateFlow(emptySet())
        override val savedSeriesIds: Flow<Set<String>> = MutableStateFlow(emptySet())
        override fun isVideoSaved(videoId: String): Flow<Boolean> = MutableStateFlow(false)
        override fun isSeriesSaved(seriesId: String): Flow<Boolean> = MutableStateFlow(false)
        override suspend fun syncFromRemote() = Unit
        override suspend fun toggleVideo(video: Video) = Unit
        override suspend fun toggleSeries(series: Series) = Unit
    }

    private class FakeUserProgressRepository : UserProgressRepository {
        override val todaySummary = MutableStateFlow(DayWatchSummary("2026-12-06", 0L, 1800L))
        override suspend fun refreshTodaySummary(): Result<DayWatchSummary> = Result.success(todaySummary.value)
        override suspend fun updateDailyGoal(dailyGoalSeconds: Long): Result<Unit> = Result.success(Unit)
    }

    private fun sampleVideo(id: String, level: VideoLevel) = Video(
        id = id,
        title = "Video $id",
        level = level,
        durationSeconds = 600L,
        thumbnailUrl = ""
    )

    @Test
    fun homeUiState_hidesCompletedVideosAndCompletedSeriesAcrossAllShelves() = runTest(testDispatcher) {
        val videos = listOf(
            sampleVideo("sb-watched", VideoLevel.SUPERBEGINNER),
            sampleVideo("sb-new", VideoLevel.SUPERBEGINNER),
            sampleVideo("beg-in-progress", VideoLevel.BEGINNER),
            sampleVideo("beg-watched", VideoLevel.BEGINNER),
            sampleVideo("int-new", VideoLevel.INTERMEDIATE),
            sampleVideo("adv-watched", VideoLevel.ADVANCED)
        )
        val series = listOf(
            Series(
                id = "series-done",
                title = "Completed Series",
                level = VideoLevel.BEGINNER,
                episodeIds = listOf("sb-watched", "beg-watched"),
                horizontalBannerUrl = "",
                verticalPosterUrl = ""
            ),
            Series(
                id = "series-partial",
                title = "Partially Watched Series",
                level = VideoLevel.BEGINNER,
                episodeIds = listOf("sb-watched", "beg-in-progress"),
                horizontalBannerUrl = "",
                verticalPosterUrl = ""
            ),
            Series(
                id = "series-no-ids",
                title = "Series Without Episode IDs",
                level = VideoLevel.INTERMEDIATE,
                episodeIds = emptyList(),
                horizontalBannerUrl = "",
                verticalPosterUrl = ""
            )
        )
        val history = listOf(
            WatchedProgress("sb-watched", 600L, 600L, isWatched = true, lastWatchedMillis = 3_000L),
            WatchedProgress("beg-in-progress", 120L, 600L, isWatched = false, lastWatchedMillis = 2_000L),
            WatchedProgress("beg-watched", 600L, 600L, isWatched = true, lastWatchedMillis = 1_000L),
            WatchedProgress("adv-watched", 600L, 600L, isWatched = true, lastWatchedMillis = 500L)
        )

        val viewModel = HomeViewModel(
            authRepository = FakeAuthRepository(),
            catalogRepository = FakeCatalogRepository(videos, series),
            watchHistoryRepository = FakeWatchHistoryRepository(history),
            myListRepository = FakeMyListRepository(),
            userProgressRepository = FakeUserProgressRepository()
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("beg-in-progress"), state.continueWatching.map { it.videoId })
        assertEquals(listOf("sb-new", "beg-in-progress", "int-new"), state.latestVideos.map { it.id })
        assertEquals(listOf("sb-new"), state.superbeginnerVideos.map { it.id })
        assertEquals(listOf("beg-in-progress"), state.beginnerVideos.map { it.id })
        assertEquals(listOf("int-new"), state.intermediateVideos.map { it.id })
        assertTrue(state.advancedVideos.isEmpty())
        assertEquals(listOf("series-partial", "series-no-ids"), state.featuredSeries.map { it.id })
        assertEquals(6, state.totalCatalogCount)
        assertEquals(3, state.unwatchedCatalogCount)
    }

    @Test
    fun homeUiState_whenAllVideosCompleted_doesNotStayLoadingOrErrored() = runTest(testDispatcher) {
        val videos = listOf(sampleVideo("only-video", VideoLevel.BEGINNER))
        val historyRepo = FakeWatchHistoryRepository(
            listOf(WatchedProgress("only-video", 600L, 600L, isWatched = true, lastWatchedMillis = 1_000L))
        )

        val viewModel = HomeViewModel(
            authRepository = FakeAuthRepository(),
            catalogRepository = FakeCatalogRepository(videos),
            watchHistoryRepository = historyRepo,
            myListRepository = FakeMyListRepository(),
            userProgressRepository = FakeUserProgressRepository()
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(1, state.totalCatalogCount)
        assertEquals(0, state.unwatchedCatalogCount)
        assertTrue(state.latestVideos.isEmpty())
        assertTrue(state.continueWatching.isEmpty())

        // Refreshing again does not flash the full-screen loading state once catalog is loaded
        viewModel.loadInitialData(force = true)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun homeUiState_reactivelyRemovesVideoWhenMarkedCompleted() = runTest(testDispatcher) {
        val videos = listOf(
            sampleVideo("v1", VideoLevel.INTERMEDIATE),
            sampleVideo("v2", VideoLevel.INTERMEDIATE)
        )
        val historyRepo = FakeWatchHistoryRepository(
            listOf(WatchedProgress("v1", 90L, 600L, isWatched = false, lastWatchedMillis = 1_000L))
        )

        val viewModel = HomeViewModel(
            authRepository = FakeAuthRepository(),
            catalogRepository = FakeCatalogRepository(videos),
            watchHistoryRepository = historyRepo,
            myListRepository = FakeMyListRepository(),
            userProgressRepository = FakeUserProgressRepository()
        )
        advanceUntilIdle()

        assertEquals(listOf("v1"), viewModel.uiState.value.continueWatching.map { it.videoId })
        assertEquals(listOf("v1", "v2"), viewModel.uiState.value.latestVideos.map { it.id })
        assertEquals(2, viewModel.uiState.value.unwatchedCatalogCount)

        historyRepo.historyFlow.value = listOf(
            WatchedProgress("v1", 600L, 600L, isWatched = true, lastWatchedMillis = 2_000L)
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.continueWatching.isEmpty())
        assertEquals(listOf("v2"), viewModel.uiState.value.latestVideos.map { it.id })
        assertEquals(listOf("v2"), viewModel.uiState.value.intermediateVideos.map { it.id })
        assertEquals(1, viewModel.uiState.value.unwatchedCatalogCount)
    }
}
