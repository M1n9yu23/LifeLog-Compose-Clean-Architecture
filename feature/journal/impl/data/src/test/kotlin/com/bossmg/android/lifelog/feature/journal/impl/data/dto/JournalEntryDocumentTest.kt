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

class JournalEntryDocumentTest {
    private val document =
        JournalEntryDocument(
            id = "a",
            date = "2026-03-01",
            title = "Title",
            description = "Body",
            mood = "기쁨",
            updatedAt = 1_234L,
        )

    @Test
    fun toFields_document_usesTheExistingFieldNames() {
        // The names the existing app wrote; renaming one would hide every entry already in the cloud.
        assertThat(document.toFields()).isEqualTo(
            mapOf(
                "id" to "a",
                "date" to "2026-03-01",
                "title" to "Title",
                "description" to "Body",
                "mood" to "기쁨",
                "updatedAt" to 1_234L,
            ),
        )
    }

    @Test
    fun collection_isTheExistingPath() {
        assertThat(JournalEntryDocument.COLLECTION).isEqualTo("lifelogs")
    }

    @Test
    fun fromFields_writtenFields_readsTheSameDocument() {
        assertThat(JournalEntryDocument.fromFields(document.toFields())).isEqualTo(document)
    }

    @Test
    fun fromFields_noId_isNull() {
        assertThat(JournalEntryDocument.fromFields(document.toFields() - "id")).isNull()
    }

    @Test
    fun fromFields_emptyId_isNull() {
        assertThat(JournalEntryDocument.fromFields(document.toFields() + ("id" to ""))).isNull()
    }

    @Test
    fun fromFields_missingFields_readAsEmpty() {
        assertThat(JournalEntryDocument.fromFields(mapOf("id" to "a"))).isEqualTo(
            JournalEntryDocument(id = "a", date = "", title = "", description = "", mood = "", updatedAt = 0L),
        )
    }

    @Test
    fun fromFields_mistypedFields_readAsEmpty() {
        val fields = mapOf("id" to "a", "date" to 20260301L, "title" to null, "mood" to listOf("기쁨"), "updatedAt" to "1234")

        assertThat(JournalEntryDocument.fromFields(fields)).isEqualTo(
            JournalEntryDocument(id = "a", date = "", title = "", description = "", mood = "", updatedAt = 0L),
        )
    }

    @Test
    fun fromFields_updatedAtAsAnotherNumberType_readsAsLong() {
        val fields = document.toFields() + ("updatedAt" to 1_234.0)

        assertThat(JournalEntryDocument.fromFields(fields)?.updatedAt).isEqualTo(1_234L)
    }
}
