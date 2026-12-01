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
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.domain.asEmptyOutcome
import com.bossmg.android.lifelog.core.domain.flatMap
import com.bossmg.android.lifelog.core.domain.map
import com.bossmg.android.lifelog.core.domain.onSuccess
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalSearchIndex
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.JournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.SyncStateDao
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.SyncStateEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toJournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toLocalChangeEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toMood
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toPhotoUris
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/**
 * The journal's local storage: the Room tables and the search index kept consistent with them.
 * Every write updates the index after the database, and a storage failure becomes a
 * [DataError.Local]. The repository uses the entry functions; the sync uses the row functions,
 * which see the sync flags the domain model does not have.
 *
 * Flows throw when the database cannot be read; their collectors `catch`.
 */
internal class RoomJournalDataSource @Inject constructor(
    private val entryDao: JournalEntryDao,
    private val syncStateDao: SyncStateDao,
    private val searchIndex: JournalSearchIndex,
) {
    fun observeEntries(): Flow<List<JournalEntry>> = entryDao.observeAll().map { it.toJournalEntries() }

    fun observeEntriesOn(date: LocalDate): Flow<List<JournalEntry>> =
        entryDao.observeOn(date.toString()).map { it.toJournalEntries() }

    fun observeEntriesIn(month: YearMonth): Flow<List<JournalEntry>> =
        entryDao
            .observeBetween(start = month.atDay(1).toString(), end = month.atEndOfMonth().toString())
            .map { it.toJournalEntries() }

    fun observeEntry(id: String): Flow<JournalEntry?> = entryDao.observeById(id).map { it?.toJournalEntry() }

    fun observeMoodCounts(): Flow<Map<Mood, Int>> =
        entryDao.observeMoodCounts().map { counts ->
            // A storage key and its older emoji-prefixed form count as the same mood.
            counts.entries
                .groupingBy { (storedMood, _) -> storedMood.toMood() }
                .fold(0) { sum, (_, count) -> sum + count }
                .toSortedMap()
        }

    fun observePhotoUris(): Flow<List<String>> =
        entryDao.observePhotoUriColumns().map { columns -> columns.flatMap { it.toPhotoUris() } }

    /** Entries matching [query], best match first; rows the index still knows but the database no longer has are skipped. */
    suspend fun search(query: String): Outcome<List<JournalEntry>, DataError.Local> =
        storageCall {
            val ids = searchIndex.search(query)
            if (ids.isEmpty()) {
                emptyList()
            } else {
                val rank = ids.withIndex().associate { (position, id) -> id to position }
                entryDao.getByIds(ids).sortedBy { rank.getValue(it.id) }.toJournalEntries()
            }
        }

    /** The entry with [id], or `null` when there is none or it was deleted. */
    suspend fun getEntry(id: String): Outcome<JournalEntry?, DataError.Local> =
        storageCall { entryDao.getById(id)?.toJournalEntry() }

    /** Every photo URI an entry that is not deleted still uses. */
    suspend fun referencedPhotoUris(): Outcome<Set<String>, DataError.Local> =
        storageCall { entryDao.getPhotoUriColumns().flatMapTo(HashSet()) { it.toPhotoUris() } }

    /** Stores [entry] as changed on this device at [updatedAt], so the sync pushes it. */
    suspend fun save(entry: JournalEntry, updatedAt: Long): EmptyOutcome<DataError.Local> {
        val row = entry.toLocalChangeEntity(updatedAt)
        return storageCall { entryDao.upsert(row) }
            .onSuccess { searchIndex.update(listOf(row)) }
    }

    /** Marks the entry deleted at [updatedAt] until the sync has removed it from the cloud. */
    suspend fun markDeleted(id: String, updatedAt: Long): EmptyOutcome<DataError.Local> =
        storageCall { entryDao.markDeleted(id, updatedAt) }
            .flatMap { changed -> if (changed == 0) Outcome.Failure(DataError.Local.NOT_FOUND) else Outcome.Success(Unit) }
            .onSuccess { searchIndex.remove(listOf(id)) }

    // Sync

    /** Rows changed on this device that the cloud does not have yet. */
    suspend fun unsyncedRows(): Outcome<List<JournalEntryEntity>, DataError.Local> = storageCall { entryDao.getUnsynced() }

    /** Rows deleted on this device whose deletion the cloud does not have yet. */
    suspend fun deletedUnsyncedRows(): Outcome<List<JournalEntryEntity>, DataError.Local> =
        storageCall { entryDao.getDeletedUnsynced() }

    /** Rows identical to the cloud copy. */
    suspend fun syncedRows(): Outcome<List<JournalEntryEntity>, DataError.Local> = storageCall { entryDao.getSynced() }

    /**
     * Inserts or replaces [rows] (pulled from the cloud) and indexes them, except where the stored
     * row has a change not yet pushed: that change wins, even when it was saved after the caller
     * last read the rows.
     */
    suspend fun upsertPulledRows(rows: List<JournalEntryEntity>): EmptyOutcome<DataError.Local> {
        if (rows.isEmpty()) return Outcome.Success(Unit)
        return storageCall { entryDao.upsertPulled(rows) }
            .onSuccess { stored -> searchIndex.update(stored) }
            .asEmptyOutcome()
    }

    /** Inserts the [rows] whose id is not stored yet, leaving existing rows untouched, and indexes the inserted ones. */
    suspend fun insertNewRows(rows: List<JournalEntryEntity>): EmptyOutcome<DataError.Local> {
        if (rows.isEmpty()) return Outcome.Success(Unit)
        return storageCall { entryDao.insertAllIgnoringConflicts(rows) }
            .map { rowIds -> rows.filterIndexed { index, _ -> rowIds[index] != SKIPPED_ROW_ID } }
            .onSuccess { inserted -> searchIndex.update(inserted) }
            .asEmptyOutcome()
    }

    /** Marks the [pushed] rows synced, except those changed again since they were read for the push. */
    suspend fun markSynced(pushed: List<JournalEntryEntity>): EmptyOutcome<DataError.Local> {
        if (pushed.isEmpty()) return Outcome.Success(Unit)
        return storageCall { entryDao.markSynced(pushed) }
    }

    /** Removes the rows with [ids] for good and drops them from the index. */
    suspend fun hardDelete(ids: List<String>): EmptyOutcome<DataError.Local> {
        if (ids.isEmpty()) return Outcome.Success(Unit)
        return storageCall { entryDao.hardDeleteByIds(ids) }
            .onSuccess { searchIndex.remove(ids) }
    }

    /**
     * Removes the rows with [ids] that are still synced, drops them from the index and returns
     * their ids. A row with a change not yet pushed stays, even when it was changed after the
     * caller last read the rows.
     */
    suspend fun hardDeleteSynced(ids: List<String>): Outcome<Set<String>, DataError.Local> {
        if (ids.isEmpty()) return Outcome.Success(emptySet())
        return storageCall { entryDao.hardDeleteSynced(ids) }
            .onSuccess { removed -> searchIndex.remove(removed) }
            .map { removed -> removed.toSet() }
    }

    /** Removes every row and every sync watermark, then empties the index. */
    suspend fun clearAll(): EmptyOutcome<DataError.Local> =
        storageCall { entryDao.clearAll() }
            .onSuccess { searchIndex.clear() }

    /** When [userId]'s entries were last pulled, or `null` when they never were on this device. */
    suspend fun lastSyncedAt(userId: String): Outcome<Long?, DataError.Local> =
        storageCall { syncStateDao.getLastSyncedAt(userId) }

    suspend fun setLastSyncedAt(userId: String, lastSyncedAt: Long): EmptyOutcome<DataError.Local> =
        storageCall { syncStateDao.upsert(SyncStateEntity(userId = userId, lastSyncedAt = lastSyncedAt)) }

    private fun List<JournalEntryEntity>.toJournalEntries(): List<JournalEntry> = mapNotNull { it.toJournalEntry() }

    private suspend inline fun <T> storageCall(block: () -> T): Outcome<T, DataError.Local> =
        try {
            Outcome.Success(block())
        } catch (e: SQLiteFullException) {
            Timber.w("Journal storage is full: %s", e::class.simpleName)
            Outcome.Failure(DataError.Local.DISK_FULL)
        } catch (e: SQLiteException) {
            Timber.w("Journal storage failed: %s", e::class.simpleName)
            Outcome.Failure(DataError.Local.UNKNOWN)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Timber.w("Journal storage failed: %s", e::class.simpleName)
            Outcome.Failure(DataError.Local.UNKNOWN)
        }

    private companion object {
        /** What Room returns for a row an `IGNORE` insert skipped. */
        const val SKIPPED_ROW_ID = -1L
    }
}
