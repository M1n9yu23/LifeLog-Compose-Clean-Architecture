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
package com.bossmg.android.lifelog.feature.journal.api

import kotlinx.coroutines.flow.Flow

/** Background synchronisation of the journal with the signed-in user's cloud copy. */
interface JournalSyncScheduler {
    /** Schedules the periodic sync; calling it again keeps a single schedule. Call it only while signed in. */
    fun schedulePeriodicSync()

    /** Cancels the periodic sync and any sync waiting to run, for example before signing out. */
    fun cancelSync()

    /** `true` while a sync is running in the background. */
    val isSyncing: Flow<Boolean>
}
