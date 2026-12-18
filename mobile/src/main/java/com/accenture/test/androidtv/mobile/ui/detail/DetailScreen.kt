/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.format.formatClock
import com.accenture.test.androidtv.core.presentation.detail.DetailUiState
import com.accenture.test.androidtv.core.presentation.detail.DetailViewModel
import com.accenture.test.androidtv.mobile.R
import com.accenture.test.androidtv.mobile.ui.components.LoadingState
import com.accenture.test.androidtv.mobile.ui.components.MessageState
import com.accenture.test.androidtv.mobile.ui.components.ScreenPadding
import com.accenture.test.androidtv.mobile.ui.components.placeholderBrush
import com.accenture.test.androidtv.mobile.ui.theme.Night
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
    Box(Modifier.fillMaxSize()) {
        when (val current = state) {
            DetailUiState.Loading -> LoadingState()
            DetailUiState.NotFound -> MessageState(
                stringResource(R.string.title_not_found),
                actionLabel = stringResource(R.string.action_back),
                onAction = onBack,
            )
            DetailUiState.Error -> MessageState(
                stringResource(R.string.error_generic),
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::load,
            )
            is DetailUiState.Content -> DetailContent(current.title, current.resumeMs, onPlay)
        }
        IconButton(onClick = onBack, Modifier.statusBarsPadding().padding(4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
    }
}

@Composable
fun DetailContent(title: Title, resumeMs: Long?, onPlay: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).background(placeholderBrush(title.id))) {
            if (title.posterUrl != null) {
                AsyncImage(
                    model = title.posterUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Night))))
        }
        Column(Modifier.padding(ScreenPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title.name, style = MaterialTheme.typography.headlineMedium)
            val meta = listOfNotNull(title.year?.toString()).plus(title.genres.take(3)).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
            }
            if (title.synopsis.isNotBlank()) {
                Text(title.synopsis, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (title.source == null) {
                Text(stringResource(R.string.title_unavailable), color = MaterialTheme.colorScheme.error)
            } else {
                Button(onClick = { onPlay(title.id) }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(
                        if (resumeMs != null) stringResource(R.string.resume_from, formatClock(resumeMs)) else stringResource(R.string.action_play),
                        Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}
