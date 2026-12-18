/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data.local

import com.accenture.test.androidtv.core.domain.model.WatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchProgressParseTest {

    @Test
    fun `valid value is parsed`() {
        assertEquals(WatchProgress("a", 10, 100, 5), parseWatchProgress("a", "10|100|5"))
    }

    @Test
    fun `missing or damaged values are ignored`() {
        assertNull(parseWatchProgress("a", null))
        assertNull(parseWatchProgress("a", ""))
        assertNull(parseWatchProgress("a", "10|100"))
        assertNull(parseWatchProgress("a", "10|100|5|7"))
        assertNull(parseWatchProgress("a", "10|x|5"))
    }
}
