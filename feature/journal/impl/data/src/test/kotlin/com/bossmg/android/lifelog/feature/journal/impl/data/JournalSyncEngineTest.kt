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
package com.bossmg.android.lifelog.feature.journal.impl.data

import android.database.sqlite.SQLiteException
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.containsOnly
import assertk.assertions.doesNotContain
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionObserver
import com.bossmg.android.lifelog.feature.auth.api.Session
import com.bossmg.android.lifelog.feature.auth.api.User
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeJournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeSyncStateDao
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.FakeRemoteJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RoomJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.dto.JournalEntryDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class JournalSyncEngineTest {
    private val syncStates = FakeSyncStateDao()
    private val dao = FakeJournalEntryDao(syncStates)
    private val searchIndex = FakeJournalSearchIndex()
    private val remote = FakeRemoteJournalDataSource()
    private val imageUriAccess = FakeImageUriAccess()
    private val clock = TestClock(millis = NOW)
    private val sessionObserver = FakeSessionObserver(Session.SignedIn(USER))
    private val engine =
        JournalSyncEngine(
            sessionObserver = sessionObserver,
            local = RoomJournalDataSource(dao, syncStates, searchIndex),
            remote = remote,
            imageUriAccess = imageUriAccess,
            clock = clock,
        )

    // Signed out

    @Test
    fun syncNow_signedOut_succeedsWithoutTouchingAnything() =
        runTest {
            sessionObserver.session.value = Session.SignedOut
            dao.seed(row("a", isSynced = false))

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))

            assertThat(remote.calls).isEmpty()
            assertThat(dao.rows.value.getValue("a").isSynced).isFalse()
            assertThat(syncStates.watermarks).isEmpty()
        }

    @Test
    fun pushPendingChanges_signedOut_succeedsWithoutTouchingAnything() =
        runTest {
            sessionObserver.session.value = Session.SignedOut
            dao.seed(row("a", isSynced = false), row("d", isSynced = false, isDeleted = true))

            assertThat(engine.pushPendingChanges()).isEqualTo(Outcome.Success(Unit))

            assertThat(remote.calls).isEmpty()
            assertThat(dao.rows.value.keys).containsOnly("a", "d")
        }

    // Push

    @Test
    fun pushPendingChanges_deletionsAndChanges_deletesFirstThenUpsertsAndDoesNotPull() =
        runTest {
            dao.seed(row("a", isSynced = false), row("d", isSynced = false, isDeleted = true))

            assertThat(engine.pushPendingChanges()).isEqualTo(Outcome.Success(Unit))

            assertThat(remote.calls).containsExactly("delete:$USER_ID", "upsert:$USER_ID")
        }

    @Test
    fun pushPendingChanges_deletion_removesTheCloudCopyLeavesATombstoneAndRemovesTheRow() =
        runTest {
            remote.seed(USER_ID, document("d"))
            dao.seed(row("d", isSynced = false, isDeleted = true))

            engine.pushPendingChanges()

            assertThat(remote.entries.getValue(USER_ID)).isEmpty()
            assertThat(remote.tombstones.getValue(USER_ID)).isEqualTo(mapOf("d" to NOW))
            assertThat(dao.rows.value).isEmpty()
        }

    @Test
    fun pushPendingChanges_changedRow_upsertsItsCloudCopyAndMarksItSynced() =
        runTest {
            dao.seed(row("a", title = "Title", content = "Body", isSynced = false, photoUris = listOf("content://p/1")))

            engine.pushPendingChanges()

            assertThat(remote.upserted).containsExactly(listOf(document("a", title = "Title", description = "Body")))
            assertThat(dao.rows.value.getValue("a").isSynced).isTrue()
        }

    @Test
    fun pushPendingChanges_rowEditedDuringThePush_staysUnsynced() =
        runTest {
            dao.seed(row("a", title = "First", isSynced = false, updatedAt = 10))
            remote.duringUpsert = { dao.upsert(row("a", title = "Second", isSynced = false, updatedAt = 20)) }

            engine.pushPendingChanges()

            val stored = dao.rows.value.getValue("a")
            assertThat(stored.title).isEqualTo("Second")
            assertThat(stored.isSynced).isFalse()
        }

    @Test
    fun pushPendingChanges_nothingPending_makesNoCloudCall() =
        runTest {
            dao.seed(row("a", isSynced = true))

            assertThat(engine.pushPendingChanges()).isEqualTo(Outcome.Success(Unit))

            assertThat(remote.calls).isEmpty()
        }

    @Test
    fun pushPendingChanges_deletionFails_returnsTheErrorAndKeepsEverythingPending() =
        runTest {
            remote.deleteFailure = DataError.Network.NO_INTERNET
            dao.seed(row("a", isSynced = false), row("d", isSynced = false, isDeleted = true))

            assertThat(engine.pushPendingChanges()).isEqualTo(Outcome.Failure(DataError.Network.NO_INTERNET))

            assertThat(remote.calls).containsExactly("delete:$USER_ID")
            assertThat(dao.rows.value.getValue("d").isDeleted).isTrue()
            assertThat(dao.rows.value.getValue("a").isSynced).isFalse()
        }

    @Test
    fun pushPendingChanges_upsertFails_returnsTheErrorAndKeepsTheRowUnsynced() =
        runTest {
            remote.upsertFailure = DataError.Network.UNAUTHORIZED
            dao.seed(row("a", isSynced = false))

            assertThat(engine.pushPendingChanges()).isEqualTo(Outcome.Failure(DataError.Network.UNAUTHORIZED))

            assertThat(dao.rows.value.getValue("a").isSynced).isFalse()
        }

    @Test
    fun pushPendingChanges_storageFails_returnsTheLocalErrorAndMakesNoCloudCall() =
        runTest {
            dao.seed(row("a", isSynced = false))
            dao.failure = SQLiteException()

            assertThat(engine.pushPendingChanges()).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))

            assertThat(remote.calls).isEmpty()
        }

    @Test
    fun pushPendingChanges_deletedRowWithPhoto_releasesItsPermission() =
        runTest {
            dao.seed(row("d", isSynced = false, isDeleted = true, photoUris = listOf("content://p/1")))

            engine.pushPendingChanges()

            assertThat(imageUriAccess.released).containsExactly("content://p/1")
        }

    // Full pull

    @Test
    fun syncNow_noWatermark_pullsEverythingAsSyncedRowsWithoutPhotos() =
        runTest {
            remote.seed(USER_ID, document("r", title = "Remote", description = "Body", mood = "기쁨"))

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))

            assertThat(remote.calls).containsExactly("getAll:$USER_ID")
            assertThat(dao.rows.value.getValue("r"))
                .isEqualTo(row("r", title = "Remote", content = "Body", mood = "기쁨", isSynced = true))
            assertThat(searchIndex.documents.keys).containsOnly("r")
        }

    @Test
    fun syncNow_watermarkOfAnotherUserOnly_pullsEverything() =
        runTest {
            syncStates.watermarks["someone-else"] = NOW - 1_000

            engine.syncNow()

            assertThat(remote.calls).containsExactly("getAll:$USER_ID")
        }

    @Test
    fun syncNow_pendingChanges_pushesBeforePulling() =
        runTest {
            dao.seed(row("a", isSynced = false), row("d", isSynced = false, isDeleted = true))

            engine.syncNow()

            assertThat(remote.calls).containsExactly("delete:$USER_ID", "upsert:$USER_ID", "getAll:$USER_ID")
            assertThat(dao.rows.value.getValue("a").isSynced).isTrue()
        }

    @Test
    fun syncNow_fullPull_keepsARowEditedHereDuringThePull() =
        runTest {
            remote.seed(USER_ID, document("a", title = "Cloud"))
            remote.duringRead = { dao.upsert(row("a", title = "Edited here", isSynced = false, updatedAt = 50)) }

            engine.syncNow()

            val stored = dao.rows.value.getValue("a")
            assertThat(stored.title).isEqualTo("Edited here")
            assertThat(stored.isSynced).isFalse()
        }

    @Test
    fun syncNow_fullPull_keepsThePhotosOfARowAlreadySynced() =
        runTest {
            dao.seed(row("a", title = "Old", isSynced = true, photoUris = listOf("content://p/1")))
            remote.seed(USER_ID, document("a", title = "New", updatedAt = 99))

            engine.syncNow()

            val stored = dao.rows.value.getValue("a")
            assertThat(stored.title).isEqualTo("New")
            assertThat(stored.photoUris).containsExactly("content://p/1")
            assertThat(imageUriAccess.released).isEmpty()
        }

    @Test
    fun syncNow_fullPull_removesSyncedRowsTheCloudNoLongerHasAndReleasesTheirPhotos() =
        runTest {
            dao.seed(
                row("kept", isSynced = true, photoUris = listOf("content://p/shared")),
                row("gone", isSynced = true, photoUris = listOf("content://p/shared", "content://p/own")),
            )
            searchIndex.update(dao.rows.value.values.toList())
            remote.seed(USER_ID, document("kept"))

            engine.syncNow()

            assertThat(dao.rows.value.keys).containsOnly("kept")
            assertThat(searchIndex.documents.keys).doesNotContain("gone")
            // The shared photo is still used by "kept".
            assertThat(imageUriAccess.released).containsExactly("content://p/own")
        }

    @Test
    fun syncNow_fullPull_keepsADirtyRowTheCloudDoesNotHave() =
        runTest {
            remote.duringRead = { dao.upsert(row("new", isSynced = false)) }

            engine.syncNow()

            assertThat(dao.rows.value.keys).containsOnly("new")
        }

    @Test
    fun syncNow_fullPullSucceeds_setsTheWatermarkToWhenThePullStarted() =
        runTest {
            remote.duringRead = { clock.millis += 5_000 }

            engine.syncNow()

            assertThat(syncStates.watermarks).isEqualTo(mapOf(USER_ID to NOW))
        }

    @Test
    fun syncNow_fullPullFails_returnsTheErrorAndSetsNoWatermark() =
        runTest {
            remote.getAllFailure = DataError.Network.NO_INTERNET
            dao.seed(row("a", isSynced = true))

            assertThat(engine.syncNow()).isEqualTo(Outcome.Failure(DataError.Network.NO_INTERNET))

            assertThat(syncStates.watermarks).isEmpty()
            assertThat(dao.rows.value.keys).containsOnly("a")
        }

    @Test
    fun syncNow_pushFails_doesNotPull() =
        runTest {
            remote.upsertFailure = DataError.Network.REQUEST_TIMEOUT
            dao.seed(row("a", isSynced = false))

            assertThat(engine.syncNow()).isEqualTo(Outcome.Failure(DataError.Network.REQUEST_TIMEOUT))

            assertThat(remote.calls).containsExactly("upsert:$USER_ID")
            assertThat(syncStates.watermarks).isEmpty()
        }

    @Test
    fun syncNow_watermarkCannotBeStored_returnsTheLocalError() =
        runTest {
            remote.duringRead = { syncStates.failure = SQLiteException() }

            assertThat(engine.syncNow()).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
        }

    // Incremental pull

    @Test
    fun syncNow_watermark_pullsChangesAndTombstonesSinceOneMinuteBeforeIt() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))

            val since = WATERMARK - 60_000
            assertThat(remote.calls).containsExactly("getChanged:$USER_ID:$since", "getDeleted:$USER_ID:$since")
            assertThat(syncStates.watermarks).isEqualTo(mapOf(USER_ID to NOW))
        }

    @Test
    fun syncNow_incrementalPull_storesChangedEntriesKeepingTheirPhotos() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", title = "Old", isSynced = true, photoUris = listOf("content://p/1")))
            remote.seed(USER_ID, document("a", title = "New", updatedAt = WATERMARK), document("b", updatedAt = WATERMARK))

            engine.syncNow()

            assertThat(dao.rows.value.getValue("a").title).isEqualTo("New")
            assertThat(dao.rows.value.getValue("a").photoUris).containsExactly("content://p/1")
            assertThat(dao.rows.value.getValue("b").photoUris).isEmpty()
        }

    @Test
    fun syncNow_incrementalPull_keepsSyncedRowsTheCloudCopyDidNotMention() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", isSynced = true))

            engine.syncNow()

            assertThat(dao.rows.value.keys).containsOnly("a")
        }

    @Test
    fun syncNow_incrementalPull_keepsARowEditedHereDuringThePull() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", title = "Old", isSynced = true))
            remote.seed(USER_ID, document("a", title = "Cloud", updatedAt = WATERMARK))
            remote.duringRead = { dao.upsert(row("a", title = "Edited here", isSynced = false, updatedAt = 50)) }

            engine.syncNow()

            assertThat(dao.rows.value.getValue("a").title).isEqualTo("Edited here")
        }

    @Test
    fun syncNow_tombstone_removesTheSyncedRowAndReleasesItsPhotos() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", isSynced = true, photoUris = listOf("content://p/1")))
            searchIndex.update(dao.rows.value.values.toList())
            remote.seedTombstone(USER_ID, "a", deletedAt = WATERMARK)

            engine.syncNow()

            assertThat(dao.rows.value).isEmpty()
            assertThat(searchIndex.documents).isEmpty()
            assertThat(imageUriAccess.released).containsExactly("content://p/1")
        }

    @Test
    fun syncNow_tombstoneForARowEditedHere_keepsTheRow() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", isSynced = true))
            remote.seedTombstone(USER_ID, "a", deletedAt = WATERMARK)
            remote.duringRead = { dao.upsert(row("a", title = "Edited here", isSynced = false, updatedAt = 50)) }

            engine.syncNow()

            assertThat(dao.rows.value.getValue("a").title).isEqualTo("Edited here")
        }

    // An edit saved after the pull read the local rows, before it wrote: saving does not take the engine's lock.

    @Test
    fun syncNow_fullPull_keepsARowEditedAfterTheLocalRowsWereRead() =
        runTest {
            dao.seed(row("a", title = "Old", isSynced = true, photoUris = listOf("content://p/1")))
            searchIndex.update(dao.rows.value.values.toList())
            remote.seed(USER_ID, document("a", title = "Cloud", updatedAt = 99))
            val edited =
                row("a", title = "Edited here", isSynced = false, updatedAt = 50, photoUris = listOf("content://p/1", "content://p/2"))
            dao.afterSyncedRead = { dao.upsert(edited) }

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))

            assertThat(dao.rows.value.getValue("a")).isEqualTo(edited)
            assertThat(searchIndex.documents.getValue("a").first).isEqualTo("Old")
        }

    @Test
    fun syncNow_fullPull_keepsARowEditedAfterTheLocalRowsWereReadThatTheCloudNoLongerHas() =
        runTest {
            dao.seed(row("a", isSynced = true, photoUris = listOf("content://p/1")))
            searchIndex.update(dao.rows.value.values.toList())
            dao.afterSyncedRead = { dao.upsert(row("a", title = "Edited here", isSynced = false, photoUris = listOf("content://p/1"))) }

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))

            assertThat(dao.rows.value.getValue("a").title).isEqualTo("Edited here")
            assertThat(searchIndex.documents.keys).containsOnly("a")
            assertThat(imageUriAccess.released).isEmpty()
        }

    @Test
    fun syncNow_incrementalPull_keepsARowEditedAfterTheLocalRowsWereRead() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", title = "Old", isSynced = true))
            remote.seed(USER_ID, document("a", title = "Cloud", updatedAt = WATERMARK))
            dao.afterSyncedRead = { dao.upsert(row("a", title = "Edited here", isSynced = false, updatedAt = 50)) }

            engine.syncNow()

            assertThat(dao.rows.value.getValue("a").title).isEqualTo("Edited here")
            assertThat(dao.rows.value.getValue("a").isSynced).isFalse()
        }

    @Test
    fun syncNow_tombstoneForARowDeletedHereAfterTheLocalRowsWereRead_keepsTheDeletionForTheNextPush() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            dao.seed(row("a", isSynced = true, photoUris = listOf("content://p/1")))
            remote.seedTombstone(USER_ID, "a", deletedAt = WATERMARK)
            dao.afterSyncedRead = { dao.markDeleted("a", updatedAt = 50) }

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))

            val stored = dao.rows.value.getValue("a")
            assertThat(stored.isDeleted).isTrue()
            assertThat(stored.isSynced).isFalse()
            assertThat(imageUriAccess.released).isEmpty()
        }

    @Test
    fun syncNow_tombstoneForAnUnknownEntry_succeeds() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            remote.seedTombstone(USER_ID, "unknown", deletedAt = WATERMARK)

            assertThat(engine.syncNow()).isEqualTo(Outcome.Success(Unit))
        }

    @Test
    fun syncNow_changedReadFails_returnsTheErrorAndKeepsTheWatermark() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            remote.getChangedFailure = DataError.Network.NO_INTERNET

            assertThat(engine.syncNow()).isEqualTo(Outcome.Failure(DataError.Network.NO_INTERNET))

            assertThat(syncStates.watermarks).isEqualTo(mapOf(USER_ID to WATERMARK))
        }

    @Test
    fun syncNow_tombstoneReadFails_returnsTheErrorStoresNothingAndKeepsTheWatermark() =
        runTest {
            syncStates.watermarks[USER_ID] = WATERMARK
            remote.seed(USER_ID, document("b", updatedAt = WATERMARK))
            remote.getDeletedFailure = DataError.Network.UNKNOWN

            assertThat(engine.syncNow()).isEqualTo(Outcome.Failure(DataError.Network.UNKNOWN))

            assertThat(dao.rows.value).isEmpty()
            assertThat(syncStates.watermarks).isEqualTo(mapOf(USER_ID to WATERMARK))
        }

    // Clearing

    @Test
    fun clearLocalData_rows_removesRowsWatermarksAndIndexAndReleasesPhotos() =
        runTest {
            dao.seed(
                row("a", isSynced = true, photoUris = listOf("content://p/1")),
                row("d", isSynced = false, isDeleted = true, photoUris = listOf("content://p/2")),
            )
            syncStates.watermarks[USER_ID] = WATERMARK

            assertThat(engine.clearLocalData()).isEqualTo(Outcome.Success(Unit))

            assertThat(dao.rows.value).isEmpty()
            assertThat(syncStates.watermarks).isEmpty()
            assertThat(searchIndex.clearCount).isEqualTo(1)
            assertThat(imageUriAccess.released).containsExactlyInAnyOrder("content://p/1", "content://p/2")
        }

    @Test
    fun clearLocalData_signedOut_stillClears() =
        runTest {
            sessionObserver.session.value = Session.SignedOut
            dao.seed(row("a", isSynced = false))

            assertThat(engine.clearLocalData()).isEqualTo(Outcome.Success(Unit))

            assertThat(dao.rows.value).isEmpty()
            assertThat(remote.calls).isEmpty()
        }

    @Test
    fun clearLocalData_storageFails_returnsTheErrorAndReleasesNothing() =
        runTest {
            dao.seed(row("a", isSynced = true, photoUris = listOf("content://p/1")))
            dao.failure = SQLiteException()

            assertThat(engine.clearLocalData()).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))

            assertThat(imageUriAccess.released).isEmpty()
        }

    // Serialisation

    @Test
    fun syncNow_calledTwiceAtOnce_runsOneAfterTheOther() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            remote.getAllGate = gate

            val first = launch { engine.syncNow() }
            val second = launch { engine.syncNow() }
            runCurrent()

            // The second call has not started: it would otherwise also be waiting in getAll.
            assertThat(remote.calls).containsExactly("getAll:$USER_ID")

            gate.complete(Unit)
            advanceUntilIdle()

            assertThat(first.isCompleted).isTrue()
            assertThat(second.isCompleted).isTrue()
            // The second call ran after the first had set the watermark, so it pulled incrementally.
            assertThat(remote.calls).containsExactly(
                "getAll:$USER_ID",
                "getChanged:$USER_ID:${NOW - 60_000}",
                "getDeleted:$USER_ID:${NOW - 60_000}",
            )
        }

    @Test
    fun clearLocalData_whileASyncRuns_waitsAndThenWipesWhatTheSyncStored() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            remote.getAllGate = gate
            remote.seed(USER_ID, document("r"))

            launch { engine.syncNow() }
            runCurrent()
            val clear = launch { engine.clearLocalData() }
            runCurrent()

            assertThat(clear.isCompleted).isFalse()

            gate.complete(Unit)
            advanceUntilIdle()

            assertThat(dao.rows.value).isEmpty()
            assertThat(syncStates.watermarks).isEmpty()
        }

    @Test
    fun syncNow_signedOutWhileWaitingForTheLock_doesNothing() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            remote.getAllGate = gate

            launch { engine.syncNow() }
            runCurrent()
            var second: Outcome<Unit, DataError>? = null
            launch { second = engine.syncNow() }
            runCurrent()
            sessionObserver.session.value = Session.SignedOut
            gate.complete(Unit)
            advanceUntilIdle()

            assertThat(second).isNotNull().isEqualTo(Outcome.Success(Unit))
            assertThat(remote.calls).containsExactly("getAll:$USER_ID")
        }

    private fun row(
        id: String,
        title: String = "Title $id",
        content: String = "",
        mood: String = "메모",
        photoUris: List<String> = emptyList(),
        updatedAt: Long = 1L,
        isSynced: Boolean,
        isDeleted: Boolean = false,
    ) = JournalEntryEntity(
        id = id,
        date = "2026-03-01",
        title = title,
        content = content,
        mood = mood,
        photoUris = photoUris,
        updatedAt = updatedAt,
        isSynced = isSynced,
        isDeleted = isDeleted,
    )

    private fun document(
        id: String,
        title: String = "Title $id",
        description: String = "",
        mood: String = "메모",
        updatedAt: Long = 1L,
    ) = JournalEntryDocument(
        id = id,
        date = "2026-03-01",
        title = title,
        description = description,
        mood = mood,
        updatedAt = updatedAt,
    )

    private companion object {
        const val USER_ID = "user-1"
        val USER = User(id = USER_ID, displayName = null, email = null)
        const val NOW = 10_000_000L
        const val WATERMARK = 9_000_000L
    }
}
