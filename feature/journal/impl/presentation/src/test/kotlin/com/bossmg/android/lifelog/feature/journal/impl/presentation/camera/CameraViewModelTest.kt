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

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isSameInstanceAs
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.camera.CameraError
import com.bossmg.android.lifelog.core.camera.CapturedPhoto
import com.bossmg.android.lifelog.core.camera.FakeCameraSession
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CameraViewModelTest {
    private val camera = FakeCameraSession()

    // The fake never touches the owner; binding only passes it along.
    private val lifecycleOwner =
        object : LifecycleOwner {
            override val lifecycle: Lifecycle get() = error("Not used by the fake camera")
        }

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    // Permission

    @Test
    fun state_initially_permissionUnknown() {
        assertThat(CameraViewModel(camera).state.value.permission).isNull()
    }

    @Test
    fun permissionRechecked_firstCheck_takesTheQueriedState() {
        val viewModel = CameraViewModel(camera)

        viewModel.onAction(CameraAction.OnPermissionRechecked(PermissionState.NOT_DETERMINED))

        assertThat(viewModel.state.value.permission).isEqualTo(PermissionState.NOT_DETERMINED)
    }

    @Test
    fun permissionRechecked_afterPermanentDenial_keepsPermanentlyDenied() {
        val viewModel = CameraViewModel(camera)
        viewModel.onAction(CameraAction.OnPermissionResult(PermissionState.PERMANENTLY_DENIED))

        viewModel.onAction(CameraAction.OnPermissionRechecked(PermissionState.NOT_DETERMINED))

        assertThat(viewModel.state.value.permission).isEqualTo(PermissionState.PERMANENTLY_DENIED)
    }

    @Test
    fun permissionRechecked_revoked_takesTheQueriedState() {
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnPermissionRechecked(PermissionState.DENIED))

        assertThat(viewModel.state.value.permission).isEqualTo(PermissionState.DENIED)
    }

    @Test
    fun grantPermissionClick_marksRequestInFlight() {
        val viewModel = CameraViewModel(camera)
        viewModel.onAction(CameraAction.OnPermissionRechecked(PermissionState.DENIED))

        viewModel.onAction(CameraAction.OnGrantPermissionClick)

        assertThat(viewModel.state.value.isRequestingPermission).isTrue()
    }

    @Test
    fun permissionResult_granted_clearsInFlightAndGrants() {
        val viewModel = CameraViewModel(camera)
        viewModel.onAction(CameraAction.OnGrantPermissionClick)

        viewModel.onAction(CameraAction.OnPermissionResult(PermissionState.GRANTED))

        assertThat(viewModel.state.value.permission).isEqualTo(PermissionState.GRANTED)
        assertThat(viewModel.state.value.isRequestingPermission).isFalse()
    }

    @Test
    fun permissionRechecked_answerLost_clearsInFlight() {
        val viewModel = CameraViewModel(camera)
        viewModel.onAction(CameraAction.OnGrantPermissionClick)

        viewModel.onAction(CameraAction.OnPermissionRechecked(PermissionState.DENIED))

        assertThat(viewModel.state.value.isRequestingPermission).isFalse()
    }

    // Binding

    @Test
    fun surfaceRequest_isTheSessions() {
        assertThat(CameraViewModel(camera).surfaceRequest).isSameInstanceAs(camera.surfaceRequest)
    }

    @Test
    fun bindCamera_whileBound_showsNoFailure() =
        runTest {
            val viewModel = grantedViewModel()

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.bindCamera(lifecycleOwner) }

            assertThat(camera.bindCount).isEqualTo(1)
            assertThat(viewModel.state.value.failure).isNull()
        }

    @Test
    fun bindCamera_noCamera_showsFailureWithoutRetry() =
        runTest {
            camera.bindError = CameraError.NO_CAMERA
            val viewModel = grantedViewModel()

            viewModel.bindCamera(lifecycleOwner)

            assertThat(viewModel.state.value.failure).isEqualTo(CameraError.NO_CAMERA.toCameraFailureUi())
            assertThat(viewModel.state.value.failure?.canRetry).isEqualTo(false)
        }

    @Test
    fun bindCamera_disabledByPolicy_showsFailureWithoutRetry() =
        runTest {
            camera.bindError = CameraError.DISABLED
            val viewModel = grantedViewModel()

            viewModel.bindCamera(lifecycleOwner)

            assertThat(viewModel.state.value.failure?.canRetry).isEqualTo(false)
        }

    @Test
    fun bindCamera_recoverableFailures_offerRetry() =
        runTest {
            listOf(CameraError.IN_USE, CameraError.UNAVAILABLE, CameraError.UNSUPPORTED_CONFIGURATION).forEach { error ->
                camera.bindError = error
                val viewModel = grantedViewModel()

                viewModel.bindCamera(lifecycleOwner)

                assertThat(viewModel.state.value.failure).isEqualTo(CameraFailureUi(error.toUiText(), canRetry = true))
            }
        }

    @Test
    fun retryClick_afterFailure_clearsItAndRebinds() =
        runTest {
            camera.bindError = CameraError.IN_USE
            val viewModel = grantedViewModel()
            viewModel.bindCamera(lifecycleOwner)

            viewModel.onAction(CameraAction.OnRetryClick)

            assertThat(viewModel.state.value.failure).isNull()
            assertThat(viewModel.state.value.bindAttempt).isEqualTo(1)
        }

    // Capturing

    @Test
    fun shutterClick_captured_showsPhotoForReview() {
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnShutterClick)

        assertThat(viewModel.state.value.capturedPhotoUri).isEqualTo(FakeCameraSession.CAPTURED_URI)
        assertThat(viewModel.state.value.isCapturing).isFalse()
    }

    @Test
    fun shutterClick_captureInFlight_showsCapturing() {
        camera.captureGate = CompletableDeferred()
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnShutterClick)

        assertThat(viewModel.state.value.isCapturing).isTrue()
        assertThat(viewModel.state.value.capturedPhotoUri).isNull()
    }

    @Test
    fun shutterClick_pressedAgainWhileCapturing_capturesOnce() {
        val gate = CompletableDeferred<Unit>()
        camera.captureGate = gate
        val viewModel = grantedViewModel()
        viewModel.onAction(CameraAction.OnShutterClick)

        viewModel.onAction(CameraAction.OnShutterClick)
        gate.complete(Unit)

        assertThat(camera.captureCount).isEqualTo(1)
        assertThat(viewModel.state.value.capturedPhotoUri).isEqualTo(FakeCameraSession.CAPTURED_URI)
    }

    @Test
    fun shutterClick_captureFails_returnsToViewfinderWithMessage() {
        camera.captureOutcome = Outcome.Failure(CameraError.CAPTURE_FAILED)
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnShutterClick)

        assertThat(viewModel.state.value.isCapturing).isFalse()
        assertThat(viewModel.state.value.capturedPhotoUri).isNull()
        assertThat(viewModel.state.value.userMessage).isEqualTo(CameraError.CAPTURE_FAILED.toUiText())
    }

    @Test
    fun shutterClick_fileNotWritten_showsSaveMessage() {
        camera.captureOutcome = Outcome.Failure(CameraError.SAVE_FAILED)
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnShutterClick)

        assertThat(viewModel.state.value.userMessage).isEqualTo(CameraError.SAVE_FAILED.toUiText())
    }

    @Test
    fun shutterClick_whileReviewing_isIgnored() {
        val viewModel = grantedViewModel()
        viewModel.onAction(CameraAction.OnShutterClick)

        viewModel.onAction(CameraAction.OnShutterClick)

        assertThat(camera.captureCount).isEqualTo(1)
    }

    @Test
    fun shutterClick_permissionNotGranted_isIgnored() {
        val viewModel = CameraViewModel(camera)
        viewModel.onAction(CameraAction.OnPermissionRechecked(PermissionState.DENIED))

        viewModel.onAction(CameraAction.OnShutterClick)

        assertThat(camera.captureCount).isEqualTo(0)
    }

    @Test
    fun shutterClick_afterBindFailure_isIgnored() =
        runTest {
            camera.bindError = CameraError.IN_USE
            val viewModel = grantedViewModel()
            viewModel.bindCamera(lifecycleOwner)

            viewModel.onAction(CameraAction.OnShutterClick)

            assertThat(camera.captureCount).isEqualTo(0)
        }

    @Test
    fun messageShown_afterFailure_clearsMessage() {
        camera.captureOutcome = Outcome.Failure(CameraError.CAPTURE_FAILED)
        val viewModel = grantedViewModel()
        viewModel.onAction(CameraAction.OnShutterClick)

        viewModel.onAction(CameraAction.OnMessageShown)

        assertThat(viewModel.state.value.userMessage).isNull()
    }

    // Reviewing

    @Test
    fun retakeClick_discardsPhotoAndReturnsToViewfinder() {
        val viewModel = reviewingViewModel()

        viewModel.onAction(CameraAction.OnRetakeClick)

        assertThat(viewModel.state.value.capturedPhotoUri).isNull()
        assertThat(camera.discardedPhotos).containsExactly(CapturedPhoto(FakeCameraSession.CAPTURED_URI))
    }

    @Test
    fun retakeClick_nothingCaptured_discardsNothing() {
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnRetakeClick)

        assertThat(camera.discardedPhotos).isEmpty()
    }

    @Test
    fun usePhotoClick_saved_deliversTheSavedUri() {
        val viewModel = reviewingViewModel()

        viewModel.onAction(CameraAction.OnUsePhotoClick)

        assertThat(camera.keptPhotos).containsExactly(CapturedPhoto(FakeCameraSession.CAPTURED_URI))
        assertThat(viewModel.state.value.savedPhotoUri).isEqualTo(FakeCameraSession.KEPT_URI)
        assertThat(viewModel.state.value.isSaving).isTrue()
    }

    @Test
    fun usePhotoClick_pressedTwice_savesOnce() {
        val gate = CompletableDeferred<Unit>()
        camera.keepGate = gate
        val viewModel = reviewingViewModel()
        viewModel.onAction(CameraAction.OnUsePhotoClick)

        viewModel.onAction(CameraAction.OnUsePhotoClick)
        gate.complete(Unit)

        assertThat(camera.keptPhotos.size).isEqualTo(1)
    }

    @Test
    fun retakeClick_whileSaving_isIgnored() {
        camera.keepGate = CompletableDeferred()
        val viewModel = reviewingViewModel()
        viewModel.onAction(CameraAction.OnUsePhotoClick)

        viewModel.onAction(CameraAction.OnRetakeClick)

        assertThat(viewModel.state.value.capturedPhotoUri).isEqualTo(FakeCameraSession.CAPTURED_URI)
        assertThat(camera.discardedPhotos).isEmpty()
    }

    @Test
    fun usePhotoClick_saveFails_staysInReviewWithMessage() {
        camera.keepOutcome = Outcome.Failure(CameraError.SAVE_FAILED)
        val viewModel = reviewingViewModel()

        viewModel.onAction(CameraAction.OnUsePhotoClick)

        assertThat(viewModel.state.value.isSaving).isFalse()
        assertThat(viewModel.state.value.savedPhotoUri).isNull()
        assertThat(viewModel.state.value.capturedPhotoUri).isEqualTo(FakeCameraSession.CAPTURED_URI)
        assertThat(viewModel.state.value.userMessage).isEqualTo(CameraError.SAVE_FAILED.toUiText())
    }

    @Test
    fun usePhotoClick_nothingCaptured_savesNothing() {
        val viewModel = grantedViewModel()

        viewModel.onAction(CameraAction.OnUsePhotoClick)

        assertThat(camera.keptPhotos).isEmpty()
        assertThat(viewModel.state.value.isSaving).isFalse()
    }

    private fun grantedViewModel(): CameraViewModel =
        CameraViewModel(camera).apply {
            onAction(CameraAction.OnPermissionRechecked(PermissionState.GRANTED))
        }

    private fun reviewingViewModel(): CameraViewModel =
        grantedViewModel().apply {
            onAction(CameraAction.OnShutterClick)
        }
}
