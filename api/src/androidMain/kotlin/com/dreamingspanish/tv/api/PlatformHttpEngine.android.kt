package com.dreamingspanish.tv.api

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO

actual fun createPlatformHttpEngine(): HttpClientEngine = CIO.create {
    requestTimeout = 30_000
}
