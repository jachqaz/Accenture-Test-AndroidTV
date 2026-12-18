/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data

import com.accenture.test.androidtv.core.data.remote.ArchiveApi
import com.accenture.test.androidtv.core.data.remote.DocDto
import com.accenture.test.androidtv.core.data.remote.FileDto
import com.accenture.test.androidtv.core.data.remote.MetadataResponseDto
import com.accenture.test.androidtv.core.data.remote.SearchBodyDto
import com.accenture.test.androidtv.core.data.remote.SearchResponseDto
import com.accenture.test.androidtv.core.domain.model.StreamType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private class FakeArchiveApi : ArchiveApi {
    var failSearch = false
    var searchCalls = 0
    var metadata = MetadataResponseDto()
    var lastQuery = ""
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun search(query: String, fields: List<String>, sort: String?, rows: Int, output: String): SearchResponseDto {
        searchCalls++
        lastQuery = query
        gate?.await()
        if (failSearch) throw IOException("sin red")
        return SearchResponseDto(SearchBodyDto(listOf(DocDto("film-1", JsonPrimitive("Film One"), JsonPrimitive("1950")))))
    }

    override suspend fun metadata(id: String) = metadata
}

class CatalogRepositoryImplTest {

    private val api = FakeArchiveApi()
    private var now = 0L
    private val repository = CatalogRepositoryImpl(api, clock = { now }, cacheTtlMs = 1_000)

    @Test
    fun `home returns remote rails plus the streaming tests rail`() = runTest {
        val home = repository.home()
        assertFalse(home.offline)
        assertEquals(listOf("popular", "classics", "recent", DemoCatalog.RAIL_ID), home.rails.map { it.id })
        assertEquals("Film One", home.rails.first().titles.first().name)
        assertEquals(1950, home.rails.first().titles.first().year)
    }

    @Test
    fun `home falls back to the embedded catalog when the network fails`() = runTest {
        api.failSearch = true
        val home = repository.home()
        assertTrue(home.offline)
        assertTrue(home.rails.flatMap { it.titles }.any { it.id == "demo-hls" })
    }

    @Test
    fun `home is cached until the ttl expires`() = runTest {
        repository.home()
        val calls = api.searchCalls
        repository.home()
        assertEquals(calls, api.searchCalls)
        now = 2_000
        repository.home()
        assertTrue(api.searchCalls > calls)
    }

    @Test
    fun `offline result is cached briefly so the requests are not repeated`() = runTest {
        val offlineRepository = CatalogRepositoryImpl(api, clock = { now })
        api.failSearch = true
        offlineRepository.home()
        val calls = api.searchCalls
        offlineRepository.home()
        assertEquals(calls, api.searchCalls)
        now = CatalogRepositoryImpl.PARTIAL_TTL_MS + 1
        offlineRepository.home()
        assertTrue(api.searchCalls > calls)
    }

    @Test
    fun `concurrent home calls share one load`() = runTest {
        api.gate = CompletableDeferred()
        val first = async { repository.home() }
        val second = async { repository.home() }
        runCurrent()
        api.gate!!.complete(Unit)
        awaitAll(first, second)
        assertEquals(3, api.searchCalls)
    }

    @Test
    fun `search strips query operators and merges embedded titles`() = runTest {
        val results = repository.search("angel [one] AND (x)")
        assertTrue(api.lastQuery.endsWith("title:(angel one AND x)"))
        assertTrue(results.any { it.id == "film-1" })
        assertTrue(repository.search("   ").isEmpty())
        assertTrue(repository.search("Angel One").any { it.id == "demo-hls" })
    }

    @Test
    fun `title resolves a progressive source from metadata`() = runTest {
        repository.home()
        api.metadata = MetadataResponseDto(listOf(FileDto("film-1.mp4", "h.264", "1000")))
        val title = repository.title("film-1")
        assertNotNull(title)
        assertEquals(StreamType.PROGRESSIVE, title!!.source!!.type)
        assertEquals("https://archive.org/download/film-1/film-1.mp4", title.source!!.url)
    }

    @Test
    fun `title keeps drm config for embedded widevine streams`() = runTest {
        val title = repository.title("demo-widevine-dash")
        assertEquals(DemoCatalog.WIDEVINE_LICENSE_URL, title!!.source!!.drm!!.licenseUrl)
    }

    @Test
    fun `unknown title without metadata is null`() = runTest {
        assertNull(repository.title("missing"))
    }
}
