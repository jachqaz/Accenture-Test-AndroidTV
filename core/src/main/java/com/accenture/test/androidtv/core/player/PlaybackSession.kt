/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.accenture.test.androidtv.core.domain.model.StreamSource
import com.accenture.test.androidtv.core.domain.model.StreamType
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.model.WatchProgress
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.qoe.QoeCollector
import com.accenture.test.androidtv.core.qoe.QoeReporter
import com.accenture.test.androidtv.core.qoe.RetryPolicy
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface PlaybackUiState {
    data object Buffering : PlaybackUiState
    data object Ready : PlaybackUiState
    data class Retrying(val attempt: Int, val max: Int) : PlaybackUiState
    data class Failed(val kind: StreamingErrorKind, val code: String) : PlaybackUiState
}

/** Un ExoPlayer con QoE, reintentos con espera creciente y guardado periódico del avance. */
@OptIn(UnstableApi::class)
class PlaybackSession(
    context: Context,
    private val title: Title,
    source: StreamSource,
    startPositionMs: Long,
    private val qoe: QoeCollector,
    private val reporter: QoeReporter,
    private val retryPolicy: RetryPolicy,
    private val progress: WatchProgressStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow<PlaybackUiState>(PlaybackUiState.Buffering)
    val state: StateFlow<PlaybackUiState> = _state

    private var attempt = 0
    private var retryJob: Job? = null
    private var released = false

    val player: ExoPlayer

    init {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
        val language = Locale.getDefault().language
        player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http)))
            .build()
            .apply {
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguage(language)
                    .setPreferredTextLanguage(language)
                    .build()
                addListener(PlayerListener())
                addAnalyticsListener(QoeAnalyticsListener(qoe))
                setMediaItem(buildMediaItem(source), startPositionMs)
                playWhenReady = true
            }
        qoe.onPrepare()
        player.prepare()
        scope.launch {
            while (isActive) {
                delay(SAVE_INTERVAL_MS)
                saveProgress()
            }
        }
    }

    fun retry() {
        retryJob?.cancel()
        attempt = 0
        _state.value = PlaybackUiState.Buffering
        player.prepare()
    }

    fun saveProgress() {
        if (released) return
        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= 0) return
        progress.save(WatchProgress(title.id, player.currentPosition, duration, clock()))
    }

    fun release() {
        if (released) return
        saveProgress()
        released = true
        retryJob?.cancel()
        reporter.report(qoe.snapshot())
        player.release()
    }

    private fun buildMediaItem(source: StreamSource): MediaItem {
        val builder = MediaItem.Builder().setUri(source.url)
        when (source.type) {
            StreamType.HLS -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
            StreamType.DASH -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
            StreamType.PROGRESSIVE -> Unit
        }
        source.drm?.let {
            builder.setDrmConfiguration(
                MediaItem.DrmConfiguration.Builder(C.WIDEVINE_UUID).setLicenseUri(it.licenseUrl).build(),
            )
        }
        return builder.build()
    }

    private inner class PlayerListener : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val current = _state.value
            if (current is PlaybackUiState.Failed) return
            when (playbackState) {
                Player.STATE_READY -> {
                    attempt = 0
                    _state.value = PlaybackUiState.Ready
                }
                Player.STATE_BUFFERING -> if (current !is PlaybackUiState.Retrying) {
                    _state.value = PlaybackUiState.Buffering
                }
                else -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val kind = classifyError(error.errorCode, httpStatusOf(error))
            val wait = retryPolicy.nextDelayMs(kind, attempt)
            if (wait == null) {
                _state.value = PlaybackUiState.Failed(kind, error.errorCodeName)
                return
            }
            attempt++
            _state.value = PlaybackUiState.Retrying(attempt, retryPolicy.limitFor(kind))
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) player.seekToDefaultPosition()
            retryJob?.cancel()
            retryJob = scope.launch {
                delay(wait)
                player.prepare()
            }
        }
    }

    private companion object {
        const val USER_AGENT = "AccentureTestAndroidTv/1.0"
        const val SAVE_INTERVAL_MS = 5_000L
    }
}

/** Traduce los eventos de Media3 al [QoeCollector]. */
@OptIn(UnstableApi::class)
class QoeAnalyticsListener(private val qoe: QoeCollector) : AnalyticsListener {

    private var buffering = false

    override fun onRenderedFirstFrame(eventTime: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long) {
        qoe.onFirstFrame()
    }

    override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
        if (state == Player.STATE_BUFFERING && !buffering) {
            buffering = true
            qoe.onBufferingStart()
        } else if (state != Player.STATE_BUFFERING && buffering) {
            buffering = false
            qoe.onBufferingEnd()
        }
    }

    override fun onVideoInputFormatChanged(
        eventTime: AnalyticsListener.EventTime,
        format: Format,
        decoderReuseEvaluation: DecoderReuseEvaluation?,
    ) {
        if (format.bitrate != Format.NO_VALUE) qoe.onBitrate(format.bitrate / 1000)
    }

    override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
        qoe.onDroppedFrames(droppedFrames)
    }

    override fun onPlayerError(eventTime: AnalyticsListener.EventTime, error: PlaybackException) {
        qoe.onError(error.errorCodeName)
    }
}
