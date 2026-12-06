package com.dreamingspanish.tv.di

import androidx.room.Room
import com.dreamingspanish.tv.data.AndroidTokenStorage
import com.dreamingspanish.tv.data.db.AppDatabase
import com.dreamingspanish.tv.domain.repository.TokenStorage
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<AppDatabase> {
        val ctx = androidContext()
        Room.databaseBuilder<AppDatabase>(
            context = ctx,
            name = ctx.getDatabasePath(AppDatabase.DATABASE_NAME).absolutePath
        ).build()
    }
    single<TokenStorage> { AndroidTokenStorage(androidContext()) }
}
