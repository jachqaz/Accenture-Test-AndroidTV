/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.domain.usecase

import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.recommendation.RecommendationContext
import com.accenture.test.androidtv.core.domain.recommendation.RecommendationEngine
import com.accenture.test.androidtv.core.domain.recommendation.RuleBasedRecommendationEngine
import com.accenture.test.androidtv.core.domain.repository.CatalogRepository
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import kotlinx.coroutines.CancellationException

class GetHomeUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke(): HomeContent = repository.home()
}

class SearchTitlesUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke(query: String): List<Title> =
        if (query.isBlank()) emptyList() else repository.search(query)
}

class GetTitleUseCase(private val repository: CatalogRepository) {
    suspend operator fun invoke(id: String): Title? = repository.title(id)
}

/** Si el proveedor principal falla, cae a las reglas locales. */
class GetRecommendationsUseCase(
    private val repository: CatalogRepository,
    private val progress: WatchProgressStore,
    private val engine: RecommendationEngine,
    private val fallback: RecommendationEngine = RuleBasedRecommendationEngine(),
) {
    suspend operator fun invoke(limit: Int = DEFAULT_LIMIT, home: HomeContent? = null): List<Title> {
        val candidates = (home ?: repository.home()).rails.flatMap { it.titles }
        val recent = progress.recent(RECENT_WINDOW)
        val lastWatched = recent.firstOrNull()?.let { entry -> candidates.firstOrNull { it.id == entry.titleId } }
        val context = RecommendationContext(recent.map { it.titleId }, lastWatched)
        return try {
            engine.recommend(context, candidates, limit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallback.recommend(context, candidates, limit)
        }
    }

    private companion object {
        const val DEFAULT_LIMIT = 12
        const val RECENT_WINDOW = 20
    }
}
