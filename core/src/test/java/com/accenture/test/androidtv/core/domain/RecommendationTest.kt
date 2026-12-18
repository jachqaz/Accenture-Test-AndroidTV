/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.domain

import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.model.WatchProgress
import com.accenture.test.androidtv.core.domain.recommendation.RecommendationContext
import com.accenture.test.androidtv.core.domain.recommendation.RecommendationEngine
import com.accenture.test.androidtv.core.domain.recommendation.RuleBasedRecommendationEngine
import com.accenture.test.androidtv.core.domain.repository.CatalogRepository
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.domain.usecase.GetRecommendationsUseCase
import com.accenture.test.androidtv.core.domain.usecase.SearchTitlesUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationTest {

    private val noir = Title("a", "A", 1944, genres = listOf("noir", "crime"))
    private val sameGenre = Title("b", "B", 1990, genres = listOf("noir"))
    private val sameYear = Title("c", "C", 1945, genres = listOf("comedy"))
    private val unrelated = Title("d", "D", 2010, genres = listOf("scifi"))
    private val all = listOf(noir, sameGenre, sameYear, unrelated)

    private class FakeRepository(private val titles: List<Title>) : CatalogRepository {
        var searched = false
        override suspend fun home() = HomeContent(listOf(Rail("r", "R", titles)), offline = false)
        override suspend fun search(query: String): List<Title> {
            searched = true
            return titles
        }
        override suspend fun title(id: String) = titles.firstOrNull { it.id == id }
    }

    private class FakeProgress(private val entries: List<WatchProgress>) : WatchProgressStore {
        override fun get(titleId: String) = entries.firstOrNull { it.titleId == titleId }
        override fun save(progress: WatchProgress) = Unit
        override fun recent(limit: Int) = entries.take(limit)
    }

    @Test
    fun `ranks by shared genres then year proximity and excludes the seed`() = runTest {
        val result = RuleBasedRecommendationEngine()
            .recommend(RecommendationContext(listOf("a"), noir), all, 3)
        assertEquals(listOf("b", "c", "d"), result.map { it.id })
    }

    @Test
    fun `without history keeps catalog order`() = runTest {
        val result = RuleBasedRecommendationEngine().recommend(RecommendationContext(), all, 2)
        assertEquals(listOf("a", "b"), result.map { it.id })
    }

    @Test
    fun `use case falls back to rules when the provider fails`() = runTest {
        val failing = object : RecommendationEngine {
            override suspend fun recommend(context: RecommendationContext, candidates: List<Title>, limit: Int): List<Title> =
                error("proveedor caído")
        }
        val progress = FakeProgress(listOf(WatchProgress("a", 10, 100, 1)))
        val result = GetRecommendationsUseCase(FakeRepository(all), progress, failing)(limit = 2)
        assertEquals(listOf("b", "c"), result.map { it.id })
    }

    @Test
    fun `blank search does not hit the repository`() = runTest {
        val repository = FakeRepository(all)
        assertTrue(SearchTitlesUseCase(repository)("  ").isEmpty())
        assertEquals(false, repository.searched)
    }

    @Test
    fun `watch progress reports fraction and finished state`() {
        assertEquals(0.5f, WatchProgress("a", 50, 100, 0).fraction, 0.001f)
        assertTrue(WatchProgress("a", 96, 100, 0).isFinished)
        assertEquals(0f, WatchProgress("a", 5, 0, 0).fraction, 0f)
    }
}
