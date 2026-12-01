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
package com.bossmg.android.lifelog.feature.journal.impl.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * When the entries of [userId] were last pulled from the cloud (epoch milliseconds). It lives in
 * the journal database so it is cleared, and left out of backups, together with the rows it
 * describes: a watermark that outlived its rows would make the next incremental pull skip them.
 */
@Entity(tableName = "sync_state")
internal data class SyncStateEntity(
    @PrimaryKey val userId: String,
    val lastSyncedAt: Long,
)
