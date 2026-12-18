/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv

import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.tv.ui.home.FocusTarget
import com.accenture.test.androidtv.tv.ui.home.resolveFocusLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeFocusTest {

    private fun title(id: String) = Title(id, id)
    private val continueRail = Rail("continue", "", listOf(title("a"), title("b")))
    private val popular = Rail("popular", "Popular", listOf(title("x"), title("a"), title("c")))

    @Test
    fun `key round trips with a colon inside the title id`() {
        val target = FocusTarget("popular", "id:with:colon")
        assertEquals(target, FocusTarget.parse(target.key))
    }

    @Test
    fun `invalid keys are ignored`() {
        assertNull(FocusTarget.parse(null))
        assertNull(FocusTarget.parse("popular"))
        assertNull(FocusTarget.parse(":a"))
        assertNull(FocusTarget.parse("popular:"))
    }

    @Test
    fun `restores the exact row when a title is in two rows`() {
        val location = resolveFocusLocation(FocusTarget("popular", "a"), listOf(continueRail, popular), leadingItems = 2)!!
        assertEquals(3, location.listIndex)
        assertEquals(1, location.titleIndex)
        assertEquals("popular", location.target.railId)
    }

    @Test
    fun `falls back to the first row with the title when the row is gone`() {
        val location = resolveFocusLocation(FocusTarget("recent", "a"), listOf(continueRail, popular), leadingItems = 1)!!
        assertEquals("continue", location.target.railId)
        assertEquals(1, location.listIndex)
        assertEquals(0, location.titleIndex)
    }

    @Test
    fun `returns null when no row has the title`() {
        assertNull(resolveFocusLocation(FocusTarget("popular", "zzz"), listOf(popular), leadingItems = 1))
        assertNull(resolveFocusLocation(null, listOf(popular), leadingItems = 1))
    }
}
