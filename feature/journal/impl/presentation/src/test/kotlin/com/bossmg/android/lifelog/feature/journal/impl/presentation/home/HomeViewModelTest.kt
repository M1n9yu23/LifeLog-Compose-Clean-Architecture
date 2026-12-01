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

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.prop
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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val repository = FakeJournalEntryRepository()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    // Entries

    @Test
    fun state_beforeCollection_isLoading() {
        val viewModel = HomeViewModel(SavedStateHandle(), repository)

        assertThat(viewModel.state.value.isLoading).isTrue()
    }

    @Test
    fun state_noEntries_isEmptyAndNotLoading() =
        runTest {
            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.isLoading).isFalse()
            assertThat(viewModel.state.value.entries).isEmpty()
            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.Inactive)
        }

    @Test
    fun state_oneEntry_mapsItWithFirstPhotoAsThumbnail() =
        runTest {
            repository.entries.value = listOf(entry("a", title = "Walk", mood = Mood.JOY, photos = listOf("p1", "p2")))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.entries).containsExactly(
                HomeEntryUi("a", LocalDate.of(2026, 11, 29), "Walk", Mood.JOY, thumbnailUri = "p1"),
            )
        }

    @Test
    fun state_entryWithoutPhotos_hasNoThumbnail() =
        runTest {
            repository.entries.value = listOf(entry("a"))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.entries.single().thumbnailUri).isNull()
        }

    @Test
    fun state_manyEntries_keepsRepositoryOrder() =
        runTest {
            repository.entries.value = listOf(entry("c"), entry("a"), entry("b"))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("c", "a", "b")
        }

    @Test
    fun state_entriesChange_updatesList() =
        runTest {
            val viewModel = collectedViewModel()

            repository.entries.value = listOf(entry("new"))

            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("new")
        }

    @Test
    fun state_entriesFlowFails_showsMessageAndEmptyList() =
        runTest {
            repository.entries.value = listOf(entry("a"))
            repository.failObserve = true

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.isLoading).isFalse()
            assertThat(viewModel.state.value.entries).isEmpty()
            assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
        }

    @Test
    fun messageShown_afterFailure_clearsMessage() =
        runTest {
            repository.failObserve = true
            val viewModel = collectedViewModel()

            viewModel.onAction(HomeAction.OnMessageShown)

            assertThat(viewModel.state.value.userMessage).isNull()
        }

    // Search

    @Test
    fun search_emptyField_doesNotSearch() =
        runTest {
            collectedViewModel()
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS * 10)

            assertThat(repository.searchQueries).isEmpty()
        }

    @Test
    fun search_keyword_searchesOnlyAfterDebounce() =
        runTest {
            repository.entries.value = listOf(entry("a", title = "Evening walk"), entry("b", title = "Lunch"))
            val viewModel = collectedViewModel()

            viewModel.type("walk")
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS - 1)
            assertThat(repository.searchQueries).isEmpty()
            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.Inactive)

            advanceTimeBy(1)
            runCurrent()
            assertThat(repository.searchQueries).containsExactly("walk")
            assertThat(viewModel.state.value.search)
                .isInstanceOf<HomeSearchUi.Results>()
                .given { results ->
                    assertThat(results.query).isEqualTo("walk")
                    assertThat(results.entries.map { it.id }).containsExactly("a")
                }
        }

    @Test
    fun search_typingWithinDebounce_searchesOnlyLastKeyword() =
        runTest {
            val viewModel = collectedViewModel()

            viewModel.type("w")
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
            viewModel.type("wa")
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS / 2)
            viewModel.type("wal")
            advanceTimeBy(SEARCH_DEBOUNCE_MILLIS)
            runCurrent()

            assertThat(repository.searchQueries).containsExactly("wal")
        }

    @Test
    fun search_noMatch_showsEmptyResultsForQuery() =
        runTest {
            repository.entries.value = listOf(entry("a", title = "Lunch"))
            val viewModel = collectedViewModel()

            typeAndSettle(viewModel, "piano")

            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.Results("piano", emptyList()))
        }

    @Test
    fun search_blankQuery_doesNotSearchAndAsksForKeyword() =
        runTest {
            val viewModel = collectedViewModel()

            typeAndSettle(viewModel, "   ")

            assertThat(repository.searchQueries).isEmpty()
            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.BlankQuery)
        }

    @Test
    fun search_failure_showsMessageAndFailedSearch() =
        runTest {
            repository.searchError = DataError.Local.UNKNOWN
            val viewModel = collectedViewModel()

            typeAndSettle(viewModel, "walk")

            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.Failed)
            assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
        }

    @Test
    fun messageShown_afterSearchFailure_clearsMessageAndKeepsSearch() =
        runTest {
            repository.searchError = DataError.Local.UNKNOWN
            val viewModel = collectedViewModel()
            typeAndSettle(viewModel, "walk")

            viewModel.onAction(HomeAction.OnMessageShown)

            assertThat(viewModel.state.value)
                .prop(HomeState::userMessage)
                .isNull()
            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.Failed)
        }

    @Test
    fun clearSearch_withKeyword_emptiesFieldAndShowsAllEntries() =
        runTest {
            repository.entries.value = listOf(entry("a", title = "Walk"), entry("b"))
            val viewModel = collectedViewModel()
            typeAndSettle(viewModel, "Walk")

            viewModel.onAction(HomeAction.OnClearSearchClick)
            Snapshot.sendApplyNotifications()
            runCurrent()

            assertThat(viewModel.searchFieldState.text.toString()).isEqualTo("")
            assertThat(viewModel.state.value.search).isEqualTo(HomeSearchUi.Inactive)
            assertThat(viewModel.state.value.entries.map { it.id }).containsExactly("a", "b")
        }

    @Test
    fun navigationActions_leaveStateUnchanged() =
        runTest {
            repository.entries.value = listOf(entry("a"))
            val viewModel = collectedViewModel()
            val before = viewModel.state.value

            viewModel.onAction(HomeAction.OnEntryClick("a"))
            viewModel.onAction(HomeAction.OnSettingsClick)

            assertThat(viewModel.state.value).isEqualTo(before)
        }

    private fun TestScope.collectedViewModel(): HomeViewModel {
        val viewModel = HomeViewModel(SavedStateHandle(), repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return viewModel
    }

    private fun HomeViewModel.type(text: String) {
        searchFieldState.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    /** Types [text] and lets the debounce and the search finish. */
    private fun TestScope.typeAndSettle(
        viewModel: HomeViewModel,
        text: String,
    ) {
        viewModel.type(text)
        advanceTimeBy(SEARCH_DEBOUNCE_MILLIS)
        runCurrent()
    }

    private fun entry(
        id: String,
        title: String = "Entry $id",
        mood: Mood = Mood.MEMO,
        photos: List<String> = emptyList(),
    ) = JournalEntry(
        id = id,
        date = LocalDate.of(2026, 11, 29),
        title = title,
        content = "",
        mood = mood,
        photoUris = photos,
    )
}
