package com.dreamingspanish.tv.data.repository

import com.dreamingspanish.tv.api.DreamingSpanishApiException
import com.dreamingspanish.tv.api.DreamingSpanishAuthApi
import com.dreamingspanish.tv.api.TokenProvider
import com.dreamingspanish.tv.data.mapper.toDomain
import com.dreamingspanish.tv.domain.model.AuthSession
import com.dreamingspanish.tv.domain.model.UserAccount
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.TokenStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class AuthRepositoryImpl(
    private val tokenStorage: TokenStorage,
    private val authApiProvider: () -> DreamingSpanishAuthApi
) : AuthRepository, TokenProvider {

    private val initMutex = Mutex()
    private val _activeLanguage = MutableStateFlow(tokenStorage.getActiveLanguage())
    override val activeLanguage: StateFlow<String> = _activeLanguage.asStateFlow()

    private val _showSubtitles = MutableStateFlow(tokenStorage.getShowSubtitles())
    override val showSubtitles: StateFlow<Boolean> = _showSubtitles.asStateFlow()

    private val _session = MutableStateFlow(
        AuthSession(
            isSignedIn = !tokenStorage.getAuthToken().isNullOrBlank(),
            isEphemeral = tokenStorage.getAuthToken().isNullOrBlank() &&
                !tokenStorage.getEphemeralToken().isNullOrBlank(),
            user = null
        )
    )
    override val session: StateFlow<AuthSession> = _session.asStateFlow()

    override suspend fun getActiveToken(): String? {
        val realToken = tokenStorage.getAuthToken()
        if (!realToken.isNullOrBlank()) return realToken
        val ephemeral = tokenStorage.getEphemeralToken()
        if (!ephemeral.isNullOrBlank()) return ephemeral
        return ensureEphemeralToken()
    }

    override suspend fun ensureSessionInitialized(): AuthSession = initMutex.withLock {
        val realToken = tokenStorage.getAuthToken()
        if (!realToken.isNullOrBlank()) {
            val result = refreshUserInternal(realToken)
            if (result.isSuccess) {
                return@withLock _session.value
            }
            val err = result.exceptionOrNull()
            if (err is DreamingSpanishApiException.Unauthorized) {
                tokenStorage.saveAuthToken(null)
            } else {
                // Keep cached signed-in flag when offline
                return@withLock _session.value
            }
        }
        val eph = ensureEphemeralToken()
        val next = AuthSession(
            isSignedIn = false,
            isEphemeral = !eph.isNullOrBlank(),
            user = null
        )
        _session.value = next
        next
    }

    private suspend fun ensureEphemeralToken(): String? {
        val existing = tokenStorage.getEphemeralToken()
        if (!existing.isNullOrBlank()) return existing
        return runCatching {
            val resp = authApiProvider().getNewEphemeralAccount()
            tokenStorage.saveEphemeralToken(resp.token)
            resp.token
        }.getOrNull()
    }

    override suspend fun requestEmailCode(email: String): Result<Boolean> = runCatching {
        val preAuthToken = ensureEphemeralToken()
            ?: throw DreamingSpanishApiException.NetworkError(
                "Could not initialize authentication session. Check your network connection."
            )
        val response = authApiProvider().requestSignInCode(
            email = email.trim(),
            preAuthToken = preAuthToken
        )
        response.loginWithCodeEnabled
    }

    override suspend fun verifyEmailCode(email: String, code: String): Result<UserAccount> = runCatching {
        val preAuthToken = ensureEphemeralToken()
            ?: throw DreamingSpanishApiException.NetworkError(
                "Authentication session expired. Please request a new code."
            )
        val verifyResponse = authApiProvider().verifySignInCode(
            email = email.trim(),
            code = code.trim(),
            preAuthToken = preAuthToken
        )
        // Persist token immediately since the one-time verification code is now consumed
        tokenStorage.saveAuthToken(verifyResponse.token)
        val userResponse = authApiProvider().getUser(
            token = verifyResponse.token,
            timezoneOffsetHours = currentTimezoneOffsetHours()
        )
        val user = userResponse.user.toDomain(_activeLanguage.value)
        _session.value = AuthSession(
            isSignedIn = true,
            isEphemeral = false,
            user = user
        )
        user
    }

    override suspend fun refreshUser(): Result<UserAccount?> {
        val token = tokenStorage.getAuthToken() ?: return Result.success(null)
        return refreshUserInternal(token)
    }

    private suspend fun refreshUserInternal(token: String): Result<UserAccount?> = runCatching {
        val response = authApiProvider().getUser(
            token = token,
            timezoneOffsetHours = currentTimezoneOffsetHours()
        )
        val user = response.user.toDomain(_activeLanguage.value)
        _session.value = AuthSession(
            isSignedIn = true,
            isEphemeral = false,
            user = user
        )
        user
    }

    override suspend fun setActiveLanguage(language: String) {
        tokenStorage.saveActiveLanguage(language)
        _activeLanguage.value = language
        if (_session.value.isSignedIn) {
            refreshUser()
        }
    }

    override suspend fun setShowSubtitles(show: Boolean) {
        tokenStorage.saveShowSubtitles(show)
        _showSubtitles.value = show
    }

    override suspend fun signOut() {
        tokenStorage.saveAuthToken(null)
        tokenStorage.saveEphemeralToken(null)
        val eph = ensureEphemeralToken()
        _session.value = AuthSession(
            isSignedIn = false,
            isEphemeral = !eph.isNullOrBlank(),
            user = null
        )
    }

    @OptIn(ExperimentalTime::class)
    private fun currentTimezoneOffsetHours(): Double {
        val offsetSeconds = TimeZone.currentSystemDefault().offsetAt(Clock.System.now()).totalSeconds
        // Dreaming Spanish API expects UTC offset in hours in [-12, 14] (e.g. CET = 1, EST = -5, IST = 5.5)
        return (offsetSeconds / 3600.0).coerceIn(-12.0, 14.0)
    }
}
