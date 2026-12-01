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

import android.Manifest
import androidx.camera.core.SurfaceRequest
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.bossmg.android.lifelog.core.camera.CameraError
import com.bossmg.android.lifelog.core.camera.CameraSession
import com.bossmg.android.lifelog.core.camera.CapturedPhoto
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.journal.api.EditorRoute
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntryDraft
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import com.bossmg.android.lifelog.feature.journal.impl.presentation.camera.CameraViewModel
import com.bossmg.android.lifelog.feature.journal.impl.presentation.editor.EditorViewModel
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

/**
 * The editor and the camera through the journal's real destinations: a photo kept in the
 * camera comes back to the editor that opened it, is attached once, and its hand-over key is
 * removed. The camera and the journal are fakes; navigation, permission and state are real.
 */
@RunWith(AndroidJUnit4::class)
class EditorCameraNavigationTest {
    // The permission the editor asks for before opening the camera; granted, it is answered at once.
    @get:Rule(order = 0)
    val cameraPermission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun photoKeptInCamera_isAttachedOnceInEditor() {
        val editorViewModel =
            EditorViewModel(entryId = null, savedStateHandle = SavedStateHandle(), repository = NoEntries(), clock = clock)
        val cameraViewModel = CameraViewModel(InstantCamera())
        lateinit var navController: NavHostController
        composeRule.setContent {
            navController = rememberNavController()
            LifeLogTheme {
                NavHost(navController = navController, startDestination = EditorRoute()) {
                    editorDestinations(
                        navController = navController,
                        onEditorFinish = {},
                        provideEditorViewModel = { editorViewModel },
                        provideCameraViewModel = { cameraViewModel },
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription(string(R.string.editor_cd_take_photo)).performClick()
        waitForContentDescription(string(R.string.camera_cd_shutter))
        composeRule.onNodeWithContentDescription(string(R.string.camera_cd_shutter)).performClick()
        composeRule.onNodeWithText(string(R.string.camera_use_photo)).performClick()
        waitForContentDescription(string(R.string.editor_cd_photo))

        composeRule
            .onAllNodesWithContentDescription(string(R.string.editor_cd_photo))
            .fetchSemanticsNodes()
            .let { assertEquals(1, it.size) }
        composeRule.runOnIdle {
            assertEquals(listOf(KEPT_URI), editorViewModel.state.value.photoUris)
            val current = checkNotNull(navController.currentBackStackEntry)
            assertTrue(current.destination.hasRoute(EditorRoute::class))
            assertFalse(current.savedStateHandle.contains(CAPTURED_PHOTO_KEY))
        }
    }

    private fun string(id: Int): String = context.getString(id)

    private fun waitForContentDescription(description: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** A camera that stays bound, captures and keeps at once, and has no viewfinder surface. */
    private class InstantCamera : CameraSession {
        override val surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)

        override suspend fun bind(lifecycleOwner: LifecycleOwner): CameraError = awaitCancellation()

        override suspend fun capture(): Outcome<CapturedPhoto, CameraError> = Outcome.Success(CapturedPhoto(CAPTURED_URI))

        override suspend fun keep(photo: CapturedPhoto): Outcome<String, CameraError> = Outcome.Success(KEPT_URI)

        override suspend fun discard(photo: CapturedPhoto) = Unit
    }

    /** An empty journal; a new entry that is never saved reads and writes nothing. */
    private class NoEntries : JournalEntryRepository {
        override fun observeEntries(): Flow<List<JournalEntry>> = flowOf(emptyList())

        override fun observeEntriesOn(date: LocalDate): Flow<List<JournalEntry>> = flowOf(emptyList())

        override fun observeEntriesIn(month: YearMonth): Flow<List<JournalEntry>> = flowOf(emptyList())

        override fun observeEntry(id: String): Flow<JournalEntry?> = flowOf(null)

        override fun observeMoodCounts(): Flow<Map<Mood, Int>> = flowOf(emptyMap())

        override fun observePhotoUris(): Flow<List<String>> = flowOf(emptyList())

        override suspend fun search(query: String): Outcome<List<JournalEntry>, DataError.Local> = Outcome.Success(emptyList())

        override suspend fun save(draft: JournalEntryDraft): Outcome<String, DataError.Local> = Outcome.Success("entry")

        override suspend fun delete(id: String): EmptyOutcome<DataError.Local> = Outcome.Success(Unit)
    }

    private companion object {
        const val CAPTURED_URI = "file:///cache/camera/capture_1.jpg"
        const val KEPT_URI = "content://media/external/images/media/1"
    }
}
