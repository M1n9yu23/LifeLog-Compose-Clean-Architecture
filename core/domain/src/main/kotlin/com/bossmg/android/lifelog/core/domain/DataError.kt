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
package com.bossmg.android.lifelog.core.domain

/**
 * Failures of the storage and transport layers.
 *
 * The cases are closed on purpose: no exception message, payload or server text can ride along
 * into the UI or a log. A case is added only when some mapping actually produces it.
 */
sealed interface DataError : RootError {
    /** Produced by the Firestore exception mapping of the journal sync. */
    enum class Network : DataError {
        NO_INTERNET,
        UNAUTHORIZED,
        REQUEST_TIMEOUT,
        UNKNOWN,
    }

    /** Produced by the Room-backed local data sources. */
    enum class Local : DataError {
        DISK_FULL,
        NOT_FOUND,
        UNKNOWN,
    }
}
