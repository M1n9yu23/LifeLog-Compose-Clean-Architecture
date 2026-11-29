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

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.bossmg.android.lifelog.feature.journal.impl.data.dto.JournalEntryDocument
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import org.junit.jupiter.api.Test

class JournalEntryDocumentMapperTest {
    private val row =
        JournalEntryEntity(
            id = "a",
            date = "2026-03-01",
            title = "Title",
            content = "Body",
            mood = "기쁨",
            photoUris = listOf("content://photo/1"),
            updatedAt = 1_234L,
            isSynced = false,
            isDeleted = false,
        )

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
    fun toDocument_row_carriesContentAsDescriptionAndNoPhotos() {
        assertThat(row.toDocument()).isEqualTo(document)
    }

    @Test
    fun toSyncedEntity_document_isSyncedWithTheGivenPhotos() {
        assertThat(document.toSyncedEntity(photoUris = listOf("content://photo/1")))
            .isEqualTo(row.copy(isSynced = true))
    }

    @Test
    fun toSyncedEntity_noLocalPhotos_hasNone() {
        assertThat(document.toSyncedEntity(photoUris = emptyList()).photoUris).isEqualTo(emptyList())
    }

    @Test
    fun toSyncedEntity_emojiPrefixedMood_storesTheKey() {
        assertThat(document.copy(mood = "😊 기쁨").toSyncedEntity(emptyList()).mood).isEqualTo("기쁨")
    }

    @Test
    fun toSyncedEntity_unknownMood_keepsTheValue() {
        assertThat(document.copy(mood = "unknown").toSyncedEntity(emptyList()).mood).isEqualTo("unknown")
    }
}
