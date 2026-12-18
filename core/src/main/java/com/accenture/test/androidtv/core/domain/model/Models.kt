/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.domain.model

enum class StreamType { PROGRESSIVE, HLS, DASH }

data class DrmConfig(val licenseUrl: String)

data class StreamSource(
    val url: String,
    val type: StreamType,
    val drm: DrmConfig? = null,
)

data class Title(
    val id: String,
    val name: String,
    val year: Int? = null,
    val synopsis: String = "",
    val genres: List<String> = emptyList(),
    val posterUrl: String? = null,
    val source: StreamSource? = null,
)

data class Rail(
    val id: String,
    val name: String,
    val titles: List<Title>,
)

/** [offline] es true cuando el contenido viene del catálogo embebido por falta de red. */
data class HomeContent(
    val rails: List<Rail>,
    val offline: Boolean,
)

data class WatchProgress(
    val titleId: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAtMs: Long,
) {
    val fraction: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    val isFinished: Boolean
        get() = fraction >= FINISHED_FRACTION

    /** Posición desde la que reanudar, o null si ya terminó o apenas empezó. */
    val resumePositionMs: Long?
        get() = positionMs.takeIf { !isFinished && it >= MIN_RESUME_MS }

    companion object {
        const val FINISHED_FRACTION = 0.95f
        const val MIN_RESUME_MS = 5_000L
    }
}
