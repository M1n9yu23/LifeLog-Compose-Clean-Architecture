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
package com.bossmg.android.lifelog.feature.journal.impl.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.feature.journal.api.CalendarRoute
import com.bossmg.android.lifelog.feature.journal.api.EditorRoute
import com.bossmg.android.lifelog.feature.journal.api.GalleryRoute
import com.bossmg.android.lifelog.feature.journal.api.HomeRoute
import com.bossmg.android.lifelog.feature.journal.api.MoodRoute
import com.bossmg.android.lifelog.feature.journal.impl.presentation.calendar.CalendarRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.camera.CameraRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.camera.CameraRoute
import com.bossmg.android.lifelog.feature.journal.impl.presentation.camera.CameraViewModel
import com.bossmg.android.lifelog.feature.journal.impl.presentation.editor.EditorRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.editor.EditorViewModel
import com.bossmg.android.lifelog.feature.journal.impl.presentation.editor.editorViewModel
import com.bossmg.android.lifelog.feature.journal.impl.presentation.gallery.GalleryRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.home.HomeRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.mood.MoodRoot

/**
 * The key under which the camera leaves the saved photo's URI in the editor's back stack
 * entry. The editor attaches it and removes the key, so the photo is attached once.
 */
internal const val CAPTURED_PHOTO_KEY = "journal.captured_photo_uri"

/**
 * Registers the journal's destinations.
 *
 * @param navController moves between the editor and its camera, and closes them.
 * @param snackbarHostState the app's host. The journal's top-level screens share the app's
 *   scaffold, so their messages are shown there, above its bottom bar.
 * @param onShowMessage shows a message on the app's snackbar after the screen that raised it
 *   has closed, such as the editor's "entry saved".
 * @param onEntryClick opens the entry with the given id.
 * @param onSettingsClick opens the settings; while it is `null` the home screen shows no
 *   settings button.
 */
fun NavGraphBuilder.journalGraph(
    navController: NavController,
    snackbarHostState: SnackbarHostState,
    onShowMessage: (UiText) -> Unit,
    onEntryClick: (entryId: String) -> Unit,
    onSettingsClick: (() -> Unit)? = null,
) {
    composable<HomeRoute> {
        HomeRoot(
            onEntryClick = onEntryClick,
            onSettingsClick = onSettingsClick,
            snackbarHostState = snackbarHostState,
        )
    }
    composable<CalendarRoute> {
        CalendarRoot(onEntryClick = onEntryClick)
    }
    composable<MoodRoute> {
        MoodRoot(onEntryClick = onEntryClick, snackbarHostState = snackbarHostState)
    }
    composable<GalleryRoute> {
        GalleryRoot(snackbarHostState = snackbarHostState)
    }
    editorDestinations(navController = navController, onEditorFinish = onShowMessage)
}

/**
 * The editor and the camera it opens. The camera hands its photo back through the editor's
 * back stack entry ([CAPTURED_PHOTO_KEY]); a ViewModel's own `SavedStateHandle` is a different
 * instance, so the key is read here and passed to the editor.
 *
 * The ViewModel providers exist for tests, which build the ViewModels over fakes.
 */
internal fun NavGraphBuilder.editorDestinations(
    navController: NavController,
    onEditorFinish: (UiText) -> Unit,
    provideEditorViewModel: @Composable (entryId: String?) -> EditorViewModel = { entryId -> editorViewModel(entryId) },
    provideCameraViewModel: @Composable () -> CameraViewModel = { hiltViewModel<CameraViewModel>() },
) {
    composable<EditorRoute> { entry ->
        val entryId = entry.toRoute<EditorRoute>().entryId
        val capturedPhotoUri by remember(entry) {
            entry.savedStateHandle.getStateFlow<String?>(CAPTURED_PHOTO_KEY, null)
        }.collectAsStateWithLifecycle()

        EditorRoot(
            entryId = entryId,
            capturedPhotoUri = capturedPhotoUri,
            onCapturedPhotoConsumed = { entry.savedStateHandle.remove<String>(CAPTURED_PHOTO_KEY) },
            onOpenCamera = { navController.navigate(CameraRoute) { launchSingleTop = true } },
            onFinish = { message ->
                navController.popIfCurrent(entry)
                onEditorFinish(message)
            },
            onBack = { navController.popIfCurrent(entry) },
            viewModel = provideEditorViewModel(entryId),
        )
    }
    composable<CameraRoute> { entry ->
        CameraRoot(
            onPhotoTaken = { uri ->
                if (navController.currentBackStackEntry?.id == entry.id) {
                    navController.previousBackStackEntry?.savedStateHandle?.set(CAPTURED_PHOTO_KEY, uri)
                    navController.popBackStack()
                }
            },
            onBack = { navController.popIfCurrent(entry) },
            viewModel = provideCameraViewModel(),
        )
    }
}

/** Pops [entry] only while it is on top, so a second tap or a late callback cannot pop the screen below. */
private fun NavController.popIfCurrent(entry: NavBackStackEntry) {
    if (currentBackStackEntry?.id == entry.id) popBackStack()
}
