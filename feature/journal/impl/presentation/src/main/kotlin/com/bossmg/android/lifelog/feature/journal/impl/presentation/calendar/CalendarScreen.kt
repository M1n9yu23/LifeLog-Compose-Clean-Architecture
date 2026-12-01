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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.EntryCard
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.MonthCalendarGrid
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.MonthCalendarHeader
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun CalendarRoot(
    onEntryClick: (String) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CalendarScreen(
        state = state,
        onAction = { action ->
            when (action) {
                is CalendarAction.OnEntryClick -> onEntryClick(action.entryId)
                else -> viewModel.onAction(action)
            }
        },
    )
}

@Composable
internal fun CalendarScreen(
    state: CalendarState,
    onAction: (CalendarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(LifeLogTheme.spacing.medium),
    ) {
        item(key = "month", contentType = "month") {
            Column {
                MonthCalendarHeader(
                    month = state.month,
                    onPreviousMonthClick = { onAction(CalendarAction.OnPreviousMonthClick) },
                    onNextMonthClick = { onAction(CalendarAction.OnNextMonthClick) },
                )
                Spacer(Modifier.height(LifeLogTheme.spacing.medium))
                MonthCalendarGrid(
                    month = state.month,
                    selectedDate = state.selectedDate,
                    today = state.today,
                    markedDates = state.markedDates,
                    onDateClick = { onAction(CalendarAction.OnDateClick(it)) },
                )
                Spacer(Modifier.height(LifeLogTheme.spacing.screenMargin))
            }
        }

        val loadError = state.loadError
        if (loadError != null) {
            item(key = "error", contentType = "error") { LoadError(message = loadError) }
        } else {
            items(state.entries, key = { it.id }, contentType = { "entry" }) { entry ->
                EntryCard(
                    date = entry.date,
                    title = entry.title,
                    mood = entry.mood,
                    thumbnailUri = entry.thumbnailUri,
                    onClick = { onAction(CalendarAction.OnEntryClick(entry.id)) },
                    modifier = Modifier.padding(vertical = LifeLogTheme.spacing.small),
                )
            }
        }
    }
}

@Composable
private fun LoadError(message: UiText) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(LifeLogTheme.spacing.section),
        horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = LifeLogIcons.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
        )
        Text(
            text = message.asString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private val previewToday = LocalDate.of(2026, 11, 29)

private val previewState =
    CalendarState(
        month = YearMonth.from(previewToday),
        selectedDate = previewToday,
        today = previewToday,
        markedDates = setOf(previewToday, previewToday.minusDays(3), previewToday.minusDays(15)),
        entries =
            listOf(
                CalendarEntryUi("1", previewToday, "Morning coffee", Mood.HAPPY, thumbnailUri = null),
                CalendarEntryUi("2", previewToday, "Evening walk", Mood.OKAY, thumbnailUri = "content://photo/1"),
            ),
        isLoading = false,
    )

@Composable
private fun CalendarScreenPreview(
    state: CalendarState,
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CalendarScreen(state = state, onAction = {})
        }
    }
}

@Preview(name = "Selected day with entries")
@Composable
private fun CalendarScreenEntriesPreview() {
    CalendarScreenPreview(state = previewState)
}

@Preview(name = "Selected day with entries, dark")
@Composable
private fun CalendarScreenEntriesDarkPreview() {
    CalendarScreenPreview(state = previewState, darkTheme = true)
}

@Preview(name = "Empty month")
@Composable
private fun CalendarScreenEmptyPreview() {
    CalendarScreenPreview(state = previewState.copy(markedDates = emptySet(), entries = emptyList()))
}

@Preview(name = "Load error")
@Composable
private fun CalendarScreenErrorPreview() {
    CalendarScreenPreview(
        state =
            previewState.copy(
                markedDates = emptySet(),
                entries = emptyList(),
                loadError = UiText.StringResource(com.bossmg.android.lifelog.core.presentation.R.string.error_unknown),
            ),
    )
}

@Preview(name = "Load error, dark")
@Composable
private fun CalendarScreenErrorDarkPreview() {
    CalendarScreenPreview(
        state =
            previewState.copy(
                markedDates = emptySet(),
                entries = emptyList(),
                loadError = UiText.StringResource(com.bossmg.android.lifelog.core.presentation.R.string.error_unknown),
            ),
        darkTheme = true,
    )
}
