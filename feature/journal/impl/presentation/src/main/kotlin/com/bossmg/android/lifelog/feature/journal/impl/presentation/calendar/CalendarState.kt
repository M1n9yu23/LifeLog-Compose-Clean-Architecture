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

import androidx.compose.runtime.Immutable
import com.bossmg.android.lifelog.core.presentation.UiText
import java.time.LocalDate
import java.time.YearMonth

@Immutable
internal data class CalendarState(
    /** The month the grid shows. */
    val month: YearMonth,
    /** The day whose entries are listed; it may lie outside [month]. */
    val selectedDate: LocalDate,
    val today: LocalDate,
    /** The days of [month] that have at least one entry. */
    val markedDates: Set<LocalDate> = emptySet(),
    /** The entries of [selectedDate], most recently changed first. */
    val entries: List<CalendarEntryUi> = emptyList(),
    /** True until the month and the selected day have loaded once. */
    val isLoading: Boolean = true,
    /**
     * Why the month or the day could not be read, or `null`. It is not a one-off message: it
     * stays while the failed query is shown and goes away once a later query succeeds.
     */
    val loadError: UiText? = null,
)
