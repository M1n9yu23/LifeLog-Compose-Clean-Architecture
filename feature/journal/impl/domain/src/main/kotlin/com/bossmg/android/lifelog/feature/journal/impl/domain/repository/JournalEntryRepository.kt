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
package com.bossmg.android.lifelog.feature.journal.impl.domain.repository

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntryDraft
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

/**
 * The journal as stored on this device. Every `observe` flow emits the current rows first and
 * again after each change; deleted entries never appear. The flows throw when the storage cannot
 * be read, so collectors `catch`.
 */
interface JournalEntryRepository {
    /** All entries, newest date first; entries of the same date most recently changed first. */
    fun observeEntries(): Flow<List<JournalEntry>>

    /** The entries written for [date], most recently changed first. */
    fun observeEntriesOn(date: LocalDate): Flow<List<JournalEntry>>

    /** The entries of every day in [month], ordered as [observeEntries]. */
    fun observeEntriesIn(month: YearMonth): Flow<List<JournalEntry>>

    /** The entry with [id], or `null` when there is none or it was deleted. */
    fun observeEntry(id: String): Flow<JournalEntry?>

    /** How many entries use each mood. Moods no entry uses are absent. */
    fun observeMoodCounts(): Flow<Map<Mood, Int>>

    /** The photo URIs of all entries, ordered as [observeEntries] and within an entry as attached. */
    fun observePhotoUris(): Flow<List<String>>

    /** Entries whose title or content matches [query], best match first. A blank query matches nothing. */
    suspend fun search(query: String): Outcome<List<JournalEntry>, DataError.Local>

    /**
     * Stores [draft] as a new entry (id `null`) or over the entry it edits, and returns the
     * entry's id. Editing an entry that no longer exists fails with [DataError.Local.NOT_FOUND].
     */
    suspend fun save(draft: JournalEntryDraft): Outcome<String, DataError.Local>

    /** Deletes the entry with [id]; [DataError.Local.NOT_FOUND] when there is no such entry. */
    suspend fun delete(id: String): EmptyOutcome<DataError.Local>
}
