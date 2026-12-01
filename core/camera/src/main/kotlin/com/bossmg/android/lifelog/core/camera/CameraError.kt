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

import com.bossmg.android.lifelog.core.domain.RootError

/** Why the camera could not show, take or save a photo. */
enum class CameraError : RootError {
    /** The device has no back camera. Retrying cannot help. */
    NO_CAMERA,

    /** The camera could not be started, or it failed or disappeared while in use. */
    UNAVAILABLE,

    /** Another app holds the camera. Retrying after it lets go can work. */
    IN_USE,

    /** A device policy turned the camera off. Retrying cannot help. */
    DISABLED,

    /** The device cannot run the viewfinder and capture together in this configuration. */
    UNSUPPORTED_CONFIGURATION,

    /** The shot itself failed; another try may work. */
    CAPTURE_FAILED,

    /** The photo could not be written, usually for lack of storage; another shot will not help. */
    SAVE_FAILED,
}
