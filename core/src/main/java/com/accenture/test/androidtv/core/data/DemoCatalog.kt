/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.data

import com.accenture.test.androidtv.core.data.remote.ArchiveApi
import com.accenture.test.androidtv.core.domain.model.DrmConfig
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.StreamSource
import com.accenture.test.androidtv.core.domain.model.StreamType
import com.accenture.test.androidtv.core.domain.model.Title

/** Catálogo embebido: streams de prueba de Shaka y una película libre de Internet Archive. */
object DemoCatalog {
    const val RAIL_ID = "streaming-tests"
    const val RAIL_NAME = "Pruebas de streaming"

    private const val SHAKA = "https://storage.googleapis.com/shaka-demo-assets"
    const val WIDEVINE_LICENSE_URL = "https://proxy.uat.widevine.com/proxy"
    private const val SYNOPSIS = "Muestra técnica de reproducción adaptativa."

    val titles: List<Title> = listOf(
        Title(
            id = "demo-hls",
            name = "Angel One (HLS)",
            year = 2013,
            synopsis = "$SYNOPSIS Flujo HLS sin DRM.",
            genres = listOf("hls", "demo"),
            source = StreamSource("$SHAKA/angel-one-hls/hls.m3u8", StreamType.HLS),
        ),
        Title(
            id = "demo-dash",
            name = "Angel One (DASH)",
            year = 2013,
            synopsis = "$SYNOPSIS Flujo DASH sin DRM con varias pistas de audio y subtítulos.",
            genres = listOf("dash", "demo"),
            source = StreamSource("$SHAKA/angel-one/dash.mpd", StreamType.DASH),
        ),
        Title(
            id = "demo-widevine-dash",
            name = "Angel One (DASH Widevine)",
            year = 2013,
            synopsis = "$SYNOPSIS Flujo DASH protegido con Widevine.",
            genres = listOf("dash", "widevine", "demo"),
            source = StreamSource(
                "$SHAKA/angel-one-widevine/dash.mpd",
                StreamType.DASH,
                DrmConfig(WIDEVINE_LICENSE_URL),
            ),
        ),
        Title(
            id = "demo-widevine-hls",
            name = "Angel One (HLS Widevine)",
            year = 2013,
            synopsis = "$SYNOPSIS Flujo HLS protegido con Widevine.",
            genres = listOf("hls", "widevine", "demo"),
            source = StreamSource(
                "$SHAKA/angel-one-widevine-hls/hls.m3u8",
                StreamType.HLS,
                DrmConfig(WIDEVINE_LICENSE_URL),
            ),
        ),
    )

    private val feature = Title(
        id = "Sita_Sings_the_Blues",
        name = "Sita Sings the Blues",
        year = 2008,
        synopsis = "Película de animación de Nina Paley publicada con licencia libre.",
        genres = listOf("animación", "música"),
        posterUrl = ArchiveApi.thumbnailUrl("Sita_Sings_the_Blues"),
        source = progressiveSource("Sita_Sings_the_Blues", "Sita_Sings_the_Blues_small.mp4"),
    )

    val all: List<Title> = titles + feature

    val rails: List<Rail> = listOf(
        Rail("offline-features", "Películas libres", listOf(feature)),
        Rail(RAIL_ID, RAIL_NAME, titles),
    )

    fun byId(id: String): Title? = all.firstOrNull { it.id == id }
}
