/*
 * Copyright 2026 MinGyu
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.bossmg.android.lifelog.feature.journal.impl.presentation.home

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** How long typing must pause before the query is searched. */
internal const val SEARCH_DEBOUNCE_MILLIS = 100L

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class, SavedStateHandleSaveableApi::class)
@HiltViewModel
internal class HomeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: JournalEntryRepository,
) : ViewModel() {
    /** The search input; kept across process death so a running search comes back. */
    val searchFieldState: TextFieldState =
        savedStateHandle.saveable(key = "search", saver = TextFieldState.Saver) { TextFieldState() }

    private val userMessage = MutableStateFlow<UiText?>(null)

    private val entries: Flow<List<HomeEntryUi>> =
        repository
            .observeEntries()
            .map { entries -> entries.map { it.toHomeEntryUi() } }
            .catch {
                emit(emptyList())
                userMessage.value = DataError.Local.UNKNOWN.toUiText()
            }

    // An empty or blank field needs no index lookup, so it applies at once; a keyword waits
    // for typing to pause. mapLatest drops a search that a newer keyword made obsolete.
    private val search: Flow<HomeSearchUi> =
        snapshotFlow { searchFieldState.text.toString() }
            .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MILLIS }
            .distinctUntilChanged()
            .mapLatest { query -> searchFor(query) }

    val state: StateFlow<HomeState> =
        combine(entries, search, userMessage) { entries, search, message ->
            HomeState(
                isLoading = false,
                entries = entries,
                search = search,
                userMessage = message,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.OnClearSearchClick -> searchFieldState.clearText()

            HomeAction.OnMessageShown -> userMessage.value = null

            is HomeAction.OnEntryClick,
            HomeAction.OnSettingsClick,
            -> Unit
        }
    }

    private suspend fun searchFor(query: String): HomeSearchUi =
        when {
            query.isEmpty() -> {
                HomeSearchUi.Inactive
            }

            query.isBlank() -> {
                HomeSearchUi.BlankQuery
            }

            else -> {
                when (val outcome = repository.search(query)) {
                    is Outcome.Success -> {
                        HomeSearchUi.Results(query, outcome.data.map { it.toHomeEntryUi() })
                    }

                    is Outcome.Failure -> {
                        userMessage.value = outcome.error.toUiText()
                        HomeSearchUi.Failed
                    }
                }
            }
        }
}
