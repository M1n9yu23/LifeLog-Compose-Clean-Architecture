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
package com.bossmg.android.lifelog.feature.journal.impl.data.dto

/**
 * The tombstone left at `users/{userId}/deleted_lifelogs/{id}` when an entry is deleted, so other
 * devices that pull incrementally learn about the deletion. Same field names as the existing app.
 */
internal data class DeletedJournalEntryDocument(
    val id: String,
    /** Epoch milliseconds of the deletion, stamped by the device that pushed it. */
    val deletedAt: Long,
) {
    fun toFields(): Map<String, Any> = mapOf(FIELD_ID to id, FIELD_DELETED_AT to deletedAt)

    companion object {
        const val COLLECTION = "deleted_lifelogs"

        const val FIELD_ID = "id"
        const val FIELD_DELETED_AT = "deletedAt"

        /** The tombstone [fields] describe, or `null` when they have no id; a missing time reads as 0. */
        fun fromFields(fields: Map<String, Any?>): DeletedJournalEntryDocument? {
            val id = (fields[FIELD_ID] as? String)?.takeIf { it.isNotEmpty() } ?: return null
            return DeletedJournalEntryDocument(
                id = id,
                deletedAt = (fields[FIELD_DELETED_AT] as? Number)?.toLong() ?: 0L,
            )
        }
    }
}
