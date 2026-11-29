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
package com.bossmg.android.lifelog.feature.auth.impl.data

import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.ClearCredentialException
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.auth.api.AuthError
import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken
import com.bossmg.android.lifelog.feature.auth.api.Session
import com.bossmg.android.lifelog.feature.auth.api.SessionCommands
import com.bossmg.android.lifelog.feature.auth.api.SessionObserver
import com.bossmg.android.lifelog.feature.auth.api.User
import com.bossmg.android.lifelog.feature.auth.impl.data.mapper.toAuthError
import com.bossmg.android.lifelog.feature.auth.impl.data.mapper.toUser
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject

/**
 * The session as Firebase Authentication holds it. Firebase owns and persists the signed-in user,
 * so this class keeps no state of its own and needs no scope: every instance sees the same session.
 */
internal class FirebaseSession @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val credentialManager: CredentialManager,
) : SessionObserver,
    SessionCommands {
    // Firebase calls a newly added listener with the current state, then on every sign-in and
    // sign-out, on the main thread.
    override val session: Flow<Session> =
        callbackFlow {
            val listener =
                FirebaseAuth.AuthStateListener { auth ->
                    trySend(auth.currentUser?.let { Session.SignedIn(it.toUser()) } ?: Session.SignedOut)
                }
            firebaseAuth.addAuthStateListener(listener)
            awaitClose { firebaseAuth.removeAuthStateListener(listener) }
        }.conflate()
            .distinctUntilChanged()

    override suspend fun signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError> =
        try {
            val credential = GoogleAuthProvider.getCredential(idToken.value, null)
            val user = firebaseAuth.signInWithCredential(credential).await().user
            if (user != null) {
                Outcome.Success(user.toUser())
            } else {
                Timber.w("Google sign-in returned no user")
                Outcome.Failure(AuthError.UNKNOWN)
            }
        } catch (e: FirebaseException) {
            val error = e.toAuthError()
            Timber.w("Google sign-in failed: %s (%s)", error, e::class.simpleName)
            Outcome.Failure(error)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            Timber.w("Google sign-in failed: %s", e::class.simpleName)
            Outcome.Failure(AuthError.UNKNOWN)
        }

    override suspend fun signOut() {
        firebaseAuth.signOut()
        // Otherwise Credential Manager may keep offering the signed-out account first.
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Timber.w("Clearing the credential state failed: %s", e::class.simpleName)
        }
    }
}
