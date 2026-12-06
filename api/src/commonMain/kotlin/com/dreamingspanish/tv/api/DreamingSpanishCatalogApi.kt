package com.dreamingspanish.tv.api

import com.dreamingspanish.tv.api.model.CatalogFetchResult
import com.dreamingspanish.tv.api.model.CatalogResponse
import com.dreamingspanish.tv.api.model.LanguagesResponse
import com.dreamingspanish.tv.api.model.SeriesListResponse
import com.dreamingspanish.tv.api.model.VideoDetailResponse
import com.dreamingspanish.tv.api.model.VideosResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode

interface DreamingSpanishCatalogApi {
    suspend fun getStaticCatalog(
        language: String = DreamingSpanishEndpoints.DEFAULT_LANGUAGE,
        ifModifiedSince: String? = null
    ): CatalogFetchResult

    suspend fun getVideos(): VideosResponse
    suspend fun getVideoDetail(videoId: String): VideoDetailResponse
    suspend fun getSeries(): SeriesListResponse
    suspend fun getLanguages(): LanguagesResponse
}

class DreamingSpanishCatalogApiImpl(
    private val httpClient: HttpClient,
    private val tokenProvider: TokenProvider,
    private val apiBaseUrl: String = DreamingSpanishEndpoints.API_BASE_URL,
    private val staticVideosBaseUrl: String = DreamingSpanishEndpoints.STATIC_VIDEOS_BASE_URL
) : DreamingSpanishCatalogApi {

    override suspend fun getStaticCatalog(
        language: String,
        ifModifiedSince: String?
    ): CatalogFetchResult {
        val response = httpClient.get("$staticVideosBaseUrl/$language.json") {
            if (!ifModifiedSince.isNullOrBlank()) {
                header(HttpHeaders.IfModifiedSince, ifModifiedSince)
            }
        }
        if (response.status == HttpStatusCode.NotModified) {
            return CatalogFetchResult(
                catalog = null,
                lastModified = ifModifiedSince,
                notModified = true
            )
        }
        response.ensureSuccess()
        val lastModified = response.headers[HttpHeaders.LastModified]
        val catalog: CatalogResponse = response.decodeLenient("GET /videos/prod/$language.json")
        return CatalogFetchResult(
            catalog = catalog,
            lastModified = lastModified,
            notModified = false
        )
    }

    override suspend fun getVideos(): VideosResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/videos") {
            applyBearerToken(token)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/videos")
    }

    override suspend fun getVideoDetail(videoId: String): VideoDetailResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/video") {
            applyBearerToken(token)
            parameter("id", videoId)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/video")
    }

    override suspend fun getSeries(): SeriesListResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/series") {
            applyBearerToken(token)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/series")
    }

    override suspend fun getLanguages(): LanguagesResponse {
        val token = tokenProvider.getActiveToken()
        val response = httpClient.get("$apiBaseUrl/languages") {
            applyBearerToken(token)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/languages")
    }
}
