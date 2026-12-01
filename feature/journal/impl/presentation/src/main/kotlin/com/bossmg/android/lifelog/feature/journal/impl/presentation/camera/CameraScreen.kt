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

import androidx.activity.compose.BackHandler
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.SurfaceRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.bossmg.android.lifelog.core.camera.CameraError
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogScaffold
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.core.presentation.permissions.Permission
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.permissions.rememberPermissionRequester
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R

/** The shutter: a large round button, the one control the viewfinder is about. */
private val ShutterSize = 72.dp

/**
 * Takes one photo. Once the user chooses to use it, the photo is saved and [onPhotoTaken]
 * receives the saved photo's URI.
 */
@Composable
internal fun CameraRoot(
    onPhotoTaken: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: CameraViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnPhotoTaken by rememberUpdatedState(onPhotoTaken)

    val cameraPermission =
        rememberPermissionRequester(Permission.CAMERA) { result ->
            viewModel.onAction(CameraAction.OnPermissionResult(result))
        }

    // The permission can be revoked while the app is away; the camera binds only while granted.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAction(CameraAction.OnPermissionRechecked(cameraPermission.currentState()))
    }

    if (state.permission == PermissionState.GRANTED) {
        // Bound for as long as this screen is composed; a retry changes the attempt and rebinds.
        LaunchedEffect(lifecycleOwner, state.bindAttempt) {
            viewModel.bindCamera(lifecycleOwner)
        }
    }

    LaunchedEffect(state.savedPhotoUri) {
        state.savedPhotoUri?.let { currentOnPhotoTaken(it) }
    }

    state.userMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message.resolve(context))
            viewModel.onAction(CameraAction.OnMessageShown)
        }
    }

    // Back from the review returns to the viewfinder, as the retake button does.
    BackHandler(enabled = state.capturedPhotoUri != null) {
        viewModel.onAction(CameraAction.OnRetakeClick)
    }

    CameraScreen(
        state = state,
        surfaceRequest = surfaceRequest,
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                CameraAction.OnBackClick -> {
                    onBack()
                }

                CameraAction.OnGrantPermissionClick -> {
                    // Forwarded first, so a synchronous answer lands after the in-flight flag.
                    viewModel.onAction(action)
                    cameraPermission.launch()
                }

                CameraAction.OnOpenSettingsClick -> {
                    viewModel.onAction(action)
                    cameraPermission.openAppSettings()
                }

                else -> {
                    viewModel.onAction(action)
                }
            }
        },
    )
}

@Composable
internal fun CameraScreen(
    state: CameraState,
    surfaceRequest: SurfaceRequest?,
    onAction: (CameraAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    LifeLogScaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            val failure = state.failure
            val capturedPhotoUri = state.capturedPhotoUri
            when {
                state.permission == null -> {
                    // Checked as the screen resumes; nothing to show for that instant.
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim))
                }

                state.permission != PermissionState.GRANTED -> {
                    PermissionRequired(
                        permission = state.permission,
                        isRequesting = state.isRequestingPermission,
                        onAction = onAction,
                    )
                }

                failure != null -> {
                    Failure(failure = failure, onRetryClick = { onAction(CameraAction.OnRetryClick) })
                }

                capturedPhotoUri != null -> {
                    Review(
                        photoUri = capturedPhotoUri,
                        isSaving = state.isSaving,
                        onRetakeClick = { onAction(CameraAction.OnRetakeClick) },
                        onUseClick = { onAction(CameraAction.OnUsePhotoClick) },
                    )
                }

                else -> {
                    Viewfinder(
                        surfaceRequest = surfaceRequest,
                        isCapturing = state.isCapturing,
                        onShutterClick = { onAction(CameraAction.OnShutterClick) },
                    )
                }
            }

            FilledTonalIconButton(
                onClick = {
                    onAction(if (capturedPhotoUri != null) CameraAction.OnRetakeClick else CameraAction.OnBackClick)
                },
                modifier = Modifier.align(Alignment.TopStart).padding(LifeLogTheme.spacing.small),
            ) {
                Icon(imageVector = LifeLogIcons.ChevronLeft, contentDescription = stringResource(R.string.camera_cd_back))
            }
        }
    }
}

