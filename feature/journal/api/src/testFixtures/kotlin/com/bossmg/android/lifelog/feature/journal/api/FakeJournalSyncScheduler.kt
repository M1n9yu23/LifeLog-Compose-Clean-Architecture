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

import kotlinx.coroutines.flow.MutableStateFlow

/** A [JournalSyncScheduler] that counts calls; the test flips [isSyncing]. */
class FakeJournalSyncScheduler : JournalSyncScheduler {
    override val isSyncing: MutableStateFlow<Boolean> = MutableStateFlow(false)

    var scheduleCount: Int = 0
        private set

    var cancelCount: Int = 0
        private set

    /** `true` after [schedulePeriodicSync] until the next [cancelSync]. */
    var isScheduled: Boolean = false
        private set

    override fun schedulePeriodicSync() {
        scheduleCount++
        isScheduled = true
    }

    override fun cancelSync() {
        cancelCount++
        isScheduled = false
    }
}
