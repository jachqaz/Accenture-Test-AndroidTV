/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.qoe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QoeTest {

    private var now = 0L
    private val collector = QoeCollector("t1") { now }

    @Test
    fun `measures startup time from prepare to first frame`() {
        collector.onPrepare()
        now = 850
        collector.onFirstFrame()
        now = 5_000
        collector.onFirstFrame()
        assertEquals(850L, collector.snapshot().startupTimeMs)
    }

    @Test
    fun `buffering before the first frame is not a rebuffer`() {
        collector.onPrepare()
        collector.onBufferingStart()
        now = 300
        collector.onBufferingEnd()
        assertEquals(0, collector.snapshot().rebufferCount)
    }

    @Test
    fun `counts rebuffers and their total duration`() {
        collector.onPrepare()
        now = 100
        collector.onFirstFrame()
        now = 1_000
        collector.onBufferingStart()
        now = 1_400
        collector.onBufferingEnd()
        now = 2_000
        collector.onBufferingStart()
        now = 2_100
        collector.onBufferingEnd()
        val report = collector.snapshot()
        assertEquals(2, report.rebufferCount)
        assertEquals(500L, report.rebufferTotalMs)
    }

    @Test
    fun `averages bitrate and tracks errors and dropped frames`() {
        collector.onBitrate(1_000)
        collector.onBitrate(3_000)
        collector.onBitrate(0)
        collector.onDroppedFrames(4)
        collector.onError("2001")
        val report = collector.snapshot()
        assertEquals(2_000, report.averageBitrateKbps)
        assertEquals(4, report.droppedFrames)
        assertEquals(1, report.errorCount)
        assertEquals("2001", report.lastErrorCode)
    }

    @Test
    fun `empty snapshot has no startup or bitrate`() {
        val report = collector.snapshot()
        assertNull(report.startupTimeMs)
        assertNull(report.averageBitrateKbps)
    }

    @Test
    fun `retry policy backs off exponentially and stops`() {
        val policy = RetryPolicy(maxAttempts = 3, baseDelayMs = 1_000, maxDelayMs = 3_000)
        assertEquals(1_000L, policy.nextDelayMs(StreamingErrorKind.NETWORK, 0))
        assertEquals(2_000L, policy.nextDelayMs(StreamingErrorKind.NETWORK, 1))
        assertEquals(3_000L, policy.nextDelayMs(StreamingErrorKind.SOURCE, 2))
        assertNull(policy.nextDelayMs(StreamingErrorKind.NETWORK, 3))
    }

    @Test
    fun `retry policy never retries drm or decoder errors`() {
        val policy = RetryPolicy()
        assertNull(policy.nextDelayMs(StreamingErrorKind.DRM, 0))
        assertNull(policy.nextDelayMs(StreamingErrorKind.DECODER, 0))
        assertNull(policy.nextDelayMs(StreamingErrorKind.UNAVAILABLE, 0))
        assertNull(policy.nextDelayMs(StreamingErrorKind.DRM_UNSUPPORTED, 0))
        assertNull(policy.nextDelayMs(StreamingErrorKind.DRM_REVOKED, 0))
    }

    @Test
    fun `license network errors get a single retry`() {
        val policy = RetryPolicy(maxAttempts = 3, baseDelayMs = 1_000)
        assertEquals(1, policy.limitFor(StreamingErrorKind.DRM_NETWORK))
        assertEquals(1_000L, policy.nextDelayMs(StreamingErrorKind.DRM_NETWORK, 0))
        assertNull(policy.nextDelayMs(StreamingErrorKind.DRM_NETWORK, 1))
        assertEquals(3, policy.limitFor(StreamingErrorKind.NETWORK))
    }
}
