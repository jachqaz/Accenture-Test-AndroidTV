/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.qoe

data class QoeReport(
    val titleId: String,
    val startupTimeMs: Long?,
    val rebufferCount: Int,
    val rebufferTotalMs: Long,
    val errorCount: Int,
    val lastErrorCode: String?,
    val averageBitrateKbps: Int?,
    val droppedFrames: Int,
)

/** Destino de las métricas de reproducción; la analítica real se conecta aquí. */
interface QoeReporter {
    fun report(report: QoeReport)
}

/** Acumula eventos del reproductor de una sesión. No depende de Android para poder probarse. */
class QoeCollector(
    private val titleId: String,
    private val clock: () -> Long,
) {
    private var prepareAt: Long? = null
    private var startupMs: Long? = null
    private var bufferingSince: Long? = null
    private var rebufferCount = 0
    private var rebufferMs = 0L
    private var errors = 0
    private var lastError: String? = null
    private val bitrates = mutableListOf<Int>()
    private var dropped = 0

    fun onPrepare() {
        prepareAt = clock()
    }

    fun onFirstFrame() {
        val start = prepareAt ?: return
        if (startupMs == null) startupMs = clock() - start
    }

    /** Solo cuenta como rebuffering después del primer cuadro. */
    fun onBufferingStart() {
        if (startupMs != null && bufferingSince == null) bufferingSince = clock()
    }

    fun onBufferingEnd() {
        val since = bufferingSince ?: return
        rebufferCount++
        rebufferMs += clock() - since
        bufferingSince = null
    }

    fun onBitrate(kbps: Int) {
        if (kbps > 0) bitrates += kbps
    }

    fun onDroppedFrames(count: Int) {
        dropped += count
    }

    fun onError(code: String) {
        errors++
        lastError = code
    }

    fun snapshot() = QoeReport(
        titleId = titleId,
        startupTimeMs = startupMs,
        rebufferCount = rebufferCount,
        rebufferTotalMs = rebufferMs,
        errorCount = errors,
        lastErrorCode = lastError,
        averageBitrateKbps = if (bitrates.isEmpty()) null else bitrates.average().toInt(),
        droppedFrames = dropped,
    )
}
