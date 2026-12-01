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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth

/**
 * An in-memory journal. [entries] is the storage, in the order [observeEntries] reports it;
 * the other flows derive from it the way the real repository's queries do.
 */
class FakeJournalEntryRepository : JournalEntryRepository {
    val entries = MutableStateFlow<List<JournalEntry>>(emptyList())

    /** While true, every `observe` flow throws on its next emission, as an unreadable database does. */
    var failObserve: Boolean = false

    /** When set, [search] fails with this error. */
    var searchError: DataError.Local? = null

    /** When set, [save] fails with this error. */
    var saveError: DataError.Local? = null

    /** When set, [delete] fails with this error. */
    var deleteError: DataError.Local? = null

    /** Every query [search] was called with, in order. */
    val searchQueries = mutableListOf<String>()

    override fun observeEntries(): Flow<List<JournalEntry>> = observe { it }

    override fun observeEntriesOn(date: LocalDate): Flow<List<JournalEntry>> = observe { entries -> entries.filter { it.date == date } }

    override fun observeEntriesIn(month: YearMonth): Flow<List<JournalEntry>> =
        observe { entries -> entries.filter { YearMonth.from(it.date) == month } }

    override fun observeEntry(id: String): Flow<JournalEntry?> = observe { entries -> entries.firstOrNull { it.id == id } }

    override fun observeMoodCounts(): Flow<Map<Mood, Int>> = observe { entries -> entries.groupingBy { it.mood }.eachCount() }

    override fun observePhotoUris(): Flow<List<String>> = observe { entries -> entries.flatMap { it.photoUris } }

    override suspend fun search(query: String): Outcome<List<JournalEntry>, DataError.Local> {
        searchQueries += query
        searchError?.let { return Outcome.Failure(it) }
        if (query.isBlank()) return Outcome.Success(emptyList())
        return Outcome.Success(entries.value.filter { query in it.title || query in it.content })
    }

    override suspend fun save(draft: JournalEntryDraft): Outcome<String, DataError.Local> {
        saveError?.let { return Outcome.Failure(it) }
        val id = draft.id ?: "entry-${entries.value.size + 1}"
        val entry = JournalEntry(id, draft.date, draft.title, draft.content, draft.mood, draft.photoUris)
        entries.update { current -> listOf(entry) + current.filterNot { it.id == id } }
        return Outcome.Success(id)
    }

    override suspend fun delete(id: String): EmptyOutcome<DataError.Local> {
        deleteError?.let { return Outcome.Failure(it) }
        if (entries.value.none { it.id == id }) return Outcome.Failure(DataError.Local.NOT_FOUND)
        entries.update { current -> current.filterNot { it.id == id } }
        return Outcome.Success(Unit)
    }

    private fun <T> observe(transform: (List<JournalEntry>) -> T): Flow<T> =
        entries.map { entries ->
            if (failObserve) throw IOException("The journal could not be read")
            transform(entries)
        }
}
