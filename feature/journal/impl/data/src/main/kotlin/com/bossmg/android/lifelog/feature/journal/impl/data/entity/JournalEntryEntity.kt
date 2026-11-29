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
package com.bossmg.android.lifelog.feature.journal.impl.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A journal entry row. Deleting an entry only marks it [isDeleted] until the sync has removed it
 * from the cloud; [isSynced] is `false` while the row has changes the cloud does not have.
 */
@Entity(tableName = "journal_entries", indices = [Index("date")])
internal data class JournalEntryEntity(
    @PrimaryKey val id: String,
    /** ISO `yyyy-MM-dd`, so text order is date order and a month is a `BETWEEN` range. */
    val date: String,
    val title: String,
    val content: String,
    /** The mood's storage key (see `MoodMapper`), the value the cloud copy also holds. */
    val mood: String,
    /** Stored as a JSON array, so a URI may contain any character. */
    val photoUris: List<String>,
    /** Epoch milliseconds of the last change, on this device or in the cloud copy. */
    val updatedAt: Long,
    val isSynced: Boolean,
    val isDeleted: Boolean,
)
