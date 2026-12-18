/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui.player

private const val MAX_RATIO = 2.39
private const val DEFAULT_WIDTH = 16
private const val DEFAULT_HEIGHT = 9

/** Relación ancho:alto para la ventana flotante; Android solo acepta entre 1:2.39 y 2.39:1. */
fun pipAspect(width: Int, height: Int): Pair<Int, Int> {
    if (width <= 0 || height <= 0) return DEFAULT_WIDTH to DEFAULT_HEIGHT
    val ratio = width.toDouble() / height
    return when {
        ratio > MAX_RATIO -> 239 to 100
        ratio < 1 / MAX_RATIO -> 100 to 239
        else -> width to height
    }
}
