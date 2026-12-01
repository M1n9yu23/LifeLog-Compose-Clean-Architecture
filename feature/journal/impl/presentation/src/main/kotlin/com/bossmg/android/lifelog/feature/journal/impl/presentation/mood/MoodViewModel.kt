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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.mood

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
internal class MoodViewModel @Inject constructor(
    repository: JournalEntryRepository,
) : ViewModel() {
    private val selectedMood = MutableStateFlow<Mood?>(null)
    private val userMessage = MutableStateFlow<UiText?>(null)

    private val moodCounts: Flow<Map<Mood, Int>> =
        repository
            .observeMoodCounts()
            .catch {
                emit(emptyMap())
                userMessage.value = DataError.Local.UNKNOWN.toUiText()
            }

    private val entries: Flow<List<JournalEntry>> =
        repository
            .observeEntries()
            .catch {
                emit(emptyList())
                userMessage.value = DataError.Local.UNKNOWN.toUiText()
            }

    val state: StateFlow<MoodState> =
        combine(moodCounts, entries, selectedMood, userMessage) { counts, entries, selected, message ->
            // A mood whose last entry was deleted has no tile left to show as selected.
            val selection = selected?.takeIf { it in counts }
            MoodState(
                isLoading = false,
                moodCounts = counts.toMoodCountUis(selectedMood = selection),
                entries =
                    if (selection == null) {
                        emptyList()
                    } else {
                        entries.filter { it.mood == selection }.map { it.toMoodEntryUi() }
                    },
                userMessage = message,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MoodState())

    fun onAction(action: MoodAction) {
        when (action) {
            is MoodAction.OnMoodClick -> selectedMood.update { current -> if (current == action.mood) null else action.mood }
            MoodAction.OnMessageShown -> userMessage.value = null
            is MoodAction.OnEntryClick -> Unit
        }
    }
}
