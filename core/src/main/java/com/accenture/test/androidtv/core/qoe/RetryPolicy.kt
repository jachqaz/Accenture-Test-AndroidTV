/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.qoe

/** [maxAttempts] limita los reintentos de esa clase por debajo del tope de [RetryPolicy]. */
enum class StreamingErrorKind(val retryable: Boolean, val maxAttempts: Int? = null) {
    NETWORK(true),
    SOURCE(true),
    UNAVAILABLE(false),
    DRM(false),
    DRM_NETWORK(true, maxAttempts = 1),
    DRM_UNSUPPORTED(false),
    DRM_REVOKED(false),
    DECODER(false),
    UNKNOWN(false),
}

/** Reintento exponencial: [attempt] empieza en 0; devuelve null cuando ya no se debe reintentar. */
class RetryPolicy(
    val maxAttempts: Int = 3,
    private val baseDelayMs: Long = 1_000,
    private val maxDelayMs: Long = 8_000,
) {
    fun limitFor(kind: StreamingErrorKind): Int = minOf(maxAttempts, kind.maxAttempts ?: maxAttempts)

    fun nextDelayMs(kind: StreamingErrorKind, attempt: Int): Long? {
        if (!kind.retryable || attempt >= limitFor(kind)) return null
        return (baseDelayMs shl attempt).coerceAtMost(maxDelayMs)
    }
}
