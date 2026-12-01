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
package com.bossmg.android.lifelog.feature.journal.impl.data.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalDatabase
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.SyncStateEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SyncStateDaoTest {
    private lateinit var database: JournalDatabase
    private lateinit var dao: SyncStateDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, JournalDatabase::class.java).build()
        dao = database.syncStateDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun getLastSyncedAt_neverSynced_isNull() =
        runTest {
            assertThat(dao.getLastSyncedAt("u1")).isNull()
        }

    @Test
    fun upsert_sameUserTwice_keepsTheLatest() =
        runTest {
            dao.upsert(SyncStateEntity(userId = "u1", lastSyncedAt = 10))

            dao.upsert(SyncStateEntity(userId = "u1", lastSyncedAt = 20))

            assertThat(dao.getLastSyncedAt("u1")).isEqualTo(20L)
        }

    @Test
    fun upsert_twoUsers_keepsSeparateWatermarks() =
        runTest {
            dao.upsert(SyncStateEntity(userId = "u1", lastSyncedAt = 10))
            dao.upsert(SyncStateEntity(userId = "u2", lastSyncedAt = 30))

            assertThat(dao.getLastSyncedAt("u1")).isEqualTo(10L)
            assertThat(dao.getLastSyncedAt("u2")).isEqualTo(30L)
        }
}
