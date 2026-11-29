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
package com.bossmg.android.lifelog.feature.journal.impl.data.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalDatabase
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.JournalEntryDao
import com.bossmg.android.lifelog.feature.journal.impl.data.dao.SyncStateDao
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.gyugle.hanfts.SearchEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object JournalStorageModule {
    @Provides
    @Singleton
    fun journalDatabase(
        @ApplicationContext context: Context,
    ): JournalDatabase =
        Room.databaseBuilder(context, JournalDatabase::class.java, JournalDatabase.FILE_NAME).build()

    @Provides
    fun journalEntryDao(database: JournalDatabase): JournalEntryDao = database.journalEntryDao()

    @Provides
    fun syncStateDao(database: JournalDatabase): SyncStateDao = database.syncStateDao()

    /** One native index per process: it holds the indexed documents in memory. */
    @Provides
    @Singleton
    fun searchEngine(): SearchEngine = SearchEngine()

    /** Unscoped: Firebase already keeps one instance per app. */
    @Provides
    fun firebaseFirestore(): FirebaseFirestore = Firebase.firestore

    /** Unscoped: WorkManager keeps one instance per process, configured by the Application. */
    @Provides
    fun workManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)
}
