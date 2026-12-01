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

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.FakeJournalEntryRepository
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    private val repository = FakeJournalEntryRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-29T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 11, 29)
    private val storedEntry =
        JournalEntry(
            id = "a",
            date = LocalDate.of(2026, 11, 3),
            title = "Evening walk",
            content = "Along the river",
            mood = Mood.HAPPY,
            photoUris = listOf("p1", "p2"),
        )

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    // Opening

    @Test
    fun state_newEntry_startsEmptyOnToday() {
        val state = newEntryViewModel().state.value

        assertThat(state.isNewEntry).isTrue()
        assertThat(state.isLoading).isFalse()
        assertThat(state.date).isEqualTo(today)
        assertThat(state.mood).isEqualTo(Mood.MEMO)
        assertThat(state.photoUris).isEmpty()
    }

    @Test
    fun state_editBeforeInitialize_isLoading() {
        val state = editViewModel().state.value

        assertThat(state.isNewEntry).isFalse()
        assertThat(state.isLoading).isTrue()
    }

    @Test
    fun initialize_storedEntry_fillsTheDraft() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()

        viewModel.initialize()

        val state = viewModel.state.value
        assertThat(state.isLoading).isFalse()
        assertThat(viewModel.title.text.toString()).isEqualTo("Evening walk")
        assertThat(viewModel.content.text.toString()).isEqualTo("Along the river")
        assertThat(state.date).isEqualTo(storedEntry.date)
        assertThat(state.mood).isEqualTo(Mood.HAPPY)
        assertThat(state.photoUris).containsExactly("p1", "p2")
        assertThat(state.finishMessage).isNull()
    }

    @Test
    fun initialize_entryMissing_finishesWithNotFound() {
        val viewModel = editViewModel()

        viewModel.initialize()

        assertThat(viewModel.state.value.finishMessage).isEqualTo(DataError.Local.NOT_FOUND.toUiText())
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    @Test
    fun initialize_storageFails_finishesWithError() {
        repository.entries.value = listOf(storedEntry)
        repository.failObserve = true
        val viewModel = editViewModel()

        viewModel.initialize()

        assertThat(viewModel.state.value.finishMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
    }

    @Test
    fun initialize_calledAgain_keepsTheEdits() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.title.setTextAndPlaceCursorAtEnd("Edited")
        viewModel.onAction(EditorAction.OnMoodSelect(Mood.SAD))

        viewModel.initialize()

        assertThat(viewModel.title.text.toString()).isEqualTo("Edited")
        assertThat(viewModel.state.value.mood).isEqualTo(Mood.SAD)
    }

    @Test
    fun initialize_newEntry_readsNothing() {
        val viewModel = newEntryViewModel()

        viewModel.initialize()

        assertThat(viewModel.state.value.finishMessage).isNull()
        assertThat(viewModel.state.value.isLoading).isFalse()
    }

    // Restoring after process death

    @Test
    fun restore_editedDraft_winsOverStoredEntry() {
        repository.entries.value = listOf(storedEntry)
        val handle = SavedStateHandle()
        val before = editViewModel(handle)
        before.initialize()
        before.onAction(EditorAction.OnMoodSelect(Mood.SAD))
        before.onAction(EditorAction.OnRemovePhotoClick("p1"))
        repository.entries.value = listOf(storedEntry.copy(mood = Mood.JOY, photoUris = listOf("other")))

        val restored = editViewModel(handle)
        restored.initialize()

        assertThat(restored.state.value.isLoading).isFalse()
        assertThat(restored.state.value.mood).isEqualTo(Mood.SAD)
        assertThat(restored.state.value.photoUris).containsExactly("p2")
        assertThat(restored.state.value.date).isEqualTo(storedEntry.date)
    }

    @Test
    fun restore_newEntryDraft_keepsMoodDateAndPhotos() {
        val handle = SavedStateHandle()
        val before = newEntryViewModel(handle)
        before.onAction(EditorAction.OnMoodSelect(Mood.EXCITED))
        before.onAction(EditorAction.OnPhotosPicked(listOf("p1")))
        before.onAction(EditorAction.OnDateClick)
        before.onAction(EditorAction.OnDialogDateClick(LocalDate.of(2026, 11, 1)))
        before.onAction(EditorAction.OnDateConfirm)

        val restored = newEntryViewModel(handle).state.value

        assertThat(restored.mood).isEqualTo(Mood.EXCITED)
        assertThat(restored.photoUris).containsExactly("p1")
        assertThat(restored.date).isEqualTo(LocalDate.of(2026, 11, 1))
    }

    // Saving

    @Test
    fun save_newEntry_storesDraftAndFinishesWithAdded() {
        val viewModel = newEntryViewModel()
        viewModel.title.setTextAndPlaceCursorAtEnd("Morning coffee")
        viewModel.content.setTextAndPlaceCursorAtEnd("Quiet")
        viewModel.onAction(EditorAction.OnMoodSelect(Mood.JOY))
        viewModel.onAction(EditorAction.OnPhotoCaptured("p1"))

        viewModel.onAction(EditorAction.OnSaveClick)

        val saved = repository.entries.value.single()
        assertThat(saved.title).isEqualTo("Morning coffee")
        assertThat(saved.content).isEqualTo("Quiet")
        assertThat(saved.mood).isEqualTo(Mood.JOY)
        assertThat(saved.date).isEqualTo(today)
        assertThat(saved.photoUris).containsExactly("p1")
        assertThat(viewModel.state.value.finishMessage).isEqualTo(UiText.StringResource(R.string.editor_message_added))
        assertThat(viewModel.state.value.isSaving).isTrue()
    }

    @Test
    fun save_existingEntry_overwritesItAndFinishesWithEdited() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.title.setTextAndPlaceCursorAtEnd("Night walk")

        viewModel.onAction(EditorAction.OnSaveClick)

        assertThat(repository.entries.value.single()).isEqualTo(storedEntry.copy(title = "Night walk"))
        assertThat(viewModel.state.value.finishMessage).isEqualTo(UiText.StringResource(R.string.editor_message_edited))
    }

    @Test
    fun save_tappedTwice_storesOnce() {
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnSaveClick)
        viewModel.onAction(EditorAction.OnSaveClick)

        assertThat(repository.entries.value.size).isEqualTo(1)
    }

    @Test
    fun save_whileLoading_isIgnored() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()

        viewModel.onAction(EditorAction.OnSaveClick)

        assertThat(repository.entries.value.single()).isEqualTo(storedEntry)
        assertThat(viewModel.state.value.isSaving).isFalse()
    }

    @Test
    fun save_storageFails_staysOpenWithMessage() {
        repository.saveError = DataError.Local.DISK_FULL
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnSaveClick)

        assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Local.DISK_FULL.toUiText())
        assertThat(viewModel.state.value.isSaving).isFalse()
        assertThat(viewModel.state.value.finishMessage).isNull()
    }

    @Test
    fun messageShown_afterFailure_clearsMessage() {
        repository.saveError = DataError.Local.UNKNOWN
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnSaveClick)

        viewModel.onAction(EditorAction.OnMessageShown)

        assertThat(viewModel.state.value.userMessage).isNull()
    }

    // Deleting

    @Test
    fun deleteClick_existingEntry_asksForConfirmation() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()

        viewModel.onAction(EditorAction.OnDeleteClick)

        assertThat(viewModel.state.value.isDeleteConfirmVisible).isTrue()
        assertThat(repository.entries.value).containsExactly(storedEntry)
    }

    @Test
    fun deleteClick_newEntry_doesNothing() {
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnDeleteClick)

        assertThat(viewModel.state.value.isDeleteConfirmVisible).isFalse()
    }

    @Test
    fun deleteConfirm_existingEntry_deletesAndFinishesWithDeleted() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.onAction(EditorAction.OnDeleteClick)

        viewModel.onAction(EditorAction.OnDeleteConfirm)

        assertThat(repository.entries.value).isEmpty()
        assertThat(viewModel.state.value.isDeleteConfirmVisible).isFalse()
        assertThat(viewModel.state.value.finishMessage).isEqualTo(UiText.StringResource(R.string.editor_message_deleted))
    }

    @Test
    fun deleteConfirm_storageFails_staysOpenWithMessage() {
        repository.entries.value = listOf(storedEntry)
        repository.deleteError = DataError.Local.UNKNOWN
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.onAction(EditorAction.OnDeleteClick)

        viewModel.onAction(EditorAction.OnDeleteConfirm)

        assertThat(viewModel.state.value.userMessage).isEqualTo(DataError.Local.UNKNOWN.toUiText())
        assertThat(viewModel.state.value.isSaving).isFalse()
        assertThat(viewModel.state.value.finishMessage).isNull()
    }

    @Test
    fun deleteDismiss_keepsTheEntry() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.onAction(EditorAction.OnDeleteClick)

        viewModel.onAction(EditorAction.OnDeleteDismiss)

        assertThat(viewModel.state.value.isDeleteConfirmVisible).isFalse()
        assertThat(repository.entries.value).containsExactly(storedEntry)
    }

    // Mood and date

    @Test
    fun moodClick_opensSheet() {
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnMoodClick)

        assertThat(viewModel.state.value.isMoodSheetVisible).isTrue()
    }

    @Test
    fun moodSelect_setsMoodAndClosesSheet() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnMoodClick)

        viewModel.onAction(EditorAction.OnMoodSelect(Mood.TIRED))

        assertThat(viewModel.state.value.mood).isEqualTo(Mood.TIRED)
        assertThat(viewModel.state.value.isMoodSheetVisible).isFalse()
    }

    @Test
    fun moodSheetDismiss_keepsMood() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnMoodClick)

        viewModel.onAction(EditorAction.OnMoodSheetDismiss)

        assertThat(viewModel.state.value.mood).isEqualTo(Mood.MEMO)
        assertThat(viewModel.state.value.isMoodSheetVisible).isFalse()
    }

    @Test
    fun dateClick_opensDialogOnTheEntrysMonth() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()

        viewModel.onAction(EditorAction.OnDateClick)

        assertThat(viewModel.state.value.dateDialog)
            .isEqualTo(EditorDateDialogUi(month = YearMonth.of(2026, 11), selectedDate = storedEntry.date, today = today))
    }

    @Test
    fun dialogMonthButtons_moveTheShownMonth() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)

        viewModel.onAction(EditorAction.OnDialogPreviousMonthClick)
        viewModel.onAction(EditorAction.OnDialogPreviousMonthClick)
        viewModel.onAction(EditorAction.OnDialogNextMonthClick)

        assertThat(viewModel.state.value.dateDialog?.month).isEqualTo(YearMonth.of(2026, 10))
    }

    @Test
    fun dateConfirm_appliesTheSelectedDay() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)
        viewModel.onAction(EditorAction.OnDialogPreviousMonthClick)
        viewModel.onAction(EditorAction.OnDialogDateClick(LocalDate.of(2026, 10, 12)))

        viewModel.onAction(EditorAction.OnDateConfirm)

        assertThat(viewModel.state.value.date).isEqualTo(LocalDate.of(2026, 10, 12))
        assertThat(viewModel.state.value.dateDialog).isNull()
    }

    @Test
    fun dateDismiss_keepsTheDate() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)
        viewModel.onAction(EditorAction.OnDialogDateClick(LocalDate.of(2026, 11, 2)))

        viewModel.onAction(EditorAction.OnDateDismiss)

        assertThat(viewModel.state.value.date).isEqualTo(today)
        assertThat(viewModel.state.value.dateDialog).isNull()
    }

    @Test
    fun dialogDateClick_today_selectsIt() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)
        viewModel.onAction(EditorAction.OnDialogDateClick(today.minusDays(1)))

        viewModel.onAction(EditorAction.OnDialogDateClick(today))

        assertThat(viewModel.state.value.dateDialog?.selectedDate).isEqualTo(today)
    }

    @Test
    fun dialogDateClick_afterToday_keepsTheSelectedDay() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)
        viewModel.onAction(EditorAction.OnDialogDateClick(today.minusDays(2)))

        viewModel.onAction(EditorAction.OnDialogDateClick(today.plusDays(1)))
        viewModel.onAction(EditorAction.OnDateConfirm)

        assertThat(viewModel.state.value.date).isEqualTo(today.minusDays(2))
    }

    @Test
    fun dialogNextMonth_onTodaysMonth_staysAndCannotGoFurther() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)

        viewModel.onAction(EditorAction.OnDialogNextMonthClick)

        val dialog = viewModel.state.value.dateDialog
        assertThat(dialog?.month).isEqualTo(YearMonth.of(2026, 11))
        assertThat(dialog?.canShowNextMonth).isEqualTo(false)
    }

    @Test
    fun dialogNextMonth_fromAnEarlierMonth_movesUpToTodaysMonth() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnDateClick)
        viewModel.onAction(EditorAction.OnDialogPreviousMonthClick)
        assertThat(viewModel.state.value.dateDialog?.canShowNextMonth).isEqualTo(true)

        viewModel.onAction(EditorAction.OnDialogNextMonthClick)

        assertThat(viewModel.state.value.dateDialog?.month).isEqualTo(YearMonth.of(2026, 11))
    }

    // Photos

    @Test
    fun photosPicked_appendsThemInOrder() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnPhotosPicked(listOf("p1")))

        viewModel.onAction(EditorAction.OnPhotosPicked(listOf("p2", "p3")))

        assertThat(viewModel.state.value.photoUris).containsExactly("p1", "p2", "p3")
    }

    @Test
    fun photosPicked_alreadyAttached_keepsOneCopy() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnPhotosPicked(listOf("p1", "p2")))

        viewModel.onAction(EditorAction.OnPhotosPicked(listOf("p2", "p3")))

        assertThat(viewModel.state.value.photoUris).containsExactly("p1", "p2", "p3")
    }

    @Test
    fun photosPicked_nothingPicked_changesNothing() {
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnPhotosPicked(emptyList()))

        assertThat(viewModel.state.value.photoUris).isEmpty()
    }

    @Test
    fun photoCaptured_appendsIt() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnPhotosPicked(listOf("p1")))

        viewModel.onAction(EditorAction.OnPhotoCaptured("camera"))

        assertThat(viewModel.state.value.photoUris).containsExactly("p1", "camera")
    }

    @Test
    fun removePhoto_dropsOnlyThatPhoto() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnPhotosPicked(listOf("p1", "p2")))

        viewModel.onAction(EditorAction.OnRemovePhotoClick("p1"))

        assertThat(viewModel.state.value.photoUris).containsExactly("p2")
    }

    // Camera permission

    @Test
    fun cameraClick_neverAsked_requestsPermission() {
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnCameraClick)

        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isTrue()
    }

    @Test
    fun cameraClick_granted_requestsPermissionToConfirmIt() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.GRANTED))

        viewModel.onAction(EditorAction.OnCameraClick)

        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isTrue()
    }

    @Test
    fun cameraClick_denied_showsRationaleInsteadOfAsking() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.DENIED))

        viewModel.onAction(EditorAction.OnCameraClick)

        assertThat(viewModel.state.value.isCameraRationaleVisible).isTrue()
        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isFalse()
    }

    @Test
    fun cameraClick_permanentlyDenied_offersSettings() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.PERMANENTLY_DENIED))

        viewModel.onAction(EditorAction.OnCameraClick)

        assertThat(viewModel.state.value.isCameraSettingsPromptVisible).isTrue()
        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isFalse()
    }

    @Test
    fun cameraClick_requestInFlight_isIgnored() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraClick)
        viewModel.onAction(EditorAction.OnCameraPermissionRequestLaunched)

        viewModel.onAction(EditorAction.OnCameraClick)

        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isFalse()
        assertThat(viewModel.state.value.isRequestingCameraPermission).isTrue()
    }

    @Test
    fun requestLaunched_clearsPendingAndMarksInFlight() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraClick)

        viewModel.onAction(EditorAction.OnCameraPermissionRequestLaunched)

        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isFalse()
        assertThat(viewModel.state.value.isRequestingCameraPermission).isTrue()
    }

    @Test
    fun permissionResult_granted_opensCamera() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraClick)
        viewModel.onAction(EditorAction.OnCameraPermissionRequestLaunched)

        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.GRANTED))

        assertThat(viewModel.state.value.isCameraRequested).isTrue()
        assertThat(viewModel.state.value.isRequestingCameraPermission).isFalse()
        assertThat(viewModel.state.value.cameraPermission).isEqualTo(PermissionState.GRANTED)
    }

    @Test
    fun permissionResult_denied_doesNotOpenCamera() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraClick)
        viewModel.onAction(EditorAction.OnCameraPermissionRequestLaunched)

        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.DENIED))

        assertThat(viewModel.state.value.isCameraRequested).isFalse()
        assertThat(viewModel.state.value.isRequestingCameraPermission).isFalse()
        assertThat(viewModel.state.value.cameraPermission).isEqualTo(PermissionState.DENIED)
    }

    @Test
    fun rationaleConfirm_requestsPermission() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.DENIED))
        viewModel.onAction(EditorAction.OnCameraClick)

        viewModel.onAction(EditorAction.OnCameraRationaleConfirm)

        assertThat(viewModel.state.value.isCameraRationaleVisible).isFalse()
        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isTrue()
    }

    @Test
    fun rationaleDismiss_doesNotAsk() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.DENIED))
        viewModel.onAction(EditorAction.OnCameraClick)

        viewModel.onAction(EditorAction.OnCameraRationaleDismiss)

        assertThat(viewModel.state.value.isCameraRationaleVisible).isFalse()
        assertThat(viewModel.state.value.isCameraPermissionRequestPending).isFalse()
    }

    @Test
    fun openSettingsClick_closesThePrompt() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.PERMANENTLY_DENIED))
        viewModel.onAction(EditorAction.OnCameraClick)

        viewModel.onAction(EditorAction.OnOpenSettingsClick)

        assertThat(viewModel.state.value.isCameraSettingsPromptVisible).isFalse()
    }

    @Test
    fun settingsPromptDismiss_closesThePrompt() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.PERMANENTLY_DENIED))
        viewModel.onAction(EditorAction.OnCameraClick)

        viewModel.onAction(EditorAction.OnCameraSettingsPromptDismiss)

        assertThat(viewModel.state.value.isCameraSettingsPromptVisible).isFalse()
    }

    @Test
    fun permissionRechecked_afterPermanentDenial_keepsPermanentlyDenied() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.PERMANENTLY_DENIED))

        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.NOT_DETERMINED))

        assertThat(viewModel.state.value.cameraPermission).isEqualTo(PermissionState.PERMANENTLY_DENIED)
    }

    @Test
    fun permissionRechecked_grantedInSettings_doesNotOpenCamera() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.PERMANENTLY_DENIED))

        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.GRANTED))

        assertThat(viewModel.state.value.cameraPermission).isEqualTo(PermissionState.GRANTED)
        assertThat(viewModel.state.value.isCameraRequested).isFalse()
    }

    @Test
    fun permissionRechecked_answerLost_clearsInFlight() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraClick)
        viewModel.onAction(EditorAction.OnCameraPermissionRequestLaunched)

        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(PermissionState.NOT_DETERMINED))

        assertThat(viewModel.state.value.isRequestingCameraPermission).isFalse()
    }

    @Test
    fun cameraOpened_clearsTheRequest() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnCameraPermissionResult(PermissionState.GRANTED))

        viewModel.onAction(EditorAction.OnCameraOpened)

        assertThat(viewModel.state.value.isCameraRequested).isFalse()
    }

    // Leaving

    @Test
    fun back_newEntryUntouched_closesWithoutAsking() {
        val viewModel = newEntryViewModel()

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isCloseRequested).isTrue()
        assertThat(viewModel.state.value.isDiscardConfirmVisible).isFalse()
    }

    @Test
    fun back_newEntryWithTitle_asksBeforeDiscarding() {
        val viewModel = newEntryViewModel()
        viewModel.title.setTextAndPlaceCursorAtEnd("Morning coffee")

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isDiscardConfirmVisible).isTrue()
        assertThat(viewModel.state.value.isCloseRequested).isFalse()
    }

    @Test
    fun back_newEntryWithPhoto_asksBeforeDiscarding() {
        val viewModel = newEntryViewModel()
        viewModel.onAction(EditorAction.OnPhotoCaptured("p1"))

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isDiscardConfirmVisible).isTrue()
    }

    @Test
    fun back_editUnchanged_closesWithoutAsking() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isCloseRequested).isTrue()
        assertThat(viewModel.state.value.isDiscardConfirmVisible).isFalse()
    }

    @Test
    fun back_editWithOtherMood_asksBeforeDiscarding() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.onAction(EditorAction.OnMoodSelect(Mood.SAD))

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isDiscardConfirmVisible).isTrue()
    }

    @Test
    fun back_editChangedThenChangedBack_closesWithoutAsking() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()
        viewModel.initialize()
        viewModel.content.setTextAndPlaceCursorAtEnd("Something else")
        viewModel.content.setTextAndPlaceCursorAtEnd(storedEntry.content)

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isCloseRequested).isTrue()
    }

    @Test
    fun back_whileLoading_closesWithoutAsking() {
        repository.entries.value = listOf(storedEntry)
        val viewModel = editViewModel()

        viewModel.onAction(EditorAction.OnBackClick)

        assertThat(viewModel.state.value.isCloseRequested).isTrue()
    }

    @Test
    fun back_restoredEditedDraft_stillAsks() {
        repository.entries.value = listOf(storedEntry)
        val handle = SavedStateHandle()
        val before = editViewModel(handle)
        before.initialize()
        before.onAction(EditorAction.OnRemovePhotoClick("p1"))

        val restored = editViewModel(handle)
        restored.initialize()
        restored.onAction(EditorAction.OnBackClick)

        assertThat(restored.state.value.isDiscardConfirmVisible).isTrue()
    }

    @Test
    fun back_restoredUntouchedNewEntry_closesWithoutAsking() {
        val handle = SavedStateHandle()
        newEntryViewModel(handle)

        val restored = newEntryViewModel(handle)
        restored.onAction(EditorAction.OnBackClick)

        assertThat(restored.state.value.isCloseRequested).isTrue()
    }

    @Test
    fun discardConfirm_closesTheEditor() {
        val viewModel = newEntryViewModel()
        viewModel.title.setTextAndPlaceCursorAtEnd("Morning coffee")
        viewModel.onAction(EditorAction.OnBackClick)

        viewModel.onAction(EditorAction.OnDiscardConfirm)

        assertThat(viewModel.state.value.isDiscardConfirmVisible).isFalse()
        assertThat(viewModel.state.value.isCloseRequested).isTrue()
        assertThat(repository.entries.value).isEmpty()
    }

    @Test
    fun discardDismiss_keepsEditing() {
        val viewModel = newEntryViewModel()
        viewModel.title.setTextAndPlaceCursorAtEnd("Morning coffee")
        viewModel.onAction(EditorAction.OnBackClick)

        viewModel.onAction(EditorAction.OnDiscardDismiss)

        assertThat(viewModel.state.value.isDiscardConfirmVisible).isFalse()
        assertThat(viewModel.state.value.isCloseRequested).isFalse()
        assertThat(viewModel.title.text.toString()).isEqualTo("Morning coffee")
    }

    private fun newEntryViewModel(handle: SavedStateHandle = SavedStateHandle()) =
        EditorViewModel(entryId = null, savedStateHandle = handle, repository = repository, clock = clock)

    private fun editViewModel(handle: SavedStateHandle = SavedStateHandle()) =
        EditorViewModel(entryId = storedEntry.id, savedStateHandle = handle, repository = repository, clock = clock)
}
