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

import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState

internal sealed interface CameraAction {
    data object OnBackClick : CameraAction

    data object OnShutterClick : CameraAction

    data object OnRetakeClick : CameraAction

    data object OnUsePhotoClick : CameraAction

    data object OnRetryClick : CameraAction

    /** The Root asks for the permission after forwarding this. */
    data object OnGrantPermissionClick : CameraAction

    /** The Root opens the app settings. */
    data object OnOpenSettingsClick : CameraAction

    data class OnPermissionResult(val state: PermissionState) : CameraAction

    data class OnPermissionRechecked(val state: PermissionState) : CameraAction

    data object OnMessageShown : CameraAction
}
