/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.tv.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.domain.usecase.GetTitleUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data object Error : DetailUiState
    data class Content(val title: Title, val resumeMs: Long?) : DetailUiState
}

class DetailViewModel(
    private val titleId: String,
    private val getTitle: GetTitleUseCase,
    private val progressStore: WatchProgressStore,
) : ViewModel() {

    private val _state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val state: StateFlow<DetailUiState> = _state

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = DetailUiState.Loading
            _state.value = try {
                val title = getTitle(titleId)
                if (title == null) {
                    DetailUiState.NotFound
                } else {
                    val resume = progressStore.get(titleId)
                        ?.takeIf { !it.isFinished && it.positionMs >= MIN_RESUME_MS }
                        ?.positionMs
                    DetailUiState.Content(title, resume)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DetailUiState.Error
            }
        }
    }

    companion object {
        const val MIN_RESUME_MS = 5_000L
    }
}
