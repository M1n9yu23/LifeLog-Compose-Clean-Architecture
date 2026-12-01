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
package com.bossmg.android.lifelog.feature.journal.impl.data.repository

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.prop
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.impl.data.ContentResolverImageUriAccess
import com.bossmg.android.lifelog.feature.journal.impl.data.HanFtsJournalSearchIndex
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalDatabase
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RoomJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntryDraft
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.gyugle.hanfts.SearchEngine
import dagger.Lazy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The repository over the real database, the native search engine and the content resolver. */
@RunWith(AndroidJUnit4::class)
class OfflineFirstJournalEntryRepositoryIntegrationTest {
    private lateinit var database: JournalDatabase
    private lateinit var engine: SearchEngine
    private lateinit var repository: OfflineFirstJournalEntryRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, JournalDatabase::class.java).build()
        engine = SearchEngine()
        val dao = database.journalEntryDao()
        val index = HanFtsJournalSearchIndex(Lazy { engine }, dao, Dispatchers.IO)
        repository =
            OfflineFirstJournalEntryRepository(
                local = RoomJournalDataSource(dao, database.syncStateDao(), index),
                imageUriAccess = ContentResolverImageUriAccess(context, Dispatchers.IO),
                clock = Clock.fixed(Instant.ofEpochMilli(1_000), ZoneOffset.UTC),
            )
    }

    @After
    fun tearDown() {
        engine.close()
        database.close()
    }

    @Test
    fun save_newEntry_isObservedWithItsFields() =
        runTest {
            val id = (repository.save(draft(title = "봄 산책", mood = Mood.HAPPY)) as Outcome.Success).data

            val stored = repository.observeEntry(id).first()

            assertThat(stored).isNotNull().prop(JournalEntry::title).isEqualTo("봄 산책")
            assertThat(stored!!.mood).isEqualTo(Mood.HAPPY)
        }

    @Test
    fun search_koreanText_findsSavedEntries() =
        runTest {
            val walk = (repository.save(draft(title = "봄 산책", content = "벚꽃이 피어서 행복했다")) as Outcome.Success).data
            repository.save(draft(title = "회의", content = "일정 정리"))

            val result = repository.search("행복")

            assertThat(result).isInstanceOf<Outcome.Success<List<JournalEntry>>>()
                .prop(Outcome.Success<List<JournalEntry>>::data)
                .transform { entries -> entries.map { it.id } }
                .containsExactly(walk)
        }

    @Test
    fun search_entryEditedAfterIndexing_findsTheNewTextOnly() =
        runTest {
            val id = (repository.save(draft(title = "초안", content = "사과")) as Outcome.Success).data
            repository.search("사과")

            repository.save(draft(id = id, title = "초안", content = "바나나"))

            assertThat(repository.search("사과")).isEqualTo(Outcome.Success(emptyList()))
            assertThat((repository.search("바나나") as Outcome.Success).data.map { it.id }).containsExactly(id)
        }

    @Test
    fun delete_savedEntry_disappearsFromReadsAndSearch() =
        runTest {
            val id = (repository.save(draft(title = "지울 기록", content = "비밀")) as Outcome.Success).data

            repository.delete(id)

            assertThat(repository.observeEntry(id).first()).isNull()
            assertThat(repository.observeEntries().first()).isEmpty()
            assertThat(repository.search("비밀")).isEqualTo(Outcome.Success(emptyList()))
        }

    @Test
    fun save_photosWithoutGrant_storesThemAndDoesNotFail() =
        runTest {
            val uris = listOf("content://media/external/images/media/1", "file:///sdcard/a.jpg")

            val id = (repository.save(draft(photoUris = uris)) as Outcome.Success).data

            assertThat(repository.observePhotoUris().first()).isEqualTo(uris)
            assertThat(repository.delete(id)).isEqualTo(Outcome.Success(Unit))
        }

    @Test
    fun delete_twice_secondIsNotFound() =
        runTest {
            val id = (repository.save(draft()) as Outcome.Success).data
            repository.delete(id)

            assertThat(repository.delete(id)).isEqualTo(Outcome.Failure(DataError.Local.NOT_FOUND))
        }

    private fun draft(
        id: String? = null,
        title: String = "제목",
        content: String = "내용",
        mood: Mood = Mood.MEMO,
        photoUris: List<String> = emptyList(),
    ) = JournalEntryDraft(
        id = id,
        date = LocalDate.of(2026, 4, 1),
        title = title,
        content = content,
        mood = mood,
        photoUris = photoUris,
    )
}
