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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.gallery

import app.cash.turbine.test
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
class GalleryViewModelTest {
    private val repository = FakeJournalEntryRepository()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun state_beforeCollection_isLoading() {
        assertThat(GalleryViewModel(repository).state.value.isLoading).isTrue()
    }

    @Test
    fun state_noPhotos_isEmptyAndNotLoading() =
        runTest {
            repository.entries.value = listOf(entry("a", photos = emptyList()))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.isLoading).isFalse()
            assertThat(viewModel.state.value.photoUris).isEmpty()
        }

    @Test
    fun state_onePhoto_showsIt() =
        runTest {
            repository.entries.value = listOf(entry("a", photos = listOf("p1")))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.photoUris).containsExactly("p1")
        }

    @Test
    fun state_manyPhotos_keepsEntryThenAttachmentOrder() =
        runTest {
            repository.entries.value = listOf(entry("new", photos = listOf("n1", "n2")), entry("old", photos = listOf("o1")))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.photoUris).containsExactly("n1", "n2", "o1")
        }

    @Test
    fun state_photoInSeveralEntries_showsItOnce() =
        runTest {
            repository.entries.value = listOf(entry("a", photos = listOf("shared", "a1")), entry("b", photos = listOf("shared")))

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.photoUris).containsExactly("shared", "a1")
        }

    @Test
    fun state_photoAdded_goesFromEmptyToPhoto() =
        runTest {
            val viewModel = GalleryViewModel(repository)

            viewModel.state.test {
                // Whether the loading state is seen first depends on the dispatcher; the settled one counts.
                val settled = expectMostRecentItem()
                assertThat(settled.isLoading).isFalse()
                assertThat(settled.photoUris).isEmpty()

                repository.entries.value = listOf(entry("a", photos = listOf("p1")))

                assertThat(awaitItem().photoUris).containsExactly("p1")
            }
        }

    @Test
    fun state_flowFails_showsMessageAndNoPhotos() =
        runTest {
            repository.entries.value = listOf(entry("a", photos = listOf("p1")))
            repository.failObserve = true

            val viewModel = collectedViewModel()

            assertThat(viewModel.state.value.isLoading).isFalse()
            assertThat(viewModel.state.value.photoUris).isEmpty()
            assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
        }

    @Test
    fun messageShown_afterFailure_clearsMessage() =
        runTest {
            repository.failObserve = true
            val viewModel = collectedViewModel()

            viewModel.onAction(GalleryAction.OnMessageShown)

            assertThat(viewModel.state.value.userMessage).isNull()
        }

    private fun TestScope.collectedViewModel(): GalleryViewModel {
        val viewModel = GalleryViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return viewModel
    }

    private fun entry(
        id: String,
        photos: List<String>,
    ) = JournalEntry(
        id = id,
        date = LocalDate.of(2026, 11, 29),
        title = "Entry $id",
        content = "",
        mood = Mood.MEMO,
        photoUris = photos,
    )
}
