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
package com.bossmg.android.lifelog.feature.journal.impl.data.datasource

import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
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
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.impl.data.FakeJournalSearchIndex
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeJournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeSyncStateDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.JournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException

// The entry functions are covered through OfflineFirstJournalEntryRepositoryTest; these are the
// row functions the sync uses.
class RoomJournalDataSourceTest {
    private val syncStateDao = FakeSyncStateDao()
    private val entryDao = FakeJournalEntryDao(syncStateDao)
    private val searchIndex = FakeJournalSearchIndex()
    private val dataSource = RoomJournalDataSource(entryDao, syncStateDao, searchIndex)

    @Test
    fun syncRowQueries_mixedRows_splitByFlags() =
        runTest {
            entryDao.seed(
                row("dirty"),
                row("clean", isSynced = true),
                row("deleted", isDeleted = true),
            )

            assertThat(dataSource.unsyncedRows().ids()).containsExactly("dirty")
            assertThat(dataSource.syncedRows().ids()).containsExactly("clean")
            assertThat(dataSource.deletedUnsyncedRows().ids()).containsExactly("deleted")
        }

    @Test
    fun upsertPulledRows_pulledRows_storesAndIndexesThem() =
        runTest {
            entryDao.seed(row("a", title = "old", isSynced = true))

            val outcome = dataSource.upsertPulledRows(listOf(row("a", title = "new", isSynced = true), row("b", isSynced = true)))

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(entryDao.rows.value.getValue("a").title).isEqualTo("new")
            assertThat(searchIndex.documents.keys).containsExactlyInAnyOrder("a", "b")
            assertThat(searchIndex.documents.getValue("a").first).isEqualTo("new")
        }

    @Test
    fun upsertPulledRows_rowsWithUnpushedChanges_keepsThemAndIndexesOnlyStoredRows() =
        runTest {
            entryDao.seed(row("edited", title = "local"), row("deleted", title = "local", isDeleted = true))
            searchIndex.documents["edited"] = "local" to "content"

            val outcome =
                dataSource.upsertPulledRows(
                    listOf(
                        row("edited", title = "cloud", isSynced = true),
                        row("deleted", title = "cloud", isSynced = true),
                        row("new", title = "cloud", isSynced = true),
                    ),
                )

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(entryDao.rows.value.getValue("edited").title).isEqualTo("local")
            assertThat(entryDao.rows.value.getValue("edited").isSynced).isFalse()
            assertThat(entryDao.rows.value.getValue("deleted").isDeleted).isTrue()
            assertThat(entryDao.rows.value.getValue("new").title).isEqualTo("cloud")
            assertThat(searchIndex.documents.keys).containsExactlyInAnyOrder("edited", "new")
            assertThat(searchIndex.documents.getValue("edited").first).isEqualTo("local")
        }

    @Test
    fun upsertPulledRows_empty_succeedsWithoutWriting() =
        runTest {
            entryDao.failure = SQLiteException()

            assertThat(dataSource.upsertPulledRows(emptyList())).isEqualTo(Outcome.Success(Unit))
        }

    @Test
    fun upsertPulledRows_diskFull_returnsDiskFullAndLeavesIndexAlone() =
        runTest {
            entryDao.failure = SQLiteFullException()

            assertThat(dataSource.upsertPulledRows(listOf(row("a")))).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
            assertThat(searchIndex.documents).isEmpty()
        }

    @Test
    fun insertNewRows_someExist_keepsLocalRowsAndIndexesOnlyInserted() =
        runTest {
            entryDao.seed(row("a", title = "local"))
            searchIndex.documents["a"] = "local" to "content"

            val outcome = dataSource.insertNewRows(listOf(row("a", title = "remote"), row("b", title = "remote b")))

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(entryDao.rows.value.getValue("a").title).isEqualTo("local")
            assertThat(searchIndex.documents.getValue("a").first).isEqualTo("local")
            assertThat(searchIndex.documents.getValue("b").first).isEqualTo("remote b")
        }

    @Test
    fun markSynced_rowChangedAfterPush_staysUnsynced() =
        runTest {
            entryDao.seed(row("same", updatedAt = 5L), row("edited", updatedAt = 5L))
            val pushed = (dataSource.unsyncedRows() as Outcome.Success).data
            entryDao.seed(row("edited", updatedAt = 6L))

            dataSource.markSynced(pushed)

            assertThat(entryDao.rows.value.getValue("same").isSynced).isTrue()
            assertThat(entryDao.rows.value.getValue("edited").isSynced).isFalse()
        }

    @Test
    fun hardDelete_ids_removesRowsAndIndexEntries() =
        runTest {
            entryDao.seed(row("a"), row("b", isDeleted = true), row("kept"))
            searchIndex.documents["a"] = "t" to "c"
            searchIndex.documents["kept"] = "t" to "c"

            val outcome = dataSource.hardDelete(listOf("a", "b"))

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(entryDao.rows.value.keys).containsOnly("kept")
            assertThat(searchIndex.documents.keys).containsOnly("kept")
        }

