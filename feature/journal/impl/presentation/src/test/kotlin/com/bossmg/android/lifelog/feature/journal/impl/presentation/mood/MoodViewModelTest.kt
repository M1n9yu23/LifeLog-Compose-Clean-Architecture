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

import assertk.assertThat
import assertk.assertions.containsExactly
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
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MoodViewModelTest {
    private val repository = FakeJournalEntryRepository()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun state_beforeCollection_isLoading() {
        assertThat(MoodViewModel(repository).state.value.isLoading).isTrue()
    }

    @Test
    fun state_noEntries_noTilesAndNoEntries() =
        runTest {
            val viewModel = collectedViewModel()

            val state = viewModel.state.value
            assertThat(state.isLoading).isFalse()
            assertThat(state.moodCounts).isEmpty()
            assertThat(state.entries).isEmpty()
        }

    @Test
    fun state_oneEntry_oneTileWithCountOne() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.moodCounts).containsExactly(MoodCountUi(Mood.SAD, count = 1, isSelected = false))
        }

    @Test
    fun state_manyEntries_tilesInPickerOrderWithCounts() =
        runTest {
            repository.entries.value =
                listOf(entry("a", Mood.SAD), entry("b", Mood.JOY), entry("c", Mood.SAD), entry("d", Mood.MEMO))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.moodCounts).containsExactly(
                MoodCountUi(Mood.MEMO, count = 1, isSelected = false),
                MoodCountUi(Mood.JOY, count = 1, isSelected = false),
                MoodCountUi(Mood.SAD, count = 2, isSelected = false),
            )
        }

    @Test
    fun state_nothingSelected_listsNoEntries() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.JOY))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.entries).isEmpty()
        }

    @Test
    fun moodClick_selectsMoodAndListsOnlyItsEntries() =
        runTest {
            repository.entries.value =
                listOf(entry("a", Mood.SAD, photos = listOf("p")), entry("b", Mood.JOY), entry("c", Mood.SAD))
            val viewModel = collectedViewModel()

            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))

            val state = viewModel.state.value
            assertThat(state.moodCounts.filter { it.isSelected }.map { it.mood }).containsExactly(Mood.SAD)
            assertThat(state.entries).containsExactly(
                MoodEntryUi("a", DATE, "Entry a", Mood.SAD, thumbnailUri = "p"),
                MoodEntryUi("c", DATE, "Entry c", Mood.SAD, thumbnailUri = null),
            )
        }

    @Test
    fun moodClick_otherMood_switchesFilter() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD), entry("b", Mood.JOY))
            val viewModel = collectedViewModel()
            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))

            viewModel.onAction(MoodAction.OnMoodClick(Mood.JOY))

            assertThat(viewModel.state.value.moodCounts.filter { it.isSelected }.map { it.mood }).containsExactly(Mood.JOY)
            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("b")
        }

    @Test
    fun moodClick_selectedMoodAgain_clearsSelection() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD))
            val viewModel = collectedViewModel()
            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))

            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))

            assertThat(viewModel.state.value.moodCounts.none { it.isSelected }).isTrue()
            assertThat(viewModel.state.value.entries).isEmpty()
        }

    @Test
    fun state_entryOfSelectedMoodAdded_listsIt() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD))
            val viewModel = collectedViewModel()
            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))

            repository.entries.value = listOf(entry("new", Mood.SAD), entry("a", Mood.SAD))

            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("new", "a")
            assertThat(viewModel.state.value.moodCounts.single().count).isEqualTo(2)
        }

    @Test
    fun state_lastEntryOfSelectedMoodDeleted_clearsSelection() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD), entry("b", Mood.JOY))
            val viewModel = collectedViewModel()
            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))

            repository.entries.value = listOf(entry("b", Mood.JOY))

            assertThat(viewModel.state.value.moodCounts).containsExactly(MoodCountUi(Mood.JOY, count = 1, isSelected = false))
            assertThat(viewModel.state.value.entries).isEmpty()
        }

    @Test
    fun state_flowsFail_showsMessageAndNothingElse() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD))
            repository.failObserve = true

            val viewModel = collectedViewModel()

            val state = viewModel.state.value
            assertThat(state.isLoading).isFalse()
            assertThat(state.moodCounts).isEmpty()
            assertThat(state.userMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
        }

    @Test
    fun messageShown_afterFailure_clearsMessage() =
        runTest {
            repository.failObserve = true
            val viewModel = collectedViewModel()

            viewModel.onAction(MoodAction.OnMessageShown)

            assertThat(viewModel.state.value.userMessage).isNull()
        }

    @Test
    fun entryClick_leavesStateUnchanged() =
        runTest {
            repository.entries.value = listOf(entry("a", Mood.SAD))
            val viewModel = collectedViewModel()
            viewModel.onAction(MoodAction.OnMoodClick(Mood.SAD))
            val before = viewModel.state.value

            viewModel.onAction(MoodAction.OnEntryClick("a"))

            assertThat(viewModel.state.value).isEqualTo(before)
        }

    private fun TestScope.collectedViewModel(): MoodViewModel {
        val viewModel = MoodViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return viewModel
    }

    private fun entry(
        id: String,
        mood: Mood,
        photos: List<String> = emptyList(),
    ) = JournalEntry(
        id = id,
        date = DATE,
        title = "Entry $id",
        content = "",
        mood = mood,
        photoUris = photos,
    )

    private companion object {
        val DATE: LocalDate = LocalDate.of(2026, 11, 29)
    }
}
