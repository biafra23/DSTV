package com.dreamingspanish.tv.api

import com.dreamingspanish.tv.api.model.DailyWatchedTimesResponse
import com.dreamingspanish.tv.api.model.DayWatchedTimeResponse
import com.dreamingspanish.tv.api.model.DeleteWatchedVideoRequest
import com.dreamingspanish.tv.api.model.HistoryResponse
import com.dreamingspanish.tv.api.model.PlaylistItemDto
import com.dreamingspanish.tv.api.model.PlaylistResponse
import com.dreamingspanish.tv.api.model.SetDailyGoalRequest
import com.dreamingspanish.tv.api.model.UpdatePlaylistRequest
import com.dreamingspanish.tv.api.model.UpsertWatchedVideoRequest
import com.dreamingspanish.tv.api.model.WatchedVideosResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement

interface DreamingSpanishUserActivityApi {
    suspend fun getPlaylist(): PlaylistResponse
    suspend fun updatePlaylist(request: UpdatePlaylistRequest)
    suspend fun getHistory(): HistoryResponse
    suspend fun getWatchedVideos(): WatchedVideosResponse
    suspend fun createWatchedVideo(request: UpsertWatchedVideoRequest)
    suspend fun updateWatchedVideo(
        request: UpsertWatchedVideoRequest,
        language: String = DreamingSpanishEndpoints.DEFAULT_LANGUAGE
    )
    suspend fun deleteWatchedVideo(request: DeleteWatchedVideoRequest)
    suspend fun getDayWatchedTime(date: String): DayWatchedTimeResponse
    suspend fun getAllDayWatchedTimes(): DailyWatchedTimesResponse
    suspend fun setDailyGoal(dailyGoalSeconds: Long, language: String = DreamingSpanishEndpoints.DEFAULT_LANGUAGE)
}

class DreamingSpanishUserActivityApiImpl(
    private val httpClient: HttpClient,
    private val tokenProvider: TokenProvider,
    private val apiBaseUrl: String = DreamingSpanishEndpoints.API_BASE_URL
) : DreamingSpanishUserActivityApi {

    override suspend fun getPlaylist(): PlaylistResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/playlist") {
            applyBearerToken(token)
        }.ensureSuccess()
        val raw = response.bodyAsText().trim()
        if (raw.isEmpty()) return PlaylistResponse()
        val element = DreamingSpanishJson.instance.parseToJsonElement(raw)
        return when (element) {
            is JsonArray -> {
                val items = mutableListOf<PlaylistItemDto>()
                val videoIds = mutableListOf<String>()
                for (entry in element) {
                    when (entry) {
                        is JsonPrimitive -> if (entry.isString) videoIds.add(entry.content)
                        is JsonObject -> items.add(DreamingSpanishJson.instance.decodeFromJsonElement<PlaylistItemDto>(entry))
                        else -> Unit
                    }
                }
                PlaylistResponse(playlist = items, videos = videoIds)
            }
            is JsonObject -> DreamingSpanishJson.instance.decodeFromJsonElement<PlaylistResponse>(element)
            else -> PlaylistResponse()
        }
    }

    override suspend fun updatePlaylist(request: UpdatePlaylistRequest) {
        val token = tokenProvider.getActiveToken()
        httpClient.post("$apiBaseUrl/updatePlaylist") {
            applyBearerToken(token)
            applyJsonBody()
            setBody(request)
        }.ensureSuccess()
    }

    override suspend fun getHistory(): HistoryResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/history") {
            applyBearerToken(token)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/history")
    }

    override suspend fun getWatchedVideos(): WatchedVideosResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/watchedVideo") {
            applyBearerToken(token)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/watchedVideo")
    }

    override suspend fun createWatchedVideo(request: UpsertWatchedVideoRequest) {
        val token = tokenProvider.getActiveToken()
        httpClient.post("$apiBaseUrl/watchedVideo") {
            applyBearerToken(token)
            applyJsonBody()
            setBody(request)
        }.ensureSuccess()
    }

    override suspend fun updateWatchedVideo(
        request: UpsertWatchedVideoRequest,
        language: String
    ) {
        val token = tokenProvider.getActiveToken()
        httpClient.put("$apiBaseUrl/watchedVideo") {
            applyBearerToken(token)
            applyJsonBody()
            parameter("language", language)
            setBody(request)
        }.ensureSuccess()
    }

    override suspend fun deleteWatchedVideo(request: DeleteWatchedVideoRequest) {
        val token = tokenProvider.getActiveToken()
        httpClient.delete("$apiBaseUrl/watchedVideo") {
            applyBearerToken(token)
            applyJsonBody()
            setBody(request)
        }.ensureSuccess()
    }

    override suspend fun getDayWatchedTime(date: String): DayWatchedTimeResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/dayWatchedTime") {
            applyBearerToken(token)
            parameter("date", date)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/dayWatchedTime")
    }

    override suspend fun getAllDayWatchedTimes(): DailyWatchedTimesResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/dayWatchedTime") {
            applyBearerToken(token)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/dayWatchedTime(all)")
    }

    override suspend fun setDailyGoal(dailyGoalSeconds: Long, language: String) {
        val token = tokenProvider.getActiveToken()
        httpClient.post("$apiBaseUrl/setDailyGoal") {
            applyBearerToken(token)
            applyJsonBody()
            setBody(SetDailyGoalRequest(dailyGoalSeconds = dailyGoalSeconds, language = language))
        }.ensureSuccess()
    }
}
