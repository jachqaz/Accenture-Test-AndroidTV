/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv

import android.app.Application
import com.accenture.test.androidtv.core.di.coreModule
import com.accenture.test.androidtv.tv.di.tvModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TvApplication)
            modules(coreModule, tvModule)
        }
    }
}
