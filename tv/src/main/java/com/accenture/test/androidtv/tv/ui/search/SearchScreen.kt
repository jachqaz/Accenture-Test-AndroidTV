/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.accenture.test.androidtv.core.presentation.search.SearchUiState
import com.accenture.test.androidtv.core.presentation.search.SearchViewModel
import com.accenture.test.androidtv.tv.R
import com.accenture.test.androidtv.tv.ui.components.LoadingState
import com.accenture.test.androidtv.tv.ui.components.MessageState
import com.accenture.test.androidtv.tv.ui.components.ScreenPadding
import com.accenture.test.androidtv.tv.ui.components.TitleCard
import com.accenture.test.androidtv.tv.ui.theme.Panel
import com.accenture.test.androidtv.tv.ui.theme.Teal
import org.koin.androidx.compose.koinViewModel

@Composable
fun SearchScreen(
    onOpenDetail: (String) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        SearchField(query, viewModel::onQueryChange)
        Box(Modifier.fillMaxSize()) {
            when (val current = state) {
                SearchUiState.Idle -> MessageState(stringResource(R.string.search_prompt))
                SearchUiState.Loading -> LoadingState()
                SearchUiState.Error -> MessageState(stringResource(R.string.error_generic), actionLabel = stringResource(R.string.action_retry), onAction = viewModel::retry)
                is SearchUiState.NoResults -> MessageState(stringResource(R.string.search_empty, current.query))
                is SearchUiState.Results -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(280.dp),
                    contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(current.titles, key = { it.id }) { title ->
                        TitleCard(title, onClick = { onOpenDetail(title.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val description = stringResource(R.string.search_field_description)
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(Teal),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp)
            .semantics { contentDescription = description }
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Panel, RoundedCornerShape(12.dp))
                    .border(
                        BorderStroke(if (focused) 3.dp else 1.dp, if (focused) Teal else MaterialTheme.colorScheme.onSurfaceVariant),
                        RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                if (query.isEmpty()) {
                    Text(
                        stringResource(R.string.search_hint),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            }
        },
    )
}
