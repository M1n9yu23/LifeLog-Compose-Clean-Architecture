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

import androidx.compose.runtime.Immutable
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import java.time.LocalDate

/** The editor. Title and content are not here: they are text fields the ViewModel owns. */
@Immutable
internal data class EditorState(
    /** A new entry has nothing to delete, so it shows no delete button. */
    val isNewEntry: Boolean,
    /** True while the entry being edited is read for the first time. */
    val isLoading: Boolean,
    val date: LocalDate,
    val mood: Mood,
    /** The attached photos, in the order they were added. */
    val photoUris: List<String> = emptyList(),
    /** A save or delete is running, or has succeeded and the editor is closing. */
    val isSaving: Boolean = false,
    val isMoodSheetVisible: Boolean = false,
    /** The open date dialog, or `null` while it is closed. */
    val dateDialog: EditorDateDialogUi? = null,
    val isDeleteConfirmVisible: Boolean = false,
    /** Asks whether to leave and lose the changes made since the editor opened. */
    val isDiscardConfirmVisible: Boolean = false,
    val cameraPermission: PermissionState = PermissionState.NOT_DETERMINED,
    /** The Root should ask for the camera permission, once. */
    val isCameraPermissionRequestPending: Boolean = false,
    /** The system permission dialog is up; the camera button waits for its answer. */
    val isRequestingCameraPermission: Boolean = false,
    /** Explains why the camera is needed before asking again after a refusal. */
    val isCameraRationaleVisible: Boolean = false,
    /** The permission can only be turned on in the app settings; offers to open them. */
    val isCameraSettingsPromptVisible: Boolean = false,
    /** The Root should open the camera, once. */
    val isCameraRequested: Boolean = false,
    val userMessage: UiText? = null,
    /** The editor is done; the Root closes it and shows this message on the app's snackbar. */
    val finishMessage: UiText? = null,
    /** The user is leaving without saving; the Root closes the editor. */
    val isCloseRequested: Boolean = false,
)
