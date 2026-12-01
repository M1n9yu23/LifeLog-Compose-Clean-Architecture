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

import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.mapper.toPhotoUrisColumn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * An in-memory [JournalEntryDao] with the same filters and ordering as the queries. Every suspend
 * call throws [failure] while it is set, as a failing database would. [afterSyncedRead] runs after
 * [getSynced] has read its rows, to change a row between a read and the write that follows it.
 */
internal class FakeJournalEntryDao(
    private val syncStates: FakeSyncStateDao = FakeSyncStateDao(),
) : JournalEntryDao {
    val rows = MutableStateFlow<Map<String, JournalEntryEntity>>(emptyMap())

    var failure: Exception? = null

    var afterSyncedRead: (suspend () -> Unit)? = null

    var getAllCount: Int = 0
        private set

    fun seed(vararg entries: JournalEntryEntity) {
        rows.update { current -> current + entries.associateBy { it.id } }
    }

    private val ordering = compareByDescending<JournalEntryEntity> { it.date }.thenByDescending { it.updatedAt }

    private fun live(): List<JournalEntryEntity> = rows.value.values.filterNot { it.isDeleted }

    private fun observeLive(): Flow<List<JournalEntryEntity>> = rows.map { all -> all.values.filterNot { it.isDeleted } }

    private fun checkFailure() {
        failure?.let { throw it }
    }

    override fun observeAll(): Flow<List<JournalEntryEntity>> = observeLive().map { it.sortedWith(ordering) }

    override fun observeOn(date: String): Flow<List<JournalEntryEntity>> =
        observeLive().map { rows -> rows.filter { it.date == date }.sortedByDescending { it.updatedAt } }

    override fun observeBetween(start: String, end: String): Flow<List<JournalEntryEntity>> =
        observeLive().map { rows -> rows.filter { it.date in start..end }.sortedWith(ordering) }

    override fun observeById(id: String): Flow<JournalEntryEntity?> = observeLive().map { rows -> rows.find { it.id == id } }

    override fun observeMoodCounts(): Flow<Map<String, Int>> = observeLive().map { rows -> rows.groupingBy { it.mood }.eachCount() }

    override fun observePhotoUriColumns(): Flow<List<String>> =
        observeAll().map { rows -> rows.filter { it.photoUris.isNotEmpty() }.map { it.photoUris.toPhotoUrisColumn() } }

    override suspend fun getById(id: String): JournalEntryEntity? {
        checkFailure()
        return live().find { it.id == id }
    }

    override suspend fun getByIds(ids: List<String>): List<JournalEntryEntity> {
        checkFailure()
        // Reverse id order on purpose: SQL gives no order without ORDER BY, so callers must not rely on one.
        return live().filter { it.id in ids }.sortedBy { it.id }.reversed()
    }

    override suspend fun getAll(): List<JournalEntryEntity> {
        checkFailure()
        getAllCount++
        return live()
    }

    override suspend fun getPhotoUriColumns(): List<String> {
        checkFailure()
        return live().map { it.photoUris.toPhotoUrisColumn() }
    }

    override suspend fun upsert(entry: JournalEntryEntity) {
        checkFailure()
        rows.update { it + (entry.id to entry) }
    }

    override suspend fun markDeleted(id: String, updatedAt: Long): Int {
        checkFailure()
        val row = rows.value[id]?.takeUnless { it.isDeleted } ?: return 0
        rows.update { it + (id to row.copy(isDeleted = true, isSynced = false, updatedAt = updatedAt)) }
        return 1
    }

    override suspend fun getUnsynced(): List<JournalEntryEntity> {
        checkFailure()
        return rows.value.values.filter { !it.isSynced && !it.isDeleted }
    }

    override suspend fun getDeletedUnsynced(): List<JournalEntryEntity> {
        checkFailure()
        return rows.value.values.filter { !it.isSynced && it.isDeleted }
    }

    override suspend fun getSynced(): List<JournalEntryEntity> {
        checkFailure()
        val synced = rows.value.values.filter { it.isSynced && !it.isDeleted }
        afterSyncedRead?.invoke()
        return synced
    }

    override suspend fun upsertAll(entries: List<JournalEntryEntity>) {
        checkFailure()
        rows.update { current -> current + entries.associateBy { it.id } }
    }

    override suspend fun getUnsyncedIds(ids: List<String>): List<String> {
        checkFailure()
        return ids.filter { id -> rows.value[id]?.isSynced == false }
    }

    override suspend fun getSyncedIds(ids: List<String>): List<String> {
        checkFailure()
        return ids.filter { id -> rows.value[id]?.isSynced == true }
    }

    override suspend fun insertAllIgnoringConflicts(entries: List<JournalEntryEntity>): List<Long> {
        checkFailure()
        return entries.map { entry ->
            if (entry.id in rows.value) {
                -1L
            } else {
                rows.update { it + (entry.id to entry) }
                rows.value.size.toLong()
            }
        }
    }

    override suspend fun markSyncedIfUnchanged(id: String, updatedAt: Long): Int {
        checkFailure()
        val row = rows.value[id]?.takeIf { it.updatedAt == updatedAt } ?: return 0
        rows.update { it + (id to row.copy(isSynced = true)) }
        return 1
    }

    override suspend fun deleteByIds(ids: List<String>) {
        checkFailure()
        rows.update { current -> current - ids.toSet() }
    }

    override suspend fun deleteAllEntries() {
        checkFailure()
        rows.value = emptyMap()
    }

    override suspend fun deleteAllSyncStates() {
        checkFailure()
        syncStates.clear()
    }
}
