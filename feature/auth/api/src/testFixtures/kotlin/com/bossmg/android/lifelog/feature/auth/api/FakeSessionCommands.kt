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
package com.bossmg.android.lifelog.feature.auth.api

import com.bossmg.android.lifelog.core.domain.Outcome
import kotlinx.coroutines.CompletableDeferred

/**
 * A [SessionCommands] with configurable outcomes that records every call.
 *
 * Pass an [observer] to have successful sign-ins and sign-outs update it, as the real
 * implementation does. Set [signInGate] or [signOutGate] to keep the call suspended until the test
 * completes the deferred, to observe an in-flight state.
 */
class FakeSessionCommands(
    private val observer: FakeSessionObserver? = null,
) : SessionCommands {
    var signInOutcome: Outcome<User, AuthError> = Outcome.Success(TEST_USER)
    var signInGate: CompletableDeferred<Unit>? = null
    var signOutGate: CompletableDeferred<Unit>? = null

    private val _signInTokens = mutableListOf<GoogleIdToken>()

    /** The tokens passed to [signInWithGoogle], in call order. */
    val signInTokens: List<GoogleIdToken> get() = _signInTokens

    var signOutCount: Int = 0
        private set

    override suspend fun signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError> {
        _signInTokens += idToken
        signInGate?.await()
        val outcome = signInOutcome
        if (outcome is Outcome.Success) observer?.session?.value = Session.SignedIn(outcome.data)
        return outcome
    }

    override suspend fun signOut() {
        signOutCount++
        signOutGate?.await()
        observer?.session?.value = Session.SignedOut
    }

    companion object {
        val TEST_USER: User = User(id = "test-user", displayName = "Test User", email = "test@example.com")
    }
}
