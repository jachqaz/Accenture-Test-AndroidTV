/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data

import com.accenture.test.androidtv.core.data.remote.FileDto
import com.accenture.test.androidtv.core.data.remote.SearchResponseDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MappersTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun `doc with list values and html maps to a clean title`() {
        val raw = """{"response":{"docs":[{"identifier":"x1","title":["Night <b>Walk</b>","Alt"],
            "year":"1944-05-01","description":["<p>Uno</p>","dos"],"subject":"Crime; Noir;crime"}]}}"""
        val title = json.decodeFromString<SearchResponseDto>(raw).response.docs.single().toTitle()
        assertEquals("Night <b>Walk</b>", title.name)
        assertEquals(1944, title.year)
        assertEquals("Uno dos", title.synopsis)
        assertEquals(listOf("crime", "noir"), title.genres)
        assertEquals("https://archive.org/services/img/x1", title.posterUrl)
    }

    @Test
    fun `doc without title falls back to the identifier`() {
        val doc = json.decodeFromString<SearchResponseDto>("""{"response":{"docs":[{"identifier":"abc"}]}}""")
        assertEquals("abc", doc.response.docs.single().toTitle().name)
    }

    @Test
    fun `pickPlayableFile prefers the id named mp4`() {
        val files = listOf(
            FileDto("other.mp4", "h.264", "500"),
            FileDto("film.mp4", "h.264", "100"),
        )
        assertEquals("film.mp4", pickPlayableFile("film", files))
    }

    @Test
    fun `pickPlayableFile skips oversized and non video files`() {
        val files = listOf(
            FileDto("huge.mp4", "h.264 MPEG4", "4000000000"),
            FileDto("medium.mp4", "h.264 MPEG4", "500000000"),
            FileDto("small.mp4", "h.264 MPEG4", "100"),
            FileDto("sound.mp3", "VBR MP3", "50"),
        )
        assertEquals("medium.mp4", pickPlayableFile("film", files))
        assertNull(pickPlayableFile("film", files.takeLast(1)))
    }
}
