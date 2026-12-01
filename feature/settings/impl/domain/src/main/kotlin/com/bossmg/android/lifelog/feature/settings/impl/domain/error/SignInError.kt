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
package com.bossmg.android.lifelog.feature.settings.impl.domain.error

import com.bossmg.android.lifelog.core.domain.RootError

/** Why signing in with Google did not complete. */
enum class SignInError : RootError {
    /** The sign-in server could not be reached; the user is still signed out. */
    NO_INTERNET,

    /** The account was rejected or is disabled; the user is still signed out. */
    INVALID_CREDENTIAL,

    /** Too many attempts from this device; the user is still signed out. */
    TOO_MANY_REQUESTS,

    /** Signing in failed for another reason; the user is still signed out. */
    UNKNOWN,

    /**
     * The user is signed in, but their entries could not be pulled from the cloud. The periodic
     * sync is scheduled anyway and pulls them later.
     */
    RESTORE_FAILED,
}
