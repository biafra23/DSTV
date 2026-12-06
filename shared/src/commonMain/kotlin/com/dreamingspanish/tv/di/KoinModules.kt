package com.dreamingspanish.tv.di

import com.dreamingspanish.tv.api.DreamingSpanishAuthApi
import com.dreamingspanish.tv.api.DreamingSpanishAuthApiImpl
import com.dreamingspanish.tv.api.DreamingSpanishCatalogApi
import com.dreamingspanish.tv.api.DreamingSpanishCatalogApiImpl
import com.dreamingspanish.tv.api.DreamingSpanishUserActivityApi
import com.dreamingspanish.tv.api.DreamingSpanishUserActivityApiImpl
import com.dreamingspanish.tv.api.TokenProvider
import com.dreamingspanish.tv.api.createDreamingSpanishHttpClient
import com.dreamingspanish.tv.data.db.AppDatabase
import com.dreamingspanish.tv.data.db.QueueItemDao
import com.dreamingspanish.tv.data.db.SavedListDao
import com.dreamingspanish.tv.data.db.WatchProgressDao
import com.dreamingspanish.tv.data.repository.AuthRepositoryImpl
import com.dreamingspanish.tv.data.repository.CatalogRepositoryImpl
import com.dreamingspanish.tv.data.repository.MyListRepositoryImpl
import com.dreamingspanish.tv.data.repository.QueueRepositoryImpl
import com.dreamingspanish.tv.data.repository.UserProgressRepositoryImpl
import com.dreamingspanish.tv.data.repository.WatchHistoryRepositoryImpl
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import com.dreamingspanish.tv.domain.repository.MyListRepository
import com.dreamingspanish.tv.domain.repository.QueueRepository
import com.dreamingspanish.tv.domain.repository.TokenStorage
import com.dreamingspanish.tv.domain.repository.UserProgressRepository
import com.dreamingspanish.tv.domain.repository.WatchHistoryRepository
import com.dreamingspanish.tv.viewmodel.AuthSettingsViewModel
import com.dreamingspanish.tv.viewmodel.HistoryViewModel
import com.dreamingspanish.tv.viewmodel.HomeViewModel
import com.dreamingspanish.tv.viewmodel.MyListViewModel
import com.dreamingspanish.tv.viewmodel.ProgressViewModel
import com.dreamingspanish.tv.viewmodel.QueueViewModel
import com.dreamingspanish.tv.viewmodel.SearchViewModel
import com.dreamingspanish.tv.viewmodel.SeriesDetailViewModel
import com.dreamingspanish.tv.viewmodel.SeriesViewModel
import com.dreamingspanish.tv.viewmodel.VideoDetailViewModel
import io.ktor.client.HttpClient
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.binds
import org.koin.dsl.module

val sharedModule = module {
    // Networking
    single<HttpClient> { createDreamingSpanishHttpClient() }

    // Auth repository also serves as TokenProvider for API clients (broken cycle via lazy provider)
    single {
        AuthRepositoryImpl(
            tokenStorage = get<TokenStorage>(),
            authApiProvider = { get<DreamingSpanishAuthApi>() }
        )
    } binds arrayOf(AuthRepository::class, TokenProvider::class)

    single<DreamingSpanishAuthApi> {
        DreamingSpanishAuthApiImpl(
            httpClient = get(),
            tokenProvider = get()
        )
    }
    single<DreamingSpanishCatalogApi> {
        DreamingSpanishCatalogApiImpl(
            httpClient = get(),
            tokenProvider = get()
        )
    }
    single<DreamingSpanishUserActivityApi> {
        DreamingSpanishUserActivityApiImpl(
            httpClient = get(),
            tokenProvider = get()
        )
    }

    // Room DAOs
    single<WatchProgressDao> { get<AppDatabase>().watchProgressDao() }
    single<SavedListDao> { get<AppDatabase>().savedListDao() }
    single<QueueItemDao> { get<AppDatabase>().queueItemDao() }

    // Domain Repositories
    single<CatalogRepository> {
        CatalogRepositoryImpl(
            catalogApi = get(),
            authRepository = get()
        )
    }
    single<MyListRepository> {
        MyListRepositoryImpl(
            savedListDao = get(),
            activityApi = get(),
            authRepository = get()
        )
    }
    single<WatchHistoryRepository> {
        WatchHistoryRepositoryImpl(
            watchProgressDao = get(),
            activityApi = get(),
            authRepository = get(),
            catalogRepository = get()
        )
    }
    single<QueueRepository> { QueueRepositoryImpl(queueItemDao = get()) }
    single<UserProgressRepository> {
        UserProgressRepositoryImpl(
            activityApi = get(),
            authRepository = get()
        )
    }

    // ViewModels
    viewModel { HomeViewModel(get(), get(), get(), get(), get()) }
    viewModel { SearchViewModel(get(), get(), get()) }
    viewModel { SeriesViewModel(get()) }
    viewModel { (seriesId: String) -> SeriesDetailViewModel(seriesId, get(), get(), get()) }
    viewModel { (videoId: String) ->
        VideoDetailViewModel(videoId, get(), get(), get(), get(), get(), get())
    }
    viewModel { MyListViewModel(get(), get()) }
    viewModel { HistoryViewModel(get()) }
    viewModel { QueueViewModel(get()) }
    viewModel { ProgressViewModel(get(), get(), get()) }
    viewModel { AuthSettingsViewModel(get(), get(), get(), get(), get()) }
}
