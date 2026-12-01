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
import kotlinx.coroutines.flow.StateFlow

/**
 * The back camera of one screen: a viewfinder, still capture, and the choice to keep or drop
 * what was captured.
 *
 * Each screen gets its own session, because a session holds that screen's use cases.
 */
interface CameraSession {
    /** The viewfinder's surface: `null` until the camera asks for one, and again after unbinding. */
    val surfaceRequest: StateFlow<SurfaceRequest?>

    /**
     * Binds the viewfinder and capture to [lifecycleOwner] and suspends while they stay bound;
     * cancelling the caller unbinds. Returns only when binding fails or the bound camera fails,
     * with the reason. Call it from the main thread.
     */
    suspend fun bind(lifecycleOwner: LifecycleOwner): CameraError

    /**
     * Takes a photo into a private temporary file. The photo is not in the user's pictures until
     * [keep] saves it; [discard] deletes it.
     */
    suspend fun capture(): Outcome<CapturedPhoto, CameraError>

    /**
     * Saves [photo] to the user's pictures, deletes the temporary file, and returns the URI the
     * saved photo can be read from.
     */
    suspend fun keep(photo: CapturedPhoto): Outcome<String, CameraError>

    /**
     * Deletes the temporary file of a [photo] the user did not keep. A failed delete is not
     * reported: the file sits in the app's cache, which the system clears.
     */
    suspend fun discard(photo: CapturedPhoto)
}
