/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.presentation.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accenture.test.androidtv.core.domain.model.StreamSource
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.domain.usecase.GetTitleUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data object Unavailable : PlayerUiState
    data object Error : PlayerUiState
    data class Ready(val title: Title, val source: StreamSource, val startMs: Long) : PlayerUiState
}

class PlayerViewModel(
    private val titleId: String,
    private val getTitle: GetTitleUseCase,
    private val progressStore: WatchProgressStore,
) : ViewModel() {

    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val state: StateFlow<PlayerUiState> = _state

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = PlayerUiState.Loading
            _state.value = try {
                val title = getTitle(titleId)
                val source = title?.source
                if (title == null || source == null) {
                    PlayerUiState.Unavailable
                } else {
                    val start = progressStore.get(titleId)?.resumePositionMs ?: 0L
                    PlayerUiState.Ready(title, source, start)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PlayerUiState.Error
            }
        }
    }
}
