/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.domain

import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.model.WatchProgress
import com.accenture.test.androidtv.core.domain.recommendation.RuleBasedRecommendationEngine
import com.accenture.test.androidtv.core.domain.repository.CatalogRepository
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.domain.usecase.GetRecommendationsUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class CountingRepository : CatalogRepository {
    var homeCalls = 0
    override suspend fun home(): HomeContent {
        homeCalls++
        return HomeContent(emptyList(), offline = true)
    }
    override suspend fun search(query: String) = emptyList<Title>()
    override suspend fun title(id: String): Title? = null
}

private object EmptyProgress : WatchProgressStore {
    override fun get(titleId: String): WatchProgress? = null
    override fun save(progress: WatchProgress) = Unit
    override fun recent(limit: Int) = emptyList<WatchProgress>()
}

class GetRecommendationsUseCaseTest {

    @Test
    fun `uses the given home without asking the repository again`() = runTest {
        val repository = CountingRepository()
        val useCase = GetRecommendationsUseCase(repository, EmptyProgress, RuleBasedRecommendationEngine())
        val home = HomeContent(listOf(Rail("r", "R", listOf(Title("one", "One", 1950)))), offline = false)
        val result = useCase(home = home)
        assertEquals(0, repository.homeCalls)
        assertTrue(result.all { it.id == "one" })
    }

    @Test
    fun `asks the repository when no home is given`() = runTest {
        val repository = CountingRepository()
        GetRecommendationsUseCase(repository, EmptyProgress, RuleBasedRecommendationEngine())()
        assertEquals(1, repository.homeCalls)
    }
}
