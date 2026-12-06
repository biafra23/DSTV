package com.dreamingspanish.tv.api

/**
 * Supplies the active Bearer JWT (either real account token or ephemeral pre-auth token)
 * to authenticated Dreaming Spanish API requests.
 */
interface TokenProvider {
    suspend fun getActiveToken(): String?
}

sealed class DreamingSpanishApiException(
    override val message: String,
    val statusCode: Int? = null,
    override val cause: Throwable? = null
) : Exception(message, cause) {
    class Unauthorized(message: String = "Authentication required") :
        DreamingSpanishApiException(message, statusCode = 401)

    class Forbidden(message: String = "Premium membership or access required") :
        DreamingSpanishApiException(message, statusCode = 403)

    class RateLimited(message: String = "Too many requests. Please try again later.") :
        DreamingSpanishApiException(message, statusCode = 429)

    class HttpError(statusCode: Int, message: String) :
        DreamingSpanishApiException(message, statusCode = statusCode)

    class NetworkError(message: String, cause: Throwable? = null) :
        DreamingSpanishApiException(message, statusCode = null, cause = cause)
}
