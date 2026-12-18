/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Typography

private fun tvStyle(weight: FontWeight, size: Int, line: Int) =
    TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

// Tamaños pensados para leer a 3 metros.
val TvTypography = Typography(
    displaySmall = tvStyle(FontWeight.Bold, 40, 48),
    headlineMedium = tvStyle(FontWeight.SemiBold, 28, 36),
    titleLarge = tvStyle(FontWeight.SemiBold, 24, 30),
    titleMedium = tvStyle(FontWeight.Medium, 20, 26),
    bodyLarge = tvStyle(FontWeight.Normal, 20, 28),
    bodyMedium = tvStyle(FontWeight.Normal, 18, 26),
    labelLarge = tvStyle(FontWeight.SemiBold, 18, 24),
)
