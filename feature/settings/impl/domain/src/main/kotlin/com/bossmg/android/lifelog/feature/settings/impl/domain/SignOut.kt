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
import com.bossmg.android.lifelog.feature.auth.api.SessionCommands
import com.bossmg.android.lifelog.feature.journal.api.JournalCommands
import com.bossmg.android.lifelog.feature.journal.api.JournalSyncScheduler
import com.bossmg.android.lifelog.feature.settings.impl.domain.error.SignOutError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Signs out without losing anything written on this device, then removes the user's entries
 * from it so the next user starts empty.
 *
 * The steps run in the application scope, so they finish even when the screen that started
 * them closes; the caller still receives the result while it waits.
 */
class SignOut @Inject constructor(
    private val sessionCommands: SessionCommands,
    private val journalCommands: JournalCommands,
    private val syncScheduler: JournalSyncScheduler,
    @ApplicationScope private val applicationScope: CoroutineScope,
) {
    /**
     * Uploads local changes first and stops there, still signed in, when that fails or takes
     * longer than [UPLOAD_TIMEOUT]: the entries would otherwise be deleted before reaching the
     * cloud. Then cancels the background sync, signs out and deletes the local entries.
     */
    suspend operator fun invoke(): EmptyOutcome<SignOutError> = applicationScope.async { signOut() }.await()

    private suspend fun signOut(): EmptyOutcome<SignOutError> {
        when (withTimeoutOrNull(UPLOAD_TIMEOUT) { journalCommands.pushPendingChanges() }) {
            null -> return Outcome.Failure(SignOutError.UPLOAD_TIMED_OUT)
            is Outcome.Failure -> return Outcome.Failure(SignOutError.UPLOAD_FAILED)
            is Outcome.Success -> Unit
        }
        syncScheduler.cancelSync()
        sessionCommands.signOut()
        return when (journalCommands.clearLocalData()) {
            is Outcome.Success -> Outcome.Success(Unit)
            is Outcome.Failure -> Outcome.Failure(SignOutError.CLEAR_FAILED)
        }
    }

    companion object {
        /** How long signing out waits for local changes to reach the cloud. */
        val UPLOAD_TIMEOUT: Duration = 10.seconds
    }
}
