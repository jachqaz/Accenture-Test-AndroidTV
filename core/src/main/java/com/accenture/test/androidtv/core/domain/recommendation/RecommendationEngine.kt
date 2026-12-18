/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.domain.recommendation

import com.accenture.test.androidtv.core.domain.model.Title
import kotlin.math.abs

data class RecommendationContext(
    val watchedIds: List<String> = emptyList(),
    val lastWatched: Title? = null,
)

/**
 * Punto de extensión de IA. Un proveedor externo (por ejemplo Jev) implementa esta interfaz;
 * [RuleBasedRecommendationEngine] es la alternativa local y el fallback.
 */
interface RecommendationEngine {
    suspend fun recommend(context: RecommendationContext, candidates: List<Title>, limit: Int): List<Title>
}

class RuleBasedRecommendationEngine : RecommendationEngine {

    override suspend fun recommend(
        context: RecommendationContext,
        candidates: List<Title>,
        limit: Int,
    ): List<Title> {
        val seed = context.lastWatched
        return candidates
            .filter { it.id !in context.watchedIds && it.id != seed?.id }
            .distinctBy { it.id }
            .sortedByDescending { score(seed, it) }
            .take(limit)
    }

    private fun score(seed: Title?, candidate: Title): Int {
        if (seed == null) return 0
        val sharedGenres = candidate.genres.count { it in seed.genres }
        val yearBonus = if (seed.year != null && candidate.year != null) {
            (YEAR_WINDOW - abs(seed.year - candidate.year)).coerceAtLeast(0)
        } else {
            0
        }
        return sharedGenres * GENRE_WEIGHT + yearBonus
    }

    private companion object {
        const val GENRE_WEIGHT = 10
        const val YEAR_WINDOW = 10
    }
}
