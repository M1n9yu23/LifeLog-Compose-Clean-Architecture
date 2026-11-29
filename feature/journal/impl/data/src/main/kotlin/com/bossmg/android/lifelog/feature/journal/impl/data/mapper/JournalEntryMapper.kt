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
package com.bossmg.android.lifelog.feature.journal.impl.data.mapper

import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import timber.log.Timber
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * The entry a row holds, or `null` when its date cannot be read: one bad row is left out instead
 * of failing every list it belongs to. An unknown mood reads as memo (see [toMood]).
 */
internal fun JournalEntryEntity.toJournalEntry(): JournalEntry? {
    val date =
        try {
            LocalDate.parse(date)
        } catch (e: DateTimeParseException) {
            Timber.w("Skipping a journal row with an unreadable date: %s", e::class.simpleName)
            return null
        }
    return JournalEntry(
        id = id,
        date = date,
        title = title,
        content = content,
        mood = mood.toMood(),
        photoUris = photoUris,
    )
}

/** The row for [JournalEntry] changed on this device at [updatedAt]: not yet in the cloud copy. */
internal fun JournalEntry.toLocalChangeEntity(updatedAt: Long): JournalEntryEntity =
    JournalEntryEntity(
        id = id,
        date = date.toString(),
        title = title,
        content = content,
        mood = mood.storageKey,
        photoUris = photoUris,
        updatedAt = updatedAt,
        isSynced = false,
        isDeleted = false,
    )
