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

import com.bossmg.android.lifelog.feature.auth.api.GoogleIdToken

/** How the Google account picker ended. */
internal sealed interface GoogleSignInResult {
    /** The user picked an account; [idToken] is handed straight to sign-in and never stored. */
    data class Success(val idToken: GoogleIdToken) : GoogleSignInResult

    /** The user closed the picker. Nothing to tell them. */
    data object Cancelled : GoogleSignInResult

    /** The device has no Google account to offer. */
    data object NoCredential : GoogleSignInResult

    /** The picker failed, returned something other than a Google ID token, or is not configured. */
    data object Failure : GoogleSignInResult
}
