/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.player

import androidx.media3.common.Player
import com.accenture.test.androidtv.core.qoe.RetryPolicy
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackStateMachineTest {

    private val machine = PlaybackStateMachine(RetryPolicy(maxAttempts = 3, baseDelayMs = 1_000))

    @Test
    fun `starts buffering and becomes ready`() {
        assertEquals(PlaybackUiState.Buffering, machine.state)
        machine.onPlaybackStateChanged(Player.STATE_READY)
        assertEquals(PlaybackUiState.Ready, machine.state)
    }

    @Test
    fun `network error retries with growing waits and then fails`() {
        assertEquals(1_000L, machine.onError(2001, "IO", null))
        assertEquals(PlaybackUiState.Retrying(1, 3), machine.state)
        assertEquals(2_000L, machine.onError(2001, "IO", null))
        assertEquals(4_000L, machine.onError(2001, "IO", null))
        assertNull(machine.onError(2001, "IO", null))
        assertEquals(PlaybackUiState.Failed(StreamingErrorKind.NETWORK, "IO"), machine.state)
    }

    @Test
    fun `buffering does not hide a retry and ready resets the attempts`() {
        machine.onError(2001, "IO", null)
        machine.onPlaybackStateChanged(Player.STATE_BUFFERING)
        assertTrue(machine.state is PlaybackUiState.Retrying)
        machine.onPlaybackStateChanged(Player.STATE_READY)
        assertEquals(1_000L, machine.onError(2001, "IO", null))
        assertEquals(PlaybackUiState.Retrying(1, 3), machine.state)
    }

    @Test
    fun `failed is final until reset`() {
        assertNull(machine.onError(2004, "HTTP", 404))
        machine.onPlaybackStateChanged(Player.STATE_READY)
        assertEquals(PlaybackUiState.Failed(StreamingErrorKind.UNAVAILABLE, "HTTP"), machine.state)
        machine.reset()
        assertEquals(PlaybackUiState.Buffering, machine.state)
    }

    @Test
    fun `license network error retries once`() {
        assertEquals(1_000L, machine.onError(6004, "DRM", null))
        assertEquals(PlaybackUiState.Retrying(1, 1), machine.state)
        assertNull(machine.onError(6004, "DRM", null))
        assertEquals(PlaybackUiState.Failed(StreamingErrorKind.DRM_NETWORK, "DRM"), machine.state)
    }
}
