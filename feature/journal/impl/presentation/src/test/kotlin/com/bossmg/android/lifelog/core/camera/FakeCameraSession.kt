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

import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import com.bossmg.android.lifelog.core.domain.Outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A camera without hardware. [bind] stays bound until cancelled unless [bindError] is set; the
 * gates hold a capture or a save in flight until the test completes them.
 */
class FakeCameraSession : CameraSession {
    override val surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)

    /** When set, [bind] fails at once with this error. */
    var bindError: CameraError? = null
    var bindCount: Int = 0
        private set

    var captureOutcome: Outcome<CapturedPhoto, CameraError> = Outcome.Success(CapturedPhoto(CAPTURED_URI))
    var captureGate: CompletableDeferred<Unit>? = null
    var captureCount: Int = 0
        private set

    var keepOutcome: Outcome<String, CameraError> = Outcome.Success(KEPT_URI)
    var keepGate: CompletableDeferred<Unit>? = null

    /** Every photo [keep] was asked to save, in order. */
    val keptPhotos = mutableListOf<CapturedPhoto>()

    /** Every photo [discard] was asked to delete, in order. */
    val discardedPhotos = mutableListOf<CapturedPhoto>()

    override suspend fun bind(lifecycleOwner: LifecycleOwner): CameraError {
        bindCount++
        return bindError ?: awaitCancellation()
    }

    override suspend fun capture(): Outcome<CapturedPhoto, CameraError> {
        captureCount++
        captureGate?.await()
        return captureOutcome
    }

    override suspend fun keep(photo: CapturedPhoto): Outcome<String, CameraError> {
        keptPhotos += photo
        keepGate?.await()
        return keepOutcome
    }

    override suspend fun discard(photo: CapturedPhoto) {
        discardedPhotos += photo
    }

    companion object {
        const val CAPTURED_URI = "file:///cache/camera/capture_1.jpg"
        const val KEPT_URI = "content://media/external/images/media/1"
    }
}
