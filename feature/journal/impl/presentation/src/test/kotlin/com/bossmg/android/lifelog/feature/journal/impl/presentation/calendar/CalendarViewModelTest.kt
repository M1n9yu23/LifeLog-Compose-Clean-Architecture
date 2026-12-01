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

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.containsOnly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.FakeJournalEntryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
    private val repository = FakeJournalEntryRepository()
    private val today = LocalDate.of(2026, 11, 29)
    private val clock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC)

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun state_beforeCollection_isLoadingOnCurrentMonthAndToday() {
        val viewModel = CalendarViewModel(repository, clock)

        val state = viewModel.state.value
        assertThat(state.isLoading).isTrue()
        assertThat(state.month).isEqualTo(YearMonth.of(2026, 11))
        assertThat(state.selectedDate).isEqualTo(today)
        assertThat(state.today).isEqualTo(today)
    }

    @Test
    fun state_noEntries_noMarksAndNoEntries() =
        runTest {
            val viewModel = collectedViewModel()

            val state = viewModel.state.value
            assertThat(state.isLoading).isFalse()
            assertThat(state.markedDates).isEmpty()
            assertThat(state.entries).isEmpty()
            assertThat(state.loadError).isNull()
        }

    @Test
    fun state_entriesInMonth_marksTheirDaysOnly() =
        runTest {
            repository.entries.value =
                listOf(
                    entry("a", today),
                    entry("b", today),
                    entry("c", LocalDate.of(2026, 11, 3)),
                    entry("other month", LocalDate.of(2026, 10, 31)),
                )

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.markedDates)
                .containsExactlyInAnyOrder(today, LocalDate.of(2026, 11, 3))
        }

    @Test
    fun state_selectedToday_listsTodaysEntriesInRepositoryOrder() =
        runTest {
            repository.entries.value =
                listOf(
                    entry("b", today, photos = listOf("p1")),
                    entry("other day", today.minusDays(1)),
                    entry("a", today),
                )

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.entries).containsExactly(
                CalendarEntryUi("b", today, "Entry b", Mood.MEMO, thumbnailUri = "p1"),
                CalendarEntryUi("a", today, "Entry a", Mood.MEMO, thumbnailUri = null),
            )
        }

    @Test
    fun dateClick_otherDay_listsThatDaysEntries() =
        runTest {
            val day = LocalDate.of(2026, 11, 3)
            repository.entries.value = listOf(entry("today", today), entry("third", day))
            val viewModel = collectedViewModel()

            viewModel.onAction(CalendarAction.OnDateClick(day))

            assertThat(viewModel.state.value.selectedDate).isEqualTo(day)
            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("third")
        }

    @Test
    fun nextMonth_fromNovember_showsDecemberWithItsMarks() =
        runTest {
            val december = LocalDate.of(2026, 12, 24)
            repository.entries.value = listOf(entry("today", today), entry("eve", december))
            val viewModel = collectedViewModel()

            viewModel.onAction(CalendarAction.OnNextMonthClick)

            assertThat(viewModel.state.value.month).isEqualTo(YearMonth.of(2026, 12))
            assertThat(viewModel.state.value.markedDates).containsOnly(december)
        }

    @Test
    fun previousMonth_fromNovember_showsOctoberWithItsMarks() =
        runTest {
            val october = LocalDate.of(2026, 10, 9)
            repository.entries.value = listOf(entry("today", today), entry("hangul", october))
            val viewModel = collectedViewModel()

            viewModel.onAction(CalendarAction.OnPreviousMonthClick)

            assertThat(viewModel.state.value.month).isEqualTo(YearMonth.of(2026, 10))
            assertThat(viewModel.state.value.markedDates).containsOnly(october)
        }

    @Test
    fun nextMonth_twiceFromNovember_crossesIntoNextYear() =
        runTest {
            val viewModel = collectedViewModel()

            viewModel.onAction(CalendarAction.OnNextMonthClick)
            viewModel.onAction(CalendarAction.OnNextMonthClick)

            assertThat(viewModel.state.value.month).isEqualTo(YearMonth.of(2027, 1))
        }

    @Test
    fun nextMonth_selectsItsFirstDayAndListsThatDaysEntries() =
        runTest {
            val december1 = LocalDate.of(2026, 12, 1)
            repository.entries.value = listOf(entry("today", today), entry("first", december1))
            val viewModel = collectedViewModel()

            viewModel.onAction(CalendarAction.OnNextMonthClick)

            assertThat(viewModel.state.value.selectedDate).isEqualTo(december1)
            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("first")
        }

    @Test
    fun previousMonth_afterPickingADay_dropsThatDaysList() =
        runTest {
            val november3 = LocalDate.of(2026, 11, 3)
            repository.entries.value = listOf(entry("third", november3))
            val viewModel = collectedViewModel()
            viewModel.onAction(CalendarAction.OnDateClick(november3))

            viewModel.onAction(CalendarAction.OnPreviousMonthClick)

            assertThat(viewModel.state.value.selectedDate).isEqualTo(LocalDate.of(2026, 10, 1))
            assertThat(viewModel.state.value.entries).isEmpty()
        }

    @Test
    fun monthChange_backToTodaysMonth_selectsToday() =
        runTest {
            repository.entries.value = listOf(entry("today", today))
            val viewModel = collectedViewModel()

            viewModel.onAction(CalendarAction.OnNextMonthClick)
            viewModel.onAction(CalendarAction.OnPreviousMonthClick)

            assertThat(viewModel.state.value.selectedDate).isEqualTo(today)
            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("today")
        }

    @Test
    fun state_entryAdded_marksDayAndListsIt() =
        runTest {
            val viewModel = collectedViewModel()

            repository.entries.value = listOf(entry("new", today))

            assertThat(viewModel.state.value.markedDates).containsOnly(today)
            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("new")
        }

    @Test
    fun state_queriesFail_showsErrorInsteadOfEntries() =
        runTest {
            repository.entries.value = listOf(entry("today", today))
            repository.failObserve = true

            val viewModel = collectedViewModel()

            val state = viewModel.state.value
            assertThat(state.isLoading).isFalse()
            assertThat(state.loadError).isEqualTo(DataError.Local.UNKNOWN.toUiText())
            assertThat(state.markedDates).isEmpty()
            assertThat(state.entries).isEmpty()
        }

    @Test
    fun state_afterFailure_laterQueriesSucceed_clearsError() =
        runTest {
            val november3 = LocalDate.of(2026, 11, 3)
            repository.entries.value = listOf(entry("third", november3))
            repository.failObserve = true
            val viewModel = collectedViewModel()

            repository.failObserve = false
            viewModel.onAction(CalendarAction.OnNextMonthClick)
            viewModel.onAction(CalendarAction.OnPreviousMonthClick)
            viewModel.onAction(CalendarAction.OnDateClick(november3))

            val state = viewModel.state.value
            assertThat(state.loadError).isNull()
            assertThat(state.markedDates).containsOnly(november3)
            assertThat(state.entries.map { it.id }).containsExactly("third")
        }

    @Test
    fun entryClick_leavesStateUnchanged() =
        runTest {
            repository.entries.value = listOf(entry("today", today))
            val viewModel = collectedViewModel()
            val before = viewModel.state.value

            viewModel.onAction(CalendarAction.OnEntryClick("today"))

            assertThat(viewModel.state.value).isEqualTo(before)
        }

    private fun TestScope.collectedViewModel(): CalendarViewModel {
        val viewModel = CalendarViewModel(repository, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return viewModel
    }

    private fun entry(
        id: String,
        date: LocalDate,
        photos: List<String> = emptyList(),
    ) = JournalEntry(
        id = id,
        date = date,
        title = "Entry $id",
        content = "",
        mood = Mood.MEMO,
        photoUris = photos,
    )
}
