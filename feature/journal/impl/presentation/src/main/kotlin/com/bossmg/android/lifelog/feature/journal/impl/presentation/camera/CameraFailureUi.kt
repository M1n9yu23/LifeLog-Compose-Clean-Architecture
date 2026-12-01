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
import com.bossmg.android.lifelog.core.camera.CameraError
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R

/** Why the viewfinder cannot be shown, and whether trying again can help. */
@Immutable
internal data class CameraFailureUi(
    val message: UiText,
    val canRetry: Boolean,
)

internal fun CameraError.toCameraFailureUi(): CameraFailureUi =
    CameraFailureUi(
        message = toUiText(),
        canRetry =
            when (this) {
                CameraError.NO_CAMERA, CameraError.DISABLED -> false
                else -> true
            },
    )

internal fun CameraError.toUiText(): UiText =
    UiText.StringResource(
        when (this) {
            CameraError.NO_CAMERA -> R.string.camera_error_no_camera
            CameraError.UNAVAILABLE -> R.string.camera_error_unavailable
            CameraError.IN_USE -> R.string.camera_error_in_use
            CameraError.DISABLED -> R.string.camera_error_disabled
            CameraError.UNSUPPORTED_CONFIGURATION -> R.string.camera_error_unsupported
            CameraError.CAPTURE_FAILED -> R.string.camera_error_capture_failed
            CameraError.SAVE_FAILED -> R.string.camera_error_save_failed
        },
    )
