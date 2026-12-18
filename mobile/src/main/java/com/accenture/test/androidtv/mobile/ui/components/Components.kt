/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import coil3.compose.AsyncImage
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.mobile.R
import com.accenture.test.androidtv.mobile.ui.theme.Panel
import com.accenture.test.androidtv.mobile.ui.theme.PanelHigh
import com.accenture.test.androidtv.mobile.ui.theme.Teal
import kotlin.math.abs

val ScreenPadding = 16.dp
private val CardShape = RoundedCornerShape(12.dp)

@Composable
fun TitleCard(
    title: Title,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
) {
    val description = title.year?.let { stringResource(R.string.card_description, title.name, it) }
        ?: stringResource(R.string.card_description_no_year, title.name)
    Card(
        onClick = onClick,
        modifier = modifier
            .aspectRatio(16f / 9f)
            .semantics { contentDescription = description },
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = Panel),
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
                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
    name: String,
    titles: List<Title>,
    onTitleClick: (Title) -> Unit,
    modifier: Modifier = Modifier,
    progressOf: (Title) -> Float? = { null },
    cardWidth: Dp = 220.dp,
) {
    Column(modifier) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = ScreenPadding, bottom = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = ScreenPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(titles, key = { it.id }) { title ->
                TitleCard(
                    title = title,
                    onClick = { onTitleClick(title) },
                    progress = progressOf(title),
                    modifier = Modifier.width(cardWidth),
                )
            }
        }
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading)
    Column(
        modifier.fillMaxSize().semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = Teal)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 16.dp))
    }
}

@Composable
fun MessageState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().padding(ScreenPadding * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = message, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction, modifier = Modifier.padding(top = 24.dp)) { Text(actionLabel) }
        }
    }
}

@Composable
fun OfflineBanner(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.offline_banner),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .fillMaxWidth()
            .background(PanelHigh)
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
    )
}
