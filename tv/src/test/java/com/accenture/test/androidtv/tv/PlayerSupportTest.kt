/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv

import android.view.KeyEvent
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind
import com.accenture.test.androidtv.tv.ui.formatClock
import com.accenture.test.androidtv.tv.ui.player.PlayerAction
import com.accenture.test.androidtv.tv.ui.player.classifyError
import com.accenture.test.androidtv.tv.ui.player.mapKeyToAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerSupportTest {

    @Test
    fun `media keys map to player actions`() {
        assertEquals(PlayerAction.TOGGLE_PLAY, mapKeyToAction(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertEquals(PlayerAction.SEEK_FORWARD, mapKeyToAction(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD))
        assertEquals(PlayerAction.SEEK_BACK, mapKeyToAction(KeyEvent.KEYCODE_MEDIA_REWIND))
        assertEquals(PlayerAction.STOP, mapKeyToAction(KeyEvent.KEYCODE_MEDIA_STOP))
    }

    @Test
    fun `d-pad keys are left to the focus system`() {
        assertNull(mapKeyToAction(KeyEvent.KEYCODE_DPAD_LEFT))
        assertNull(mapKeyToAction(KeyEvent.KEYCODE_DPAD_CENTER))
        assertNull(mapKeyToAction(KeyEvent.KEYCODE_BACK))
    }

    @Test
    fun `playback error codes are classified by range`() {
        assertEquals(StreamingErrorKind.NETWORK, classifyError(2001))
        assertEquals(StreamingErrorKind.SOURCE, classifyError(3002))
        assertEquals(StreamingErrorKind.SOURCE, classifyError(1002))
        assertEquals(StreamingErrorKind.DECODER, classifyError(4001))
        assertEquals(StreamingErrorKind.DRM, classifyError(6002))
        assertEquals(StreamingErrorKind.UNKNOWN, classifyError(1000))
    }

    @Test
    fun `clock formatting handles minutes and hours`() {
        assertEquals("0:00", formatClock(-5))
        assertEquals("1:05", formatClock(65_000))
        assertEquals("1:02:03", formatClock(3_723_000))
    }
}
