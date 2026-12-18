/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.player

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.accenture.test.androidtv.core.presentation.player.PlayerUiState
import com.accenture.test.androidtv.core.presentation.player.PlayerViewModel
import com.accenture.test.androidtv.core.player.PlaybackSession
import com.accenture.test.androidtv.core.player.PlaybackUiState
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.qoe.QoeCollector
import com.accenture.test.androidtv.core.qoe.QoeReporter
import com.accenture.test.androidtv.core.qoe.RetryPolicy
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind
import com.accenture.test.androidtv.tv.R
import com.accenture.test.androidtv.tv.ui.components.LoadingState
import com.accenture.test.androidtv.tv.ui.components.MessageState
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

@Composable
fun PlayerScreen(
    titleId: String,
    onExit: () -> Unit,
    viewModel: PlayerViewModel = koinViewModel(key = titleId) { parametersOf(titleId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        PlayerUiState.Loading -> LoadingState()
        PlayerUiState.Unavailable -> MessageState(stringResource(R.string.title_unavailable), actionLabel = stringResource(R.string.action_back), onAction = onExit)
        PlayerUiState.Error -> MessageState(stringResource(R.string.error_generic), actionLabel = stringResource(R.string.action_retry), onAction = viewModel::load)
        is PlayerUiState.Ready -> PlayerContent(current, onExit)
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun rememberPlaybackSession(ready: PlayerUiState.Ready): PlaybackSession? {
    val context = LocalContext.current
    val reporter = koinInject<QoeReporter>()
    val retryPolicy = koinInject<RetryPolicy>()
    val progress = koinInject<WatchProgressStore>()
    val scope = rememberCoroutineScope()
    var session by remember(ready) { mutableStateOf<PlaybackSession?>(null) }
    DisposableEffect(ready) {
        val created = PlaybackSession(
            context = context,
            title = ready.title,
            source = ready.source,
            startPositionMs = ready.startMs,
            qoe = QoeCollector(ready.title.id, SystemClock::elapsedRealtime),
            reporter = reporter,
            retryPolicy = retryPolicy,
            progress = progress,
            scope = scope,
        )
        session = created
        onDispose {
            created.release()
            session = null
        }
    }
    return session
}

@Composable
private fun PlayerContent(ready: PlayerUiState.Ready, onExit: () -> Unit) {
    val session = rememberPlaybackSession(ready) ?: return
    PlayerBody(session, onExit)
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerBody(session: PlaybackSession, onExit: () -> Unit) {
    val player by session.player.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { session.onStop() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { session.onStart() }
    LaunchedEffect(session) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { session.runSaveLoop() }
    }
    BackHandler(onBack = onExit)
    val uiState by session.state.collectAsStateWithLifecycle()
    val retryFocus = remember { FocusRequester() }
    val failed = uiState as? PlaybackUiState.Failed
    LaunchedEffect(failed != null) { if (failed != null) runCatching { retryFocus.requestFocus() } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event -> player?.let { handleMediaKey(event, it, onExit) } ?: false },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    controllerShowTimeoutMs = CONTROLLER_TIMEOUT_MS
                    setShowSubtitleButton(true)
                    keepScreenOn = true
                    requestFocus()
                }
            },
            update = {
                it.player = player
                it.useController = failed == null
            },
        )
        when (val current = uiState) {
            PlaybackUiState.Buffering -> StatusText(stringResource(R.string.player_buffering))
            is PlaybackUiState.Retrying -> StatusText(stringResource(R.string.player_retrying, current.attempt, current.max))
            is PlaybackUiState.Failed -> FailurePanel(current.kind, current.code, retryFocus, onRetry = session::retry, onExit = onExit)
            PlaybackUiState.Ready -> Unit
        }
    }
}

private fun handleMediaKey(event: KeyEvent, player: Player, onExit: () -> Unit): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val action = mapKeyToAction(event.key.nativeKeyCode) ?: return false
    when (action) {
        PlayerAction.TOGGLE_PLAY -> if (player.playWhenReady) player.pause() else player.play()
        PlayerAction.PLAY -> player.play()
        PlayerAction.PAUSE -> player.pause()
        PlayerAction.SEEK_FORWARD -> player.seekTo(player.currentPosition + SEEK_STEP_MS)
        PlayerAction.SEEK_BACK -> player.seekTo((player.currentPosition - SEEK_STEP_MS).coerceAtLeast(0))
        PlayerAction.STOP -> onExit()
    }
    return true
}

@Composable
private fun BoxScope.StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 32.dp)
            .background(Color(0x99000000))
            .padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun FailurePanel(
    kind: StreamingErrorKind,
    code: String,
    retryFocus: FocusRequester,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    val message = when (kind) {
        StreamingErrorKind.NETWORK -> R.string.player_error_network
        StreamingErrorKind.SOURCE -> R.string.player_error_source
        StreamingErrorKind.UNAVAILABLE -> R.string.player_error_unavailable
        StreamingErrorKind.DRM -> R.string.player_error_drm
        StreamingErrorKind.DRM_NETWORK -> R.string.player_error_drm_network
        StreamingErrorKind.DRM_UNSUPPORTED -> R.string.player_error_drm_unsupported
        StreamingErrorKind.DRM_REVOKED -> R.string.player_error_drm_revoked
        StreamingErrorKind.DECODER -> R.string.player_error_decoder
        StreamingErrorKind.UNKNOWN -> R.string.player_error_unknown
    }
    Column(
        Modifier.fillMaxSize().background(Color(0xCC000000)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(message), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(code, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onRetry, modifier = Modifier.focusRequester(retryFocus)) {
                Text(stringResource(R.string.action_retry))
            }
            Button(onClick = onExit) { Text(stringResource(R.string.action_back)) }
        }
    }
}

private const val CONTROLLER_TIMEOUT_MS = 4_000
