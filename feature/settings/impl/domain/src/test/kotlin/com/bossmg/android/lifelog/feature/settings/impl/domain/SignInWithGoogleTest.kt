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
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.auth.api.AuthError
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionCommands
import com.bossmg.android.lifelog.feature.auth.api.FakeSessionObserver
import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken
import com.bossmg.android.lifelog.feature.auth.api.Session
import com.bossmg.android.lifelog.feature.journal.api.FakeJournalCommands
import com.bossmg.android.lifelog.feature.journal.api.FakeJournalSyncScheduler
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignInError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

@OptIn(ExperimentalCoroutinesApi::class)
class SignInWithGoogleTest {
    private val sessionObserver = FakeSessionObserver()
    private val sessionCommands = FakeSessionCommands(sessionObserver)
    private val journalCommands = FakeJournalCommands()
    private val syncScheduler = FakeJournalSyncScheduler()
    private val token = GoogleIdToken("id-token")

    // The background scope stands in for the application scope: it outlives every caller in the test.
    private fun TestScope.signInWithGoogle() =
        SignInWithGoogle(sessionCommands, journalCommands, syncScheduler, applicationScope = backgroundScope)

    @Test
    fun invoke_everyStepSucceeds_signsInPullsAndSchedules() =
        runTest {
            val outcome = signInWithGoogle()(token)

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(sessionCommands.signInTokens).containsExactly(token)
            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedIn(FakeSessionCommands.TEST_USER))
            assertThat(journalCommands.syncNowCount).isEqualTo(1)
            assertThat(syncScheduler.isScheduled).isTrue()
        }

    @Test
    fun invoke_pullRunning_schedulesOnlyAfterThePull() =
        runTest {
            journalCommands.syncNowGate = CompletableDeferred()
            val signIn = signInWithGoogle()
            launch { signIn(token) }
            runCurrent()

            assertThat(journalCommands.syncNowCount).isEqualTo(1)
            assertThat(syncScheduler.isScheduled).isFalse()

            journalCommands.syncNowGate?.complete(Unit)
            runCurrent()
            assertThat(syncScheduler.isScheduled).isTrue()
        }

    @ParameterizedTest
    @EnumSource(AuthError::class)
    fun invoke_signInFails_mapsTheErrorAndLeavesTheJournalAlone(error: AuthError) =
        runTest {
            sessionCommands.signInOutcome = Outcome.Failure(error)

            val outcome = signInWithGoogle()(token)

            assertThat(outcome).isEqualTo(Outcome.Failure(SignInError.valueOf(error.name)))
            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedOut)
            assertThat(journalCommands.syncNowCount).isEqualTo(0)
            assertThat(syncScheduler.scheduleCount).isEqualTo(0)
        }

    @Test
    fun invoke_pullFailsOnTheNetwork_staysSignedInSchedulesAndReportsRestoreFailed() =
        runTest {
            journalCommands.syncNowOutcome = Outcome.Failure(DataError.Network.NO_INTERNET)

            val outcome = signInWithGoogle()(token)

            assertThat(outcome).isEqualTo(Outcome.Failure(SignInError.RESTORE_FAILED))
            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedIn(FakeSessionCommands.TEST_USER))
            assertThat(syncScheduler.isScheduled).isTrue()
        }

    @Test
    fun invoke_pullFailsLocally_reportsRestoreFailed() =
        runTest {
            journalCommands.syncNowOutcome = Outcome.Failure(DataError.Local.DISK_FULL)

            val outcome = signInWithGoogle()(token)

            assertThat(outcome).isEqualTo(Outcome.Failure(SignInError.RESTORE_FAILED))
            assertThat(syncScheduler.isScheduled).isTrue()
        }

    @Test
    fun invoke_callerCancelled_finishesInTheApplicationScope() =
        runTest {
            sessionCommands.signInGate = CompletableDeferred()
            val signIn = signInWithGoogle()
            val caller = launch { signIn(token) }
            runCurrent()

            caller.cancel()
            sessionCommands.signInGate?.complete(Unit)
            runCurrent()

            assertThat(sessionObserver.session.value).isEqualTo(Session.SignedIn(FakeSessionCommands.TEST_USER))
            assertThat(journalCommands.syncNowCount).isEqualTo(1)
            assertThat(syncScheduler.isScheduled).isTrue()
        }
}
