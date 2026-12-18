/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.di

import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.qoe.QoeReporter
import com.accenture.test.androidtv.tv.data.LogQoeReporter
import com.accenture.test.androidtv.tv.data.SharedPrefsWatchProgressStore
import com.accenture.test.androidtv.tv.ui.detail.DetailViewModel
import com.accenture.test.androidtv.tv.ui.home.HomeViewModel
import com.accenture.test.androidtv.tv.ui.player.PlayerViewModel
import com.accenture.test.androidtv.tv.ui.search.SearchViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val tvModule = module {
    single<WatchProgressStore> { SharedPrefsWatchProgressStore(androidContext()) }
    single<QoeReporter> { LogQoeReporter() }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { (id: String) -> DetailViewModel(id, get(), get()) }
    viewModel { (id: String) -> PlayerViewModel(id, get(), get()) }
}