@Composable
private fun Viewfinder(
    surfaceRequest: SurfaceRequest?,
    isCapturing: Boolean,
    onShutterClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim)) {
        if (surfaceRequest != null) {
            CameraXViewfinder(surfaceRequest = surfaceRequest, modifier = Modifier.fillMaxSize())
        } else {
            // The gap before the camera hands over a surface.
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        FilledIconButton(
            onClick = onShutterClick,
            enabled = !isCapturing,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LifeLogTheme.spacing.section)
                    .size(ShutterSize),
            shape = CircleShape,
        ) {
            if (isCapturing) {
                CircularProgressIndicator(modifier = Modifier.size(ShutterSize / 2))
            } else {
                Icon(imageVector = LifeLogIcons.Camera, contentDescription = stringResource(R.string.camera_cd_shutter))
            }
        }
    }
}

@Composable
private fun Review(
    photoUri: String,
    isSaving: Boolean,
    onRetakeClick: () -> Unit,
    onUseClick: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim)) {
        AsyncImage(
            model = photoUri,
            contentDescription = stringResource(R.string.camera_cd_captured_photo),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Row(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(LifeLogTheme.spacing.section),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(onClick = onRetakeClick, enabled = !isSaving) {
                Text(stringResource(R.string.camera_retake))
            }
            Button(onClick = onUseClick, enabled = !isSaving) {
                Text(stringResource(R.string.camera_use_photo))
            }
        }
    }
}

@Composable
private fun Failure(
    failure: CameraFailureUi,
    onRetryClick: () -> Unit,
) {
    CenteredMessage(text = failure.message.asString()) {
        if (failure.canRetry) {
            Button(onClick = onRetryClick) { Text(stringResource(R.string.camera_retry)) }
        }
    }
}

@Composable
private fun PermissionRequired(
    permission: PermissionState,
    isRequesting: Boolean,
    onAction: (CameraAction) -> Unit,
) {
    when (permission) {
        PermissionState.PERMANENTLY_DENIED -> {
            CenteredMessage(text = stringResource(R.string.camera_permission_settings_message)) {
                Button(onClick = { onAction(CameraAction.OnOpenSettingsClick) }) {
                    Text(stringResource(R.string.camera_open_settings))
                }
            }
        }

        PermissionState.NOT_DETERMINED,
        PermissionState.DENIED,
        PermissionState.GRANTED,
        -> {
            CenteredMessage(text = stringResource(R.string.camera_permission_message)) {
                Button(onClick = { onAction(CameraAction.OnGrantPermissionClick) }, enabled = !isRequesting) {
                    Text(stringResource(R.string.camera_permission_allow))
                }
            }
        }
    }
}

@Composable
private fun CenteredMessage(
    text: String,
    action: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(LifeLogTheme.spacing.section),
        verticalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.screenMargin, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = LifeLogIcons.Camera, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        action()
    }
}

@Composable
private fun CameraScreenPreview(
    state: CameraState,
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        CameraScreen(state = state, surfaceRequest = null, onAction = {})
    }
}

@Preview(name = "Starting the viewfinder")
@Composable
private fun CameraScreenStartingPreview() {
    CameraScreenPreview(state = CameraState(permission = PermissionState.GRANTED))
}

@Preview(name = "Capturing")
@Composable
private fun CameraScreenCapturingPreview() {
    CameraScreenPreview(state = CameraState(permission = PermissionState.GRANTED, isCapturing = true))
}

@Preview(name = "Review")
@Composable
private fun CameraScreenReviewPreview() {
    CameraScreenPreview(state = CameraState(permission = PermissionState.GRANTED, capturedPhotoUri = "file:///capture.jpg"))
}

@Preview(name = "Camera in use, retryable")
@Composable
private fun CameraScreenInUsePreview() {
    CameraScreenPreview(state = CameraState(permission = PermissionState.GRANTED, failure = CameraError.IN_USE.toCameraFailureUi()))
}

@Preview(name = "No camera, dark")
@Composable
private fun CameraScreenNoCameraDarkPreview() {
    CameraScreenPreview(
        state = CameraState(permission = PermissionState.GRANTED, failure = CameraError.NO_CAMERA.toCameraFailureUi()),
        darkTheme = true,
    )
}

@Preview(name = "Permission denied")
@Composable
private fun CameraScreenDeniedPreview() {
    CameraScreenPreview(state = CameraState(permission = PermissionState.DENIED))
}

@Preview(name = "Permission permanently denied, dark")
@Composable
private fun CameraScreenPermanentlyDeniedDarkPreview() {
    CameraScreenPreview(state = CameraState(permission = PermissionState.PERMANENTLY_DENIED), darkTheme = true)
}
