/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.presentation

import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.StreamSource
import com.accenture.test.androidtv.core.domain.model.StreamType
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.model.WatchProgress
import com.accenture.test.androidtv.core.domain.recommendation.RuleBasedRecommendationEngine
import com.accenture.test.androidtv.core.domain.repository.CatalogRepository
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.domain.usecase.GetHomeUseCase
import com.accenture.test.androidtv.core.domain.usecase.GetRecommendationsUseCase
import com.accenture.test.androidtv.core.domain.usecase.GetTitleUseCase
import com.accenture.test.androidtv.core.domain.usecase.SearchTitlesUseCase
import com.accenture.test.androidtv.core.presentation.detail.DetailUiState
import com.accenture.test.androidtv.core.presentation.detail.DetailViewModel
import com.accenture.test.androidtv.core.presentation.home.HomeUiState
import com.accenture.test.androidtv.core.presentation.home.HomeViewModel
import com.accenture.test.androidtv.core.presentation.search.SearchUiState
import com.accenture.test.androidtv.core.presentation.search.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private val STREAM = StreamSource("https://example.org/a.mp4", StreamType.PROGRESSIVE)
private val ONE = Title("one", "One", 1950, genres = listOf("noir"), source = STREAM)
private val TWO = Title("two", "Two", 1951, genres = listOf("noir"), source = STREAM)

private class FakeRepository : CatalogRepository {
    var fail = false
    var results = listOf(ONE, TWO)
    override suspend fun home() = HomeContent(listOf(Rail("r", "R", listOf(ONE, TWO))), offline = false)
    override suspend fun search(query: String): List<Title> {
        if (fail) throw IOException("sin red")
        return results.filter { it.name.contains(query, ignoreCase = true) }
    }
    override suspend fun title(id: String): Title? {
        if (fail) throw IOException("sin red")
        return results.firstOrNull { it.id == id }
    }
}

private class FakeProgress(var entries: List<WatchProgress> = emptyList()) : WatchProgressStore {
    override fun get(titleId: String) = entries.firstOrNull { it.titleId == titleId }
    override fun save(progress: WatchProgress) {
        entries = listOf(progress) + entries.filter { it.titleId != progress.titleId }
    }
    override fun recent(limit: Int) = entries.sortedByDescending { it.updatedAtMs }.take(limit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val progress = FakeProgress()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `search emits results after the debounce and handles errors`() = runTest(dispatcher) {
        val viewModel = SearchViewModel(SearchTitlesUseCase(repository))
        backgroundScope.launch { viewModel.state.collect() }
        advanceUntilIdle()
        assertEquals(SearchUiState.Idle, viewModel.state.value)

        viewModel.onQueryChange("one")
        advanceTimeBy(SearchViewModel.DEBOUNCE_MS - 1)
        assertEquals(SearchUiState.Idle, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(SearchUiState.Results(listOf(ONE)), viewModel.state.value)

        viewModel.onQueryChange("zzz")
        advanceUntilIdle()
        assertEquals(SearchUiState.NoResults("zzz"), viewModel.state.value)

        repository.fail = true
        viewModel.onQueryChange("one")
        advanceUntilIdle()
        assertEquals(SearchUiState.Error, viewModel.state.value)
    }

    @Test
    fun `home shows continue watching before the catalog rails`() = runTest(dispatcher) {
        progress.entries = listOf(WatchProgress("two", 50, 100, 10), WatchProgress("one", 99, 100, 5))
        val viewModel = HomeViewModel(
            GetHomeUseCase(repository),
            GetRecommendationsUseCase(repository, progress, RuleBasedRecommendationEngine()),
            progress,
        )
        advanceUntilIdle()
        val content = viewModel.state.value as HomeUiState.Content
        assertEquals(HomeViewModel.RAIL_CONTINUE, content.rails.first().id)
        assertEquals(listOf("two"), content.rails.first().titles.map { it.id })
        assertEquals(0.5f, content.progress.getValue("two"), 0.001f)
        assertTrue(content.rails.any { it.id == "r" })
    }

    @Test
    fun `detail exposes the resume position and not found`() = runTest(dispatcher) {
        progress.entries = listOf(WatchProgress("one", 30_000, 100_000, 1))
        val found = DetailViewModel("one", GetTitleUseCase(repository), progress)
        val missing = DetailViewModel("nope", GetTitleUseCase(repository), progress)
        advanceUntilIdle()
        assertEquals(DetailUiState.Content(ONE, 30_000L), found.state.value)
        assertEquals(DetailUiState.NotFound, missing.state.value)
        assertNull(progress.get("one")?.takeIf { it.isFinished })
    }
}
