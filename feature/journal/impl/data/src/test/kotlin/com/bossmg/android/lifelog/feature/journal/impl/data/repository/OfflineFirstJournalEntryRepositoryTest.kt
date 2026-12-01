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

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.prop
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.impl.data.FakeImageUriAccess
import com.bossmg.android.lifelog.feature.journal.impl.data.FakeJournalSearchIndex
import com.bossmg.android.lifelog.feature.journal.impl.data.TestClock
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeJournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeSyncStateDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.JournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RoomJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntryDraft
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth

class OfflineFirstJournalEntryRepositoryTest {
    private val dao = FakeJournalEntryDao()
    private val searchIndex = FakeJournalSearchIndex()
    private val imageUriAccess = FakeImageUriAccess()
    private val clock = TestClock(millis = 1_000L)
    private val repository =
        OfflineFirstJournalEntryRepository(
            local = RoomJournalDataSource(dao, FakeSyncStateDao(), searchIndex),
            imageUriAccess = imageUriAccess,
            clock = clock,
        )

    // Reads

    @Test
    fun observeEntries_rows_newestFirstWithoutDeleted() =
        runTest {
            dao.seed(
                row("old", date = "2026-01-01"),
                row("new", date = "2026-02-01"),
                row("gone", date = "2026-03-01", isDeleted = true),
            )

            assertThat(repository.observeEntries().first().map { it.id }).containsExactly("new", "old")
        }

    @Test
    fun observeEntries_rowWithUnreadableDate_isLeftOut() =
        runTest {
            dao.seed(row("ok"), row("broken", date = "not-a-date"))

            assertThat(repository.observeEntries().first().map { it.id }).containsExactly("ok")
        }

    @Test
    fun observeEntriesOn_date_onlyThatDay() =
        runTest {
            dao.seed(row("a", date = "2026-03-10"), row("b", date = "2026-03-11"))

            assertThat(repository.observeEntriesOn(LocalDate.of(2026, 3, 10)).first().map { it.id }).containsExactly("a")
        }

    @Test
    fun observeEntriesIn_leapFebruary_coversFirstToTwentyNinth() =
        runTest {
            dao.seed(
                row("jan", date = "2024-01-31"),
                row("first", date = "2024-02-01"),
                row("leap", date = "2024-02-29"),
                row("mar", date = "2024-03-01"),
            )

            assertThat(repository.observeEntriesIn(YearMonth.of(2024, 2)).first().map { it.id })
                .containsExactly("leap", "first")
        }

    @Test
    fun observeEntry_existingAndDeleted_onlyExistingFound() =
        runTest {
            dao.seed(row("a", mood = "행복"), row("gone", isDeleted = true))

            assertThat(repository.observeEntry("a").first()).isNotNull().prop(JournalEntry::mood).isEqualTo(Mood.HAPPY)
            assertThat(repository.observeEntry("gone").first()).isNull()
        }

    @Test
    fun observeMoodCounts_keyAndLegacyEmojiValue_countAsOneMood() =
        runTest {
            dao.seed(
                row("1", mood = "기쁨"),
                row("2", mood = "😊 기쁨"),
                row("3", mood = "슬픔"),
                row("4", mood = "슬픔", isDeleted = true),
            )

            assertThat(repository.observeMoodCounts().first()).isEqualTo(mapOf(Mood.JOY to 2, Mood.SAD to 1))
        }

    @Test
    fun observeMoodCounts_noEntries_isEmpty() =
        runTest {
            assertThat(repository.observeMoodCounts().first()).isEmpty()
        }

    @Test
    fun observePhotoUris_entries_flattenedNewestEntryFirst() =
        runTest {
            dao.seed(
                row("old", date = "2026-01-01", photoUris = listOf("content://p/1")),
                row("new", date = "2026-02-01", photoUris = listOf("content://p/2", "content://p/3")),
                row("none", date = "2026-03-01"),
            )

            assertThat(repository.observePhotoUris().first()).containsExactly("content://p/2", "content://p/3", "content://p/1")
        }

    // Search

