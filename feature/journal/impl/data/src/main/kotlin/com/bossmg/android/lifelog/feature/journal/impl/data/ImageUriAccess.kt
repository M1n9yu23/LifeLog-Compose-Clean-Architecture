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
package com.bossmg.android.lifelog.feature.journal.impl.data

/**
 * Keeps the app able to read the photos attached to entries. A URI from the photo picker or the
 * document picker is readable only until the app process ends unless its permission is persisted.
 * Neither function throws: a URI whose access cannot be kept or released is skipped.
 */
internal interface ImageUriAccess {
    /** Persists read access to [uris] where the URI carries a grant; other URIs are left as they are. */
    suspend fun retain(uris: Collection<String>)

    /** Releases the persisted read access to [uris]; the caller passes only URIs no entry uses any more. */
    suspend fun release(uris: Collection<String>)
}
