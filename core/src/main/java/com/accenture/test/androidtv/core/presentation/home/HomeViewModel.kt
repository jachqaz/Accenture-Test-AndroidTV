/*
 * Copyright (c) 2026 Johan Castano. All rights reserved.
 */
package com.accenture.test.androidtv.core.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accenture.test.androidtv.core.domain.model.HomeContent
import com.accenture.test.androidtv.core.domain.model.Rail
import com.accenture.test.androidtv.core.domain.model.Title
import com.accenture.test.androidtv.core.domain.repository.WatchProgressStore
import com.accenture.test.androidtv.core.domain.usecase.GetHomeUseCase
import com.accenture.test.androidtv.core.domain.usecase.GetRecommendationsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data object Error : HomeUiState
    data class Content(
        val hero: Title?,
        val rails: List<Rail>,
        val progress: Map<String, Float>,
        val offline: Boolean,
    ) : HomeUiState
}

class HomeViewModel(
    private val getHome: GetHomeUseCase,
    private val getRecommendations: GetRecommendationsUseCase,
    private val progressStore: WatchProgressStore,
) : ViewModel() {

    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state

    private var home: HomeContent? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = HomeUiState.Loading
            _state.value = try {
                home = getHome()
                build(home!!)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                HomeUiState.Error
            }
        }
    }

    /** Recalcula "Continuar viendo" y recomendaciones al volver del reproductor. */
    fun refreshProgress() {
        val content = home ?: return
        viewModelScope.launch {
            _state.value = try {
                build(content)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value
            }
        }
    }

    private suspend fun build(content: HomeContent): HomeUiState {
        if (content.rails.isEmpty()) return HomeUiState.Empty
        val catalog = content.rails.flatMap { it.titles }.distinctBy { it.id }
        val entries = progressStore.recent(MAX_CONTINUE).filter { !it.isFinished }
        val continueTitles = entries.mapNotNull { entry -> catalog.firstOrNull { it.id == entry.titleId } }
        val recommended = getRecommendations(home = content)
        val rails = buildList {
            if (continueTitles.isNotEmpty()) add(Rail(RAIL_CONTINUE, "", continueTitles))
            if (recommended.isNotEmpty()) add(Rail(RAIL_RECOMMENDED, "", recommended))
            addAll(content.rails)
        }
        return HomeUiState.Content(
            hero = catalog.firstOrNull { it.posterUrl != null } ?: catalog.first(),
            rails = rails,
            progress = entries.associate { it.titleId to it.fraction },
            offline = content.offline,
        )
    }

    companion object {
        const val RAIL_CONTINUE = "continue"
        const val RAIL_RECOMMENDED = "recommended"
        private const val MAX_CONTINUE = 10
    }
}
