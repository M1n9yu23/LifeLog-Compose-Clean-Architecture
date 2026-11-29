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

import com.bossmg.android.lifelog.core.domain.IoDispatcher
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.JournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.gyugle.hanfts.Document
import com.gyugle.hanfts.SearchEngine
import dagger.Lazy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [JournalSearchIndex] over the hanfts engine, a native in-memory index for Korean text.
 *
 * - The index starts empty in every process and is built from the database on first use, not at
 *   app start, so a user who never searches or writes pays nothing.
 * - One [Mutex] serialises the build and every write and search, so a write that lands during the
 *   build is applied after it instead of being lost or racing the native engine.
 * - A failed write marks the index stale; the next call rebuilds it from the database, so the
 *   index heals itself instead of drifting from the stored entries.
 * - The engine is created lazily and every native call runs on the IO dispatcher.
 */
@Singleton
internal class HanFtsJournalSearchIndex @Inject constructor(
    private val engine: Lazy<SearchEngine>,
    private val dao: JournalEntryDao,
    @IoDispatcher private val io: CoroutineDispatcher,
) : JournalSearchIndex {
    private val mutex = Mutex()

    // Guarded by mutex.
    private var isBuilt = false

    override suspend fun update(entries: List<JournalEntryEntity>) {
        if (entries.isEmpty()) return
        write { engine ->
            entries.forEach { entry ->
                if (entry.isDeleted) {
                    engine.removeDocument(entry.id)
                } else {
                    engine.indexDocument(entry.id, entry.title, entry.content)
                }
            }
        }
    }

    override suspend fun remove(ids: List<String>) {
        if (ids.isEmpty()) return
        write { engine -> ids.forEach(engine::removeDocument) }
    }

    override suspend fun clear() {
        mutex.withLock {
            try {
                withContext(io) { engine.get().clear() }
                // The database was cleared first, so an empty index is up to date.
                isBuilt = true
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                isBuilt = false
                Timber.w("Clearing the search index failed: %s", e::class.simpleName)
            }
        }
    }

    override suspend fun search(query: String): List<String> =
        mutex.withLock {
            try {
                if (!isBuilt) build()
                withContext(io) { engine.get().search(query, MAX_RESULTS) }.map { it.id }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                isBuilt = false
                throw e
            }
        }

    private suspend fun write(change: (SearchEngine) -> Unit) {
        mutex.withLock {
            try {
                if (isBuilt) {
                    withContext(io) { change(engine.get()) }
                } else {
                    // The database already holds this write, so building from it applies the change.
                    build()
                }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                isBuilt = false
                Timber.w("Updating the search index failed, rebuilding on next use: %s", e::class.simpleName)
            }
        }
    }

    // Called with mutex held.
    private suspend fun build() {
        val documents = dao.getAll().map { Document(id = it.id, title = it.title, body = it.content) }
        withContext(io) { engine.get().rebuildIndex(documents) }
        isBuilt = true
    }

    private companion object {
        const val MAX_RESULTS = 20
    }
}
