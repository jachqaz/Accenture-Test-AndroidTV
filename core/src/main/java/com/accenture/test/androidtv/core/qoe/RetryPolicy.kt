/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.qoe

enum class StreamingErrorKind(val retryable: Boolean) {
    NETWORK(true),
    SOURCE(true),
    DRM(false),
    DECODER(false),
    UNKNOWN(false),
}

/** Reintento exponencial: [attempt] empieza en 0; devuelve null cuando ya no se debe reintentar. */
class RetryPolicy(
    private val maxAttempts: Int = 3,
    private val baseDelayMs: Long = 1_000,
    private val maxDelayMs: Long = 8_000,
) {
    fun nextDelayMs(kind: StreamingErrorKind, attempt: Int): Long? {
        if (!kind.retryable || attempt >= maxAttempts) return null
        return (baseDelayMs shl attempt).coerceAtMost(maxDelayMs)
    }
}
