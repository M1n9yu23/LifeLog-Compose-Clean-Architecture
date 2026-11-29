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

/**
 * The cloud copy of a user's journal. Writes are idempotent: repeating one after a failure
 * (which may have stored part of it) leaves the same result. Reads come from the server, never
 * from a local cache, so a pull sees what other devices pushed.
 */
internal interface RemoteJournalDataSource {
    /** Stores [entries], replacing any copy with the same id. */
    suspend fun upsertEntries(userId: String, entries: List<JournalEntryDocument>): EmptyOutcome<DataError.Network>

    /** Removes the entries with [ids] and leaves a tombstone stamped [deletedAt] for each. */
    suspend fun deleteEntries(userId: String, ids: List<String>, deletedAt: Long): EmptyOutcome<DataError.Network>

    suspend fun getAllEntries(userId: String): Outcome<List<JournalEntryDocument>, DataError.Network>

    /** Entries whose `updatedAt` is after [since] (epoch milliseconds). */
    suspend fun getEntriesChangedSince(userId: String, since: Long): Outcome<List<JournalEntryDocument>, DataError.Network>

    /** Ids of the entries whose tombstone is stamped after [since] (epoch milliseconds). */
    suspend fun getDeletedEntryIdsSince(userId: String, since: Long): Outcome<List<String>, DataError.Network>
}
