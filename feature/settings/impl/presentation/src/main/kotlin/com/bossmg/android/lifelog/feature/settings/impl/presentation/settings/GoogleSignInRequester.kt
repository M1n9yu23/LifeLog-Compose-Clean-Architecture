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
package com.bossmg.android.lifelog.feature.settings.impl.presentation.settings

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Shows Credential Manager's Google account picker and reports how it ended.
 *
 * Obtained only through [rememberGoogleSignInRequester]. The picker needs the Activity, so this
 * lives in the Root and never in a ViewModel; the ViewModel only receives the result, whose token
 * it passes straight to sign-in.
 */
internal class GoogleSignInRequester(
    private val activity: Activity,
    private val credentialManager: CredentialManager,
    private val serverClientId: String,
    private val scope: CoroutineScope,
    private val onResult: (GoogleSignInResult) -> Unit,
) {
    /**
     * Shows the picker. The result always arrives in `onResult`, also as
     * [GoogleSignInResult.Cancelled] when the screen goes away first, so a caller waiting for it
     * is never left waiting.
     */
    fun launch() {
        scope.launch {
            var result: GoogleSignInResult = GoogleSignInResult.Cancelled
            try {
                result = request()
            } finally {
                onResult(result)
            }
        }
    }

    private suspend fun request(): GoogleSignInResult {
        if (serverClientId.isBlank()) {
            Timber.w("Google sign-in is not configured: the server client id is empty")
            return GoogleSignInResult.Failure
        }
        val request =
            GetCredentialRequest
                .Builder()
                .addCredentialOption(
                    GetGoogleIdOption
                        .Builder()
                        // Offer every account on the device, not only those used here before.
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(serverClientId)
                        .build(),
                ).build()
        return try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleSignInResult.Success(GoogleIdToken(GoogleIdTokenCredential.createFrom(credential.data).idToken))
            } else {
                Timber.w("The account picker returned an unexpected credential type")
                GoogleSignInResult.Failure
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: NoCredentialException) {
            GoogleSignInResult.NoCredential
        } catch (e: GetCredentialException) {
            Timber.w("The account picker failed: %s", e::class.simpleName)
            GoogleSignInResult.Failure
        } catch (e: GoogleIdTokenParsingException) {
            Timber.w("The Google ID token could not be read: %s", e::class.simpleName)
            GoogleSignInResult.Failure
        }
    }
}

/**
 * A [GoogleSignInRequester] for [serverClientId], the OAuth web client id the ID token is issued
 * for. [onResult] receives every result; the latest lambda is used.
 */
@Composable
internal fun rememberGoogleSignInRequester(
    serverClientId: String,
    onResult: (GoogleSignInResult) -> Unit,
): GoogleSignInRequester {
    val activity = LocalActivity.current ?: error("rememberGoogleSignInRequester requires an Activity host")
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    return remember(activity, serverClientId, scope) {
        GoogleSignInRequester(
            activity = activity,
            credentialManager = CredentialManager.create(activity),
            serverClientId = serverClientId,
            scope = scope,
        ) { result -> currentOnResult(result) }
    }
}
