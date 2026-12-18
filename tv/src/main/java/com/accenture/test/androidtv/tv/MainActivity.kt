/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.accenture.test.androidtv.tv.ui.AppNavigation
import com.accenture.test.androidtv.tv.ui.theme.AccentureTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AccentureTheme {
                AppNavigation()
            }
        }
    }
}
