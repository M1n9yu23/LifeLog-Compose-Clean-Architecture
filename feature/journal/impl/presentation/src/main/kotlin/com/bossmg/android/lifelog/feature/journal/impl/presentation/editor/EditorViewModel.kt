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

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.core.domain.onFailure
import com.bossmg.android.lifelog.core.domain.onSuccess
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.PermissionState
import com.bossmg.android.lifelog.core.presentation.permissions.mergeRechecked
import com.bossmg.android.lifelog.core.presentation.toUiText
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntry
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.JournalEntryDraft
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.repository.JournalEntryRepository
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/**
 * Writes a new entry when [entryId] is `null`, otherwise edits that entry.
 *
 * The draft (title, content, mood, date and photos) is kept in the [SavedStateHandle], so an
 * edit in progress survives process death; once restored it wins over the stored entry. The draft
 * as it was opened is kept there too, so leaving can tell whether anything would be lost.
 */
@OptIn(SavedStateHandleSaveableApi::class)
@HiltViewModel(assistedFactory = EditorViewModel.Factory::class)
internal class EditorViewModel @AssistedInject constructor(
    @Assisted private val entryId: String?,
    private val savedStateHandle: SavedStateHandle,
    private val repository: JournalEntryRepository,
    private val clock: Clock,
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(entryId: String?): EditorViewModel
    }

    val title: TextFieldState = savedStateHandle.saveable(key = KEY_TITLE, saver = TextFieldState.Saver) { TextFieldState() }
    val content: TextFieldState = savedStateHandle.saveable(key = KEY_CONTENT, saver = TextFieldState.Saver) { TextFieldState() }

    /** Whether the fields hold the draft: always for a new entry, after the first load for an edit. */
    private val isDraftLoaded: Boolean
        get() = entryId == null || savedStateHandle.get<Boolean>(KEY_DRAFT_LOADED) == true

    private var isInitialized = false

    private val _state =
        MutableStateFlow(
            EditorState(
                isNewEntry = entryId == null,
                isLoading = !isDraftLoaded,
                date = savedStateHandle.get<String>(KEY_DATE)?.let(LocalDate::parse) ?: LocalDate.now(clock),
                mood = savedStateHandle.get<String>(KEY_MOOD)?.let(Mood::valueOf) ?: Mood.MEMO,
                photoUris = savedStateHandle.get<List<String>>(KEY_PHOTOS).orEmpty(),
            ),
        )

    // Nothing upstream to stop while the screen is away: every field is written here.
    val state: StateFlow<EditorState> = _state.asStateFlow()

    init {
        // A new entry starts from an empty draft on today; an edit's baseline is the stored entry.
        if (entryId == null && savedStateHandle.get<String>(KEY_ORIGINAL_DATE) == null) {
            rememberOriginal(_state.value, title = "", content = "")
        }
    }

    /** Reads the entry being edited, once per ViewModel, unless a restored draft already holds it. */
    fun initialize() {
        if (isInitialized) return
        isInitialized = true
        if (entryId == null || isDraftLoaded) return
        viewModelScope.launch { load(entryId) }
    }

    fun onAction(action: EditorAction) {
        when (action) {
            EditorAction.OnBackClick -> {
                onBackClick()
            }

            EditorAction.OnDiscardConfirm -> {
                _state.update { it.copy(isDiscardConfirmVisible = false, isCloseRequested = true) }
            }

            EditorAction.OnDiscardDismiss -> {
                _state.update { it.copy(isDiscardConfirmVisible = false) }
            }

            EditorAction.OnSaveClick -> {
                save()
            }

            EditorAction.OnDeleteClick -> {
                if (entryId != null) _state.update { it.copy(isDeleteConfirmVisible = true) }
            }

            EditorAction.OnDeleteConfirm -> {
                delete()
            }

            EditorAction.OnDeleteDismiss -> {
                _state.update { it.copy(isDeleteConfirmVisible = false) }
            }

            EditorAction.OnMoodClick -> {
                _state.update { it.copy(isMoodSheetVisible = true) }
            }

            is EditorAction.OnMoodSelect -> {
                updateDraft { it.copy(mood = action.mood, isMoodSheetVisible = false) }
            }

            EditorAction.OnMoodSheetDismiss -> {
                _state.update { it.copy(isMoodSheetVisible = false) }
            }

            EditorAction.OnDateClick -> {
                openDateDialog()
            }

            is EditorAction.OnDialogDateClick -> {
                updateDateDialog { if (action.date.isAfter(it.today)) it else it.copy(selectedDate = action.date) }
            }

            EditorAction.OnDialogPreviousMonthClick -> {
                updateDateDialog { it.copy(month = it.month.minusMonths(1)) }
            }

            EditorAction.OnDialogNextMonthClick -> {
                updateDateDialog { if (it.canShowNextMonth) it.copy(month = it.month.plusMonths(1)) else it }
            }

            EditorAction.OnDateConfirm -> {
                confirmDate()
            }

            EditorAction.OnDateDismiss -> {
                _state.update { it.copy(dateDialog = null) }
            }

            is EditorAction.OnPhotosPicked -> {
                addPhotos(action.uris)
            }

            is EditorAction.OnPhotoCaptured -> {
                addPhotos(listOf(action.uri))
            }

            is EditorAction.OnRemovePhotoClick -> {
                updateDraft { it.copy(photoUris = it.photoUris - action.uri) }
            }

            EditorAction.OnCameraClick -> {
                onCameraClick()
            }

            EditorAction.OnCameraRationaleConfirm -> {
                _state.update { it.copy(isCameraRationaleVisible = false) }
                requestCameraPermission()
            }

            EditorAction.OnCameraRationaleDismiss -> {
                _state.update { it.copy(isCameraRationaleVisible = false) }
            }

            EditorAction.OnCameraSettingsPromptDismiss,
            EditorAction.OnOpenSettingsClick,
            -> {
                _state.update { it.copy(isCameraSettingsPromptVisible = false) }
            }

            EditorAction.OnCameraPermissionRequestLaunched -> {
                _state.update { it.copy(isCameraPermissionRequestPending = false, isRequestingCameraPermission = true) }
            }

            is EditorAction.OnCameraPermissionResult -> {
                _state.update {
                    it.copy(
                        cameraPermission = action.state,
                        isRequestingCameraPermission = false,
                        // The user tapped the camera button: once allowed, the camera opens.
                        isCameraRequested = action.state == PermissionState.GRANTED,
                    )
                }
            }

            is EditorAction.OnCameraPermissionRechecked -> {
                _state.update {
                    it.copy(
                        cameraPermission = it.cameraPermission.mergeRechecked(action.state),
                        isRequestingCameraPermission = false,
                    )
                }
            }

            EditorAction.OnCameraOpened -> {
                _state.update { it.copy(isCameraRequested = false) }
            }

            EditorAction.OnMessageShown -> {
                _state.update { it.copy(userMessage = null) }
            }

            EditorAction.OnAddPhotoClick -> {
                // Handled by the Root.
            }
        }
    }

    private suspend fun load(id: String) {
        val loaded =
            repository
                .observeEntry(id)
                .map<JournalEntry?, Outcome<JournalEntry?, DataError.Local>> { Outcome.Success(it) }
                .catch { emit(Outcome.Failure(DataError.Local.UNKNOWN)) }
                .first()
        when (loaded) {
            is Outcome.Failure -> {
                finish(loaded.error.toUiText())
            }

            is Outcome.Success -> {
                val entry = loaded.data
                if (entry == null) {
                    // Deleted elsewhere, or never stored: nothing to edit.
                    finish(DataError.Local.NOT_FOUND.toUiText())
                } else {
                    title.setTextAndPlaceCursorAtEnd(entry.title)
                    content.setTextAndPlaceCursorAtEnd(entry.content)
                    val opened =
                        updateDraft { it.copy(isLoading = false, date = entry.date, mood = entry.mood, photoUris = entry.photoUris) }
                    rememberOriginal(opened, title = entry.title, content = entry.content)
                    savedStateHandle[KEY_DRAFT_LOADED] = true
                }
            }
        }
    }

    private fun save() {
        val current = _state.value
        if (current.isLoading || current.isSaving) return
        val draft =
            JournalEntryDraft(
                id = entryId,
                date = current.date,
                title = title.text.toString(),
                content = content.text.toString(),
                mood = current.mood,
                photoUris = current.photoUris,
            )
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository
                .save(draft)
                .onSuccess {
                    finish(UiText.StringResource(if (entryId == null) R.string.editor_message_added else R.string.editor_message_edited))
                }.onFailure { error -> _state.update { it.copy(isSaving = false, userMessage = error.toUiText()) } }
        }
    }

    private fun delete() {
        _state.update { it.copy(isDeleteConfirmVisible = false) }
        val id = entryId ?: return
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository
                .delete(id)
                .onSuccess { finish(UiText.StringResource(R.string.editor_message_deleted)) }
                .onFailure { error -> _state.update { it.copy(isSaving = false, userMessage = error.toUiText()) } }
        }
    }

    private fun onBackClick() {
        // A save or delete under way has already settled what happens to the draft.
        if (!_state.value.isSaving && hasUnsavedChanges()) {
            _state.update { it.copy(isDiscardConfirmVisible = true) }
        } else {
            _state.update { it.copy(isCloseRequested = true) }
        }
    }

    /** Whether the draft differs from what the editor opened with; never while the entry is still loading. */
    private fun hasUnsavedChanges(): Boolean {
        if (!isDraftLoaded) return false
        val current = _state.value
        return title.text.toString() != savedStateHandle.get<String>(KEY_ORIGINAL_TITLE) ||
            content.text.toString() != savedStateHandle.get<String>(KEY_ORIGINAL_CONTENT) ||
            current.date.toString() != savedStateHandle.get<String>(KEY_ORIGINAL_DATE) ||
            current.mood.name != savedStateHandle.get<String>(KEY_ORIGINAL_MOOD) ||
            current.photoUris != savedStateHandle.get<List<String>>(KEY_ORIGINAL_PHOTOS)
    }

    private fun rememberOriginal(
        draft: EditorState,
        title: String,
        content: String,
    ) {
        savedStateHandle[KEY_ORIGINAL_TITLE] = title
        savedStateHandle[KEY_ORIGINAL_CONTENT] = content
        savedStateHandle[KEY_ORIGINAL_DATE] = draft.date.toString()
        savedStateHandle[KEY_ORIGINAL_MOOD] = draft.mood.name
        savedStateHandle[KEY_ORIGINAL_PHOTOS] = ArrayList(draft.photoUris)
    }

    private fun finish(message: UiText) {
        _state.update { it.copy(isLoading = false, isSaving = true, finishMessage = message) }
    }

    private fun openDateDialog() {
        _state.update {
            it.copy(
                dateDialog =
                    EditorDateDialogUi(
                        month = YearMonth.from(it.date),
                        selectedDate = it.date,
                        today = LocalDate.now(clock),
                    ),
            )
        }
    }

    private fun updateDateDialog(transform: (EditorDateDialogUi) -> EditorDateDialogUi) {
        _state.update { state -> state.copy(dateDialog = state.dateDialog?.let(transform)) }
    }

    private fun confirmDate() {
        val dialog = _state.value.dateDialog ?: return
        updateDraft { it.copy(date = dialog.selectedDate, dateDialog = null) }
    }

    private fun addPhotos(uris: List<String>) {
        if (uris.isEmpty()) return
        // A photo is attached once; its URI is also the key of its thumbnail.
        updateDraft { it.copy(photoUris = (it.photoUris + uris).distinct()) }
    }

    private fun onCameraClick() {
        val current = _state.value
        if (current.isCameraPermissionRequestPending || current.isRequestingCameraPermission) return
        when (current.cameraPermission) {
            // Asking again when already granted answers at once, without a dialog.
            PermissionState.GRANTED,
            PermissionState.NOT_DETERMINED,
            -> requestCameraPermission()

            PermissionState.DENIED -> _state.update { it.copy(isCameraRationaleVisible = true) }

            PermissionState.PERMANENTLY_DENIED -> _state.update { it.copy(isCameraSettingsPromptVisible = true) }
        }
    }

    private fun requestCameraPermission() {
        val current = _state.value
        if (current.isCameraPermissionRequestPending || current.isRequestingCameraPermission) return
        _state.update { it.copy(isCameraPermissionRequestPending = true) }
    }

    /** Applies [transform], writes the draft fields through to the saved state and returns the result. */
    private fun updateDraft(transform: (EditorState) -> EditorState): EditorState {
        val updated = _state.updateAndGet(transform)
        savedStateHandle[KEY_DATE] = updated.date.toString()
        savedStateHandle[KEY_MOOD] = updated.mood.name
        savedStateHandle[KEY_PHOTOS] = ArrayList(updated.photoUris)
        return updated
    }

    private companion object {
        const val KEY_TITLE = "editor_title"
        const val KEY_CONTENT = "editor_content"
        const val KEY_DATE = "editor_date"
        const val KEY_MOOD = "editor_mood"
        const val KEY_PHOTOS = "editor_photos"
        const val KEY_DRAFT_LOADED = "editor_draft_loaded"
        const val KEY_ORIGINAL_TITLE = "editor_original_title"
        const val KEY_ORIGINAL_CONTENT = "editor_original_content"
        const val KEY_ORIGINAL_DATE = "editor_original_date"
        const val KEY_ORIGINAL_MOOD = "editor_original_mood"
        const val KEY_ORIGINAL_PHOTOS = "editor_original_photos"
    }
}
