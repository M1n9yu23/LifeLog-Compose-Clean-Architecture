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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class CalendarViewModel @Inject constructor(
    private val repository: JournalEntryRepository,
    private val clock: Clock,
) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now(clock))
    private val selectedDate = MutableStateFlow(LocalDate.now(clock))

    // Each query is re-run when its key changes; a failed one yields null, which the state
    // shows as an error until a later query for another key (or a re-subscription) succeeds.
    private val markedDates: Flow<Set<LocalDate>?> =
        month.flatMapLatest { month ->
            repository
                .observeEntriesIn(month)
                .map<List<JournalEntry>, Set<LocalDate>?> { entries -> entries.mapTo(HashSet()) { it.date } }
                .catch { emit(null) }
        }

    private val dayEntries: Flow<List<CalendarEntryUi>?> =
        selectedDate.flatMapLatest { date ->
            repository
                .observeEntriesOn(date)
                .map<List<JournalEntry>, List<CalendarEntryUi>?> { entries -> entries.map { it.toCalendarEntryUi() } }
                .catch { emit(null) }
        }

    val state: StateFlow<CalendarState> =
        combine(month, selectedDate, markedDates, dayEntries) { month, selectedDate, markedDates, dayEntries ->
            CalendarState(
                month = month,
                selectedDate = selectedDate,
                today = LocalDate.now(clock),
                markedDates = markedDates.orEmpty(),
                entries = dayEntries.orEmpty(),
                isLoading = false,
                loadError = if (markedDates == null || dayEntries == null) DataError.Local.UNKNOWN.toUiText() else null,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarState(month = month.value, selectedDate = selectedDate.value, today = LocalDate.now(clock)),
        )

    fun onAction(action: CalendarAction) {
        when (action) {
            is CalendarAction.OnDateClick -> selectedDate.value = action.date
            CalendarAction.OnPreviousMonthClick -> showMonth(month.value.minusMonths(1))
            CalendarAction.OnNextMonthClick -> showMonth(month.value.plusMonths(1))
            is CalendarAction.OnEntryClick -> Unit
        }
    }

    /**
     * Shows [target] and selects a day in it, so the list under the grid always belongs to the
     * month on screen: today in today's month, the first day in any other.
     */
    private fun showMonth(target: YearMonth) {
        val today = LocalDate.now(clock)
        selectedDate.value = if (YearMonth.from(today) == target) today else target.atDay(1)
        month.value = target
    }
}
