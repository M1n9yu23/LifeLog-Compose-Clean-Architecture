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
package com.bossmg.android.lifelog.feature.journal.impl.data.mapper

import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.bossmg.android.lifelog.core.domain.DataError
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

// On the device: the Firebase exception types use Android classes when they are created.
@RunWith(AndroidJUnit4::class)
class FirestoreErrorMapperTest {
    @Test
    fun toNetworkError_unavailable_isNoInternet() {
        assertThat(FirebaseFirestoreException.Code.UNAVAILABLE.toNetworkError()).isEqualTo(DataError.Network.NO_INTERNET)
    }

    @Test
    fun toNetworkError_unauthenticated_isUnauthorized() {
        assertThat(FirebaseFirestoreException.Code.UNAUTHENTICATED.toNetworkError()).isEqualTo(DataError.Network.UNAUTHORIZED)
    }

    @Test
    fun toNetworkError_permissionDenied_isUnauthorized() {
        assertThat(FirebaseFirestoreException.Code.PERMISSION_DENIED.toNetworkError()).isEqualTo(DataError.Network.UNAUTHORIZED)
    }

    @Test
    fun toNetworkError_deadlineExceeded_isRequestTimeout() {
        assertThat(FirebaseFirestoreException.Code.DEADLINE_EXCEEDED.toNetworkError())
            .isEqualTo(DataError.Network.REQUEST_TIMEOUT)
    }

    @Test
    fun toNetworkError_otherCodes_isUnknown() {
        val mapped =
            setOf(
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.UNAUTHENTICATED,
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            )
        FirebaseFirestoreException.Code.entries.filterNot { it in mapped }.forEach { code ->
            assertThat(code.toNetworkError(), name = code.name).isEqualTo(DataError.Network.UNKNOWN)
        }
    }

    @Test
    fun toNetworkError_firebaseNetworkException_isNoInternet() {
        assertThat(FirebaseNetworkException("offline").toNetworkError()).isEqualTo(DataError.Network.NO_INTERNET)
    }

    @Test
    fun toNetworkError_firestoreException_mapsItsCode() {
        val exception = FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)

        assertThat(exception.toNetworkError()).isEqualTo(DataError.Network.UNAUTHORIZED)
    }

    @Test
    fun toNetworkError_otherException_isUnknown() {
        assertThat(IOException().toNetworkError()).isEqualTo(DataError.Network.UNKNOWN)
    }
}
