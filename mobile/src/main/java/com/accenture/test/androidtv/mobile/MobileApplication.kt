/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile

import android.app.Application
import com.accenture.test.androidtv.core.di.coreModule
import com.accenture.test.androidtv.mobile.di.mobileModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MobileApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MobileApplication)
            modules(coreModule, mobileModule)
        }
    }
}
