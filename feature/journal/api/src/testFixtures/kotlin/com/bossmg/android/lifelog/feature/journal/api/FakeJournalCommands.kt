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

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import kotlinx.coroutines.CompletableDeferred

/**
 * A [JournalCommands] whose outcomes the test sets. A gate, when set, suspends the call until the
 * test completes it, so an in-flight state can be observed.
 */
class FakeJournalCommands : JournalCommands {
    var syncNowOutcome: EmptyOutcome<DataError> = Outcome.Success(Unit)
    var pushOutcome: EmptyOutcome<DataError> = Outcome.Success(Unit)
    var clearOutcome: EmptyOutcome<DataError.Local> = Outcome.Success(Unit)

    var syncNowGate: CompletableDeferred<Unit>? = null
    var pushGate: CompletableDeferred<Unit>? = null
    var clearGate: CompletableDeferred<Unit>? = null

    var syncNowCount: Int = 0
        private set

    var pushCount: Int = 0
        private set

    var clearCount: Int = 0
        private set

    override suspend fun syncNow(): EmptyOutcome<DataError> {
        syncNowCount++
        syncNowGate?.await()
        return syncNowOutcome
    }

    override suspend fun pushPendingChanges(): EmptyOutcome<DataError> {
        pushCount++
        pushGate?.await()
        return pushOutcome
    }

    override suspend fun clearLocalData(): EmptyOutcome<DataError.Local> {
        clearCount++
        clearGate?.await()
        return clearOutcome
    }
}
