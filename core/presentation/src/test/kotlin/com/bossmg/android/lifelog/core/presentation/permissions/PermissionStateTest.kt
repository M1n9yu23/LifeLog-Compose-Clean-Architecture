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
package com.bossmg.android.lifelog.core.presentation.permissions

import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class PermissionStateTest {
    @Test
    fun resolveQueriedState_granted_returnsGranted() {
        assertThat(resolveQueriedState(granted = true, showRationale = false)).isEqualTo(PermissionState.GRANTED)
    }

    @Test
    fun resolveQueriedState_refusedWithRationale_returnsDenied() {
        assertThat(resolveQueriedState(granted = false, showRationale = true)).isEqualTo(PermissionState.DENIED)
    }

    @Test
    fun resolveQueriedState_refusedWithoutRationale_returnsNotDetermined() {
        assertThat(resolveQueriedState(granted = false, showRationale = false))
            .isEqualTo(PermissionState.NOT_DETERMINED)
    }

    @Test
    fun resolveStateAfterRequest_refusedWithoutRationale_returnsPermanentlyDenied() {
        assertThat(resolveStateAfterRequest(granted = false, showRationale = false))
            .isEqualTo(PermissionState.PERMANENTLY_DENIED)
    }

    @Test
    fun resolveStateAfterRequest_refusedWithRationale_returnsDenied() {
        assertThat(resolveStateAfterRequest(granted = false, showRationale = true)).isEqualTo(PermissionState.DENIED)
    }

    @Test
    fun mergeRechecked_permanentlyDeniedThenAmbiguousQuery_keepsPermanentlyDenied() {
        val merged = PermissionState.PERMANENTLY_DENIED.mergeRechecked(PermissionState.NOT_DETERMINED)

        assertThat(merged).isEqualTo(PermissionState.PERMANENTLY_DENIED)
    }

    @Test
    fun mergeRechecked_permanentlyDeniedThenGrantedInSettings_returnsGranted() {
        val merged = PermissionState.PERMANENTLY_DENIED.mergeRechecked(PermissionState.GRANTED)

        assertThat(merged).isEqualTo(PermissionState.GRANTED)
    }

    @Test
    fun mergeRechecked_deniedThenAmbiguousQuery_takesQuery() {
        val merged = PermissionState.DENIED.mergeRechecked(PermissionState.NOT_DETERMINED)

        assertThat(merged).isEqualTo(PermissionState.NOT_DETERMINED)
    }
}
