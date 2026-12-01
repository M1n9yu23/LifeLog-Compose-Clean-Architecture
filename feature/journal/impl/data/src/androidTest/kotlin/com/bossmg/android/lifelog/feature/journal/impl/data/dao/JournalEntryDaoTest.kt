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
package com.bossmg.android.lifelog.feature.journal.impl.data.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import assertk.assertions.prop
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalDatabase
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.SyncStateEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JournalEntryDaoTest {
    private lateinit var database: JournalDatabase
    private lateinit var dao: JournalEntryDao
    private lateinit var syncStateDao: SyncStateDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, JournalDatabase::class.java).build()
        dao = database.journalEntryDao()
        syncStateDao = database.syncStateDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun observeAll_mixedDates_newestDateFirstThenLatestChange() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("old", date = "2026-01-01", updatedAt = 9),
                    row("new-early", date = "2026-03-01", updatedAt = 1),
                    row("new-late", date = "2026-03-01", updatedAt = 5),
                    row("mid", date = "2026-02-15", updatedAt = 3),
                ),
            )

            assertThat(dao.observeAll().first().map { it.id })
                .containsExactly("new-late", "new-early", "mid", "old")
        }

    @Test
    fun observeAll_softDeletedRow_isLeftOut() =
        runTest {
            dao.upsertAll(listOf(row("live"), row("gone", isDeleted = true)))

            assertThat(dao.observeAll().first().map { it.id }).containsExactly("live")
        }

    @Test
    fun observeAll_afterWrite_emitsAgain() =
        runTest {
            dao.upsert(row("a"))
            assertThat(dao.observeAll().first().map { it.id }).containsExactly("a")

            dao.upsert(row("b", date = "2026-04-01"))

            assertThat(dao.observeAll().first().map { it.id }).containsExactly("b", "a")
        }

    @Test
    fun observeOn_date_onlyThatDayLatestChangeFirst() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("a", date = "2026-03-10", updatedAt = 1),
                    row("b", date = "2026-03-10", updatedAt = 2),
                    row("other", date = "2026-03-11"),
                    row("deleted", date = "2026-03-10", isDeleted = true),
                ),
            )

            assertThat(dao.observeOn("2026-03-10").first().map { it.id }).containsExactly("b", "a")
        }

    @Test
    fun observeBetween_month_includesBothEndsAndNothingOutside() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("before", date = "2026-01-31"),
                    row("first", date = "2026-02-01"),
                    row("middle", date = "2026-02-14"),
                    row("last", date = "2026-02-28"),
                    row("after", date = "2026-03-01"),
                    row("deleted", date = "2026-02-10", isDeleted = true),
                ),
            )

            assertThat(dao.observeBetween("2026-02-01", "2026-02-28").first().map { it.id })
                .containsExactly("last", "middle", "first")
        }

    @Test
    fun observeById_liveAndDeletedAndMissing_onlyLiveRowFound() =
        runTest {
            dao.upsertAll(listOf(row("live"), row("gone", isDeleted = true)))

            assertThat(dao.observeById("live").first()).isNotNull().prop(JournalEntryEntity::id).isEqualTo("live")
            assertThat(dao.observeById("gone").first()).isNull()
            assertThat(dao.observeById("missing").first()).isNull()
        }

    @Test
    fun observeMoodCounts_rows_countsOnlyUsedMoodsOfLiveRows() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("1", mood = "기쁨"),
                    row("2", mood = "기쁨"),
                    row("3", mood = "슬픔"),
                    row("4", mood = "슬픔", isDeleted = true),
                    row("5", mood = "😊 기쁨"),
                ),
            )

            assertThat(dao.observeMoodCounts().first())
                .isEqualTo(mapOf("기쁨" to 2, "슬픔" to 1, "😊 기쁨" to 1))
        }

    @Test
    fun observeMoodCounts_noRows_isEmpty() =
        runTest {
            assertThat(dao.observeMoodCounts().first()).isEmpty()
        }

    @Test
    fun observePhotoUriColumns_rows_liveRowsWithPhotosInListOrder() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("old", date = "2026-01-01", photoUris = listOf("content://a/1")),
                    row("new", date = "2026-02-01", photoUris = listOf("content://a/2", "content://a/3")),
                    row("none", date = "2026-03-01", photoUris = emptyList()),
                    row("gone", date = "2026-04-01", photoUris = listOf("content://a/4"), isDeleted = true),
                ),
            )

            assertThat(dao.observePhotoUriColumns().first())
                .containsExactly("[\"content://a/2\",\"content://a/3\"]", "[\"content://a/1\"]")
        }

    @Test
    fun photoUris_separatorCharacters_roundTripThroughTheColumn() =
        runTest {
            val uris = listOf("content://p/a|b", "content://p/c,d", "content://p/\"e\"")
            dao.upsert(row("a", photoUris = uris))

            assertThat(dao.getById("a")).isNotNull().prop(JournalEntryEntity::photoUris).isEqualTo(uris)
        }

    @Test
    fun getByIds_ids_returnsOnlyLiveMatches() =
        runTest {
            dao.upsertAll(listOf(row("a"), row("b"), row("c"), row("gone", isDeleted = true)))

            assertThat(dao.getByIds(listOf("c", "a", "gone", "missing")).map { it.id })
                .containsExactlyInAnyOrder("a", "c")
        }

    @Test
    fun getPhotoUriColumns_rows_skipsDeletedRows() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("a", photoUris = listOf("content://a/1")),
                    row("gone", photoUris = listOf("content://a/2"), isDeleted = true),
                ),
            )

            assertThat(dao.getPhotoUriColumns()).containsExactly("[\"content://a/1\"]")
        }

    @Test
    fun markDeleted_liveRow_marksDeletedUnsyncedWithNewTimestamp() =
        runTest {
            dao.upsert(row("a", updatedAt = 1, isSynced = true))

            val changed = dao.markDeleted("a", updatedAt = 7)

            assertThat(changed).isEqualTo(1)
            val stored = dao.getDeletedUnsynced().single()
            assertThat(stored.updatedAt).isEqualTo(7L)
            assertThat(stored.isSynced).isFalse()
            assertThat(dao.getById("a")).isNull()
        }

    @Test
    fun markDeleted_missingOrDeletedRow_changesNothing() =
        runTest {
            dao.upsert(row("gone", updatedAt = 1, isDeleted = true))

            assertThat(dao.markDeleted("missing", updatedAt = 7)).isEqualTo(0)
            assertThat(dao.markDeleted("gone", updatedAt = 7)).isEqualTo(0)
            assertThat(dao.getDeletedUnsynced().single().updatedAt).isEqualTo(1L)
        }

    @Test
    fun syncQueries_mixedRows_splitByFlags() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("dirty", isSynced = false),
                    row("clean", isSynced = true),
                    row("deleted-dirty", isSynced = false, isDeleted = true),
                    row("deleted-clean", isSynced = true, isDeleted = true),
                ),
            )

            assertThat(dao.getUnsynced().map { it.id }).containsExactly("dirty")
            assertThat(dao.getSynced().map { it.id }).containsExactly("clean")
            assertThat(dao.getDeletedUnsynced().map { it.id }).containsExactly("deleted-dirty")
        }

    @Test
    fun markSynced_rowUnchangedSincePush_isMarkedSynced() =
        runTest {
            dao.upsert(row("a", updatedAt = 5))
            val pushed = dao.getUnsynced()

            dao.markSynced(pushed)

            assertThat(dao.getUnsynced()).isEmpty()
            assertThat(dao.getSynced().map { it.id }).containsExactly("a")
        }

    @Test
    fun markSynced_rowEditedDuringPush_staysUnsynced() =
        runTest {
            dao.upsertAll(listOf(row("edited", updatedAt = 5), row("same", updatedAt = 5)))
            val pushed = dao.getUnsynced()
            dao.upsert(row("edited", title = "newer", updatedAt = 6))

            dao.markSynced(pushed)

            assertThat(dao.getUnsynced().map { it.id }).containsExactly("edited")
            assertThat(dao.getSynced().map { it.id }).containsExactly("same")
        }

    @Test
    fun upsertAll_existingId_replacesTheRow() =
        runTest {
            dao.upsert(row("a", title = "old", isSynced = false))

            dao.upsertAll(listOf(row("a", title = "new", isSynced = true)))

            val stored = dao.getById("a")
            assertThat(stored).isNotNull().prop(JournalEntryEntity::title).isEqualTo("new")
            assertThat(stored!!.isSynced).isTrue()
        }

    @Test
    fun upsertPulled_rowsWithUnpushedChanges_keepsThemAndStoresTheRest() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("synced", title = "old", isSynced = true),
                    row("edited", title = "local", isSynced = false),
                    row("deleted", title = "local", isSynced = false, isDeleted = true),
                ),
            )
            val pulled =
                listOf("synced", "edited", "deleted", "new").map { row(it, title = "cloud", updatedAt = 9, isSynced = true) }

            val stored = dao.upsertPulled(pulled)

            assertThat(stored.map { it.id }).containsExactly("synced", "new")
            assertThat(dao.getById("synced")).isNotNull().prop(JournalEntryEntity::title).isEqualTo("cloud")
            assertThat(dao.getById("new")).isNotNull().prop(JournalEntryEntity::title).isEqualTo("cloud")
            assertThat(dao.getUnsynced()).containsExactly(row("edited", title = "local", isSynced = false))
            assertThat(dao.getDeletedUnsynced())
                .containsExactly(row("deleted", title = "local", isSynced = false, isDeleted = true))
        }

    @Test
    fun upsertPulled_moreIdsThanOneStatementAllows_skipsEveryUnsyncedRow() =
        runTest {
            val ids = (1..1_200).map { "id-$it" }
            dao.upsertAll(listOf(row("id-1", title = "local"), row("id-1200", title = "local")))

            val stored = dao.upsertPulled(ids.map { row(it, title = "cloud", isSynced = true) })

            assertThat(stored.size).isEqualTo(1_198)
            assertThat(dao.getUnsynced().map { it.id }).containsExactlyInAnyOrder("id-1", "id-1200")
            assertThat(dao.getUnsynced().map { it.title }).containsExactly("local", "local")
        }

    @Test
    fun hardDeleteSynced_rowsWithUnpushedChanges_keepsThemAndRemovesTheRest() =
        runTest {
            dao.upsertAll(
                listOf(
                    row("synced", isSynced = true),
                    row("edited", isSynced = false),
                    row("deleted", isSynced = false, isDeleted = true),
                    row("kept", isSynced = true),
                ),
            )

            val removed = dao.hardDeleteSynced(listOf("synced", "edited", "deleted", "unknown"))

            assertThat(removed).containsExactly("synced")
            assertThat(dao.getSynced().map { it.id }).containsExactly("kept")
            assertThat(dao.getUnsynced().map { it.id }).containsExactly("edited")
            assertThat(dao.getDeletedUnsynced().map { it.id }).containsExactly("deleted")
        }

    @Test
    fun hardDeleteSynced_moreIdsThanOneStatementAllows_removesEverySyncedRow() =
        runTest {
            val ids = (1..1_200).map { "id-$it" }
            dao.upsertAll(ids.map { row(it, isSynced = it != "id-1200") })

            val removed = dao.hardDeleteSynced(ids)

            assertThat(removed.size).isEqualTo(1_199)
            assertThat(dao.getAll().map { it.id }).containsExactly("id-1200")
        }

    @Test
    fun insertAllIgnoringConflicts_existingId_keepsLocalRowAndReportsSkip() =
        runTest {
            dao.upsert(row("a", title = "local"))

            val rowIds = dao.insertAllIgnoringConflicts(listOf(row("a", title = "remote"), row("b")))

            assertThat(rowIds.map { it == -1L }).containsExactly(true, false)
            assertThat(dao.getById("a")).isNotNull().prop(JournalEntryEntity::title).isEqualTo("local")
            assertThat(dao.getById("b")).isNotNull()
        }

    @Test
    fun hardDeleteByIds_moreIdsThanOneStatementAllows_removesAll() =
        runTest {
            val ids = (1..1_200).map { "id-$it" }
            dao.upsertAll(ids.map { row(it) } + row("kept"))

            dao.hardDeleteByIds(ids)

            assertThat(dao.getAll().map { it.id }).containsExactly("kept")
        }

    @Test
    fun hardDeleteByIds_softDeletedRow_isRemovedForGood() =
        runTest {
            dao.upsert(row("gone", isDeleted = true))

            dao.hardDeleteByIds(listOf("gone"))

            assertThat(dao.getDeletedUnsynced()).isEmpty()
        }

    @Test
    fun clearAll_rowsAndWatermarks_removesBoth() =
        runTest {
            dao.upsertAll(listOf(row("a"), row("b", isDeleted = true)))
            syncStateDao.upsert(SyncStateEntity(userId = "u1", lastSyncedAt = 10))

            dao.clearAll()

            assertThat(dao.getAll()).isEmpty()
            assertThat(dao.getDeletedUnsynced()).isEmpty()
            assertThat(syncStateDao.getLastSyncedAt("u1")).isNull()
        }

    private fun row(
        id: String,
        date: String = "2026-03-01",
        title: String = "title $id",
        mood: String = "메모",
        photoUris: List<String> = emptyList(),
        updatedAt: Long = 1,
        isSynced: Boolean = false,
        isDeleted: Boolean = false,
    ) = JournalEntryEntity(
        id = id,
        date = date,
        title = title,
        content = "content $id",
        mood = mood,
        photoUris = photoUris,
        updatedAt = updatedAt,
        isSynced = isSynced,
        isDeleted = isDeleted,
    )
}
