package com.dreamingspanish.tv

import android.app.Application
import com.dreamingspanish.tv.di.platformModule
import com.dreamingspanish.tv.di.tvAppModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TvApplication)
            modules(tvAppModules + platformModule())
        }
    }
}
