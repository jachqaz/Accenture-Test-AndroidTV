/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.format

/** Formatea milisegundos como `m:ss` o `h:mm:ss`. */
fun formatClock(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0) / 1000)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}
