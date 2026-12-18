/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.accenture.test.androidtv.core.presentation.detail.DetailUiState
import com.accenture.test.androidtv.core.presentation.detail.DetailViewModel
import com.accenture.test.androidtv.core.format.formatClock
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.tv.R
import com.accenture.test.androidtv.tv.ui.components.LoadingState
import com.accenture.test.androidtv.tv.ui.components.MessageState
import com.accenture.test.androidtv.tv.ui.components.ScreenPadding
import com.accenture.test.androidtv.tv.ui.components.placeholderBrush
import com.accenture.test.androidtv.tv.ui.theme.Night
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun DetailScreen(
    titleId: String,
    onPlay: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: DetailViewModel = koinViewModel(key = titleId) { parametersOf(titleId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        DetailUiState.Loading -> LoadingState()
        DetailUiState.NotFound -> MessageState(stringResource(R.string.title_not_found), actionLabel = stringResource(R.string.action_back), onAction = onBack)
        DetailUiState.Error -> MessageState(stringResource(R.string.error_generic), actionLabel = stringResource(R.string.action_retry), onAction = viewModel::load)
        is DetailUiState.Content -> DetailContent(current.title, current.resumeMs, onPlay, onBack)
    }
}

@Composable
private fun DetailContent(title: Title, resumeMs: Long?, onPlay: (String) -> Unit, onBack: () -> Unit) {
    val playFocus = remember { FocusRequester() }
    val playable = title.source != null
    LaunchedEffect(title.id) { runCatching { playFocus.requestFocus() } }

    Box(Modifier.fillMaxSize().background(placeholderBrush(title.id))) {
        if (title.posterUrl != null) {
            AsyncImage(
                model = title.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Night, Night.copy(alpha = 0.85f), Color.Transparent))),
        )
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = ScreenPadding)
                .width(620.dp),
        ) {
            Text(title.name, style = MaterialTheme.typography.displaySmall)
            val meta = listOfNotNull(title.year?.toString(), title.genres.takeIf { it.isNotEmpty() }?.joinToString(", "))
            if (meta.isNotEmpty()) {
                Text(
                    text = meta.joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (title.synopsis.isNotEmpty()) {
                Text(
                    text = title.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                    maxLines = 6,
                )
            }
            if (!playable) {
                Text(
                    stringResource(R.string.title_unavailable),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Row(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (playable) {
                    Button(onClick = { onPlay(title.id) }, modifier = Modifier.focusRequester(playFocus)) {
                        Text(
                            if (resumeMs != null) {
                                stringResource(R.string.resume_from, formatClock(resumeMs))
                            } else {
                                stringResource(R.string.action_play)
                            },
                        )
                    }
                }
                Button(
                    onClick = onBack,
                    modifier = if (playable) Modifier else Modifier.focusRequester(playFocus),
                ) { Text(stringResource(R.string.action_back)) }
            }
        }
    }
}
