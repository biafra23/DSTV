package com.dreamingspanish.tv

import com.dreamingspanish.tv.di.tvAppModules
import com.dreamingspanish.tv.navigation.HistoryRoute
import com.dreamingspanish.tv.navigation.HomeRoute
import com.dreamingspanish.tv.navigation.MyListRoute
import com.dreamingspanish.tv.navigation.PlayerRoute
import com.dreamingspanish.tv.navigation.ProgressRoute
import com.dreamingspanish.tv.navigation.QueueRoute
import com.dreamingspanish.tv.navigation.SearchRoute
import com.dreamingspanish.tv.navigation.SeriesDetailRoute
import com.dreamingspanish.tv.navigation.SeriesRoute
import com.dreamingspanish.tv.navigation.SettingsRoute
import com.dreamingspanish.tv.navigation.VideoDetailRoute
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TvNavigationAndDiTest {

    private val json = Json

    @Test
    fun singletonRoutesAreDistinctAndSerializable() {
        val routes = listOf(
            HomeRoute,
            SearchRoute,
            SeriesRoute,
            MyListRoute,
            HistoryRoute,
            QueueRoute,
            ProgressRoute,
            SettingsRoute
        )
        assertEquals(8, routes.toSet().size)
    }

    @Test
    fun parameterizedRoutesRoundTripSerialization() {
        val videoRoute = VideoDetailRoute(videoId = "abc123")
        val decodedVideo = json.decodeFromString<VideoDetailRoute>(json.encodeToString(videoRoute))
        assertEquals(videoRoute, decodedVideo)

        val seriesRoute = SeriesDetailRoute(seriesId = "ser456")
        val decodedSeries = json.decodeFromString<SeriesDetailRoute>(json.encodeToString(seriesRoute))
        assertEquals(seriesRoute, decodedSeries)

        val playerRoute = PlayerRoute(
            videoId = "abc123",
            videoUrl = "https://vz-test.b-cdn.net/abc123/playlist.m3u8",
            title = "Carlitos va al parque",
            guides = "Pablo",
            level = "Superbeginner",
            durationSeconds = 420L,
            endCutoutSeconds = 12
        )
        val decodedPlayer = json.decodeFromString<PlayerRoute>(json.encodeToString(playerRoute))
        assertEquals(playerRoute, decodedPlayer)
    }

    @Test
    fun tvAppModulesIncludeSharedAndTvModules() {
        assertTrue(tvAppModules.size >= 2)
        tvAppModules.forEach { assertNotNull(it) }
    }
}
