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
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.fold
import com.bossmg.android.lifelog.feature.journal.api.JournalCommands
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * The background sync. [JournalCommands.syncNow] reads the session first, which also restores it
 * when WorkManager started the process, and succeeds without doing anything while nobody is
 * signed in.
 */
@HiltWorker
internal class JournalSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val journalCommands: JournalCommands,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = journalCommands.syncNow().toWorkResult(runAttemptCount)
}

/**
 * What WorkManager does after a sync with this outcome on attempt [runAttemptCount] (0 for the
 * first run): a failure that may pass by itself (offline, timed out) is retried with backoff a
 * few times; anything else, or a transient failure that kept coming back, waits for the next
 * period. Retrying a rejected sign-in or a failing database would not succeed.
 */
internal fun EmptyOutcome<DataError>.toWorkResult(runAttemptCount: Int): ListenableWorker.Result =
    fold(
        onSuccess = { ListenableWorker.Result.success() },
        onFailure = { error ->
            if (error.isTransient() && runAttemptCount < MAX_RETRIES) {
                ListenableWorker.Result.retry()
            } else {
                ListenableWorker.Result.failure()
            }
        },
    )

private fun DataError.isTransient(): Boolean = this == DataError.Network.NO_INTERNET || this == DataError.Network.REQUEST_TIMEOUT

/** Retries after the first run, before the sync waits for its next period. */
private const val MAX_RETRIES = 3
