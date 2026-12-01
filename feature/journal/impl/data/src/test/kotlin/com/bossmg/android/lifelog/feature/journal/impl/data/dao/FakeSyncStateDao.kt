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

import com.bossmg.android.lifelog.feature.journal.impl.data.entity.SyncStateEntity

/** An in-memory [SyncStateDao]; every call throws [failure] while it is set. */
internal class FakeSyncStateDao : SyncStateDao {
    val watermarks = mutableMapOf<String, Long>()

    var failure: Exception? = null

    override suspend fun getLastSyncedAt(userId: String): Long? {
        failure?.let { throw it }
        return watermarks[userId]
    }

    override suspend fun upsert(state: SyncStateEntity) {
        failure?.let { throw it }
        watermarks[state.userId] = state.lastSyncedAt
    }

    fun clear() {
        watermarks.clear()
    }
}
