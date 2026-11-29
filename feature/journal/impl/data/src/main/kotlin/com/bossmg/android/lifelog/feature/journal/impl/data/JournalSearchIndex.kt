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
package com.bossmg.android.lifelog.feature.journal.impl.data

import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity

/**
 * Full-text search over the titles and contents of the stored entries. The database is the source
 * of truth: every write is called after the database write it mirrors, and the index can always
 * be rebuilt from the database.
 */
internal interface JournalSearchIndex {
    /** Indexes [entries] (replacing earlier versions); a deleted entry is removed instead. Never throws. */
    suspend fun update(entries: List<JournalEntryEntity>)

    /** Removes the entries with [ids]. Never throws. */
    suspend fun remove(ids: List<String>)

    /** Removes every entry, after the database was cleared. Never throws. */
    suspend fun clear()

    /** The ids of the entries matching [query], best match first. Throws when the index cannot be searched. */
    suspend fun search(query: String): List<String>
}
