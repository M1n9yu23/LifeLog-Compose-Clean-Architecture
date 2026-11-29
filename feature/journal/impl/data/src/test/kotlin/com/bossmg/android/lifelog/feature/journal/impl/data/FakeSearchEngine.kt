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

import com.gyugle.hanfts.Document
import com.gyugle.hanfts.SearchEngine
import com.gyugle.hanfts.SearchResult

/**
 * An in-memory hanfts [SearchEngine]: a document matches when its title or body contains the
 * query, scored by how often it occurs. [failure] makes every call throw, as the native engine
 * does when it is in a bad state.
 */
internal class FakeSearchEngine : SearchEngine {
    val documents = linkedMapOf<String, Document>()

    var failure: RuntimeException? = null

    var rebuildCount: Int = 0
        private set

    override val documentCount: Int get() = documents.size

    override fun indexDocument(id: String, title: String, body: String) {
        failure?.let { throw it }
        documents[id] = Document(id = id, title = title, body = body)
    }

    override fun removeDocument(id: String) {
        failure?.let { throw it }
        documents.remove(id)
    }

    override fun clear() {
        failure?.let { throw it }
        documents.clear()
    }

    override fun search(query: String, limit: Int): List<SearchResult> {
        failure?.let { throw it }
        return documents.values
            .map { SearchResult(id = it.id, score = "${it.title} ${it.body}".windowed(query.length).count { w -> w == query }.toFloat()) }
            .filter { it.score > 0f }
            .sortedByDescending { it.score }
            .take(limit)
    }

    override fun rebuildIndex(documents: List<Document>) {
        failure?.let { throw it }
        rebuildCount++
        this.documents.clear()
        documents.forEach { this.documents[it.id] = it }
    }

    override fun close() = Unit
}
