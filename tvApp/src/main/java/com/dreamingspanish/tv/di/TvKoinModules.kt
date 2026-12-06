package com.dreamingspanish.tv.di

import org.koin.dsl.module

/**
 * TV app-specific Koin bindings.
 * All ViewModels, repositories, DAOs, and Ktor API clients live in [sharedModule].
 */
val tvViewModelModule = module {
    // Reserved for TV-only bindings if needed in the future.
}

val tvAppModules = listOf(sharedModule, tvViewModelModule)
