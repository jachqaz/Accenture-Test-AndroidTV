/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.accenture.test.androidtv.core.presentation.home.HomeUiState
import com.accenture.test.androidtv.core.presentation.home.HomeViewModel
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.tv.R
import com.accenture.test.androidtv.tv.ui.components.LoadingState
import com.accenture.test.androidtv.tv.ui.components.MessageState
import com.accenture.test.androidtv.tv.ui.components.ScreenPadding
import com.accenture.test.androidtv.tv.ui.components.TitleRail
import com.accenture.test.androidtv.tv.ui.components.placeholderBrush
import com.accenture.test.androidtv.tv.ui.theme.Night
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(
    onOpenDetail: (String) -> Unit,
    onPlay: (String) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refreshProgress()
        onPauseOrDispose { }
    }
    when (val current = state) {
        HomeUiState.Loading -> LoadingState()
        HomeUiState.Empty -> MessageState(stringResource(R.string.empty_home), actionLabel = stringResource(R.string.action_retry), onAction = viewModel::load)
        HomeUiState.Error -> MessageState(stringResource(R.string.error_generic), actionLabel = stringResource(R.string.action_retry), onAction = viewModel::load)
        is HomeUiState.Content -> HomeContent(current, onOpenDetail, onPlay)
    }
}

@Composable
private fun HomeContent(
    content: HomeUiState.Content,
    onOpenDetail: (String) -> Unit,
    onPlay: (String) -> Unit,
) {
    val focusHolder = rememberSaveable(saver = FocusHolder.Saver) { FocusHolder() }
    val initialTarget = remember { resolveFocusLocation(FocusTarget.parse(focusHolder.key), content.rails, leadingItems(content))?.target }
    val heroFocus = remember { FocusRequester() }
    val restoreFocus = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val latestContent by rememberUpdatedState(content)

    LaunchedEffect(Unit) {
        var restored = false
        if (initialTarget != null) {
            repeat(RESTORE_ATTEMPTS) {
                val location = resolveFocusLocation(initialTarget, latestContent.rails, leadingItems(latestContent))
                if (location != null) listState.scrollToItem(location.listIndex)
                withFrameNanos { }
                restored = runCatching { restoreFocus.requestFocus() }.isSuccess
                if (restored) return@LaunchedEffect
            }
        }
        if (!restored) runCatching { heroFocus.requestFocus() }
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (content.offline) {
            item("offline") {
                Text(
                    text = stringResource(R.string.offline_banner),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }
        }
        content.hero?.let { hero ->
            item("hero") {
                Hero(hero, heroFocus, onPlay = { onPlay(hero.id) }, onDetails = { onOpenDetail(hero.id) })
            }
        }
        items(content.rails, key = { it.id }) { rail ->
            val name = when (rail.id) {
                HomeViewModel.RAIL_CONTINUE -> stringResource(R.string.rail_continue)
                HomeViewModel.RAIL_RECOMMENDED -> stringResource(R.string.rail_recommended)
                else -> rail.name
            }
            val named = remember(rail, name) { rail.copy(name = name) }
            val progressOf = remember(content.progress) { { title: Title -> content.progress[title.id] } }
            TitleRail(
                rail = named,
                onTitleClick = { onOpenDetail(it.id) },
                progressOf = progressOf,
                restoreTitleId = initialTarget?.titleId?.takeIf { rail.id == initialTarget.railId },
                restoreRequester = restoreFocus,
                onTitleFocused = { focusHolder.key = FocusTarget(rail.id, it.id).key },
            )
        }
    }
}

private const val RESTORE_ATTEMPTS = 8

private fun leadingItems(content: HomeUiState.Content) =
    (if (content.offline) 1 else 0) + (if (content.hero != null) 1 else 0)

/** Guarda la tarjeta enfocada sin ser estado de Compose, para no recomponer las filas con cada movimiento. */
private class FocusHolder(var key: String? = null) {
    companion object {
        val Saver = Saver<FocusHolder, String>(save = { it.key }, restore = { FocusHolder(it) })
    }
}
@Composable
private fun Hero(
    title: Title,
    playFocus: FocusRequester,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(340.dp)
            .background(placeholderBrush(title.id)),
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
                .background(Brush.horizontalGradient(listOf(Night, Night.copy(alpha = 0.75f), Color.Transparent))),
        )
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = ScreenPadding)
                .width(560.dp),
        ) {
            Text(title.name, style = MaterialTheme.typography.displaySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (title.synopsis.isNotEmpty()) {
                Text(
                    title.synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(onClick = onPlay, modifier = Modifier.focusRequester(playFocus)) {
                    Text(stringResource(R.string.action_play))
                }
                Button(onClick = onDetails) { Text(stringResource(R.string.action_details)) }
            }
        }
    }
}
