/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@Composable
fun AccentureTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            onPrimary = Color.White,
            secondary = Teal,
            background = Night,
            onBackground = TextHigh,
            surface = Panel,
            onSurface = TextHigh,
            surfaceVariant = PanelHigh,
            onSurfaceVariant = TextMid,
            error = ErrorRed,
        ),
        typography = TvTypography,
        content = content,
    )
}