    @Test
    fun search_blankQuery_succeedsEmptyWithoutTouchingTheIndex() =
        runTest {
            assertThat(repository.search("   ")).isEqualTo(Outcome.Success(emptyList()))
            assertThat(repository.search("")).isEqualTo(Outcome.Success(emptyList()))
            assertThat(searchIndex.searchCount).isEqualTo(0)
        }

    @Test
    fun search_indexHits_returnsEntriesInScoreOrder() =
        runTest {
            dao.seed(row("a"), row("b"), row("c"))
            searchIndex.searchResults = listOf("c", "a", "b")

            val result = repository.search("행복")

            assertThat(result).isInstanceOf<Outcome.Success<List<JournalEntry>>>()
                .prop(Outcome.Success<List<JournalEntry>>::data)
                .transform { entries -> entries.map { it.id } }
                .containsExactly("c", "a", "b")
        }

    @Test
    fun search_indexKnowsRowsTheDatabaseLost_skipsThem() =
        runTest {
            dao.seed(row("a"), row("gone", isDeleted = true))
            searchIndex.searchResults = listOf("missing", "gone", "a")

            val result = repository.search("q")

            assertThat(result).isInstanceOf<Outcome.Success<List<JournalEntry>>>()
                .prop(Outcome.Success<List<JournalEntry>>::data)
                .transform { entries -> entries.map { it.id } }
                .containsExactly("a")
        }

    @Test
    fun search_noHits_succeedsEmpty() =
        runTest {
            searchIndex.searchResults = emptyList()

            assertThat(repository.search("q")).isEqualTo(Outcome.Success(emptyList()))
        }

    @Test
    fun search_indexFails_returnsUnknown() =
        runTest {
            searchIndex.searchFailure = IllegalStateException("native")

            assertThat(repository.search("q")).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
        }

    @Test
    fun search_databaseFails_returnsLocalError() =
        runTest {
            searchIndex.searchResults = listOf("a")
            dao.failure = SQLiteException()

            assertThat(repository.search("q")).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
        }

    // Save

    @Test
    fun save_newDraft_assignsIdAndStoresUnsyncedRowStampedByClock() =
        runTest {
            val outcome = repository.save(draft(id = null, title = "First"))

            val id = (outcome as Outcome.Success).data
            assertThat(id.isNotBlank()).isTrue()
            val stored = dao.rows.value.getValue(id)
            assertThat(stored.title).isEqualTo("First")
            assertThat(stored.updatedAt).isEqualTo(1_000L)
            assertThat(stored.isSynced).isFalse()
            assertThat(stored.isDeleted).isFalse()
        }

    @Test
    fun save_twoNewDrafts_getDifferentIds() =
        runTest {
            val first = repository.save(draft(id = null)) as Outcome.Success
            val second = repository.save(draft(id = null)) as Outcome.Success

            assertThat(first.data).isNotEqualTo(second.data)
            assertThat(dao.rows.value.keys).containsExactlyInAnyOrder(first.data, second.data)
        }

    @Test
    fun save_newDraft_storesMoodAndDateAsStorageValues() =
        runTest {
            val id = (repository.save(draft(id = null, mood = Mood.PROUD, date = LocalDate.of(2026, 5, 9))) as Outcome.Success).data

            val stored = dao.rows.value.getValue(id)
            assertThat(stored.mood).isEqualTo("뿌듯함")
            assertThat(stored.date).isEqualTo("2026-05-09")
        }

    @Test
    fun save_newDraft_indexesTheEntry() =
        runTest {
            val id = (repository.save(draft(id = null, title = "행복한 하루", content = "산책")) as Outcome.Success).data

            assertThat(searchIndex.documents[id]).isEqualTo("행복한 하루" to "산책")
        }

