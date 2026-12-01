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

import android.database.sqlite.SQLiteException
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsOnly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.FakeJournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import dagger.Lazy
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class HanFtsJournalSearchIndexTest {
    private val engine = FakeSearchEngine()
    private val dao = FakeJournalEntryDao()
    private var engineCreations = 0

    private fun TestScope.index() =
        HanFtsJournalSearchIndex(
            engine = Lazy { engine.also { engineCreations++ } },
            dao = dao,
            io = StandardTestDispatcher(testScheduler),
        )

    @Test
    fun constructor_noUseYet_createsNoEngineAndReadsNothing() =
        runTest {
            index()

            assertThat(engineCreations).isEqualTo(0)
            assertThat(dao.getAllCount).isEqualTo(0)
        }

    @Test
    fun search_firstUse_buildsFromLiveRowsOfTheDatabase() =
        runTest {
            dao.seed(row("a", title = "행복한 하루"), row("gone", title = "행복", isDeleted = true))
            val index = index()

            val ids = index.search("행복")

            assertThat(ids).containsExactly("a")
            assertThat(engine.rebuildCount).isEqualTo(1)
        }

    @Test
    fun search_secondUse_doesNotRebuild() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()

            index.search("행복")
            index.search("행복")

            assertThat(engine.rebuildCount).isEqualTo(1)
            assertThat(dao.getAllCount).isEqualTo(1)
        }

    @Test
    fun search_concurrentFirstUses_buildOnce() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()

            val results = List(3) { async { index.search("행복") } }.awaitAll()

            assertThat(results).containsExactly(listOf("a"), listOf("a"), listOf("a"))
            assertThat(engine.rebuildCount).isEqualTo(1)
        }

    @Test
    fun search_engineScores_keepsBestMatchFirst() =
        runTest {
            dao.seed(row("once", title = "비"), row("twice", title = "비 비"), row("none", title = "맑음"))
            val index = index()

            assertThat(index.search("비")).containsExactly("twice", "once")
        }

    @Test
    fun update_beforeFirstUse_buildsFromDatabaseInsteadOfIndexingAlone() =
        runTest {
            dao.seed(row("old", title = "기존"), row("new", title = "새 기록"))
            val index = index()

            index.update(listOf(row("new", title = "새 기록")))

            assertThat(engine.rebuildCount).isEqualTo(1)
            assertThat(engine.documents.keys).containsOnly("old", "new")
        }

    @Test
    fun update_afterBuild_indexesTheChangedEntry() =
        runTest {
            val index = index()
            index.search("x")

            index.update(listOf(row("a", title = "수정됨", content = "본문")))

            assertThat(engine.documents.getValue("a").title).isEqualTo("수정됨")
            assertThat(engine.documents.getValue("a").body).isEqualTo("본문")
            assertThat(engine.rebuildCount).isEqualTo(1)
        }

    @Test
    fun update_deletedEntry_removesItFromTheIndex() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()
            index.search("행복")

            index.update(listOf(row("a", title = "행복", isDeleted = true)))

            assertThat(index.search("행복")).isEmpty()
        }

    @Test
    fun remove_ids_dropsThem() =
        runTest {
            dao.seed(row("a", title = "행복"), row("b", title = "행복"))
            val index = index()
            index.search("행복")

            index.remove(listOf("a"))

            assertThat(index.search("행복")).containsExactly("b")
        }

    @Test
    fun clear_afterDatabaseCleared_emptiesWithoutRebuilding() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()
            index.search("행복")
            dao.rows.value = emptyMap()

            index.clear()

            assertThat(index.search("행복")).isEmpty()
            assertThat(engine.rebuildCount).isEqualTo(1)
        }

    @Test
    fun update_engineFails_doesNotThrowAndRebuildsOnNextUse() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()
            index.search("행복")
            engine.failure = IllegalStateException("native")

            index.update(listOf(row("b", title = "행복")))

            engine.failure = null
            dao.seed(row("b", title = "행복"))
            assertThat(index.search("행복")).containsOnlyIds("a", "b")
            assertThat(engine.rebuildCount).isEqualTo(2)
        }

    @Test
    fun remove_engineFails_doesNotThrow() =
        runTest {
            val index = index()
            index.search("x")
            engine.failure = IllegalStateException("native")

            index.remove(listOf("a"))
        }

    @Test
    fun clear_engineFails_doesNotThrowAndRebuildsOnNextUse() =
        runTest {
            val index = index()
            engine.failure = IllegalStateException("native")

            index.clear()

            engine.failure = null
            index.search("x")
            assertThat(engine.rebuildCount).isEqualTo(1)
        }

    @Test
    fun search_engineFails_throwsAndRebuildsOnNextUse() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()
            index.search("행복")
            engine.failure = IllegalStateException("native")

            assertFailure { index.search("행복") }.isInstanceOf<IllegalStateException>()

            engine.failure = null
            assertThat(index.search("행복")).containsExactly("a")
            assertThat(engine.rebuildCount).isEqualTo(2)
        }

    @Test
    fun search_databaseUnreadableDuringBuild_throwsAndRetriesTheBuildNextTime() =
        runTest {
            dao.seed(row("a", title = "행복"))
            val index = index()
            dao.failure = SQLiteException()

            assertFailure { index.search("행복") }.isInstanceOf<SQLiteException>()

            dao.failure = null
            assertThat(index.search("행복")).containsExactly("a")
        }

    private fun assertk.Assert<List<String>>.containsOnlyIds(vararg ids: String) = transform { it.toSet() }.isEqualTo(ids.toSet())

    private fun row(
        id: String,
        title: String = "",
        content: String = "",
        isDeleted: Boolean = false,
    ) = JournalEntryEntity(
        id = id,
        date = "2026-03-01",
        title = title,
        content = content,
        mood = "메모",
        photoUris = emptyList(),
        updatedAt = 1L,
        isSynced = false,
        isDeleted = isDeleted,
    )
}
