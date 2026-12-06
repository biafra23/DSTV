package com.dreamingspanish.tv.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object DreamingSpanishJson {
    val instance: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }
}

fun createDreamingSpanishHttpClient(
    engine: HttpClientEngine = createPlatformHttpEngine(),
    enableLogging: Boolean = false
): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) {
        json(DreamingSpanishJson.instance)
    }
    if (enableLogging) {
        install(Logging) {
            level = LogLevel.HEADERS
        }
    }
    defaultRequest {
        header(HttpHeaders.UserAgent, DreamingSpanishEndpoints.USER_AGENT)
        header(HttpHeaders.Accept, ContentType.Application.Json.toString())
    }
}

@Serializable
private data class ApiErrorEnvelope(
    val message: String? = null,
    val error: String? = null,
    val errorType: String? = null
)

internal fun HttpRequestBuilder.applyBearerToken(token: String?) {
    if (!token.isNullOrBlank()) {
        header(HttpHeaders.Authorization, "Bearer $token")
    }
}

internal fun HttpRequestBuilder.applyJsonBody() {
    contentType(ContentType.Application.Json)
}

internal suspend fun HttpResponse.ensureSuccess(): HttpResponse {
    if (status.isSuccess()) return this
    val rawBody = runCatching { bodyAsText() }.getOrDefault("")
    val parsedMessage = runCatching {
        DreamingSpanishJson.instance.decodeFromString<ApiErrorEnvelope>(rawBody)
    }.getOrNull()?.let { it.message ?: it.error }
    val detail = parsedMessage?.takeIf { it.isNotBlank() }
        ?: rawBody.take(200).ifBlank { status.description }

    throw when (status.value) {
        401 -> DreamingSpanishApiException.Unauthorized(detail)
        403 -> DreamingSpanishApiException.Forbidden(detail)
        429 -> DreamingSpanishApiException.RateLimited(detail)
        else -> DreamingSpanishApiException.HttpError(status.value, detail)
    }
}
