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

import com.bossmg.android.lifelog.core.domain.DataError
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException

/** The [DataError.Network] a failed Firestore call reports; anything unrecognised is [DataError.Network.UNKNOWN]. */
internal fun Exception.toNetworkError(): DataError.Network =
    when (this) {
        is FirebaseNetworkException -> DataError.Network.NO_INTERNET
        is FirebaseFirestoreException -> code.toNetworkError()
        else -> DataError.Network.UNKNOWN
    }

internal fun FirebaseFirestoreException.Code.toNetworkError(): DataError.Network =
    when (this) {
        // A server read while offline fails as UNAVAILABLE.
        FirebaseFirestoreException.Code.UNAVAILABLE -> DataError.Network.NO_INTERNET

        FirebaseFirestoreException.Code.UNAUTHENTICATED,
        FirebaseFirestoreException.Code.PERMISSION_DENIED,
        -> DataError.Network.UNAUTHORIZED

        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> DataError.Network.REQUEST_TIMEOUT

        else -> DataError.Network.UNKNOWN
    }
