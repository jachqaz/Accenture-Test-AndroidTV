/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.player

import android.view.KeyEvent
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind

enum class PlayerAction { TOGGLE_PLAY, PLAY, PAUSE, SEEK_FORWARD, SEEK_BACK, STOP }

const val SEEK_STEP_MS = 10_000L

/** Teclas multimedia del control remoto. Devuelve null para el resto de teclas. */
fun mapKeyToAction(keyCode: Int): PlayerAction? = when (keyCode) {
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> PlayerAction.TOGGLE_PLAY
    KeyEvent.KEYCODE_MEDIA_PLAY -> PlayerAction.PLAY
    KeyEvent.KEYCODE_MEDIA_PAUSE -> PlayerAction.PAUSE
    KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> PlayerAction.SEEK_FORWARD
    KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> PlayerAction.SEEK_BACK
    KeyEvent.KEYCODE_MEDIA_STOP -> PlayerAction.STOP
    else -> null
}

// Rangos de PlaybackException.ERROR_CODE_*: 2xxx E/S, 3xxx contenedor, 4xxx decodificador, 6xxx DRM.
fun classifyError(errorCode: Int): StreamingErrorKind = when (errorCode) {
    in 2000..2999 -> StreamingErrorKind.NETWORK
    1002, in 3000..3999 -> StreamingErrorKind.SOURCE
    in 4000..4999 -> StreamingErrorKind.DECODER
    in 6000..6999 -> StreamingErrorKind.DRM
    else -> StreamingErrorKind.UNKNOWN
}
