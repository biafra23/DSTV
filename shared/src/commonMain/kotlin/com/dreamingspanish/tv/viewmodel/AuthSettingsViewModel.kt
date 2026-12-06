package com.dreamingspanish.tv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dreamingspanish.tv.domain.model.AuthSession
import com.dreamingspanish.tv.domain.model.LanguageOption
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthStep {
    ENTER_EMAIL,
    ENTER_CODE
}

data class AuthSettingsUiState(
    val session: AuthSession = AuthSession(),
    val authStep: AuthStep = AuthStep.ENTER_EMAIL,
    val emailInput: String = "",
    val codeInput: String = "",
    val isSubmitting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val activeLanguage: String = "es",
    val showSubtitles: Boolean = false,
    val availableLanguages: List<LanguageOption> = emptyList()
)

class AuthSettingsViewModel(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
    private val myListRepository: MyListRepository,
    private val watchHistoryRepository: WatchHistoryRepository,
    private val userProgressRepository: UserProgressRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthSettingsUiState())
    val uiState: StateFlow<AuthSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                authRepository.session,
                authRepository.activeLanguage,
                authRepository.showSubtitles,
                catalogRepository.languages
            ) { session, activeLang, showSubs, langs ->
                _uiState.value.copy(
                    session = session,
                    activeLanguage = activeLang,
                    showSubtitles = showSubs,
                    availableLanguages = langs
                )
            }.collect { _uiState.value = it }
        }
        viewModelScope.launch {
            catalogRepository.refreshLanguages()
        }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(emailInput = email, errorMessage = null, statusMessage = null) }
    }

    fun onCodeChanged(code: String) {
        _uiState.update { it.copy(codeInput = code, errorMessage = null, statusMessage = null) }
    }

    fun requestLoginCode() {
        val email = _uiState.value.emailInput.trim()
        if (!email.contains("@") || !email.contains(".")) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid Dreaming Spanish email address.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            val result = authRepository.requestEmailCode(email)
            result.onSuccess { codeEnabled ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        authStep = AuthStep.ENTER_CODE,
                        codeInput = "",
                        statusMessage = if (codeEnabled) {
                            "Verification code sent to $email. Enter the 6-digit code from your email."
                        } else {
                            "Login email sent. Please check your inbox."
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.message ?: "Failed to request verification code."
                    )
                }
            }
        }
    }

    fun verifyLoginCode() {
        val email = _uiState.value.emailInput.trim()
        val code = _uiState.value.codeInput.trim()
        if (code.length < 4) {
            _uiState.update { it.copy(errorMessage = "Please enter the verification code sent to your email.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, statusMessage = null) }
            val result = authRepository.verifyEmailCode(email, code)
            result.onSuccess { user ->
                // Immediately hydrate remote library & series for newly authenticated account
                catalogRepository.refreshSeries()
                myListRepository.syncFromRemote()
                watchHistoryRepository.syncFromRemote()
                userProgressRepository.refreshTodaySummary()
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        authStep = AuthStep.ENTER_EMAIL,
                        codeInput = "",
                        statusMessage = "Signed in as ${user.name ?: user.email ?: "Dreaming Spanish Member"}."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.message ?: "Invalid verification code. Please try again."
                    )
                }
            }
        }
    }

    fun backToEmailStep() {
        _uiState.update { it.copy(authStep = AuthStep.ENTER_EMAIL, codeInput = "", errorMessage = null) }
    }

    fun selectLanguage(code: String) {
        viewModelScope.launch {
            authRepository.setActiveLanguage(code)
            catalogRepository.refreshCatalog(force = true)
            catalogRepository.refreshSeries()
            userProgressRepository.refreshTodaySummary()
        }
    }

    fun setShowSubtitles(show: Boolean) {
        viewModelScope.launch {
            authRepository.setShowSubtitles(show)
        }
    }

    fun clearLocalHistory() {
        viewModelScope.launch {
            watchHistoryRepository.clearLocalHistory()
            _uiState.update { it.copy(statusMessage = "Local watch cache cleared.") }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.update {
                it.copy(
                    authStep = AuthStep.ENTER_EMAIL,
                    codeInput = "",
                    statusMessage = "Signed out.",
                    errorMessage = null
                )
            }
        }
    }
}
