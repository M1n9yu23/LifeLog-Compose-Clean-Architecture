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
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class CameraMappingsTest {
    @Test
    fun cameraErrorForStateError_cameraInUse_isInUse() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_CAMERA_IN_USE)).isEqualTo(CameraError.IN_USE)
    }

    @Test
    fun cameraErrorForStateError_tooManyCamerasOpen_isInUse() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_MAX_CAMERAS_IN_USE)).isEqualTo(CameraError.IN_USE)
    }

    @Test
    fun cameraErrorForStateError_disabledByPolicy_isDisabled() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_CAMERA_DISABLED)).isEqualTo(CameraError.DISABLED)
    }

    @Test
    fun cameraErrorForStateError_fatalError_isUnavailable() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_CAMERA_FATAL_ERROR)).isEqualTo(CameraError.UNAVAILABLE)
    }

    @Test
    fun cameraErrorForStateError_cameraRemoved_isUnavailable() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_CAMERA_REMOVED)).isEqualTo(CameraError.UNAVAILABLE)
    }

    @Test
    fun cameraErrorForStateError_doNotDisturb_isUnavailable() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_DO_NOT_DISTURB_MODE_ENABLED)).isEqualTo(CameraError.UNAVAILABLE)
    }

    @Test
    fun cameraErrorForStateError_streamReconfiguration_isIgnored() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_STREAM_CONFIG)).isNull()
    }

    @Test
    fun cameraErrorForStateError_otherRecoverableError_isIgnored() {
        assertThat(cameraErrorForStateError(CameraState.ERROR_OTHER_RECOVERABLE_ERROR)).isNull()
    }

    @Test
    fun cameraErrorForCaptureError_fileNotWritten_isSaveFailed() {
        assertThat(cameraErrorForCaptureError(ImageCapture.ERROR_FILE_IO)).isEqualTo(CameraError.SAVE_FAILED)
    }

    @Test
    fun cameraErrorForCaptureError_captureFailed_isCaptureFailed() {
        assertThat(cameraErrorForCaptureError(ImageCapture.ERROR_CAPTURE_FAILED)).isEqualTo(CameraError.CAPTURE_FAILED)
    }

    @Test
    fun cameraErrorForCaptureError_cameraClosed_isCaptureFailed() {
        assertThat(cameraErrorForCaptureError(ImageCapture.ERROR_CAMERA_CLOSED)).isEqualTo(CameraError.CAPTURE_FAILED)
    }

    @Test
    fun surfaceRotationFor_unknownOrientation_isNull() {
        assertThat(surfaceRotationFor(OrientationEventListener.ORIENTATION_UNKNOWN)).isNull()
    }

    @Test
    fun surfaceRotationFor_upright_isRotation0() {
        assertThat(surfaceRotationFor(0)).isEqualTo(Surface.ROTATION_0)
        assertThat(surfaceRotationFor(44)).isEqualTo(Surface.ROTATION_0)
        assertThat(surfaceRotationFor(315)).isEqualTo(Surface.ROTATION_0)
        assertThat(surfaceRotationFor(359)).isEqualTo(Surface.ROTATION_0)
    }

    @Test
    fun surfaceRotationFor_turnedClockwise_isRotation270() {
        assertThat(surfaceRotationFor(45)).isEqualTo(Surface.ROTATION_270)
        assertThat(surfaceRotationFor(134)).isEqualTo(Surface.ROTATION_270)
    }

    @Test
    fun surfaceRotationFor_upsideDown_isRotation180() {
        assertThat(surfaceRotationFor(135)).isEqualTo(Surface.ROTATION_180)
        assertThat(surfaceRotationFor(224)).isEqualTo(Surface.ROTATION_180)
    }

    @Test
    fun surfaceRotationFor_turnedCounterclockwise_isRotation90() {
        assertThat(surfaceRotationFor(225)).isEqualTo(Surface.ROTATION_90)
        assertThat(surfaceRotationFor(314)).isEqualTo(Surface.ROTATION_90)
    }

    @Test
    fun photoDisplayName_instantInZone_usesLocalTimeToTheMillisecond() {
        val instant = Instant.parse("2026-11-30T15:04:05.678Z")

        assertThat(photoDisplayName(instant, ZoneId.of("Asia/Seoul"))).isEqualTo("LifeLog_20261201_000405678.jpg")
    }

    @Test
    fun photoDisplayName_padsSingleDigits() {
        val instant = Instant.parse("2026-01-02T03:04:05.006Z")

        assertThat(photoDisplayName(instant, ZoneOffset.UTC)).isEqualTo("LifeLog_20260102_030405006.jpg")
    }
}
