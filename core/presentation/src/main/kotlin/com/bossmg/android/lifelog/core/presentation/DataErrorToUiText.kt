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
package com.bossmg.android.lifelog.core.presentation

import com.bossmg.android.lifelog.core.domain.DataError

/**
 * Maps a storage or transport failure to a message the user can act on.
 *
 * Every case falls back to a generic message rather than surfacing anything from the failure
 * itself, so no server text or exception detail can reach the screen.
 */
fun DataError.toUiText(): UiText =
    when (this) {
        DataError.Network.NO_INTERNET -> UiText.StringResource(R.string.error_no_internet)

        DataError.Network.REQUEST_TIMEOUT -> UiText.StringResource(R.string.error_request_timeout)

        DataError.Network.UNAUTHORIZED -> UiText.StringResource(R.string.error_unauthorized)

        DataError.Local.DISK_FULL -> UiText.StringResource(R.string.error_disk_full)

        DataError.Local.NOT_FOUND -> UiText.StringResource(R.string.error_not_found)

        DataError.Network.UNKNOWN,
        DataError.Local.UNKNOWN,
        -> UiText.StringResource(R.string.error_unknown)
    }
