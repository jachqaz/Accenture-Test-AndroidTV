/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.di

import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.qoe.QoeReporter
import com.accenture.test.androidtv.core.data.local.LogQoeReporter
import com.accenture.test.androidtv.core.data.local.SharedPrefsWatchProgressStore
import com.accenture.test.androidtv.core.presentation.detail.DetailViewModel
import com.accenture.test.androidtv.core.presentation.home.HomeViewModel
import com.accenture.test.androidtv.core.presentation.player.PlayerViewModel
import com.accenture.test.androidtv.core.presentation.search.SearchViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val mobileModule = module {
    single<WatchProgressStore> { SharedPrefsWatchProgressStore(androidContext()) }
    single<QoeReporter> { LogQoeReporter() }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { SearchViewModel(get()) }
    viewModel { (id: String) -> DetailViewModel(id, get(), get()) }
    viewModel { (id: String) -> PlayerViewModel(id, get(), get()) }
}
