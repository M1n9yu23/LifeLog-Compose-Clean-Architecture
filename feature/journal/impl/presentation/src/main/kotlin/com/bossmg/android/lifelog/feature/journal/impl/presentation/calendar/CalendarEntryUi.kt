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
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import java.time.LocalDate

/** An entry of the selected day, as the calendar lists it under the month grid. */
@Immutable
internal data class CalendarEntryUi(
    val id: String,
    val date: LocalDate,
    val title: String,
    val mood: Mood,
    /** The first attached photo, shown as the card's thumbnail. */
    val thumbnailUri: String?,
)

internal fun JournalEntry.toCalendarEntryUi(): CalendarEntryUi =
    CalendarEntryUi(
        id = id,
        date = date,
        title = title,
        mood = mood,
        thumbnailUri = photoUris.firstOrNull(),
    )
