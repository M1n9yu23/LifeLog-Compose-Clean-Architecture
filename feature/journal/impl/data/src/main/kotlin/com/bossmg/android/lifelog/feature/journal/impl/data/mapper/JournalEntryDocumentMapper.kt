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

import com.bossmg.android.lifelog.feature.journal.impl.data.dto.JournalEntryDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity

/** The cloud copy of this row. Photos stay on the device. */
internal fun JournalEntryEntity.toDocument(): JournalEntryDocument =
    JournalEntryDocument(
        id = id,
        date = date,
        title = title,
        description = content,
        mood = mood,
        updatedAt = updatedAt,
    )

/**
 * The row for a pulled document: identical to the cloud copy, with the [photoUris] this device
 * already had for the entry (the cloud copy has none). A mood the existing app stored with its
 * emoji prefix is stored as its key; a value no mood matches is kept as it is.
 */
internal fun JournalEntryDocument.toSyncedEntity(photoUris: List<String>): JournalEntryEntity =
    JournalEntryEntity(
        id = id,
        date = date,
        title = title,
        content = description,
        mood = mood.toMoodOrNull()?.storageKey ?: mood,
        photoUris = photoUris,
        updatedAt = updatedAt,
        isSynced = true,
        isDeleted = false,
    )
