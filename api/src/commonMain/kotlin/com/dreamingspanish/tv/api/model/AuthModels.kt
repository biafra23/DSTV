package com.dreamingspanish.tv.api.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class EphemeralAccountResponse(
    val token: String
)

@Serializable
data class SignInRequest(
    val email: String
)

@Serializable
data class SignInResponse(
    val loginWithCodeEnabled: Boolean = true,
    val message: String? = null
)

@Serializable
data class VerifyRequest(
    val email: String,
    val code: String
)

@Serializable
data class VerifyResponse(
    val token: String
)

@Serializable
data class UserResponse(
    val user: UserDto
)

@Serializable
data class SubscriptionDto(
    val hasStripeSubscription: Boolean = false,
    val isActive: Boolean = false,
    val plan: String? = null,
    val isAccountManager: Boolean = false,
    val scheduledDowngradeLanguages: JsonElement? = null,
    val languages: List<String> = emptyList(),
    val cancelAtDateEnd: Boolean = false,
    val currentPeriodEnd: String? = null,
    val lastLanguageSwitchAt: String? = null,
    val hasScheduledDowngrade: Boolean = false,
    val platform: String? = null
)

@Serializable
data class ExternalTimeSummaryDto(
    val timeSeconds: Double = 0.0,
    val itemCount: Int = 0,
    val language: String? = null
)

@Serializable
data class UserDto(
    @SerialName("_id")
    val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val name: String? = null,
    val username: String? = null,
    val pictureUrl: String? = null,
    val verified: Boolean = false,
    val managedBy: String? = null,
    val hasManagedUsers: Boolean = false,
    val parentalControls: Boolean = false,
    val finishedOnboarding: Boolean = false,
    val isPremium: Boolean = false,
    val subscriptionStatusNew: String? = null,
    val subscription: SubscriptionDto? = null,
    val subscriptions: JsonElement? = null,
    val watchTime: Double = 0.0,
    val externalTimeSeconds: Double = 0.0,
    val dailyGoalSeconds: Double = 900.0,
    val preferredLanguage: String? = null,
    val language: String? = null,
    val timezone: Double? = null,
    val dailyGoals: Map<String, Double>? = null,
    val watchTimes: Map<String, Double>? = null,
    val cumulativeWatchTimes: Map<String, Double>? = null,
    val externalTimeSummary: Map<String, ExternalTimeSummaryDto>? = null,
    val flags: JsonElement? = null,
    val abTests: JsonElement? = null
) {
    val resolvedId: String
        get() = id.ifBlank { userId }

    val hasActivePremium: Boolean
        get() = isPremium ||
            subscription?.isActive == true ||
            subscription?.plan.equals("premium", ignoreCase = true) ||
            subscriptionStatusNew.equals("active", ignoreCase = true) ||
            subscriptionStatusNew.equals("trialing", ignoreCase = true) ||
            subscriptionStatusNew.equals("premium", ignoreCase = true)
}

@Serializable
data class UserProfileResponse(
    val name: String? = null,
    val username: String? = null,
    val pictureUrl: String? = null,
    val level: Int? = null,
    val totalSeconds: Double = 0.0,
    val dailyStreak: Int = 0,
    val bestWeeklyStreak: Int = 0,
    val hoursThisMonth: Double = 0.0,
    val isPrivate: Boolean = false
)
