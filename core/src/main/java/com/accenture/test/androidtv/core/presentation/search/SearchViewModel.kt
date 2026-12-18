/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.usecase.SearchTitlesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data object Error : SearchUiState
    data class NoResults(val query: String) : SearchUiState
    data class Results(val titles: List<Title>) : SearchUiState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val searchTitles: SearchTitlesUseCase) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val retryTick = MutableStateFlow(0)

    val state: StateFlow<SearchUiState> = combine(
        _query.debounce(DEBOUNCE_MS).distinctUntilChanged(),
        retryTick,
    ) { text, _ -> text.trim() }
        .flatMapLatest { text ->
            flow {
                if (text.isEmpty()) {
                    emit(SearchUiState.Idle)
                    return@flow
                }
                emit(SearchUiState.Loading)
                emit(
                    try {
                        val titles = searchTitles(text)
                        if (titles.isEmpty()) SearchUiState.NoResults(text) else SearchUiState.Results(titles)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        SearchUiState.Error
                    },
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SearchUiState.Idle)

    fun onQueryChange(text: String) {
        _query.value = text
    }

    fun retry() {
        retryTick.value++
    }

    companion object {
        const val DEBOUNCE_MS = 400L
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}
