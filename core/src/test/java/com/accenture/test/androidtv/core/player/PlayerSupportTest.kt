/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.player

import com.accenture.test.androidtv.core.format.formatClock
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerSupportTest {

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