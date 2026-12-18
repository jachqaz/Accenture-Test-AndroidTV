/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.player

import androidx.media3.common.Player
import com.accenture.test.androidtv.core.qoe.RetryPolicy

/** Estado de reproducción y decisión de reintento, sin depender de ExoPlayer para poder probarlo en la JVM. */
class PlaybackStateMachine(private val retryPolicy: RetryPolicy) {

    var state: PlaybackUiState = PlaybackUiState.Buffering
        private set

    private var attempt = 0

    fun onPlaybackStateChanged(playbackState: Int) {
        val current = state
        if (current is PlaybackUiState.Failed) return
        when (playbackState) {
            Player.STATE_READY -> {
                attempt = 0
                state = PlaybackUiState.Ready
            }
            Player.STATE_BUFFERING -> if (current !is PlaybackUiState.Retrying) state = PlaybackUiState.Buffering
            else -> Unit
        }
    }

    /** Devuelve la espera en ms antes de reintentar, o null si el error es definitivo y el estado pasa a Failed. */
    fun onError(errorCode: Int, errorCodeName: String, httpStatus: Int?): Long? {
        val kind = classifyError(errorCode, httpStatus)
        val wait = retryPolicy.nextDelayMs(kind, attempt)
        if (wait == null) {
            state = PlaybackUiState.Failed(kind, errorCodeName)
            return null
        }
        attempt++
        state = PlaybackUiState.Retrying(attempt, retryPolicy.limitFor(kind))
        return wait
    }

    fun reset() {
        attempt = 0
        state = PlaybackUiState.Buffering
    }
}
