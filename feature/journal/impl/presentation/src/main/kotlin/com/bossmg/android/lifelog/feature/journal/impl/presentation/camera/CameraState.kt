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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.camera

import androidx.compose.runtime.Immutable
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState

@Immutable
internal data class CameraState(
    /**
     * The camera permission, or `null` until it is first checked. The editor asked for it, but it
     * can have been revoked since, so the camera binds only once it is known to be granted.
     */
    val permission: PermissionState? = null,
    val isRequestingPermission: Boolean = false,
    /** A key of the binding: each retry changes it, so the binding runs again. */
    val bindAttempt: Int = 0,
    /** Why the camera is not showing, or `null` while it is (or is about to be). */
    val failure: CameraFailureUi? = null,
    /** A shot is being taken; the shutter ignores further presses. */
    val isCapturing: Boolean = false,
    /** The photo just taken, waiting to be used or retaken. */
    val capturedPhotoUri: String? = null,
    /** The captured photo is being saved, or was saved and the camera is closing. */
    val isSaving: Boolean = false,
    /** The saved photo; the Root hands it to the editor and closes the camera. */
    val savedPhotoUri: String? = null,
    val userMessage: UiText? = null,
)