    @Test
    fun save_editOfSyncedEntry_keepsIdAndMarksItUnsyncedWithNewTimestamp() =
        runTest {
            dao.seed(row("a", title = "old", updatedAt = 1L, isSynced = true))
            clock.millis = 5_000L

            val outcome = repository.save(draft(id = "a", title = "new"))

            assertThat(outcome).isEqualTo(Outcome.Success("a"))
            val stored = dao.rows.value.getValue("a")
            assertThat(stored.title).isEqualTo("new")
            assertThat(stored.updatedAt).isEqualTo(5_000L)
            assertThat(stored.isSynced).isFalse()
            assertThat(searchIndex.documents["a"]).isEqualTo("new" to "content")
        }

    @Test
    fun save_editOfMissingEntry_returnsNotFoundAndWritesNothing() =
        runTest {
            val outcome = repository.save(draft(id = "missing"))

            assertThat(outcome).isEqualTo(Outcome.Failure(DataError.Local.NOT_FOUND))
            assertThat(dao.rows.value).isEmpty()
        }

    @Test
    fun save_editOfDeletedEntry_returnsNotFoundAndDoesNotResurrectIt() =
        runTest {
            dao.seed(row("gone", isDeleted = true, updatedAt = 1L))

            val outcome = repository.save(draft(id = "gone"))

            assertThat(outcome).isEqualTo(Outcome.Failure(DataError.Local.NOT_FOUND))
            assertThat(dao.rows.value.getValue("gone").isDeleted).isTrue()
        }

    @Test
    fun save_newPhotos_retainsThem() =
        runTest {
            repository.save(draft(id = null, photoUris = listOf("content://p/1", "content://p/2")))

            assertThat(imageUriAccess.held).containsExactlyInAnyOrder("content://p/1", "content://p/2")
        }

    @Test
    fun save_editKeepingPhotos_retainsOnlyAddedAndReleasesNothing() =
        runTest {
            dao.seed(row("a", photoUris = listOf("content://p/1")))

            repository.save(draft(id = "a", photoUris = listOf("content://p/1", "content://p/2")))

            assertThat(imageUriAccess.retained).containsExactly("content://p/2")
            assertThat(imageUriAccess.released).isEmpty()
        }

    @Test
    fun save_editRemovingUnsharedPhoto_releasesIt() =
        runTest {
            dao.seed(row("a", photoUris = listOf("content://p/1", "content://p/2")))

            repository.save(draft(id = "a", photoUris = listOf("content://p/2")))

            assertThat(imageUriAccess.released).containsExactly("content://p/1")
        }

    @Test
    fun save_editRemovingPhotoAnotherEntryUses_keepsIt() =
        runTest {
            dao.seed(
                row("a", photoUris = listOf("content://p/shared")),
                row("b", photoUris = listOf("content://p/shared")),
            )

            repository.save(draft(id = "a", photoUris = emptyList()))

            assertThat(imageUriAccess.released).isEmpty()
        }

    @Test
    fun save_editRemovingPhotoOnlyADeletedEntryUses_releasesIt() =
        runTest {
            dao.seed(
                row("a", photoUris = listOf("content://p/1")),
                row("gone", photoUris = listOf("content://p/1"), isDeleted = true),
            )

            repository.save(draft(id = "a", photoUris = emptyList()))

            assertThat(imageUriAccess.released).containsExactly("content://p/1")
        }

    @Test
    fun save_diskFull_returnsDiskFullAndKeepsPermissionsWhenReferencesAreUnreadable() =
        runTest {
            dao.failure = SQLiteFullException()

            val outcome = repository.save(draft(id = null, photoUris = listOf("content://p/new")))

            assertThat(outcome).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
            // Which photos are still used cannot be read either, so no permission is released.
            assertThat(imageUriAccess.released).isEmpty()
        }

    @Test
    fun save_writeFailsButReferencesReadable_releasesOnlyUnreferencedNewPhotos() =
        runTest {
            dao.seed(row("other", photoUris = listOf("content://p/shared")))
            val failingWrites =
                object : JournalEntryDao by dao {
                    override suspend fun upsert(entry: JournalEntryEntity) = throw SQLiteFullException()
                }
            val repository =
                OfflineFirstJournalEntryRepository(
                    local = RoomJournalDataSource(failingWrites, FakeSyncStateDao(), searchIndex),
                    imageUriAccess = imageUriAccess,
                    clock = clock,
                )

            val outcome = repository.save(draft(id = null, photoUris = listOf("content://p/new", "content://p/shared")))

            assertThat(outcome).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
            assertThat(imageUriAccess.released).containsExactly("content://p/new")
            assertThat(searchIndex.documents).isEmpty()
        }

