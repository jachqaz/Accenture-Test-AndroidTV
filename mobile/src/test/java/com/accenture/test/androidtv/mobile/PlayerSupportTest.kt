/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile

import com.accenture.test.androidtv.mobile.ui.player.pipAspect
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerSupportTest {

    @Test
    fun `unknown video size falls back to 16 by 9`() {
        assertEquals(16 to 9, pipAspect(0, 0))
        assertEquals(16 to 9, pipAspect(-1, 720))
    }

    @Test
    fun `common ratios are kept`() {
        assertEquals(1920 to 1080, pipAspect(1920, 1080))
        assertEquals(720 to 1280, pipAspect(720, 1280))
    }

    @Test
    fun `extreme ratios are clamped to what Android accepts`() {
        assertEquals(239 to 100, pipAspect(3000, 1000))
        assertEquals(100 to 239, pipAspect(1000, 3000))
    }
}
