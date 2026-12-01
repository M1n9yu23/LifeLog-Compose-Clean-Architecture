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

import androidx.work.ListenableWorker
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class JournalSyncWorkerTest {
    @Test
    fun toWorkResult_success_isSuccess() {
        assertThat(success.toWorkResult(runAttemptCount = 0)).isEqualTo(ListenableWorker.Result.success())
    }

    @Test
    fun toWorkResult_noInternetOnTheFirstRun_isRetry() {
        assertThat(failure(DataError.Network.NO_INTERNET).toWorkResult(runAttemptCount = 0))
            .isEqualTo(ListenableWorker.Result.retry())
    }

    @Test
    fun toWorkResult_timeoutOnTheLastAllowedRetry_isRetry() {
        assertThat(failure(DataError.Network.REQUEST_TIMEOUT).toWorkResult(runAttemptCount = 2))
            .isEqualTo(ListenableWorker.Result.retry())
    }

    @Test
    fun toWorkResult_transientErrorAfterThreeRetries_isFailure() {
        assertThat(failure(DataError.Network.NO_INTERNET).toWorkResult(runAttemptCount = 3))
            .isEqualTo(ListenableWorker.Result.failure())
    }

    @Test
    fun toWorkResult_unauthorized_isFailureWithoutRetry() {
        assertThat(failure(DataError.Network.UNAUTHORIZED).toWorkResult(runAttemptCount = 0))
            .isEqualTo(ListenableWorker.Result.failure())
    }

    @Test
    fun toWorkResult_unknownNetworkError_isFailure() {
        assertThat(failure(DataError.Network.UNKNOWN).toWorkResult(runAttemptCount = 0))
            .isEqualTo(ListenableWorker.Result.failure())
    }

    @ParameterizedTest
    @EnumSource(DataError.Local::class)
    fun toWorkResult_localError_isFailure(error: DataError.Local) {
        assertThat(failure(error).toWorkResult(runAttemptCount = 0)).isEqualTo(ListenableWorker.Result.failure())
    }

    private val success: EmptyOutcome<DataError> = Outcome.Success(Unit)

    private fun failure(error: DataError): EmptyOutcome<DataError> = Outcome.Failure(error)
}
