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
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.prop
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import org.junit.jupiter.api.Test
import java.time.LocalDate

class JournalEntryMapperTest {
    private val entity =
        JournalEntryEntity(
            id = "e1",
            date = "2026-02-28",
            title = "Title",
            content = "Content",
            mood = "행복",
            photoUris = listOf("content://a/1", "content://a/2"),
            updatedAt = 1_000L,
            isSynced = true,
            isDeleted = false,
        )

    @Test
    fun toJournalEntry_validRow_mapsEveryField() {
        assertThat(entity.toJournalEntry()).isEqualTo(
            JournalEntry(
                id = "e1",
                date = LocalDate.of(2026, 2, 28),
                title = "Title",
                content = "Content",
                mood = Mood.HAPPY,
                photoUris = listOf("content://a/1", "content://a/2"),
            ),
        )
    }

    @Test
    fun toJournalEntry_legacyEmojiMood_readsTheMood() {
        assertThat(entity.copy(mood = "😊 기쁨").toJournalEntry())
            .isNotNull()
            .prop(JournalEntry::mood)
            .isEqualTo(Mood.JOY)
    }

    @Test
    fun toJournalEntry_unknownMood_readsAsMemo() {
        assertThat(entity.copy(mood = "???").toJournalEntry())
            .isNotNull()
            .prop(JournalEntry::mood)
            .isEqualTo(Mood.MEMO)
    }

    @Test
    fun toJournalEntry_unreadableDate_skipsTheRow() {
        assertThat(entity.copy(date = "2026-13-01").toJournalEntry()).isNull()
        assertThat(entity.copy(date = "").toJournalEntry()).isNull()
        assertThat(entity.copy(date = "2026-02").toJournalEntry()).isNull()
    }

    @Test
    fun toLocalChangeEntity_entry_isUnsyncedLiveRowWithStorageValues() {
        val entry =
            JournalEntry(
                id = "e2",
                date = LocalDate.of(2026, 1, 5),
                title = "T",
                content = "C",
                mood = Mood.EXHAUSTED,
                photoUris = listOf("content://a/1"),
            )

        val row = entry.toLocalChangeEntity(updatedAt = 42L)

        assertThat(row).isEqualTo(
            JournalEntryEntity(
                id = "e2",
                date = "2026-01-05",
                title = "T",
                content = "C",
                mood = "피곤함",
                photoUris = listOf("content://a/1"),
                updatedAt = 42L,
                isSynced = false,
                isDeleted = false,
            ),
        )
    }

    @Test
    fun roundTrip_entryThroughRow_isUnchanged() {
        val entry =
            JournalEntry(
                id = "e3",
                date = LocalDate.of(2024, 2, 29),
                title = "",
                content = "",
                mood = Mood.MEMO,
                photoUris = emptyList(),
            )

        val row = entry.toLocalChangeEntity(updatedAt = 1L)

        assertThat(row.toJournalEntry()).isEqualTo(entry)
        assertThat(row.isDeleted).isFalse()
    }
}
