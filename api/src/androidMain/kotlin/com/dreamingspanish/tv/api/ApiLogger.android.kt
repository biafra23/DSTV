package com.dreamingspanish.tv.api

import android.util.Log

internal actual fun logApiWarning(tag: String, message: String) {
    runCatching { Log.w(tag, message) }
        .onFailure { println("W/$tag: $message") }
}

internal actual fun logApiError(tag: String, message: String, throwable: Throwable?) {
    runCatching {
        if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
    }.onFailure {
        println("E/$tag: $message ${throwable?.message.orEmpty()}")
    }
}
