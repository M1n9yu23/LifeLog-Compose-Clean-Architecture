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

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import assertk.assertThat
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.prop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class WorkManagerJournalSyncSchedulerTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerJournalSyncScheduler

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        workManager = WorkManager.getInstance(context)
        scheduler = WorkManagerJournalSyncScheduler(workManager)
    }

    @Test
    fun schedulePeriodicSync_enqueuesOnePeriodicSyncOnAnUnmeteredNetwork() {
        scheduler.schedulePeriodicSync()

        val info = periodicWork().single()
        assertThat(info.state).isEqualTo(WorkInfo.State.ENQUEUED)
        assertThat(info.constraints.requiredNetworkType).isEqualTo(NetworkType.UNMETERED)
        assertThat(info.periodicityInfo).isNotNull()
            .prop(WorkInfo.PeriodicityInfo::repeatIntervalMillis)
            .isEqualTo(TimeUnit.HOURS.toMillis(3))
    }

    @Test
    fun schedulePeriodicSync_calledTwice_keepsOneScheduleWithTheSameId() {
        scheduler.schedulePeriodicSync()
        val first = periodicWork().single().id

        scheduler.schedulePeriodicSync()

        assertThat(periodicWork()).hasSize(1)
        assertThat(periodicWork().single().id).isEqualTo(first)
    }

    @Test
    fun cancelSync_scheduled_cancelsThePeriodicSync() {
        scheduler.schedulePeriodicSync()

        scheduler.cancelSync()

        assertThat(periodicWork().single().state).isEqualTo(WorkInfo.State.CANCELLED)
    }

    @Test
    fun cancelSync_nothingScheduled_leavesNoWork() {
        scheduler.cancelSync()

        assertThat(periodicWork()).isEmpty()
    }

    @Test
    fun isSyncing_scheduledButNotRunning_isFalse() =
        runTest {
            scheduler.schedulePeriodicSync()

            assertThat(scheduler.isSyncing.first()).isFalse()
        }

    private fun periodicWork(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(WorkManagerJournalSyncScheduler.PERIODIC_SYNC_WORK_NAME).get()
}
