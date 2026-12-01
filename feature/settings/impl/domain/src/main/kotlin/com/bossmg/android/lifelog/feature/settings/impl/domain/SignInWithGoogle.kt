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

import com.bossmg.android.lifelog.core.domain.ApplicationScope
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.auth.api.AuthError
import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken
import com.bossmg.android.lifelog.feature.auth.api.SessionCommands
import com.bossmg.android.lifelog.feature.journal.api.JournalCommands
import com.bossmg.android.lifelog.feature.journal.api.JournalSyncScheduler
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignInError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import javax.inject.Inject

/**
 * Signs in with a Google ID token and brings the user's journal onto this device.
 *
 * The steps run in the application scope, so they finish even when the screen that started
 * them closes; the caller still receives the result while it waits.
 */
class SignInWithGoogle @Inject constructor(
    private val sessionCommands: SessionCommands,
    private val journalCommands: JournalCommands,
    private val syncScheduler: JournalSyncScheduler,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {
    /**
     * Signs in, pulls every entry the user has in the cloud, then schedules the periodic sync.
     *
     * A failed pull does not undo the sign-in: it returns [SignInError.RESTORE_FAILED] with the
     * user signed in and the periodic sync scheduled, which pulls the entries later.
     */
    suspend operator fun invoke(idToken: GoogleIdToken): EmptyOutcome<SignInError> =
        applicationScope.async { signIn(idToken) }.await()

    private suspend fun signIn(idToken: GoogleIdToken): EmptyOutcome<SignInError> {
        val signedIn = sessionCommands.signInWithGoogle(idToken)
        if (signedIn is Outcome.Failure) return Outcome.Failure(signedIn.error.toSignInError())

        // No sync watermark exists yet on this device for the user, so this is a full pull.
        val restored = journalCommands.syncNow()
        syncScheduler.schedulePeriodicSync()
        return when (restored) {
            is Outcome.Success -> Outcome.Success(Unit)
            is Outcome.Failure -> Outcome.Failure(SignInError.RESTORE_FAILED)
        }
    }
}

private fun AuthError.toSignInError(): SignInError =
    when (this) {
        AuthError.NO_INTERNET -> SignInError.NO_INTERNET
        AuthError.INVALID_CREDENTIAL -> SignInError.INVALID_CREDENTIAL
        AuthError.TOO_MANY_REQUESTS -> SignInError.TOO_MANY_REQUESTS
        AuthError.UNKNOWN -> SignInError.UNKNOWN
    }
