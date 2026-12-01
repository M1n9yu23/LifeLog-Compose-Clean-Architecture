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

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.OrientationEventListener
import androidx.annotation.RequiresApi
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.takePicture
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.net.toUri
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import com.bossmg.android.lifelog.core.domain.IoDispatcher
import com.bossmg.android.lifelog.core.domain.Outcome
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.time.Clock
import javax.inject.Inject

/**
 * [CameraSession] on CameraX. Kept photos go to the shared `Pictures/LifeLog` collection on
 * API 29+, which needs no permission there; below that they go to the app's own pictures
 * directory, which needs none either, so the app never asks for storage access.
 */
internal class CameraXSession @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
    private val clock: Clock,
) : CameraSession {
    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    override val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val preview = Preview.Builder().build()
    private val imageCapture =
        ImageCapture
            .Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()

    /** Captures wait here until they are kept or discarded. */
    private val captureDir: File get() = File(context.cacheDir, CAPTURE_DIRECTORY)

    override suspend fun bind(lifecycleOwner: LifecycleOwner): CameraError {
        val provider =
            try {
                ProcessCameraProvider.awaitInstance(context)
            } catch (e: InitializationException) {
                Timber.w(e, "The camera provider could not be initialized")
                return CameraError.UNAVAILABLE
            }
        val hasBackCamera =
            try {
                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            } catch (e: CameraInfoUnavailableException) {
                false
            }
        if (!hasBackCamera) return CameraError.NO_CAMERA

        preview.setSurfaceProvider { request -> _surfaceRequest.value = request }
        val camera =
            try {
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            } catch (e: IllegalArgumentException) {
                // This device cannot run the viewfinder and capture together.
                Timber.w(e, "The camera use cases could not be bound")
                preview.setSurfaceProvider(null)
                return CameraError.UNSUPPORTED_CONFIGURATION
            }

        // The capture rotation does not follow the device by itself, even when the screen is
        // locked to portrait, so it is set from the sensor while the camera is bound.
        val orientationListener =
            object : OrientationEventListener(context) {
                override fun onOrientationChanged(orientation: Int) {
                    surfaceRotationFor(orientation)?.let { imageCapture.targetRotation = it }
                }
            }
        orientationListener.enable()
        try {
            return camera.cameraInfo.failures(lifecycleOwner).first()
        } finally {
            orientationListener.disable()
            // Only this session's use cases: another screen may already have bound its own.
            provider.unbind(preview, imageCapture)
            preview.setSurfaceProvider(null)
            _surfaceRequest.value = null
        }
    }

    override suspend fun capture(): Outcome<CapturedPhoto, CameraError> {
        val file =
            try {
                withContext(io) {
                    captureDir.mkdirs()
                    File.createTempFile(CAPTURE_PREFIX, PHOTO_SUFFIX, captureDir)
                }
            } catch (e: IOException) {
                Timber.w("The capture file could not be created: %s", e::class.simpleName)
                return Outcome.Failure(CameraError.SAVE_FAILED)
            }

        var captured = false
        try {
            imageCapture.takePicture(ImageCapture.OutputFileOptions.Builder(file).build())
            captured = true
            return Outcome.Success(CapturedPhoto(file.toUri().toString()))
        } catch (e: ImageCaptureException) {
            Timber.w("Capture failed with error %d", e.imageCaptureError)
            return Outcome.Failure(cameraErrorForCaptureError(e.imageCaptureError))
        } finally {
            if (!captured) withContext(NonCancellable + io) { file.delete() }
        }
    }

    override suspend fun keep(photo: CapturedPhoto): Outcome<String, CameraError> {
        val displayName = photoDisplayName(clock.instant(), clock.zone)
        return withContext(io) {
            val source = photo.captureFile() ?: return@withContext Outcome.Failure(CameraError.SAVE_FAILED)
            try {
                val savedUri =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        saveToSharedPictures(source, displayName)
                    } else {
                        saveToAppPictures(source, displayName)
                    }
                source.delete()
                Outcome.Success(savedUri)
            } catch (e: IOException) {
                Timber.w("A captured photo could not be saved: %s", e::class.simpleName)
                Outcome.Failure(CameraError.SAVE_FAILED)
            } catch (e: SecurityException) {
                Timber.w("A captured photo could not be saved: %s", e::class.simpleName)
                Outcome.Failure(CameraError.SAVE_FAILED)
            }
        }
    }

    override suspend fun discard(photo: CapturedPhoto) {
        withContext(io) { photo.captureFile()?.delete() }
    }

    /** Inserts a copy of [source] into `Pictures/LifeLog`, hidden from other apps until complete. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToSharedPictures(
        source: File,
        displayName: String,
    ): String {
        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, PHOTO_MIME_TYPE)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: throw IOException("The media store refused the photo")
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("The media store gave no output")
            output.use { out -> source.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: IOException) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri.toString()
    }

    /** Copies [source] into the app's own pictures directory, which needs no permission. */
    private fun saveToAppPictures(
        source: File,
        displayName: String,
    ): String {
        val pictures =
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: throw IOException("The app's pictures directory is not available")
        val target = File(pictures, displayName)
        try {
            source.copyTo(target, overwrite = false)
        } catch (e: IOException) {
            target.delete()
            throw e
        }
        return target.toUri().toString()
    }

    /** The temporary file behind [this], or `null` when the URI is not one this session wrote. */
    private fun CapturedPhoto.captureFile(): File? {
        val path = uri.toUri().takeIf { it.scheme == "file" }?.path ?: return null
        val file = File(path)
        return file.takeIf { it.parentFile?.canonicalPath == captureDir.canonicalPath }
    }

    /**
     * The failures the bound camera reports while [lifecycleOwner] is started. Collected on the
     * main thread, like the binding itself.
     */
    private fun CameraInfo.failures(lifecycleOwner: LifecycleOwner): Flow<CameraError> =
        callbackFlow {
            val observer =
                Observer<CameraState> { state ->
                    state.error?.let { cameraErrorForStateError(it.code) }?.let { trySend(it) }
                }
            cameraState.observe(lifecycleOwner, observer)
            awaitClose { cameraState.removeObserver(observer) }
        }

    private companion object {
        const val CAPTURE_DIRECTORY = "camera"
        const val CAPTURE_PREFIX = "capture_"
        const val PHOTO_SUFFIX = ".jpg"
        const val PHOTO_MIME_TYPE = "image/jpeg"
        const val ALBUM_NAME = "LifeLog"
    }
}
