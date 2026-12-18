/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.tv.R
import com.accenture.test.androidtv.tv.ui.theme.Panel
import com.accenture.test.androidtv.tv.ui.theme.PanelHigh
import com.accenture.test.androidtv.tv.ui.theme.Teal
import kotlin.math.abs

val ScreenPadding = 48.dp
private val CardShape = RoundedCornerShape(12.dp)

@Composable
fun TitleCard(
    title: Title,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 280.dp,
    progress: Float? = null,
) {
    val description = title.year?.let { stringResource(R.string.card_description, title.name, it) }
        ?: stringResource(R.string.card_description_no_year, title.name)
    Surface(
        onClick = onClick,
        modifier = modifier
            .width(width)
            .aspectRatio(16f / 9f)
            .semantics { contentDescription = description },
        shape = ClickableSurfaceDefaults.shape(CardShape),
        colors = ClickableSurfaceDefaults.colors(containerColor = Panel, focusedContainerColor = PanelHigh),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(3.dp, Teal), shape = CardShape),
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(placeholderBrush(title.id)))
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
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(
                    text = title.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progress != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(Teal),
                )
            }
        }
    }
}

/** Degradado estable por id para los títulos sin imagen. */
fun placeholderBrush(seed: String): Brush {
    val hue = abs(seed.hashCode()) % 360f
    return Brush.linearGradient(listOf(Color.hsv(hue, 0.5f, 0.35f), Color.hsv((hue + 40f) % 360f, 0.6f, 0.2f)))
}

@Composable
fun TitleRail(
    rail: Rail,
    onTitleClick: (Title) -> Unit,
    modifier: Modifier = Modifier,
    progressOf: (Title) -> Float? = { null },
    restoreTitleId: String? = null,
    restoreRequester: FocusRequester? = null,
    onTitleFocused: (Title) -> Unit = {},
) {
    val initialIndex = remember { rail.titles.indexOfFirst { it.id == restoreTitleId }.coerceAtLeast(0) }
    val rowState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    Column(modifier) {
        Text(
            text = rail.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = ScreenPadding, bottom = 12.dp),
        )
        LazyRow(
            state = rowState,
            modifier = Modifier.focusRestorer(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = ScreenPadding, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(rail.titles, key = { it.id }) { title ->
                val requester = if (title.id == restoreTitleId) restoreRequester else null
                TitleCard(
                    title = title,
                    onClick = { onTitleClick(title) },
                    progress = progressOf(title),
                    modifier = Modifier
                        .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
                        .onFocusChanged { if (it.isFocused) onTitleFocused(title) },
                )
            }
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.loading), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun MessageState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val requester = remember { FocusRequester() }
    LaunchedEffect(actionLabel) { if (actionLabel != null) runCatching { requester.requestFocus() } }
    Column(
        modifier.fillMaxSize().padding(ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Row(Modifier.padding(top = 24.dp)) {
                Button(onClick = onAction, modifier = Modifier.focusRequester(requester)) {
                    Text(actionLabel)
                }
            }
        }
    }
}
