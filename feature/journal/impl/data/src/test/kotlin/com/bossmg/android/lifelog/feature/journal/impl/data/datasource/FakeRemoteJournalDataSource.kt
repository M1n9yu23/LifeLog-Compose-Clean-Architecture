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

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.impl.data.dto.JournalEntryDocument
import kotlinx.coroutines.CompletableDeferred

/**
 * An in-memory cloud copy per user. Each operation fails with its `*Failure` while that is set,
 * without changing anything. [getAllGate] holds [getAllEntries] until the test completes it;
 * [duringUpsert] and [duringRead] run inside the call, to change local data while it is in flight.
 */
internal class FakeRemoteJournalDataSource : RemoteJournalDataSource {
    /** Entries by user id, then by entry id. */
    val entries = mutableMapOf<String, MutableMap<String, JournalEntryDocument>>()

    /** Tombstones by user id: entry id to `deletedAt`. */
    val tombstones = mutableMapOf<String, MutableMap<String, Long>>()

    var upsertFailure: DataError.Network? = null
    var deleteFailure: DataError.Network? = null
    var getAllFailure: DataError.Network? = null
    var getChangedFailure: DataError.Network? = null
    var getDeletedFailure: DataError.Network? = null

    var getAllGate: CompletableDeferred<Unit>? = null
    var duringUpsert: (suspend () -> Unit)? = null

    /** Runs inside [getAllEntries] and [getEntriesChangedSince]. */
    var duringRead: (suspend () -> Unit)? = null

    /** Every call, in order, as `"<operation>:<userId>"` (incremental reads add `:<since>`). */
    val calls = mutableListOf<String>()

    val upserted = mutableListOf<List<JournalEntryDocument>>()
    val deleted = mutableListOf<List<String>>()

    fun seed(userId: String, vararg documents: JournalEntryDocument) {
        entries.getOrPut(userId) { mutableMapOf() } += documents.associateBy { it.id }
    }

    fun seedTombstone(userId: String, id: String, deletedAt: Long) {
        tombstones.getOrPut(userId) { mutableMapOf() }[id] = deletedAt
    }

    override suspend fun upsertEntries(userId: String, entries: List<JournalEntryDocument>): EmptyOutcome<DataError.Network> {
        calls += "upsert:$userId"
        duringUpsert?.invoke()
        upsertFailure?.let { return Outcome.Failure(it) }
        upserted += entries
        this.entries.getOrPut(userId) { mutableMapOf() } += entries.associateBy { it.id }
        return Outcome.Success(Unit)
    }

    override suspend fun deleteEntries(userId: String, ids: List<String>, deletedAt: Long): EmptyOutcome<DataError.Network> {
        calls += "delete:$userId"
        deleteFailure?.let { return Outcome.Failure(it) }
        deleted += ids
        entries[userId]?.keys?.removeAll(ids.toSet())
        ids.forEach { seedTombstone(userId, it, deletedAt) }
        return Outcome.Success(Unit)
    }

    override suspend fun getAllEntries(userId: String): Outcome<List<JournalEntryDocument>, DataError.Network> {
        calls += "getAll:$userId"
        getAllGate?.await()
        duringRead?.invoke()
        getAllFailure?.let { return Outcome.Failure(it) }
        return Outcome.Success(entries[userId].orEmpty().values.toList())
    }

    override suspend fun getEntriesChangedSince(
        userId: String,
        since: Long,
    ): Outcome<List<JournalEntryDocument>, DataError.Network> {
        calls += "getChanged:$userId:$since"
        duringRead?.invoke()
        getChangedFailure?.let { return Outcome.Failure(it) }
        return Outcome.Success(entries[userId].orEmpty().values.filter { it.updatedAt > since })
    }

    override suspend fun getDeletedEntryIdsSince(userId: String, since: Long): Outcome<List<String>, DataError.Network> {
        calls += "getDeleted:$userId:$since"
        getDeletedFailure?.let { return Outcome.Failure(it) }
        return Outcome.Success(tombstones[userId].orEmpty().filterValues { it > since }.keys.toList())
    }
}
