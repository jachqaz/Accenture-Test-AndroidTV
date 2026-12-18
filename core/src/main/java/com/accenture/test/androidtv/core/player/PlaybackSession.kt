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
import kotlinx.coroutines.currentCoroutineContext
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

/**
 * Un ExoPlayer con QoE y reintentos con espera creciente. El decodificador se libera en [onStop] y el
 * reproductor se reconstruye en [onStart] desde la última posición; [player] es null mientras está liberado.
 */
@OptIn(UnstableApi::class)
class PlaybackSession(
    context: Context,
    private val title: Title,
    private val source: StreamSource,
    startPositionMs: Long,
    private val qoe: QoeCollector,
    private val reporter: QoeReporter,
    retryPolicy: RetryPolicy,
    private val progress: WatchProgressStore,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<PlaybackUiState>(PlaybackUiState.Buffering)
    val state: StateFlow<PlaybackUiState> = _state

    private val _player = MutableStateFlow<ExoPlayer?>(null)
    val player: StateFlow<ExoPlayer?> = _player

    private val machine = PlaybackStateMachine(retryPolicy)
    private var retryJob: Job? = null
    private var resumePositionMs = startPositionMs
    private var playWhenReady = true
    private var released = false

    init {
        build()
    }

    private fun build() {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
        val language = Locale.getDefault().language
        val built = ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(appContext, http)))
            .build()
            .apply {
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setPreferredAudioLanguage(language)
                    .setPreferredTextLanguage(language)
                    .build()
                addListener(PlayerListener())
                addAnalyticsListener(QoeAnalyticsListener(qoe))
                setMediaItem(buildMediaItem(source), resumePositionMs)
                playWhenReady = this@PlaybackSession.playWhenReady
            }
        qoe.onPrepare()
        built.prepare()
        _player.value = built
    }

    /** Libera el decodificador guardando la posición; sin efecto si ya está liberado. */
    fun onStop() {
        val current = _player.value ?: return
        if (released) return
        saveProgress()
        resumePositionMs = current.currentPosition
        playWhenReady = current.playWhenReady
        retryJob?.cancel()
        _player.value = null
        current.release()
    }

    /** Reconstruye el reproductor en la posición guardada; sin efecto si ya existe. */
    fun onStart() {
        if (released || _player.value != null) return
        machine.reset()
        _state.value = machine.state
        build()
    }

    /** Guarda el avance cada [SAVE_INTERVAL_MS]; se lanza solo mientras la pantalla está en RESUMED. */
    suspend fun runSaveLoop() {
        while (currentCoroutineContext().isActive) {
            delay(SAVE_INTERVAL_MS)
            saveProgress()
        }
    }

    fun retry() {
        retryJob?.cancel()
        machine.reset()
        _state.value = machine.state
        _player.value?.prepare()
    }

    fun saveProgress() {
        val current = _player.value
        if (released || current == null) return
        val duration = current.duration
        if (duration == C.TIME_UNSET || duration <= 0) return
        progress.save(WatchProgress(title.id, current.currentPosition, duration, clock()))
    }

    fun release() {
        if (released) return
        saveProgress()
        released = true
        retryJob?.cancel()
        reporter.report(qoe.snapshot())
        _player.value?.release()
        _player.value = null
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
            machine.onPlaybackStateChanged(playbackState)
            _state.value = machine.state
        }

        override fun onPlayerError(error: PlaybackException) {
            val wait = machine.onError(error.errorCode, error.errorCodeName, httpStatusOf(error))
            _state.value = machine.state
            if (wait == null) return
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) _player.value?.seekToDefaultPosition()
            retryJob?.cancel()
            retryJob = scope.launch {
                delay(wait)
                _player.value?.prepare()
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
