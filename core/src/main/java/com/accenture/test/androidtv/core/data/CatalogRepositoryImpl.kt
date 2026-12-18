/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data

import com.accenture.test.androidtv.core.data.remote.ArchiveApi
import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.repository.CatalogRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

class CatalogRepositoryImpl(
    private val api: ArchiveApi,
    private val clock: () -> Long = System::currentTimeMillis,
    private val cacheTtlMs: Long = HOME_TTL_MS,
) : CatalogRepository {

    private data class RailQuery(val id: String, val name: String, val query: String, val sort: String)

    private val known = ConcurrentHashMap<String, Title>()
    private val homeMutex = Mutex()

    @Volatile
    private var homeCache: CachedHome? = null

    private class CachedHome(val at: Long, val ttlMs: Long, val content: HomeContent)

    override suspend fun home(): HomeContent {
        fresh()?.let { return it }
        return homeMutex.withLock { fresh() ?: loadHome() }
    }

    private fun fresh(): HomeContent? =
        homeCache?.takeIf { clock() - it.at < it.ttlMs }?.content

    private suspend fun loadHome(): HomeContent {
        val remote = coroutineScope {
            RAILS.map { rail ->
                async { rail to attempt { api.search(rail.query, sort = rail.sort).response.docs } }
            }.awaitAll()
        }
        val complete = remote.all { (_, docs) -> !docs.isNullOrEmpty() }
        val rails = remote.mapNotNull { (rail, docs) ->
            val titles = docs?.map { it.toTitle() }.orEmpty()
            if (titles.isEmpty()) null else Rail(rail.id, rail.name, titles)
        }
        val content = if (rails.isEmpty()) {
            HomeContent(DemoCatalog.rails, offline = true)
        } else {
            HomeContent(rails + Rail(DemoCatalog.RAIL_ID, DemoCatalog.RAIL_NAME, DemoCatalog.titles), offline = false)
        }
        content.rails.flatMap { it.titles }.forEach { known[it.id] = it }
        // Resultado offline o incompleto: cache corta para no repetir las peticiones sin red.
        homeCache = CachedHome(clock(), if (complete) cacheTtlMs else minOf(cacheTtlMs, PARTIAL_TTL_MS), content)
        return content
    }

    override suspend fun search(query: String): List<Title> {
        val clean = sanitizeQuery(query)
        if (clean.isEmpty()) return emptyList()
        val local = (DemoCatalog.all + known.values).filter { it.name.contains(clean, ignoreCase = true) }
        val remote = attempt {
            api.search("$BASE_QUERY AND title:($clean)", rows = SEARCH_ROWS).response.docs.map { it.toTitle() }
        }.orEmpty()
        remote.forEach { known[it.id] = it }
        return (local + remote).distinctBy { it.id }
    }

    override suspend fun title(id: String): Title? {
        DemoCatalog.byId(id)?.let { return it }
        val cached = known[id]
        if (cached?.source != null) return cached
        val metadata = api.metadata(id)
        val file = pickPlayableFile(id, metadata.files)
        val base = cached ?: metadata.metadata?.let { buildTitle(id, it.title, it.year, it.description, it.subject) }
            ?: return null
        return base.copy(source = file?.let { progressiveSource(id, it) }).also { known[id] = it }
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    companion object {
        const val HOME_TTL_MS = 10 * 60 * 1000L
        const val PARTIAL_TTL_MS = 30 * 1000L
        private const val SEARCH_ROWS = 30
        private const val BASE_QUERY = "collection:feature_films AND mediatype:movies"
        private val RAILS = listOf(
            RailQuery("popular", "Más vistas", BASE_QUERY, "downloads desc"),
            RailQuery("classics", "Clásicos de los años 30 y 40", "$BASE_QUERY AND year:[1930 TO 1949]", "downloads desc"),
            RailQuery("recent", "Recién agregadas", BASE_QUERY, "publicdate desc"),
        )

        internal fun sanitizeQuery(raw: String) =
            raw.filter { it.isLetterOrDigit() || it == ' ' }.trim().replace(Regex("\\s+"), " ")
    }
}
