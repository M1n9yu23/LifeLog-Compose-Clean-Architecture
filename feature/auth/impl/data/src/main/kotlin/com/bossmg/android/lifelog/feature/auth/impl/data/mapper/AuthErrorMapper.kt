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
package com.bossmg.android.lifelog.feature.auth.impl.data.mapper

import com.bossmg.android.lifelog.feature.auth.api.AuthError
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

/**
 * Maps what `FirebaseAuth.signInWithCredential` fails with to the public error. The exception's
 * message is dropped: it can carry the account's email address.
 */
internal fun FirebaseException.toAuthError(): AuthError =
    when (this) {
        is FirebaseNetworkException -> AuthError.NO_INTERNET

        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS

        // A malformed or expired token, or an account that is disabled or deleted.
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException,
        -> AuthError.INVALID_CREDENTIAL

        else -> AuthError.UNKNOWN
    }
