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

import assertk.assertThat
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class GoogleIdTokenTest {
    private val rawToken = "eyJhbGciOiJSUzI1NiJ9.payload.signature"

    @Test
    fun toString_anyToken_isRedacted() {
        assertThat(GoogleIdToken(rawToken).toString()).isEqualTo("GoogleIdToken(<redacted>)")
    }

    @Test
    fun toString_insideDataClass_doesNotLeakToken() {
        data class SignInRequested(val token: GoogleIdToken)

        assertThat(SignInRequested(GoogleIdToken(rawToken)).toString()).doesNotContain(rawToken)
    }

    @Test
    fun value_anyToken_returnsRawToken() {
        assertThat(GoogleIdToken(rawToken).value).isEqualTo(rawToken)
    }
}
