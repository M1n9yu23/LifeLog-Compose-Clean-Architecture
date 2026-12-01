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

import androidx.camera.core.SurfaceRequest
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bossmg.android.lifelog.core.camera.CameraSession
import com.bossmg.android.lifelog.core.camera.CapturedPhoto
import com.bossmg.android.lifelog.core.domain.onFailure
import com.bossmg.android.lifelog.core.domain.onSuccess
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.permissions.mergeRechecked
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Shows the viewfinder, takes a photo, and saves it once the user chooses to use it. */
@HiltViewModel
internal class CameraViewModel @Inject constructor(
    private val camera: CameraSession,
) : ViewModel() {
    private val _state = MutableStateFlow(CameraState())

    // Nothing upstream to stop while the screen is away: every field is written here.
    val state: StateFlow<CameraState> = _state.asStateFlow()

    /** The viewfinder's surface. A platform object, so it stays out of the immutable state. */
    val surfaceRequest: StateFlow<SurfaceRequest?> = camera.surfaceRequest

    /**
     * Keeps the camera bound to [lifecycleOwner] while the caller runs; the Root calls it from an
     * effect, so leaving the screen unbinds. Returns once binding fails, with the failure shown.
     */
    suspend fun bindCamera(lifecycleOwner: LifecycleOwner) {
        val error = camera.bind(lifecycleOwner)
        _state.update { it.copy(failure = error.toCameraFailureUi()) }
    }

    fun onAction(action: CameraAction) {
        when (action) {
            CameraAction.OnShutterClick -> {
                capture()
            }

            CameraAction.OnRetakeClick -> {
                retake()
            }

            CameraAction.OnUsePhotoClick -> {
                keep()
            }

            CameraAction.OnRetryClick -> {
                _state.update { it.copy(failure = null, bindAttempt = it.bindAttempt + 1) }
            }

            CameraAction.OnGrantPermissionClick -> {
                _state.update { it.copy(isRequestingPermission = true) }
            }

            is CameraAction.OnPermissionResult -> {
                _state.update { it.copy(permission = action.state, isRequestingPermission = false) }
            }

            is CameraAction.OnPermissionRechecked -> {
                _state.update {
                    it.copy(
                        permission = it.permission?.mergeRechecked(action.state) ?: action.state,
                        isRequestingPermission = false,
                    )
                }
            }

            CameraAction.OnMessageShown -> {
                _state.update { it.copy(userMessage = null) }
            }

            CameraAction.OnBackClick,
            CameraAction.OnOpenSettingsClick,
            -> {
                // Handled by the Root.
            }
        }
    }

    private fun capture() {
        val current = _state.value
        val canCapture =
            current.permission == PermissionState.GRANTED &&
                current.failure == null &&
                current.capturedPhotoUri == null &&
                !current.isCapturing
        if (!canCapture) return
        _state.update { it.copy(isCapturing = true) }
        viewModelScope.launch {
            camera
                .capture()
                .onSuccess { photo -> _state.update { it.copy(isCapturing = false, capturedPhotoUri = photo.uri) } }
                .onFailure { error -> _state.update { it.copy(isCapturing = false, userMessage = error.toUiText()) } }
        }
    }

    private fun retake() {
        val current = _state.value
        val uri = current.capturedPhotoUri ?: return
        if (current.isSaving) return
        _state.update { it.copy(capturedPhotoUri = null) }
        viewModelScope.launch { camera.discard(CapturedPhoto(uri)) }
    }

    private fun keep() {
        val current = _state.value
        val uri = current.capturedPhotoUri ?: return
        if (current.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            camera
                .keep(CapturedPhoto(uri))
                // Still saving from here on: the camera is closing with the photo.
                .onSuccess { savedUri -> _state.update { it.copy(savedPhotoUri = savedUri) } }
                .onFailure { error -> _state.update { it.copy(isSaving = false, userMessage = error.toUiText()) } }
        }
    }
}
