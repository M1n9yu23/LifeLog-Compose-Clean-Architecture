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
package com.bossmg.android.lifelog.feature.journal.impl.data.repository

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.domain.getOrNull
import com.bossmg.android.lifelog.core.domain.map
import com.bossmg.android.lifelog.core.domain.onFailure
import com.bossmg.android.lifelog.core.domain.onSuccess
import com.bossmg.android.lifelog.feature.journal.impl.data.ImageUriAccess
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RoomJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntryDraft
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

/**
 * The journal on this device; the database is the source of truth and the sync brings it in line
 * with the cloud in the background. Every change is stamped with the injected clock and marked
 * unsynced here, so the sync pushes it. Unscoped: all state is in the database.
 */
internal class OfflineFirstJournalEntryRepository @Inject constructor(
    private val local: RoomJournalDataSource,
    private val imageUriAccess: ImageUriAccess,
    private val clock: Clock,
) : JournalEntryRepository {
    override fun observeEntries(): Flow<List<JournalEntry>> = local.observeEntries()

    override fun observeEntriesOn(date: LocalDate): Flow<List<JournalEntry>> = local.observeEntriesOn(date)

    override fun observeEntriesIn(month: YearMonth): Flow<List<JournalEntry>> = local.observeEntriesIn(month)

    override fun observeEntry(id: String): Flow<JournalEntry?> = local.observeEntry(id)

    override fun observeMoodCounts(): Flow<Map<Mood, Int>> = local.observeMoodCounts()

    override fun observePhotoUris(): Flow<List<String>> = local.observePhotoUris()

    override suspend fun search(query: String): Outcome<List<JournalEntry>, DataError.Local> =
        if (query.isBlank()) Outcome.Success(emptyList()) else local.search(query.trim())

    override suspend fun save(draft: JournalEntryDraft): Outcome<String, DataError.Local> {
        val previous =
            when (val id = draft.id) {
                null -> {
                    null
                }

                else -> {
                    when (val found = local.getEntry(id)) {
                        is Outcome.Failure -> return found
                        is Outcome.Success -> found.data ?: return Outcome.Failure(DataError.Local.NOT_FOUND)
                    }
                }
            }
        val entry =
            JournalEntry(
                id = draft.id ?: UUID.randomUUID().toString(),
                date = draft.date,
                title = draft.title,
                content = draft.content,
                mood = draft.mood,
                photoUris = draft.photoUris,
            )
        val previousUris = previous?.photoUris.orEmpty()
        val addedUris = entry.photoUris.filterNot { it in previousUris }
        val removedUris = previousUris.filterNot { it in entry.photoUris }

        // Before the write, so a stored entry never points at a photo the app cannot keep reading.
        imageUriAccess.retain(addedUris)
        return local.save(entry, updatedAt = clock.millis())
            .onSuccess { releaseUnreferenced(removedUris) }
            .onFailure { releaseUnreferenced(addedUris) }
            .map { entry.id }
    }

    override suspend fun delete(id: String): EmptyOutcome<DataError.Local> {
        val entry =
            when (val found = local.getEntry(id)) {
                is Outcome.Failure -> return found
                is Outcome.Success -> found.data ?: return Outcome.Failure(DataError.Local.NOT_FOUND)
            }
        return local.markDeleted(id, updatedAt = clock.millis())
            .onSuccess { releaseUnreferenced(entry.photoUris) }
    }

    /** Releases the photo permissions of [uris] that no remaining entry uses. */
    private suspend fun releaseUnreferenced(uris: List<String>) {
        if (uris.isEmpty()) return
        // Without the references, keep every permission: an unused one costs nothing, a wrongly
        // released one leaves an entry with a photo it can no longer show.
        val referenced = local.referencedPhotoUris().getOrNull() ?: return
        imageUriAccess.release(uris.filterNot { it in referenced })
    }
}
