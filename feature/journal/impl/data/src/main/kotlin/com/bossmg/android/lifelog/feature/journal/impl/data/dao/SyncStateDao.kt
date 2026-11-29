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

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.SyncStateEntity

/** The per-user pull watermark. It is cleared together with the entries ([JournalEntryDao.clearAll]). */
@Dao
internal interface SyncStateDao {
    /** When [userId]'s entries were last pulled, or `null` when they never were on this device. */
    @Query("SELECT lastSyncedAt FROM sync_state WHERE userId = :userId")
    suspend fun getLastSyncedAt(userId: String): Long?

    @Upsert
    suspend fun upsert(state: SyncStateEntity)
}
