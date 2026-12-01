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

/**
 * The ID token Credential Manager returns for the Google account the user picked.
 *
 * It is a one-shot inbound credential, not a stored session token: it is handed to
 * [SessionCommands.signInWithGoogle] once and then dropped. Anyone holding it can sign in as the
 * user until it expires, so it must never be logged and never be put into UI state, a
 * `SavedStateHandle`, a route or WorkManager data, all of which can be written to disk or printed.
 *
 * [toString] is redacted so that a data class holding the token (an action, a result) cannot leak
 * it through its own generated `toString`.
 */
@JvmInline
value class GoogleIdToken(val value: String) {
    override fun toString(): String = "GoogleIdToken(<redacted>)"
}
