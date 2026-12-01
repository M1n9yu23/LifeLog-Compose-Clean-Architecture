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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.editor

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth

/**
 * The date dialog while it is open: the month it shows and the day picked so far. An entry is
 * about a day that has happened, so nothing after [today] can be picked.
 */
@Immutable
internal data class EditorDateDialogUi(
    val month: YearMonth,
    /** Applied to the entry only when the user confirms. */
    val selectedDate: LocalDate,
    val today: LocalDate,
) {
    /** False on today's month: every later month lies wholly in the future. */
    val canShowNextMonth: Boolean
        get() = month < YearMonth.from(today)
}
