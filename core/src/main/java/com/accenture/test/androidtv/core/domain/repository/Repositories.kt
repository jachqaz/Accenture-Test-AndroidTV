/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.domain.repository

import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.model.WatchProgress

interface CatalogRepository {
    /** Nunca falla: sin red devuelve el catálogo embebido con `offline = true`. */
    suspend fun home(): HomeContent

    suspend fun search(query: String): List<Title>

    /** Devuelve el título con su [Title.source] resuelto, o null si no existe. */
    suspend fun title(id: String): Title?
}

interface WatchProgressStore {
    fun get(titleId: String): WatchProgress?
    fun save(progress: WatchProgress)
    fun recent(limit: Int): List<WatchProgress>
}
