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

import com.bossmg.android.lifelog.feature.journal.api.JournalCommands
import com.bossmg.android.lifelog.feature.journal.api.JournalSyncScheduler
import com.bossmg.android.lifelog.feature.journal.impl.data.ContentResolverImageUriAccess
import com.bossmg.android.lifelog.feature.journal.impl.data.HanFtsJournalSearchIndex
import com.bossmg.android.lifelog.feature.journal.impl.data.ImageUriAccess
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalSearchIndex
import com.bossmg.android.lifelog.feature.journal.impl.data.JournalSyncEngine
import com.bossmg.android.lifelog.feature.journal.impl.data.WorkManagerJournalSyncScheduler
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.FirestoreJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.datasource.RemoteJournalDataSource
import com.bossmg.android.lifelog.feature.journal.impl.data.repository.OfflineFirstJournalEntryRepository
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The journal's contracts. What they are built from is in [JournalStorageModule]. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class JournalDataModule {
    @Binds
    abstract fun journalEntryRepository(impl: OfflineFirstJournalEntryRepository): JournalEntryRepository

    @Binds
    abstract fun journalSearchIndex(impl: HanFtsJournalSearchIndex): JournalSearchIndex

    @Binds
    abstract fun imageUriAccess(impl: ContentResolverImageUriAccess): ImageUriAccess

    @Binds
    abstract fun journalCommands(impl: JournalSyncEngine): JournalCommands

    @Binds
    abstract fun journalSyncScheduler(impl: WorkManagerJournalSyncScheduler): JournalSyncScheduler

    @Binds
    abstract fun remoteJournalDataSource(impl: FirestoreJournalDataSource): RemoteJournalDataSource
}
