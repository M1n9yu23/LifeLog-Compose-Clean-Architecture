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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.editor

import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import java.time.LocalDate

internal sealed interface EditorAction {
    /** The back button in the top bar, or the system back gesture. */
    data object OnBackClick : EditorAction

    data object OnDiscardConfirm : EditorAction

    data object OnDiscardDismiss : EditorAction

    data object OnSaveClick : EditorAction

    data object OnDeleteClick : EditorAction

    data object OnDeleteConfirm : EditorAction

    data object OnDeleteDismiss : EditorAction

    data object OnMoodClick : EditorAction

    data class OnMoodSelect(val mood: Mood) : EditorAction

    data object OnMoodSheetDismiss : EditorAction

    data object OnDateClick : EditorAction

    data class OnDialogDateClick(val date: LocalDate) : EditorAction

    data object OnDialogPreviousMonthClick : EditorAction

    data object OnDialogNextMonthClick : EditorAction

    data object OnDateConfirm : EditorAction

    data object OnDateDismiss : EditorAction

    /** The Root opens the photo picker. */
    data object OnAddPhotoClick : EditorAction

    data class OnPhotosPicked(val uris: List<String>) : EditorAction

    data class OnPhotoCaptured(val uri: String) : EditorAction

    data class OnRemovePhotoClick(val uri: String) : EditorAction

    data object OnCameraClick : EditorAction

    data object OnCameraRationaleConfirm : EditorAction

    data object OnCameraRationaleDismiss : EditorAction

    data object OnCameraSettingsPromptDismiss : EditorAction

    /** The Root opens the app settings. */
    data object OnOpenSettingsClick : EditorAction

    data object OnCameraPermissionRequestLaunched : EditorAction

    /** The answer to a request the Root made. */
    data class OnCameraPermissionResult(val state: PermissionState) : EditorAction

    /** The permission as queried when the screen resumes; it never opens the camera by itself. */
    data class OnCameraPermissionRechecked(val state: PermissionState) : EditorAction

    data object OnCameraOpened : EditorAction

    data object OnMessageShown : EditorAction
}
