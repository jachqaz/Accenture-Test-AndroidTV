/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Night = Color(0xFF0B0D17)
val Panel = Color(0xFF151A2B)
val PanelHigh = Color(0xFF212843)
val Violet = Color(0xFF8B6CFF)
val Teal = Color(0xFF00D1B2)
val TextHigh = Color(0xFFF5F6FA)
val TextMid = Color(0xFFB4B9CC)
val ErrorRed = Color(0xFFFF6B6B)

@Composable
fun AccentureTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet,
            onPrimary = Color.White,
            secondary = Teal,
            onSecondary = Night,
            background = Night,
            onBackground = TextHigh,
            surface = Panel,
            onSurface = TextHigh,
            surfaceVariant = PanelHigh,
            onSurfaceVariant = TextMid,
            surfaceContainer = Panel,
            error = ErrorRed,
        ),
        typography = MobileTypography,
        content = content,
    )
}
