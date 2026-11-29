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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test

class DeletedJournalEntryDocumentTest {
    @Test
    fun toFields_tombstone_usesTheExistingFieldNames() {
        assertThat(DeletedJournalEntryDocument(id = "a", deletedAt = 99L).toFields())
            .isEqualTo(mapOf("id" to "a", "deletedAt" to 99L))
    }

    @Test
    fun collection_isTheExistingPath() {
        assertThat(DeletedJournalEntryDocument.COLLECTION).isEqualTo("deleted_lifelogs")
    }

    @Test
    fun fromFields_writtenFields_readsTheSameTombstone() {
        val tombstone = DeletedJournalEntryDocument(id = "a", deletedAt = 99L)

        assertThat(DeletedJournalEntryDocument.fromFields(tombstone.toFields())).isEqualTo(tombstone)
    }

    @Test
    fun fromFields_noId_isNull() {
        assertThat(DeletedJournalEntryDocument.fromFields(mapOf("deletedAt" to 99L))).isNull()
    }

    @Test
    fun fromFields_noTime_readsAsZero() {
        assertThat(DeletedJournalEntryDocument.fromFields(mapOf("id" to "a")))
            .isEqualTo(DeletedJournalEntryDocument(id = "a", deletedAt = 0L))
    }
}
