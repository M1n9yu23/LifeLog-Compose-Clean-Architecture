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
package com.bossmg.android.lifelog.core.camera

import android.view.OrientationEventListener
import android.view.Surface
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The failure a camera state error means for the screen, or `null` for errors the camera
 * recovers from by itself (a stream reconfiguration, a transient fault).
 */
internal fun cameraErrorForStateError(code: Int): CameraError? =
    when (code) {
        CameraState.ERROR_CAMERA_IN_USE,
        CameraState.ERROR_MAX_CAMERAS_IN_USE,
        -> CameraError.IN_USE

        CameraState.ERROR_CAMERA_DISABLED -> CameraError.DISABLED

        CameraState.ERROR_CAMERA_FATAL_ERROR,
        CameraState.ERROR_CAMERA_REMOVED,
        CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED,
        -> CameraError.UNAVAILABLE

        else -> null
    }

/** A capture failure: a file that could not be written, or a shot that did not happen. */
internal fun cameraErrorForCaptureError(imageCaptureError: Int): CameraError =
    if (imageCaptureError == ImageCapture.ERROR_FILE_IO) CameraError.SAVE_FAILED else CameraError.CAPTURE_FAILED

/**
 * The capture rotation for a device held at [orientationDegrees] (0–359, clockwise from
 * natural), so a photo comes out upright the way the user held the device; `null` while the
 * device lies flat and has no orientation.
 */
internal fun surfaceRotationFor(orientationDegrees: Int): Int? =
    when (orientationDegrees) {
        OrientationEventListener.ORIENTATION_UNKNOWN -> null
        in 45 until 135 -> Surface.ROTATION_270
        in 135 until 225 -> Surface.ROTATION_180
        in 225 until 315 -> Surface.ROTATION_90
        else -> Surface.ROTATION_0
    }

private val PhotoNameFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS")

/** The file name a kept photo is saved under, from the moment it is kept in [zone]. */
internal fun photoDisplayName(
    instant: Instant,
    zone: ZoneId,
): String = "LifeLog_${PhotoNameFormatter.format(instant.atZone(zone))}.jpg"
