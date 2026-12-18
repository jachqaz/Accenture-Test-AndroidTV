/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.presentation.home.HomeUiState
import com.accenture.test.androidtv.core.presentation.home.HomeViewModel
import com.accenture.test.androidtv.mobile.R
import com.accenture.test.androidtv.mobile.ui.components.LoadingState
import com.accenture.test.androidtv.mobile.ui.components.MessageState
import com.accenture.test.androidtv.mobile.ui.components.OfflineBanner
import com.accenture.test.androidtv.mobile.ui.components.ScreenPadding
import com.accenture.test.androidtv.mobile.ui.components.TitleRail
import com.accenture.test.androidtv.mobile.ui.components.placeholderBrush
import com.accenture.test.androidtv.mobile.ui.theme.Night
import com.accenture.test.androidtv.mobile.ui.theme.Teal
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(
    onOpenDetail: (String) -> Unit,
    onPlay: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshProgress() }
    when (val current = state) {
        HomeUiState.Loading -> LoadingState(modifier)
        HomeUiState.Empty -> MessageState(stringResource(R.string.empty_home), modifier)
        HomeUiState.Error -> MessageState(
            stringResource(R.string.error_generic),
            modifier,
            actionLabel = stringResource(R.string.action_retry),
            onAction = viewModel::load,
        )
        is HomeUiState.Content -> HomeContent(current, onOpenDetail, onPlay, modifier)
    }
}

@Composable
fun HomeContent(
    content: HomeUiState.Content,
    onOpenDetail: (String) -> Unit,
    onPlay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column {
                if (content.offline) OfflineBanner(Modifier.statusBarsPadding())
                content.hero?.let { Hero(it, onOpenDetail, onPlay) }
            }
        }
        items(content.rails, key = { it.id }) { rail ->
            TitleRail(
                name = railName(rail),
                titles = rail.titles,
                onTitleClick = { onOpenDetail(it.id) },
                progressOf = { content.progress[it.id] },
            )
        }
    }
}

@Composable
private fun railName(rail: Rail): String = when (rail.id) {
    HomeViewModel.RAIL_CONTINUE -> stringResource(R.string.rail_continue)
    HomeViewModel.RAIL_RECOMMENDED -> stringResource(R.string.rail_recommended)
    else -> rail.name
}

@Composable
private fun Hero(title: Title, onOpenDetail: (String) -> Unit, onPlay: (String) -> Unit) {
    val description = stringResource(R.string.hero_description, title.name)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 5f)
            .background(placeholderBrush(title.id))
            .semantics { contentDescription = description },
    ) {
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
                .background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent, Night))),
        )
        Text(
            stringResource(R.string.brand),
            style = MaterialTheme.typography.titleLarge,
            color = Teal,
            modifier = Modifier.statusBarsPadding().padding(ScreenPadding).align(Alignment.TopStart),
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title.name, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (title.synopsis.isNotBlank()) {
                Text(
                    title.synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onPlay(title.id) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(stringResource(R.string.action_play), Modifier.padding(start = 4.dp))
                }
                OutlinedButton(onClick = { onOpenDetail(title.id) }) {
                    Text(stringResource(R.string.action_details))
                }
            }
        }
    }
}
