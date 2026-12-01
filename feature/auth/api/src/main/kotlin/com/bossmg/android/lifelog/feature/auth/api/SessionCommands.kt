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

interface SessionCommands {
    /**
     * Signs in with the ID token of a Google account the user just picked. On success
     * [SessionObserver.session] emits [Session.SignedIn] with the same user.
     *
     * The caller obtains the token (with Credential Manager, from a screen) and passes it straight
     * through; this module never sees an Activity.
     */
    suspend fun signInWithGoogle(idToken: GoogleIdToken): Outcome<User, AuthError>

    /**
     * Signs out and clears the saved credential choice, so the account picker is shown again next
     * time. [SessionObserver.session] emits [Session.SignedOut].
     *
     * It cannot fail in a way the caller has to handle: the session is always ended locally, and a
     * credential state that could not be cleared only means the picker may preselect the account.
     */
    suspend fun signOut()
}
