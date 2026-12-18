/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv

import android.view.KeyEvent
import com.accenture.test.androidtv.tv.ui.player.PlayerAction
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
}
