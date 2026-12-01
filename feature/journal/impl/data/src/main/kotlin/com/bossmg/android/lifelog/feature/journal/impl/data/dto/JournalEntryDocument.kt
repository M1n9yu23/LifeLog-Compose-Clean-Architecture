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
 * An entry as stored in the cloud at `users/{userId}/lifelogs/{id}`. The field names are the ones
 * the existing app wrote, so both versions read each other's data: [description] holds the
 * entry's content. Photos are not part of the cloud copy.
 *
 * Written and read as an explicit field map rather than through Firestore's reflective mapping,
 * so code shrinking cannot rename or strip a field.
 */
internal data class JournalEntryDocument(
    val id: String,
    /** ISO `yyyy-MM-dd`. */
    val date: String,
    val title: String,
    val description: String,
    /** The mood's storage key. */
    val mood: String,
    /** Epoch milliseconds of the last change, stamped by the device that made it. */
    val updatedAt: Long,
) {
    fun toFields(): Map<String, Any> =
        mapOf(
            FIELD_ID to id,
            FIELD_DATE to date,
            FIELD_TITLE to title,
            FIELD_DESCRIPTION to description,
            FIELD_MOOD to mood,
            FIELD_UPDATED_AT to updatedAt,
        )

    companion object {
        const val COLLECTION = "lifelogs"

        const val FIELD_ID = "id"
        const val FIELD_DATE = "date"
        const val FIELD_TITLE = "title"
        const val FIELD_DESCRIPTION = "description"
        const val FIELD_MOOD = "mood"
        const val FIELD_UPDATED_AT = "updatedAt"

        /**
         * The document [fields] describe, or `null` when they have no id. A missing or mistyped
         * field reads as empty (or 0) rather than dropping the entry.
         */
        fun fromFields(fields: Map<String, Any?>): JournalEntryDocument? {
            val id = (fields[FIELD_ID] as? String)?.takeIf { it.isNotEmpty() } ?: return null
            return JournalEntryDocument(
                id = id,
                date = fields[FIELD_DATE] as? String ?: "",
                title = fields[FIELD_TITLE] as? String ?: "",
                description = fields[FIELD_DESCRIPTION] as? String ?: "",
                mood = fields[FIELD_MOOD] as? String ?: "",
                updatedAt = (fields[FIELD_UPDATED_AT] as? Number)?.toLong() ?: 0L,
            )
        }
    }
}
