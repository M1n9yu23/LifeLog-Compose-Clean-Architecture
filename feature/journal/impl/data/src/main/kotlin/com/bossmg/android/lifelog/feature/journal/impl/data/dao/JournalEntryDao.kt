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

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.MapColumn
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Journal rows. Reads for screens leave out soft-deleted rows; the sync queries further down see
 * them, because a deletion has to reach the cloud before the row may go.
 */
@Dao
internal interface JournalEntryDao {
    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 ORDER BY date DESC, updatedAt DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND date = :date ORDER BY updatedAt DESC")
    fun observeOn(date: String): Flow<List<JournalEntryEntity>>

    /** Rows dated from [start] to [end], both inclusive (ISO dates compare as text). */
    @Query(
        """
        SELECT * FROM journal_entries
        WHERE isDeleted = 0 AND date BETWEEN :start AND :end
        ORDER BY date DESC, updatedAt DESC
        """,
    )
    fun observeBetween(start: String, end: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND id = :id")
    fun observeById(id: String): Flow<JournalEntryEntity?>

    /** Row counts per stored mood value; values no row uses are absent. */
    @Query("SELECT mood, COUNT(*) AS count FROM journal_entries WHERE isDeleted = 0 GROUP BY mood")
    fun observeMoodCounts(): Flow<Map<@MapColumn("mood") String, @MapColumn("count") Int>>

    /** The encoded photo URI column of each row that has photos, ordered as [observeAll]. */
    @Query(
        """
        SELECT photoUris FROM journal_entries
        WHERE isDeleted = 0 AND photoUris != '[]'
        ORDER BY date DESC, updatedAt DESC
        """,
    )
    fun observePhotoUriColumns(): Flow<List<String>>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND id = :id")
    suspend fun getById(id: String): JournalEntryEntity?

    /** The rows with [ids], in no particular order. Callers keep [ids] below SQLite's variable limit. */
    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0 AND id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE isDeleted = 0")
    suspend fun getAll(): List<JournalEntryEntity>

    /** The encoded photo URI column of every row that is not deleted. */
    @Query("SELECT photoUris FROM journal_entries WHERE isDeleted = 0")
    suspend fun getPhotoUriColumns(): List<String>

    @Upsert
    suspend fun upsert(entry: JournalEntryEntity)

    /** Marks the row deleted and unsynced; returns how many rows changed (0 when there was none). */
    @Query(
        """
        UPDATE journal_entries SET isDeleted = 1, isSynced = 0, updatedAt = :updatedAt
        WHERE id = :id AND isDeleted = 0
        """,
    )
    suspend fun markDeleted(id: String, updatedAt: Long): Int

    // Sync

    /** Rows changed on this device and not yet pushed. */
    @Query("SELECT * FROM journal_entries WHERE isSynced = 0 AND isDeleted = 0")
    suspend fun getUnsynced(): List<JournalEntryEntity>

    /** Rows deleted on this device whose deletion was not yet pushed. */
    @Query("SELECT * FROM journal_entries WHERE isSynced = 0 AND isDeleted = 1")
    suspend fun getDeletedUnsynced(): List<JournalEntryEntity>

    /** Rows identical to the cloud copy. */
    @Query("SELECT * FROM journal_entries WHERE isSynced = 1 AND isDeleted = 0")
    suspend fun getSynced(): List<JournalEntryEntity>

    @Upsert
    suspend fun upsertAll(entries: List<JournalEntryEntity>)

    /** The ids among [ids] of rows with a change not yet pushed (edited or deleted on this device). */
    @Query("SELECT id FROM journal_entries WHERE isSynced = 0 AND id IN (:ids)")
    suspend fun getUnsyncedIds(ids: List<String>): List<String>

    /** The ids among [ids] of rows identical to the cloud copy. */
    @Query("SELECT id FROM journal_entries WHERE isSynced = 1 AND id IN (:ids)")
    suspend fun getSyncedIds(ids: List<String>): List<String>

    /**
     * Stores the pulled [entries] except those whose row has a change not yet pushed, and returns
     * the stored ones. The check and the write share one transaction, so an edit saved while the
     * pull was running is never replaced by the cloud copy; the next push sends it instead.
     */
    @Transaction
    suspend fun upsertPulled(entries: List<JournalEntryEntity>): List<JournalEntryEntity> {
        val unsynced = entries.map { it.id }.chunked(MAX_IDS_PER_STATEMENT).flatMapTo(HashSet()) { getUnsyncedIds(it) }
        val stored = entries.filterNot { it.id in unsynced }
        if (stored.isNotEmpty()) upsertAll(stored)
        return stored
    }

    /**
     * Removes the rows with [ids] that are still synced and returns their ids. A row edited or
     * deleted on this device since the caller read it stays: the check and the delete share one
     * transaction, as in [upsertPulled].
     */
    @Transaction
    suspend fun hardDeleteSynced(ids: List<String>): List<String> {
        val synced = ids.chunked(MAX_IDS_PER_STATEMENT).flatMap { getSyncedIds(it) }
        hardDeleteByIds(synced)
        return synced
    }

    /** Inserts the rows whose id is not stored yet; returns each row's rowid, or -1 where it was skipped. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringConflicts(entries: List<JournalEntryEntity>): List<Long>

    /** Marks the row synced only if it still has [updatedAt]; returns 1 if it did, 0 if it changed meanwhile. */
    @Query("UPDATE journal_entries SET isSynced = 1 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSyncedIfUnchanged(id: String, updatedAt: Long): Int

    /**
     * Marks the [pushed] rows synced, except those edited after they were read for the push:
     * their newer change still has to be pushed.
     */
    @Transaction
    suspend fun markSynced(pushed: List<JournalEntryEntity>) {
        pushed.forEach { markSyncedIfUnchanged(it.id, it.updatedAt) }
    }

    @Query("DELETE FROM journal_entries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    /** Removes the rows with [ids], in chunks that stay below SQLite's bound-variable limit. */
    @Transaction
    suspend fun hardDeleteByIds(ids: List<String>) {
        ids.chunked(MAX_IDS_PER_STATEMENT).forEach { deleteByIds(it) }
    }

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllEntries()

    @Query("DELETE FROM sync_state")
    suspend fun deleteAllSyncStates()

    /**
     * Removes every row and every sync watermark in one transaction: a watermark left without
     * its rows would make the next incremental pull skip them.
     */
    @Transaction
    suspend fun clearAll() {
        deleteAllSyncStates()
        deleteAllEntries()
    }
}

/** SQLite before 3.32 (API 26 to 29) allows 999 bound variables per statement. */
private const val MAX_IDS_PER_STATEMENT = 500
