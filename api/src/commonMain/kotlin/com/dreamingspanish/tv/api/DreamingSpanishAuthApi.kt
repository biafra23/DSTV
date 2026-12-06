package com.dreamingspanish.tv.api

import com.dreamingspanish.tv.api.model.EphemeralAccountResponse
import com.dreamingspanish.tv.api.model.SignInRequest
import com.dreamingspanish.tv.api.model.SignInResponse
import com.dreamingspanish.tv.api.model.UserProfileResponse
import com.dreamingspanish.tv.api.model.UserResponse
import com.dreamingspanish.tv.api.model.VerifyRequest
import com.dreamingspanish.tv.api.model.VerifyResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

interface DreamingSpanishAuthApi {
    suspend fun getNewEphemeralAccount(): EphemeralAccountResponse
    suspend fun requestSignInCode(email: String, preAuthToken: String): SignInResponse
    suspend fun verifySignInCode(email: String, code: String, preAuthToken: String): VerifyResponse
    suspend fun getUser(token: String? = null, timezoneOffsetHours: Double? = null): UserResponse
    suspend fun getUserProfile(userId: String, language: String = DreamingSpanishEndpoints.DEFAULT_LANGUAGE): UserProfileResponse
}

class DreamingSpanishAuthApiImpl(
    private val httpClient: HttpClient,
    private val tokenProvider: TokenProvider,
    private val baseUrl: String = DreamingSpanishEndpoints.API_BASE_URL
) : DreamingSpanishAuthApi {

    override suspend fun getNewEphemeralAccount(): EphemeralAccountResponse {
        val response = httpClient.get("$baseUrl/newEphemeralAccount")
            .ensureSuccess()
        return response.decodeLenient("GET /api/newEphemeralAccount")
    }

    override suspend fun requestSignInCode(email: String, preAuthToken: String): SignInResponse {
        val response = httpClient.post("$baseUrl/signIn") {
            applyBearerToken(preAuthToken)
            applyJsonBody()
            setBody(SignInRequest(email = email.trim()))
        }.ensureSuccess()
        return response.decodeLenient("POST /api/signIn")
    }

    override suspend fun verifySignInCode(
        email: String,
        code: String,
        preAuthToken: String
    ): VerifyResponse {
        val response = httpClient.post("$baseUrl/verify") {
            applyBearerToken(preAuthToken)
            applyJsonBody()
            setBody(VerifyRequest(email = email.trim(), code = code.trim()))
        }.ensureSuccess()
        return response.decodeLenient("POST /api/verify")
    }

    override suspend fun getUser(token: String?, timezoneOffsetHours: Double?): UserResponse {
        val activeToken = token ?: tokenProvider.getActiveToken()
        val response = httpClient.get("$baseUrl/user") {
            applyBearerToken(activeToken)
            if (timezoneOffsetHours != null) {
                val clamped = timezoneOffsetHours.coerceIn(-12.0, 14.0)
                val formatted = if (clamped % 1.0 == 0.0) clamped.toInt().toString() else clamped.toString()
                parameter("timezone", formatted)
            }
        }.ensureSuccess()
        return response.decodeLenient("GET /api/user")
    }

    override suspend fun getUserProfile(userId: String, language: String): UserProfileResponse {
        val activeToken = tokenProvider.getActiveToken()
        val response = httpClient.get("$baseUrl/userProfile") {
            applyBearerToken(activeToken)
            parameter("id", userId)
            parameter("language", language)
        }.ensureSuccess()
        return response.decodeLenient("GET /api/userProfile")
    }
}
