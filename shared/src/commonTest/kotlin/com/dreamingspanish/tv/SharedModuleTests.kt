package com.dreamingspanish.tv

import com.dreamingspanish.tv.api.DreamingSpanishAuthApi
import com.dreamingspanish.tv.api.DreamingSpanishCatalogApi
import com.dreamingspanish.tv.api.DreamingSpanishUserActivityApi
import com.dreamingspanish.tv.api.model.CatalogFetchResult
import com.dreamingspanish.tv.api.model.DailyWatchedTimesResponse
import com.dreamingspanish.tv.api.model.DayWatchedTimeResponse
import com.dreamingspanish.tv.api.model.DeleteWatchedVideoRequest
import com.dreamingspanish.tv.api.model.EphemeralAccountResponse
import com.dreamingspanish.tv.api.model.HistoryResponse
import com.dreamingspanish.tv.api.model.LanguagesResponse
import com.dreamingspanish.tv.api.model.PlaylistResponse
import com.dreamingspanish.tv.api.model.SeriesListResponse
import com.dreamingspanish.tv.api.model.SignInResponse
import com.dreamingspanish.tv.api.model.UpdatePlaylistRequest
import com.dreamingspanish.tv.api.model.UpsertWatchedVideoRequest
import com.dreamingspanish.tv.api.model.UserDto
import com.dreamingspanish.tv.api.model.UserProfileResponse
import com.dreamingspanish.tv.api.model.UserResponse
import com.dreamingspanish.tv.api.model.VerifyResponse
import com.dreamingspanish.tv.api.model.VideoDetailResponse
import com.dreamingspanish.tv.api.model.VideosResponse
import com.dreamingspanish.tv.api.model.WatchedVideosResponse
import com.dreamingspanish.tv.data.db.WatchProgressDao
import com.dreamingspanish.tv.data.db.WatchProgressEntity
import com.dreamingspanish.tv.data.repository.AuthRepositoryImpl
import com.dreamingspanish.tv.data.repository.CatalogRepositoryImpl
import com.dreamingspanish.tv.data.repository.WatchHistoryRepositoryImpl
import com.dreamingspanish.tv.domain.model.Guide
import com.dreamingspanish.tv.domain.model.RoadmapLevel
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoFilter
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.model.VideoSort
import com.dreamingspanish.tv.domain.repository.TokenStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedModuleTests {

    private class FakeTokenStorage : TokenStorage {
        var auth: String? = null
        var ephemeral: String? = null
        var lang: String = "es"
        private var hideWatchedFlag: Boolean = false
        private var showSubtitlesFlag: Boolean = false

        override fun getAuthToken(): String? = auth
        override fun saveAuthToken(token: String?) { auth = token }
        override fun getEphemeralToken(): String? = ephemeral
        override fun saveEphemeralToken(token: String?) { ephemeral = token }
        override fun getActiveLanguage(): String = lang
        override fun saveActiveLanguage(language: String) { lang = language }
        override fun getHideWatched(): Boolean = hideWatchedFlag
        override fun saveHideWatched(hideWatched: Boolean) { hideWatchedFlag = hideWatched }
        override fun getShowSubtitles(): Boolean = showSubtitlesFlag
        override fun saveShowSubtitles(showSubtitles: Boolean) { showSubtitlesFlag = showSubtitles }
    }

    private class FakeWatchProgressDao : WatchProgressDao {
        private val items = MutableStateFlow<Map<String, WatchProgressEntity>>(emptyMap())

        override suspend fun upsert(entity: WatchProgressEntity) {
            items.value = items.value + (entity.videoId to entity)
        }

        override suspend fun upsertAll(entities: List<WatchProgressEntity>) {
            items.value = items.value + entities.associateBy { it.videoId }
        }

        override fun getAll(): Flow<List<WatchProgressEntity>> =
            items.map { it.values.sortedByDescending { row -> row.lastWatchedMillis } }

        override fun observeByVideoId(videoId: String): Flow<WatchProgressEntity?> =
            items.map { it[videoId] }

        override suspend fun getByVideoId(videoId: String): WatchProgressEntity? =
            items.value[videoId]

        override suspend fun deleteByVideoId(videoId: String) {
            items.value = items.value - videoId
        }

        override suspend fun clearAll() {
            items.value = emptyMap()
        }
    }

    private class FakeUserActivityApi : DreamingSpanishUserActivityApi {
        val createdWatchedRequests = mutableListOf<UpsertWatchedVideoRequest>()

        override suspend fun getPlaylist() = PlaylistResponse()
        override suspend fun updatePlaylist(request: UpdatePlaylistRequest) = Unit
        override suspend fun getHistory() = HistoryResponse()
        override suspend fun getWatchedVideos() = WatchedVideosResponse()
        override suspend fun createWatchedVideo(request: UpsertWatchedVideoRequest) {
            createdWatchedRequests.add(request)
        }
        override suspend fun updateWatchedVideo(request: UpsertWatchedVideoRequest, language: String) = Unit
        override suspend fun deleteWatchedVideo(request: DeleteWatchedVideoRequest) = Unit
        override suspend fun getDayWatchedTime(date: String) = DayWatchedTimeResponse()
        override suspend fun getAllDayWatchedTimes() = DailyWatchedTimesResponse()
        override suspend fun setDailyGoal(dailyGoalSeconds: Long, language: String) = Unit
    }

    private class FakeAuthApi : DreamingSpanishAuthApi {
        override suspend fun getNewEphemeralAccount() = EphemeralAccountResponse("eph_1")
        override suspend fun requestSignInCode(email: String, preAuthToken: String) = SignInResponse(true)
        override suspend fun verifySignInCode(email: String, code: String, preAuthToken: String) =
            VerifyResponse("real_jwt_1")
        override suspend fun getUser(token: String?, timezoneOffsetHours: Double?) = UserResponse(
            UserDto(id = "u1", email = "test@ds.com", name = "Pablo", isPremium = true, watchTime = 360_000.0)
        )
        override suspend fun getUserProfile(userId: String, language: String) = UserProfileResponse()
    }

    private class FakeCatalogApi : DreamingSpanishCatalogApi {
        override suspend fun getStaticCatalog(language: String, ifModifiedSince: String?) =
            CatalogFetchResult(null, null, false)
        override suspend fun getVideos() = VideosResponse()
        override suspend fun getVideoDetail(videoId: String): VideoDetailResponse = error("unused")
        override suspend fun getSeries() = SeriesListResponse()
        override suspend fun getLanguages() = LanguagesResponse()
    }

    @Test
    fun authRepository_runsEphemeralAndEmailOtpFlow() = runTest {
        val storage = FakeTokenStorage()
        val authRepo = AuthRepositoryImpl(storage) { FakeAuthApi() }

        val ephSession = authRepo.ensureSessionInitialized()
        assertFalse(ephSession.isSignedIn)
        assertTrue(ephSession.isEphemeral)
        assertEquals("eph_1", storage.ephemeral)

        val codeResult = authRepo.requestEmailCode("test@ds.com")
        assertTrue(codeResult.isSuccess)
        assertTrue(codeResult.getOrThrow())

        val verifyResult = authRepo.verifyEmailCode("test@ds.com", "123456")
        assertTrue(verifyResult.isSuccess)
        assertEquals("real_jwt_1", storage.auth)
        assertTrue(authRepo.session.value.isSignedIn)
        assertTrue(authRepo.session.value.user!!.isPremium)

        authRepo.signOut()
        assertFalse(authRepo.session.value.isSignedIn)
        assertEquals(null, storage.auth)
    }

    @Test
    fun catalogFilter_filtersByLevelCountryHideWatchedAndSortsByDifficulty() {
        val storage = FakeTokenStorage()
        val authRepo = AuthRepositoryImpl(storage) { FakeAuthApi() }
        val catalogRepo = CatalogRepositoryImpl(FakeCatalogApi(), authRepo)

        val guides = listOf(
            Guide("Pablo", "Spain", true),
            Guide("Andrea", "Mexico", true)
        )
        val videos = listOf(
            Video("1", "Easy Spain", level = VideoLevel.SUPERBEGINNER, durationSeconds = 300, guides = listOf("Pablo"), difficultyScore = 15, thumbnailUrl = ""),
            Video("2", "Harder Spain", level = VideoLevel.SUPERBEGINNER, durationSeconds = 600, guides = listOf("Pablo"), difficultyScore = 30, thumbnailUrl = ""),
            Video("3", "Mexico Beginner", level = VideoLevel.BEGINNER, durationSeconds = 500, guides = listOf("Andrea"), difficultyScore = 40, thumbnailUrl = "")
        )

        val filtered = catalogRepo.filterVideos(
            videos = videos,
            guides = guides,
            filter = VideoFilter(
                level = VideoLevel.SUPERBEGINNER,
                country = "Spain",
                hideWatched = true,
                sort = VideoSort.HARD
            ),
            watchedIds = setOf("1")
        )

        assertEquals(listOf("2"), filtered.map { it.id })
    }

    @Test
    fun roadmapLevel_mapsHoursCorrectly() {
        assertEquals(1, RoadmapLevel.forHours(0.0).levelNumber)
        assertEquals(2, RoadmapLevel.forHours(75.0).levelNumber)
        assertEquals(4, RoadmapLevel.forHours(350.0).levelNumber)
        assertEquals(7, RoadmapLevel.forHours(1600.0).levelNumber)
    }

    @Test
    fun markWatched_respectsCountWatchTimeChoice() = runTest {
        val storage = FakeTokenStorage().apply { auth = "real_jwt_1" }
        val authRepo = AuthRepositoryImpl(storage) { FakeAuthApi() }
        authRepo.ensureSessionInitialized()

        val catalogRepo = CatalogRepositoryImpl(FakeCatalogApi(), authRepo)
        val dao = FakeWatchProgressDao()
        val activityApi = FakeUserActivityApi()
        val watchHistoryRepo = WatchHistoryRepositoryImpl(dao, activityApi, authRepo, catalogRepo)

        val video = Video(
            id = "v-100",
            title = "Test Video",
            level = VideoLevel.INTERMEDIATE,
            durationSeconds = 600L,
            endCutoutSeconds = 20,
            thumbnailUrl = ""
        )

        watchHistoryRepo.markWatched(video, countWatchTime = true)
        watchHistoryRepo.markWatched(video, countWatchTime = false)

        assertEquals(2, activityApi.createdWatchedRequests.size)
        assertEquals(580L, activityApi.createdWatchedRequests[0].watchTime)
        assertTrue(activityApi.createdWatchedRequests[0].watched)
        assertTrue(activityApi.createdWatchedRequests[0].markedAsWatched)

        assertEquals(0L, activityApi.createdWatchedRequests[1].watchTime)
        assertTrue(activityApi.createdWatchedRequests[1].watched)
        assertTrue(activityApi.createdWatchedRequests[1].markedAsWatched)
    }
}
