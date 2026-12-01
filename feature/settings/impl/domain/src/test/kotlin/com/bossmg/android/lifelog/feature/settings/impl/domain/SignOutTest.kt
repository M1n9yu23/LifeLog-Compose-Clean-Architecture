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
package com.bossmg.android.lifelog.feature.settings.impl.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionCommands
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionObserver
import com.bossmg.android.lifelog.feature.auth.api.Session
import com.bossmg.android.lifelog.feature.journal.api.FakeJournalCommands
import com.bossmg.android.lifelog.feature.journal.api.FakeJournalSyncScheduler
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignOutError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignOutTest {
    private val sessionObserver = FakeSessionObserver(Session.SignedIn(FakeSessionCommands.TEST_USER))
    private val sessionCommands = FakeSessionCommands(sessionObserver)
    private val journalCommands = FakeJournalCommands()
    private val syncScheduler = FakeJournalSyncScheduler().apply { schedulePeriodicSync() }

    // The background scope stands in for the application scope: it outlives every caller in the test.
    private fun TestScope.signOut() = SignOut(sessionCommands, journalCommands, syncScheduler, applicationScope = backgroundScope)

    @Test
    fun invoke_everyStepSucceeds_uploadsCancelsSignsOutAndClears() =
        runTest {
            val outcome = signOut()()

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(journalCommands.pushCount).isEqualTo(1)
            assertThat(syncScheduler.isScheduled).isFalse()
            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedOut)
            assertThat(journalCommands.clearCount).isEqualTo(1)
        }

    @Test
    fun invoke_uploadRunning_signsOutOnlyAfterTheUpload() =
        runTest {
            journalCommands.pushGate = CompletableDeferred()
            val signOut = signOut()
            launch { signOut() }
            runCurrent()

            assertThat(syncScheduler.cancelCount).isEqualTo(0)
            assertThat(sessionCommands.signOutCount).isEqualTo(0)

            journalCommands.pushGate?.complete(Unit)
            runCurrent()
            assertThat(sessionCommands.signOutCount).isEqualTo(1)
            assertThat(journalCommands.clearCount).isEqualTo(1)
        }

    @Test
    fun invoke_uploadFailsOnTheNetwork_staysSignedInWithEverything() =
        runTest {
            journalCommands.pushOutcome = Outcome.Failure(DataError.Network.NO_INTERNET)

            val outcome = signOut()()

            assertThat(outcome).isEqualTo(Outcome.Failure(SignOutError.UPLOAD_FAILED))
            assertStillSignedInWithEverything()
        }

    @Test
    fun invoke_uploadFailsLocally_staysSignedInWithEverything() =
        runTest {
            journalCommands.pushOutcome = Outcome.Failure(DataError.Local.UNKNOWN)

            val outcome = signOut()()

            assertThat(outcome).isEqualTo(Outcome.Failure(SignOutError.UPLOAD_FAILED))
            assertStillSignedInWithEverything()
        }

    @Test
    fun invoke_uploadNeverFinishes_timesOutAfterTenSecondsStillSignedIn() =
        runTest {
            journalCommands.pushGate = CompletableDeferred()

            val outcome = signOut()()

            assertThat(outcome).isEqualTo(Outcome.Failure(SignOutError.UPLOAD_TIMED_OUT))
            assertThat(testScheduler.currentTime).isEqualTo(10_000L)
            assertStillSignedInWithEverything()
        }

    @Test
    fun invoke_uploadFinishesJustBeforeTheTimeout_signsOut() =
        runTest {
            journalCommands.pushGate = CompletableDeferred()
            val signOut = signOut()
            var outcome: EmptyOutcome<SignOutError>? = null
            launch { outcome = signOut() }

            advanceTimeBy(9_999L)
            journalCommands.pushGate?.complete(Unit)
            runCurrent()

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedOut)
        }

    @Test
    fun invoke_uploadStillRunningAtTheTimeout_doesNotSignOut() =
        runTest {
            journalCommands.pushGate = CompletableDeferred()
            val signOut = signOut()
            var outcome: EmptyOutcome<SignOutError>? = null
            launch { outcome = signOut() }

            advanceTimeBy(9_999L)
            assertThat(outcome).isNull()

            advanceTimeBy(2L)
            assertThat(outcome).isEqualTo(Outcome.Failure(SignOutError.UPLOAD_TIMED_OUT))
            assertStillSignedInWithEverything()
        }

    @Test
    fun invoke_clearFails_signedOutButReportsClearFailed() =
        runTest {
            journalCommands.clearOutcome = Outcome.Failure(DataError.Local.UNKNOWN)

            val outcome = signOut()()

            assertThat(outcome).isEqualTo(Outcome.Failure(SignOutError.CLEAR_FAILED))
            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedOut)
            assertThat(syncScheduler.isScheduled).isFalse()
        }

    @Test
    fun invoke_callerCancelled_finishesInTheApplicationScope() =
        runTest {
            journalCommands.pushGate = CompletableDeferred()
            val signOut = signOut()
            val caller = launch { signOut() }
            runCurrent()

            caller.cancel()
            journalCommands.pushGate?.complete(Unit)
            runCurrent()

            assertThat(sessionCommands.signOutCount).isEqualTo(1)
            assertThat(journalCommands.clearCount).isEqualTo(1)
        }

    private fun assertStillSignedInWithEverything() {
        assertThat(syncScheduler.isScheduled).isTrue()
        assertThat(sessionCommands.signOutCount).isEqualTo(0)
        assertThat(sessionObserver.session.value).isEqualTo(Session.SignedIn(FakeSessionCommands.TEST_USER))
        assertThat(journalCommands.clearCount).isEqualTo(0)
    }
}
