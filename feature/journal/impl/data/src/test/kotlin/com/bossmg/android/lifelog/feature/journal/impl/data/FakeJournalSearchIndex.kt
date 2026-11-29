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
 * An in-memory [JournalSearchIndex]. [search] returns [searchResults] when set, otherwise the ids
 * whose title or content contains the query, in index order; [searchFailure] makes it throw.
 */
internal class FakeJournalSearchIndex : JournalSearchIndex {
    val documents = linkedMapOf<String, Pair<String, String>>()

    var searchResults: List<String>? = null
    var searchFailure: Exception? = null

    var searchCount: Int = 0
        private set

    var clearCount: Int = 0
        private set

    override suspend fun update(entries: List<JournalEntryEntity>) {
        entries.forEach { entry ->
            if (entry.isDeleted) documents.remove(entry.id) else documents[entry.id] = entry.title to entry.content
        }
    }

    override suspend fun remove(ids: List<String>) {
        ids.forEach(documents::remove)
    }

    override suspend fun clear() {
        clearCount++
        documents.clear()
    }

    override suspend fun search(query: String): List<String> {
        searchCount++
        searchFailure?.let { throw it }
        return searchResults
            ?: documents.filterValues { (title, content) -> query in title || query in content }.keys.toList()
    }
}
