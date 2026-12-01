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

/** The four outcomes a screen designs for. */
enum class PermissionState {
    GRANTED,

    /** Refused, but the system will show the dialog again (after a rationale). */
    DENIED,

    /** Only the app settings screen can change this. */
    PERMANENTLY_DENIED,

    /** Never asked. */
    NOT_DETERMINED,
}

/**
 * Combines a fresh query with what is already known.
 *
 * Android cannot tell "never asked" from "permanently denied" when it is only queried, so a
 * permanent denial already seen in this session wins over an ambiguous [NOT_DETERMINED].
 */
fun PermissionState.mergeRechecked(queried: PermissionState): PermissionState =
    if (queried == PermissionState.NOT_DETERMINED && this == PermissionState.PERMANENTLY_DENIED) this else queried

/**
 * State from a query without a request. A refusal with no rationale is ambiguous here and is
 * reported optimistically as never asked: a request resolves it, at worst after one extra tap.
 */
internal fun resolveQueriedState(granted: Boolean, showRationale: Boolean): PermissionState =
    when {
        granted -> PermissionState.GRANTED
        showRationale -> PermissionState.DENIED
        else -> PermissionState.NOT_DETERMINED
    }

/** State right after a request, where "no rationale" can only mean a permanent denial. */
internal fun resolveStateAfterRequest(granted: Boolean, showRationale: Boolean): PermissionState =
    when {
        granted -> PermissionState.GRANTED
        showRationale -> PermissionState.DENIED
        else -> PermissionState.PERMANENTLY_DENIED
    }
