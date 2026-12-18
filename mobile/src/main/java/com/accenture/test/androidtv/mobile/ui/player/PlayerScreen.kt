/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.player.PlaybackSession
import com.accenture.test.androidtv.core.player.PlaybackUiState
import com.accenture.test.androidtv.core.player.TrackOption
import com.accenture.test.androidtv.core.player.trackOptions
import com.accenture.test.androidtv.core.presentation.player.PlayerUiState
import com.accenture.test.androidtv.core.presentation.player.PlayerViewModel
import com.accenture.test.androidtv.core.qoe.QoeCollector
import com.accenture.test.androidtv.core.qoe.QoeReporter
import com.accenture.test.androidtv.core.qoe.RetryPolicy
import com.accenture.test.androidtv.core.qoe.StreamingErrorKind
import com.accenture.test.androidtv.mobile.R
import com.accenture.test.androidtv.mobile.ui.components.LoadingState
import com.accenture.test.androidtv.mobile.ui.components.MessageState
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
        PlayerUiState.Unavailable -> MessageState(
            stringResource(R.string.title_unavailable),
            actionLabel = stringResource(R.string.action_back),
            onAction = onExit,
        )
        PlayerUiState.Error -> MessageState(
            stringResource(R.string.error_generic),
            actionLabel = stringResource(R.string.action_retry),
            onAction = viewModel::load,
        )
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
    PlayerBody(session, ready, onExit)
}

@OptIn(UnstableApi::class)
@Composable
private fun PlayerBody(session: PlaybackSession, ready: PlayerUiState.Ready, onExit: () -> Unit) {
    val context = LocalContext.current
    val player by session.player.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { session.onStop() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { session.onStart() }
    LaunchedEffect(session) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { session.runSaveLoop() }
    }
    BackHandler(onBack = onExit)
    var landscape by rememberSaveable { mutableStateOf(true) }
    ImmersiveEffect(landscape)
    val inPip = rememberPictureInPicture(player)

    val uiState by session.state.collectAsStateWithLifecycle()
    var controlsVisible by remember { mutableStateOf(true) }
    var showTracks by remember { mutableStateOf(false) }
    val failed = uiState as? PlaybackUiState.Failed

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    keepScreenOn = true
                    setShowSubtitleButton(true)
                    setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { controlsVisible = it == android.view.View.VISIBLE })
                }
            },
            update = {
                it.player = player
                it.useController = failed == null && !inPip
            },
        )
        if (!inPip) {
            if (controlsVisible && failed == null) {
                TopBar(
                    title = ready.title.name,
                    onBack = onExit,
                    onRotate = { landscape = !landscape },
                    onTracks = { showTracks = true },
                    onPip = { player?.let { enterPip(context, it) } },
                )
            }
            when (val current = uiState) {
                PlaybackUiState.Buffering -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.secondary)
                is PlaybackUiState.Retrying -> StatusText(stringResource(R.string.player_retrying, current.attempt, current.max))
                is PlaybackUiState.Failed -> FailurePanel(current.kind, current.code, onRetry = session::retry, onExit = onExit)
                PlaybackUiState.Ready -> Unit
            }
        }
    }
    if (showTracks) player?.let { TrackDialog(it, onDismiss = { showTracks = false }) }
}

@Composable
private fun BoxScope.TopBar(
    title: String,
    onBack: () -> Unit,
    onRotate: () -> Unit,
    onTracks: () -> Unit,
    onPip: () -> Unit,
) {
    Row(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .background(Color(0x66000000))
            .statusBarsPadding()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Color.White)
        }
        Text(title, Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        TextButton(onClick = onRotate) { Text(stringResource(R.string.player_fullscreen), color = Color.White) }
        TextButton(onClick = onPip) { Text(stringResource(R.string.player_pip), color = Color.White) }
        IconButton(onClick = onTracks) {
            Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.player_tracks), tint = Color.White)
        }
    }
}

@Composable
private fun BoxScope.StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(top = 56.dp)
            .background(Color(0x99000000))
            .padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
private fun FailurePanel(kind: StreamingErrorKind, code: String, onRetry: () -> Unit, onExit: () -> Unit) {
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
            Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
            OutlinedButton(onClick = onExit) { Text(stringResource(R.string.action_back)) }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun TrackDialog(player: Player, onDismiss: () -> Unit) {
    var tracks by remember { mutableStateOf(player.currentTracks) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(newTracks: Tracks) {
                tracks = newTracks
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    val audio = trackOptions(tracks, C.TRACK_TYPE_AUDIO)
    val text = trackOptions(tracks, C.TRACK_TYPE_TEXT)

    fun select(option: TrackOption) {
        val group = tracks.groups[option.groupIndex].mediaTrackGroup
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(option.type, false)
            .setOverrideForType(TrackSelectionOverride(group, option.trackIndex))
            .build()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
        title = { Text(stringResource(R.string.player_tracks)) },
        text = {
            LazyColumn {
                if (audio.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.player_audio)) }
                    items(audio) { option -> OptionRow(option.displayLabel(), option.selected) { select(option) } }
                }
                item { SectionTitle(stringResource(R.string.player_subtitles)) }
                item {
                    OptionRow(stringResource(R.string.player_subtitles_off), text.none { it.selected }) {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                    }
                }
                items(text) { option -> OptionRow(option.displayLabel(), option.selected) { select(option) } }
            }
        },
    )
}

@Composable
private fun TrackOption.displayLabel(): String = label ?: stringResource(R.string.player_track_default, ordinal)

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(end = 12.dp, top = 8.dp, bottom = 8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Fija la orientación y oculta las barras del sistema mientras el reproductor está en pantalla. */
@Composable
private fun ImmersiveEffect(landscape: Boolean) {
    val activity = LocalContext.current.findActivity()
    val view = LocalView.current
    DisposableEffect(landscape) {
        activity?.requestedOrientation = if (landscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
        onDispose {}
    }
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
}

/** Entra en ventana flotante al salir de la app con el video en marcha; devuelve si ya está en ella. */
@Composable
private fun rememberPictureInPicture(player: Player?): Boolean {
    val context = LocalContext.current
    val activity = context.findActivity() as? ComponentActivity
    var inPip by remember { mutableStateOf(false) }
    DisposableEffect(activity, player) {
        val onLeave = Runnable { if (player?.isPlaying == true) enterPip(context, player) }
        val onMode = Consumer<PictureInPictureModeChangedInfo> { inPip = it.isInPictureInPictureMode }
        activity?.addOnUserLeaveHintListener(onLeave)
        activity?.addOnPictureInPictureModeChangedListener(onMode)
        onDispose {
            activity?.removeOnUserLeaveHintListener(onLeave)
            activity?.removeOnPictureInPictureModeChangedListener(onMode)
        }
    }
    return inPip
}

private fun enterPip(context: Context, player: Player) {
    val activity = context.findActivity() ?: return
    if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
    val size = player.videoSize
    val (width, height) = pipAspect(size.width, size.height)
    val params = PictureInPictureParams.Builder().setAspectRatio(Rational(width, height)).build()
    activity.enterPictureInPictureMode(params)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
