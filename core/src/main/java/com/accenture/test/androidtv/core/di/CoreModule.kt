/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.di

import com.accenture.test.androidtv.core.data.CatalogRepositoryImpl
import com.accenture.test.androidtv.core.data.remote.ArchiveApi
import com.accenture.test.androidtv.core.domain.recommendation.RecommendationEngine
import com.accenture.test.androidtv.core.domain.recommendation.RuleBasedRecommendationEngine
import com.accenture.test.androidtv.core.domain.repository.CatalogRepository
import com.accenture.test.androidtv.core.domain.usecase.GetHomeUseCase
import com.accenture.test.androidtv.core.domain.usecase.GetRecommendationsUseCase
import com.accenture.test.androidtv.core.domain.usecase.GetTitleUseCase
import com.accenture.test.androidtv.core.domain.usecase.SearchTitlesUseCase
import com.accenture.test.androidtv.core.qoe.RetryPolicy
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

private const val CALL_TIMEOUT_SECONDS = 8L

/** El módulo que usa la app debe aportar un `WatchProgressStore`. */
val coreModule = module {
    single { Json { ignoreUnknownKeys = true; isLenient = true } }
    single {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
    single<ArchiveApi> {
        Retrofit.Builder()
            .baseUrl(ArchiveApi.BASE_URL)
            .client(get())
            .addConverterFactory(get<Json>().asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ArchiveApi::class.java)
    }
    single<CatalogRepository> { CatalogRepositoryImpl(get()) }
    single<RecommendationEngine> { RuleBasedRecommendationEngine() }
    single { RetryPolicy() }
    factory { GetHomeUseCase(get()) }
    factory { SearchTitlesUseCase(get()) }
    factory { GetTitleUseCase(get()) }
    factory { GetRecommendationsUseCase(get(), get(), get()) }
}
