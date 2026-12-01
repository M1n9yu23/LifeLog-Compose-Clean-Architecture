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

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.JournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.SyncStateDao
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.JournalEntryEntity
import com.bossmg.android.lifelog.feature.journal.impl.data.entity.SyncStateEntity

/**
 * The journal's database, file [FILE_NAME]. The app's backup rules exclude that file: entries
 * come back from the cloud after signing in, and a restored sync watermark without its rows would
 * hide them from the next pull.
 */
@Database(entities = [JournalEntryEntity::class, SyncStateEntity::class], version = 1, exportSchema = true)
@TypeConverters(JournalTypeConverters::class)
internal abstract class JournalDatabase : RoomDatabase() {
    abstract fun journalEntryDao(): JournalEntryDao

    abstract fun syncStateDao(): SyncStateDao

    companion object {
        const val FILE_NAME = "journal.db"
    }
}