    @Test
    fun hardDelete_storageFailure_keepsIndexEntries() =
        runTest {
            entryDao.seed(row("a"))
            searchIndex.documents["a"] = "t" to "c"
            entryDao.failure = SQLiteException()

            assertThat(dataSource.hardDelete(listOf("a"))).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
            assertThat(searchIndex.documents.keys).containsOnly("a")
        }

    @Test
    fun hardDeleteSynced_mixedRows_removesOnlySyncedRowsAndTheirIndexEntries() =
        runTest {
            entryDao.seed(row("synced", isSynced = true), row("edited"), row("deleted", isDeleted = true), row("kept", isSynced = true))
            listOf("synced", "edited", "kept").forEach { searchIndex.documents[it] = "t" to "c" }

            val outcome = dataSource.hardDeleteSynced(listOf("synced", "edited", "deleted", "unknown"))

            assertThat(outcome).isEqualTo(Outcome.Success(setOf("synced")))
            assertThat(entryDao.rows.value.keys).containsOnly("edited", "deleted", "kept")
            assertThat(searchIndex.documents.keys).containsOnly("edited", "kept")
        }

    @Test
    fun hardDeleteSynced_empty_succeedsWithoutTouchingStorage() =
        runTest {
            entryDao.failure = SQLiteException()

            assertThat(dataSource.hardDeleteSynced(emptyList())).isEqualTo(Outcome.Success(emptySet()))
        }

    @Test
    fun hardDeleteSynced_storageFailure_keepsIndexEntries() =
        runTest {
            entryDao.seed(row("a", isSynced = true))
            searchIndex.documents["a"] = "t" to "c"
            entryDao.failure = SQLiteException()

            assertThat(dataSource.hardDeleteSynced(listOf("a"))).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
            assertThat(searchIndex.documents.keys).containsOnly("a")
        }

    @Test
    fun clearAll_rowsWatermarksAndIndex_allEmptied() =
        runTest {
            entryDao.seed(row("a"), row("b", isDeleted = true))
            syncStateDao.watermarks["u1"] = 10L
            searchIndex.documents["a"] = "t" to "c"

            val outcome = dataSource.clearAll()

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(entryDao.rows.value).isEmpty()
            assertThat(syncStateDao.watermarks).isEmpty()
            assertThat(searchIndex.documents).isEmpty()
        }

    @Test
    fun clearAll_storageFailure_returnsErrorAndKeepsIndex() =
        runTest {
            entryDao.failure = SQLiteFullException()

            assertThat(dataSource.clearAll()).isEqualTo(Outcome.Failure(DataError.Local.DISK_FULL))
            assertThat(searchIndex.clearCount).isEqualTo(0)
        }

    @Test
    fun lastSyncedAt_neverSynced_isNull() =
        runTest {
            assertThat(dataSource.lastSyncedAt("u1")).isEqualTo(Outcome.Success(null))
        }

    @Test
    fun setLastSyncedAt_value_isReadBack() =
        runTest {
            dataSource.setLastSyncedAt("u1", 42L)

            assertThat(dataSource.lastSyncedAt("u1")).isEqualTo(Outcome.Success(42L))
        }

    @Test
    fun lastSyncedAt_storageFailure_returnsUnknown() =
        runTest {
            syncStateDao.failure = SQLiteException()

            assertThat(dataSource.lastSyncedAt("u1")).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
        }

    @Test
    fun storageCall_cancelledDuringFailingCall_rethrowsCancellationInsteadOfFailing() =
        runTest {
            val cancellingDao =
                object : JournalEntryDao by entryDao {
                    override suspend fun getUnsynced(): List<JournalEntryEntity> {
                        currentCoroutineContext().cancel()
                        throw IOException()
                    }
                }
            val dataSource = RoomJournalDataSource(cancellingDao, syncStateDao, searchIndex)
            var outcome: Outcome<List<JournalEntryEntity>, DataError.Local>? = null

            launch { outcome = dataSource.unsyncedRows() }.join()

            assertThat(outcome).isNull()
        }

    private fun Outcome<List<JournalEntryEntity>, DataError.Local>.ids(): List<String> =
        (this as Outcome.Success).data.map { it.id }

    private fun row(
        id: String,
        title: String = "title",
        updatedAt: Long = 1L,
        isSynced: Boolean = false,
        isDeleted: Boolean = false,
    ) = JournalEntryEntity(
        id = id,
        date = "2026-03-01",
        title = title,
        content = "content",
        mood = "메모",
        photoUris = emptyList(),
        updatedAt = updatedAt,
        isSynced = isSynced,
        isDeleted = isDeleted,
    )
}
