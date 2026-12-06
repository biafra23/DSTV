package com.dreamingspanish.tv.data

import android.content.Context
import android.content.SharedPreferences
import com.dreamingspanish.tv.api.DreamingSpanishEndpoints
import com.dreamingspanish.tv.domain.repository.TokenStorage

class AndroidTokenStorage(context: Context) : TokenStorage {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getAuthToken(): String? = prefs.getString(KEY_AUTH_TOKEN, null)

    override fun saveAuthToken(token: String?) {
        prefs.edit().apply {
            if (token.isNullOrBlank()) remove(KEY_AUTH_TOKEN) else putString(KEY_AUTH_TOKEN, token)
        }.apply()
    }

    override fun getEphemeralToken(): String? = prefs.getString(KEY_EPHEMERAL_TOKEN, null)

    override fun saveEphemeralToken(token: String?) {
        prefs.edit().apply {
            if (token.isNullOrBlank()) remove(KEY_EPHEMERAL_TOKEN) else putString(KEY_EPHEMERAL_TOKEN, token)
        }.apply()
    }

    override fun getActiveLanguage(): String =
        prefs.getString(KEY_ACTIVE_LANGUAGE, DreamingSpanishEndpoints.DEFAULT_LANGUAGE)
            ?: DreamingSpanishEndpoints.DEFAULT_LANGUAGE

    override fun saveActiveLanguage(language: String) {
        prefs.edit().putString(KEY_ACTIVE_LANGUAGE, language).apply()
    }

    override fun getHideWatched(): Boolean = prefs.getBoolean(KEY_HIDE_WATCHED, false)

    override fun saveHideWatched(hideWatched: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_WATCHED, hideWatched).apply()
    }

    override fun getShowSubtitles(): Boolean = prefs.getBoolean(KEY_SHOW_SUBTITLES, false)

    override fun saveShowSubtitles(showSubtitles: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_SUBTITLES, showSubtitles).apply()
    }

    companion object {
        private const val PREFS_NAME = "dreamingspanish_tv_auth"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_EPHEMERAL_TOKEN = "ephemeral_token"
        private const val KEY_ACTIVE_LANGUAGE = "active_language"
        private const val KEY_HIDE_WATCHED = "hide_watched"
        private const val KEY_SHOW_SUBTITLES = "show_subtitles"
    }
}
