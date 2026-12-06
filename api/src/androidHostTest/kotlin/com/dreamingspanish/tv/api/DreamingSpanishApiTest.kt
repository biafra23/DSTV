package com.dreamingspanish.tv.api

import com.dreamingspanish.tv.api.model.DeleteWatchedVideoRequest
import com.dreamingspanish.tv.api.model.UpdatePlaylistRequest
import com.dreamingspanish.tv.api.model.UpsertWatchedVideoRequest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DreamingSpanishApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

    private fun staticTokenProvider(token: String?): TokenProvider = object : TokenProvider {
        override suspend fun getActiveToken(): String? = token
    }

    @Test
    fun authFlow_ephemeralSignInVerifyAndGetUser() = runTest {
        val recordedAuthHeaders = mutableMapOf<String, String?>()

        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            recordedAuthHeaders[path] = request.headers[HttpHeaders.Authorization]
            when {
                path.endsWith("/newEphemeralAccount") && request.method == HttpMethod.Get -> respond(
                    content = """{"token":"eph_jwt_123"}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                path.endsWith("/signIn") && request.method == HttpMethod.Post -> respond(
                    content = """{"loginWithCodeEnabled":true}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                path.endsWith("/verify") && request.method == HttpMethod.Post -> respond(
                    content = """{"token":"real_user_jwt_999"}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                path.endsWith("/user") && request.method == HttpMethod.Get -> respond(
                    content = """
                        {
                          "user": {
                            "_id": "u_42",
                            "email": "learner@example.com",
                            "name": "Maria",
                            "isPremium": true,
                            "watchTime": 540000.5,
                            "cumulativeWatchTimes": { "es": 1101797.2140000002, "fr": 1027 },
                            "externalTimeSeconds": 36000,
                            "dailyGoalSeconds": 1800
                          }
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                else -> respond("Not found", HttpStatusCode.NotFound)
            }
        }

        val client = createDreamingSpanishHttpClient(engine)
        val authApi = DreamingSpanishAuthApiImpl(client, staticTokenProvider("real_user_jwt_999"))

        val ephemeral = authApi.getNewEphemeralAccount()
        assertEquals("eph_jwt_123", ephemeral.token)

        val signIn = authApi.requestSignInCode("learner@example.com", ephemeral.token)
        assertTrue(signIn.loginWithCodeEnabled)
        assertEquals("Bearer eph_jwt_123", recordedAuthHeaders["/api/signIn"])

        val verify = authApi.verifySignInCode("learner@example.com", "123456", ephemeral.token)
        assertEquals("real_user_jwt_999", verify.token)
        assertEquals("Bearer eph_jwt_123", recordedAuthHeaders["/api/verify"])

        val userResp = authApi.getUser(token = verify.token, timezoneOffsetHours = 1.0)
        assertEquals("u_42", userResp.user.resolvedId)
        assertEquals("Maria", userResp.user.name)
        assertTrue(userResp.user.hasActivePremium)
        assertEquals(540000L, userResp.user.watchTime.toLong())
        assertEquals(1101797L, userResp.user.cumulativeWatchTimes?.get("es")?.toLong())
        assertEquals("Bearer real_user_jwt_999", recordedAuthHeaders["/api/user"])
    }

    @Test
    fun catalogApi_parsesStaticCatalogAndVideoDetailBunnySource() = runTest {
        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            when {
                path.endsWith("/es.json") -> {
                    if (request.headers[HttpHeaders.IfModifiedSince] == "Mon, 23 Nov 2026 12:00:00 GMT") {
                        respond("", HttpStatusCode.NotModified)
                    } else {
                        respond(
                            content = """
                                {
                                  "videos": [
                                    {
                                      "_id": "5e4d118baac87f3820954abb",
                                      "title": "Working at a refugee center",
                                      "level": "intermediate",
                                      "duration": 1260,
                                      "publishedAt": "2019-08-12T12:00:00.000Z",
                                      "guides": ["Pablo", "Judit"],
                                      "tags": ["society", "conversations"],
                                      "private": true,
                                      "endCutout": 11,
                                      "difficultyScore": 1750,
                                      "seriesId": null,
                                      "language": "es"
                                    }
                                  ],
                                  "guides": [
                                    {"name": "Pablo", "country": "Spain", "isMainTeacher": true, "language": "es"}
                                  ]
                                }
                            """.trimIndent(),
                            status = HttpStatusCode.OK,
                            headers = headersOf(
                                HttpHeaders.ContentType to listOf(ContentType.Application.Json.toString()),
                                HttpHeaders.LastModified to listOf("Mon, 23 Nov 2026 12:00:00 GMT")
                            )
                        )
                    }
                }
                path.endsWith("/video") && request.url.parameters["id"] == "5e4d118baac87f3820954abb" -> respond(
                    content = """
                        {
                          "video": {
                            "_id": "5e4d118baac87f3820954abb",
                            "title": "Working at a refugee center",
                            "description": "A conversation about volunteering.",
                            "level": "intermediate",
                            "duration": 1260,
                            "sources": {
                              "bunny": "https://vz-7df62d00-3b7.b-cdn.net/abc-123"
                            }
                          }
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                else -> respond("Not found", HttpStatusCode.NotFound)
            }
        }

        val client = createDreamingSpanishHttpClient(engine)
        val catalogApi = DreamingSpanishCatalogApiImpl(client, staticTokenProvider("jwt"))

        val firstFetch = catalogApi.getStaticCatalog("es", null)
        assertFalse(firstFetch.notModified)
        val catalog = requireNotNull(firstFetch.catalog)
        assertEquals(1, catalog.videos.size)
        assertEquals("Pablo", catalog.guides.first().name)
        assertEquals("Mon, 23 Nov 2026 12:00:00 GMT", firstFetch.lastModified)

        val cachedFetch = catalogApi.getStaticCatalog("es", firstFetch.lastModified)
        assertTrue(cachedFetch.notModified)

        val detail = catalogApi.getVideoDetail("5e4d118baac87f3820954abb")
        val bunny = detail.video.sources?.bunny
        assertEquals("https://vz-7df62d00-3b7.b-cdn.net/abc-123", bunny)
        assertEquals(
            "https://vz-7df62d00-3b7.b-cdn.net/abc-123/playlist.m3u8",
            DreamingSpanishEndpoints.hlsPlaylistUrl(bunny!!)
        )
    }

    @Test
    fun userActivityApi_handlesPlaylistAndWatchedVideoEndpoints() = runTest {
        val seenRequests = mutableListOf<String>()
        val engine = MockEngine { request ->
            seenRequests += "${request.method.value} ${request.url.encodedPath}"
            when {
                request.url.encodedPath.endsWith("/playlist") -> respond(
                    content = """{"playlist":[{"videoId":"v1","addedDate":"2026-11-23T10:00:00Z"}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                request.url.encodedPath.endsWith("/updatePlaylist") -> respond(
                    content = """{}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                request.url.encodedPath.endsWith("/watchedVideo") && request.method == HttpMethod.Get -> respond(
                    content = """{"watchedVideos":[{"videoId":"v1","watchPosition":300,"watchTime":300,"watched":false}]}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                request.url.encodedPath.endsWith("/watchedVideo") -> respond(
                    content = """{}""",
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders
                )
                else -> respond("Not found", HttpStatusCode.NotFound)
            }
        }

        val client = createDreamingSpanishHttpClient(engine)
        val activityApi = DreamingSpanishUserActivityApiImpl(client, staticTokenProvider("jwt"))

        val playlist = activityApi.getPlaylist()
        assertEquals(1, playlist.playlist.size)
        assertEquals("v1", playlist.playlist.first().videoId)

        activityApi.updatePlaylist(
            UpdatePlaylistRequest(videoId = "v1", idempotencyKey = "k1", action = "delete")
        )
        val watched = activityApi.getWatchedVideos()
        assertEquals(300L, watched.watchedVideos.first().watchPosition.toLong())

        activityApi.updateWatchedVideo(
            UpsertWatchedVideoRequest(
                videoId = "v1",
                watchPosition = 600,
                watchTime = 600,
                lastWatched = "2026-11-23T12:00:00Z",
                watched = true,
                today = "2026-11-23",
                idempotencyKey = "k2"
            ),
            language = "es"
        )
        activityApi.deleteWatchedVideo(DeleteWatchedVideoRequest(videoId = "v1", idempotencyKey = "k3"))

        assertTrue(seenRequests.contains("POST /api/updatePlaylist"))
        assertTrue(seenRequests.contains("PUT /api/watchedVideo"))
        assertTrue(seenRequests.contains("DELETE /api/watchedVideo"))
    }
}
