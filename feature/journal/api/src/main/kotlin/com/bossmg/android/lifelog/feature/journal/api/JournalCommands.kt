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
package com.bossmg.android.lifelog.feature.journal.api

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome

/**
 * Journal operations another feature runs around signing in and out. They do nothing while no
 * user is signed in, except [clearLocalData].
 *
 * The sync operations fail with [DataError]: a sync talks to the cloud
 * ([DataError.Network]) and writes the local database ([DataError.Local]), and either can fail.
 */
interface JournalCommands {
    /**
     * Pushes local changes, then pulls the user's remote entries. Without a stored sync
     * watermark (first sign-in on this device, or after [clearLocalData]) it pulls everything.
     */
    suspend fun syncNow(): EmptyOutcome<DataError>

    /** Pushes local changes without pulling. Run before signing out so nothing written offline is lost. */
    suspend fun pushPendingChanges(): EmptyOutcome<DataError>

    /**
     * Deletes every local entry together with the sync watermark, the search index and the photo
     * permissions the entries held. Run after signing out, so the next user starts empty.
     */
    suspend fun clearLocalData(): EmptyOutcome<DataError.Local>
}
