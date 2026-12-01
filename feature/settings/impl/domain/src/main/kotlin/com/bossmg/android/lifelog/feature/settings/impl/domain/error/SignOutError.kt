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

/** Why signing out did not complete. */
enum class SignOutError : RootError {
    /**
     * Local changes could not be uploaded, so the user is still signed in: signing out would
     * delete them from this device for good.
     */
    UPLOAD_FAILED,

    /** Uploading local changes took too long; as with [UPLOAD_FAILED], the user is still signed in. */
    UPLOAD_TIMED_OUT,

    /** The user is signed out, but the entries on this device could not be deleted. */
    CLEAR_FAILED,
}
