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

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.bossmg.android.lifelog.feature.journal.api.JournalSyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * [JournalSyncScheduler] on WorkManager: one periodic [JournalSyncWorker], every three hours on an
 * unmetered network as in the existing app. No input data: the worker reads everything it needs
 * from the database and the session when it runs.
 */
internal class WorkManagerJournalSyncScheduler @Inject constructor(
    private val workManager: WorkManager,
) : JournalSyncScheduler {
    override fun schedulePeriodicSync() {
        val request =
            PeriodicWorkRequestBuilder<JournalSyncWorker>(SYNC_INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(Constraints(requiredNetworkType = NetworkType.UNMETERED))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_DELAY_SECONDS, TimeUnit.SECONDS)
                .build()
        // UPDATE keeps the schedule's period running when called again, instead of restarting it.
        workManager.enqueueUniquePeriodicWork(PERIODIC_SYNC_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /** Also stops a sync that is running; the sync engine releases its lock when cancelled. */
    override fun cancelSync() {
        workManager.cancelUniqueWork(PERIODIC_SYNC_WORK_NAME)
    }

    override val isSyncing: Flow<Boolean> =
        workManager
            .getWorkInfosForUniqueWorkFlow(PERIODIC_SYNC_WORK_NAME)
            .map { infos -> infos.any { it.state == WorkInfo.State.RUNNING } }
            .distinctUntilChanged()
            .conflate()

    companion object {
        const val PERIODIC_SYNC_WORK_NAME = "journal-periodic-sync"
        const val SYNC_INTERVAL_HOURS = 3L
        private const val BACKOFF_DELAY_SECONDS = 30L
    }
}
