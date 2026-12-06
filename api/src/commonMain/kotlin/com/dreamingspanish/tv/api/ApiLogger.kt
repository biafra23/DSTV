package com.dreamingspanish.tv.api

internal expect fun logApiWarning(tag: String, message: String)
internal expect fun logApiError(tag: String, message: String, throwable: Throwable? = null)
