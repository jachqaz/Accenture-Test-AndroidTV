/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data.remote

import com.accenture.test.androidtv.core.data.CatalogRepositoryImpl
import com.accenture.test.androidtv.core.data.pickPlayableFile
import com.accenture.test.androidtv.core.data.toTitle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class ArchiveApiTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun api(callTimeoutMs: Long = 5_000): ArchiveApi {
        val client = OkHttpClient.Builder().callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS).build()
        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        return Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ArchiveApi::class.java)
    }

    @Test
    fun `search parses a real advancedsearch response with mixed value shapes`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"responseHeader":{"status":0,"QTime":3,"params":{"q":"x"}},
                  "response":{"numFound":2,"start":0,"docs":[
                    {"identifier":"Sita_Sings_the_Blues","title":"Sita Sings the Blues","year":"2008",
                     "description":["<p>An animated <b>film</b></p>","segunda"],"subject":["animation","Ramayana; music"]},
                    {"identifier":"night_walk","title":["Night Walk","Alt"],"year":1944}]}}""",
            ),
        )
        val docs = api().search("collection:feature_films", sort = "downloads desc").response.docs
        val request = server.takeRequest()
        assertEquals("/advancedsearch.php", request.requestUrl!!.encodedPath)
        assertEquals("json", request.requestUrl!!.queryParameter("output"))
        assertEquals("downloads desc", request.requestUrl!!.queryParameter("sort[]"))
        assertEquals(ArchiveApi.SEARCH_FIELDS, request.requestUrl!!.queryParameterValues("fl[]"))
        val first = docs[0].toTitle()
        assertEquals("Sita Sings the Blues", first.name)
        assertEquals(2008, first.year)
        assertEquals("An animated film segunda", first.synopsis)
        assertEquals(listOf("animation", "ramayana", "music"), first.genres)
        assertEquals("Night Walk", docs[1].toTitle().name)
        assertEquals(1944, docs[1].toTitle().year)
    }

    @Test
    fun `metadata response picks the mp4 file`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"created":1,"files":[
                  {"name":"film.mp4","source":"derivative","format":"h.264","size":"123456"},
                  {"name":"film.ogv","format":"Ogg Video","size":"99"}],
                  "metadata":{"identifier":"film","title":"Film"}}""",
            ),
        )
        val metadata = api().metadata("film")
        assertEquals("/metadata/film", server.takeRequest().requestUrl!!.encodedPath)
        assertEquals("film.mp4", pickPlayableFile("film", metadata.files))
        assertEquals("Film", metadata.metadata!!.title.firstString())
    }

    @Test
    fun `a stalled server ends in a timeout instead of waiting forever`() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        try {
            api(callTimeoutMs = 300).search("x")
            fail("expected a timeout")
        } catch (e: IOException) {
            assertTrue(e is java.io.InterruptedIOException)
        }
    }

    @Test
    fun `http errors surface as exceptions`() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        try {
            api().search("x")
            fail("expected an http error")
        } catch (e: retrofit2.HttpException) {
            assertEquals(503, e.code())
        }
    }

    @Test
    fun `home falls back to the embedded catalog when the server stalls`() = runTest {
        repeat(3) { server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)) }
        val home = CatalogRepositoryImpl(api(callTimeoutMs = 300)).home()
        assertTrue(home.offline)
    }

    @Test
    fun `download and thumbnail urls encode every segment`() {
        assertEquals("https://archive.org/download/film-1/film-1.mp4", ArchiveApi.downloadUrl("film-1", "film-1.mp4"))
        assertEquals(
            "https://archive.org/download/id/My%20Film%20%23%201.mp4",
            ArchiveApi.downloadUrl("id", "My Film # 1.mp4"),
        )
        assertEquals("https://archive.org/download/id/Pel%C3%ADcula.mp4", ArchiveApi.downloadUrl("id", "Película.mp4"))
        assertEquals("https://archive.org/download/id/dir/a%3Fb.mp4", ArchiveApi.downloadUrl("id", "dir/a?b.mp4"))
        assertEquals("https://archive.org/services/img/a%20b%23c", ArchiveApi.thumbnailUrl("a b#c"))
    }
}