    @Test
    fun save_otherStorageFailure_returnsUnknown() =
        runTest {
            dao.failure = SQLiteException()

            assertThat(repository.save(draft(id = null))).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
        }

    @Test
    fun save_unexpectedException_returnsUnknown() =
        runTest {
            dao.failure = IOException()

            assertThat(repository.save(draft(id = null))).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
        }

    @Test
    fun save_lookupOfEditedEntryFails_returnsTheErrorAndRetainsNothing() =
        runTest {
            dao.failure = SQLiteFullException()

            val outcome = repository.save(draft(id = "a", photoUris = listOf("content://p/1")))

            assertThat(outcome).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
            assertThat(imageUriAccess.retained).isEmpty()
        }

    // Delete

    @Test
    fun delete_existingEntry_softDeletesUnsyncedWithNewTimestamp() =
        runTest {
            dao.seed(row("a", updatedAt = 1L, isSynced = true))
            clock.millis = 9_000L

            val outcome = repository.delete("a")

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            val stored = dao.rows.value.getValue("a")
            assertThat(stored.isDeleted).isTrue()
            assertThat(stored.isSynced).isFalse()
            assertThat(stored.updatedAt).isEqualTo(9_000L)
        }

    @Test
    fun delete_existingEntry_disappearsFromReadsAndIndex() =
        runTest {
            dao.seed(row("a"))
            searchIndex.documents["a"] = "title" to "content"

            repository.delete("a")

            assertThat(repository.observeEntries().first()).isEmpty()
            assertThat(searchIndex.documents.containsKey("a")).isFalse()
        }

    @Test
    fun delete_missingEntry_returnsNotFound() =
        runTest {
            assertThat(repository.delete("missing")).isEqualTo(Outcome.Failure(DataError.Local.NOT_FOUND))
        }

    @Test
    fun delete_alreadyDeletedEntry_returnsNotFound() =
        runTest {
            dao.seed(row("gone", isDeleted = true))

            assertThat(repository.delete("gone")).isEqualTo(Outcome.Failure(DataError.Local.NOT_FOUND))
        }

    @Test
    fun delete_entryWithPhotos_releasesOnlyPhotosNoOtherEntryUses() =
        runTest {
            dao.seed(
                row("a", photoUris = listOf("content://p/own", "content://p/shared")),
                row("b", photoUris = listOf("content://p/shared")),
            )

            repository.delete("a")

            assertThat(imageUriAccess.released).containsExactly("content://p/own")
        }

    @Test
    fun delete_storageFailure_returnsLocalErrorAndReleasesNothing() =
        runTest {
            dao.seed(row("a", photoUris = listOf("content://p/1")))
            dao.failure = SQLiteFullException()

            assertThat(repository.delete("a")).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
            assertThat(imageUriAccess.released).isEmpty()
        }

    private fun draft(
        id: String?,
        date: LocalDate = LocalDate.of(2026, 3, 1),
        title: String = "title",
        content: String = "content",
        mood: Mood = Mood.MEMO,
        photoUris: List<String> = emptyList(),
    ) = JournalEntryDraft(id = id, date = date, title = title, content = content, mood = mood, photoUris = photoUris)

    private fun row(
        id: String,
        date: String = "2026-03-01",
        title: String = "title",
        mood: String = "메모",
        photoUris: List<String> = emptyList(),
        updatedAt: Long = 1L,
        isSynced: Boolean = false,
        isDeleted: Boolean = false,
    ) = JournalEntryEntity(
        id = id,
        date = date,
        title = title,
        content = "content",
        mood = mood,
        photoUris = photoUris,
        updatedAt = updatedAt,
        isSynced = isSynced,
        isDeleted = isDeleted,
    )
}
