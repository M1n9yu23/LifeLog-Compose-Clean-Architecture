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

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.bossmg.android.lifelog.core.designsystem.component.ConfirmDialog
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogScaffold
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogTextField
import com.bossmg.android.lifelog.core.designsystem.component.LoadingContent
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.core.presentation.permissions.Permission
import com.bossmg.android.lifelog.core.presentation.permissions.rememberPermissionRequester
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.MoodTone
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.MonthCalendarGrid
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.MonthCalendarHeader
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.MoodIcon
import com.bossmg.android.lifelog.feature.journal.impl.presentation.containerColor
import com.bossmg.android.lifelog.feature.journal.impl.presentation.labelRes
import com.bossmg.android.lifelog.feature.journal.impl.presentation.outlineColor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** The size of an attached photo's thumbnail. */
private val ThumbnailSize = 112.dp

/** The space the content field takes before anything is typed, so it is easy to tap. */
private val ContentMinHeight = 240.dp

private const val MOOD_COLUMNS = 4

/** The icon of a tile in the mood picker. */
private val MoodTileIconSize = 24.dp

/** The tone-colored dot before a section title in the mood picker. */
private val SectionDotSize = 8.dp

/** The editor's ViewModel for [entryId], from the navigation entry's ViewModel store. */
@Composable
internal fun editorViewModel(entryId: String?): EditorViewModel =
    hiltViewModel<EditorViewModel, EditorViewModel.Factory>(creationCallback = { factory -> factory.create(entryId) })

/**
 * Writes a new entry, or edits the one with [entryId].
 *
 * @param capturedPhotoUri a photo the camera returned, attached once and then reported through
 *   [onCapturedPhotoConsumed].
 * @param onFinish closes the editor and shows the message on the app's snackbar.
 */
@Composable
internal fun EditorRoot(
    entryId: String?,
    capturedPhotoUri: String?,
    onCapturedPhotoConsumed: () -> Unit,
    onOpenCamera: () -> Unit,
    onFinish: (UiText) -> Unit,
    onBack: () -> Unit,
    viewModel: EditorViewModel = editorViewModel(entryId),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val currentOnFinish by rememberUpdatedState(onFinish)
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnOpenCamera by rememberUpdatedState(onOpenCamera)
    val currentOnCapturedPhotoConsumed by rememberUpdatedState(onCapturedPhotoConsumed)

    LaunchedEffect(Unit) { viewModel.initialize() }

    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
            viewModel.onAction(EditorAction.OnPhotosPicked(uris.map { it.toString() }))
        }
    val cameraPermission =
        rememberPermissionRequester(Permission.CAMERA) { result ->
            viewModel.onAction(EditorAction.OnCameraPermissionResult(result))
        }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAction(EditorAction.OnCameraPermissionRechecked(cameraPermission.currentState()))
    }

    LaunchedEffect(state.isCameraPermissionRequestPending) {
        if (state.isCameraPermissionRequestPending) {
            // First, so a grant answered synchronously lands after the in-flight flag.
            viewModel.onAction(EditorAction.OnCameraPermissionRequestLaunched)
            cameraPermission.launch()
        }
    }

    LaunchedEffect(state.isCameraRequested) {
        if (state.isCameraRequested) {
            // The editor stays under the camera; cleared first so it does not reopen on return.
            viewModel.onAction(EditorAction.OnCameraOpened)
            currentOnOpenCamera()
        }
    }

    LaunchedEffect(capturedPhotoUri) {
        if (capturedPhotoUri != null) {
            viewModel.onAction(EditorAction.OnPhotoCaptured(capturedPhotoUri))
            currentOnCapturedPhotoConsumed()
        }
    }

    LaunchedEffect(state.finishMessage) {
        state.finishMessage?.let { currentOnFinish(it) }
    }

    LaunchedEffect(state.isCloseRequested) {
        if (state.isCloseRequested) currentOnBack()
    }

    // The ViewModel decides whether leaving needs a confirmation first.
    BackHandler { viewModel.onAction(EditorAction.OnBackClick) }

    state.userMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message.resolve(context))
            viewModel.onAction(EditorAction.OnMessageShown)
        }
    }

    EditorScreen(
        state = state,
        titleState = viewModel.title,
        contentState = viewModel.content,
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                EditorAction.OnAddPhotoClick -> {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }

                EditorAction.OnOpenSettingsClick -> {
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
internal fun EditorScreen(
    state: EditorState,
    titleState: TextFieldState,
    contentState: TextFieldState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    LifeLogScaffold(
        modifier = modifier,
        topBar = { EditorTopBar(state = state, onAction = onAction) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLoading) {
            LoadingContent(modifier = Modifier.padding(innerPadding))
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
            ) {
                DateAndMoodRow(
                    date = state.date,
                    mood = state.mood,
                    onDateClick = { onAction(EditorAction.OnDateClick) },
                    onMoodClick = { onAction(EditorAction.OnMoodClick) },
                )
                LifeLogTextField(
                    state = titleState,
                    placeholder = stringResource(R.string.editor_title_placeholder),
                    modifier =
                        Modifier.padding(
                            horizontal = LifeLogTheme.spacing.screenMargin,
                            vertical = LifeLogTheme.spacing.medium,
                        ),
                    textStyle = MaterialTheme.typography.titleLarge,
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
                if (state.photoUris.isNotEmpty()) {
                    PhotoStrip(
                        photoUris = state.photoUris,
                        onRemoveClick = { onAction(EditorAction.OnRemovePhotoClick(it)) },
                    )
                }
                LifeLogTextField(
                    state = contentState,
                    placeholder = stringResource(R.string.editor_content_placeholder),
                    modifier =
                        Modifier
                            .heightIn(min = ContentMinHeight)
                            .padding(
                                horizontal = LifeLogTheme.spacing.screenMargin,
                                vertical = LifeLogTheme.spacing.medium,
                            ),
                )
            }
        }
    }

    EditorDialogs(state = state, onAction = onAction)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorTopBar(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
) {
    val canSubmit = !state.isLoading && !state.isSaving
    TopAppBar(
        title = {
            Text(
                text = stringResource(if (state.isNewEntry) R.string.editor_title_new else R.string.editor_title_edit),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        navigationIcon = {
            IconButton(onClick = { onAction(EditorAction.OnBackClick) }) {
                Icon(imageVector = LifeLogIcons.ChevronLeft, contentDescription = stringResource(R.string.editor_cd_back))
            }
        },
        actions = {
            IconButton(onClick = { onAction(EditorAction.OnAddPhotoClick) }, enabled = !state.isLoading) {
                Icon(imageVector = LifeLogIcons.ImageLibrary, contentDescription = stringResource(R.string.editor_cd_add_photo))
            }
            IconButton(
                onClick = { onAction(EditorAction.OnCameraClick) },
                enabled = !state.isLoading && !state.isCameraPermissionRequestPending && !state.isRequestingCameraPermission,
            ) {
                Icon(imageVector = LifeLogIcons.Camera, contentDescription = stringResource(R.string.editor_cd_take_photo))
            }
            if (!state.isNewEntry) {
                IconButton(onClick = { onAction(EditorAction.OnDeleteClick) }, enabled = canSubmit) {
                    Icon(imageVector = LifeLogIcons.Delete, contentDescription = stringResource(R.string.editor_cd_delete))
                }
            }
            IconButton(onClick = { onAction(EditorAction.OnSaveClick) }, enabled = canSubmit) {
                Icon(
                    imageVector = LifeLogIcons.Check,
                    contentDescription = stringResource(R.string.editor_cd_save),
                    // Disabled, it keeps the button's dimmed color.
                    tint = if (canSubmit) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun DateAndMoodRow(
    date: LocalDate,
    mood: Mood,
    onDateClick: () -> Unit,
    onMoodClick: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val dateFormatter =
        remember(locale) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMdEEE"), locale)
        }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = LifeLogTheme.spacing.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
    ) {
        AssistChip(
            onClick = onDateClick,
            label = { Text(text = date.format(dateFormatter)) },
            leadingIcon = {
                Icon(
                    imageVector = LifeLogIcons.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize),
                )
            },
        )
        AssistChip(
            onClick = onMoodClick,
            label = { Text(text = stringResource(mood.labelRes)) },
            leadingIcon = { MoodIcon(mood = mood, size = AssistChipDefaults.IconSize, tint = mood.tone.outlineColor) },
            colors = AssistChipDefaults.assistChipColors(containerColor = mood.tone.containerColor),
            border = BorderStroke(1.dp, mood.tone.outlineColor),
        )
    }
}

@Composable
private fun PhotoStrip(
    photoUris: List<String>,
    onRemoveClick: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = LifeLogTheme.spacing.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
    ) {
        items(photoUris, key = { it }) { uri ->
            PhotoThumbnail(uri = uri, onRemoveClick = { onRemoveClick(uri) })
        }
    }
}

@Composable
private fun PhotoThumbnail(
    uri: String,
    onRemoveClick: () -> Unit,
) {
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    val placeholder = remember(placeholderColor) { ColorPainter(placeholderColor) }
    Box(modifier = Modifier.size(ThumbnailSize).clip(LifeLogTheme.shapes.medium)) {
        AsyncImage(
            model = uri,
            contentDescription = stringResource(R.string.editor_cd_photo),
            modifier = Modifier.fillMaxSize(),
            placeholder = placeholder,
            error = placeholder,
            contentScale = ContentScale.Crop,
        )
        FilledTonalIconButton(
            onClick = onRemoveClick,
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Icon(imageVector = LifeLogIcons.Close, contentDescription = stringResource(R.string.editor_cd_remove_photo))
        }
    }
}

@Composable
private fun EditorDialogs(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
) {
    if (state.isMoodSheetVisible) {
        MoodSheet(
            selectedMood = state.mood,
            onMoodSelect = { onAction(EditorAction.OnMoodSelect(it)) },
            onDismiss = { onAction(EditorAction.OnMoodSheetDismiss) },
        )
    }

    state.dateDialog?.let { dialog ->
        DateDialog(dialog = dialog, onAction = onAction)
    }

    if (state.isDeleteConfirmVisible) {
        ConfirmDialog(
            title = stringResource(R.string.editor_delete_title),
            message = stringResource(R.string.editor_delete_message),
            confirmText = stringResource(R.string.editor_delete_confirm),
            dismissText = stringResource(R.string.editor_cancel),
            onConfirm = { onAction(EditorAction.OnDeleteConfirm) },
            onDismiss = { onAction(EditorAction.OnDeleteDismiss) },
        )
    }

    if (state.isDiscardConfirmVisible) {
        ConfirmDialog(
            title = stringResource(R.string.editor_discard_title),
            message = stringResource(R.string.editor_discard_message),
            confirmText = stringResource(R.string.editor_discard_confirm),
            dismissText = stringResource(R.string.editor_discard_dismiss),
            onConfirm = { onAction(EditorAction.OnDiscardConfirm) },
            onDismiss = { onAction(EditorAction.OnDiscardDismiss) },
        )
    }

    if (state.isCameraRationaleVisible) {
        ConfirmDialog(
            title = stringResource(R.string.editor_camera_permission_title),
            message = stringResource(R.string.editor_camera_rationale_message),
            confirmText = stringResource(R.string.editor_camera_rationale_confirm),
            dismissText = stringResource(R.string.editor_cancel),
            onConfirm = { onAction(EditorAction.OnCameraRationaleConfirm) },
            onDismiss = { onAction(EditorAction.OnCameraRationaleDismiss) },
        )
    }

    if (state.isCameraSettingsPromptVisible) {
        ConfirmDialog(
            title = stringResource(R.string.editor_camera_permission_title),
            message = stringResource(R.string.editor_camera_settings_message),
            confirmText = stringResource(R.string.editor_camera_open_settings),
            dismissText = stringResource(R.string.editor_cancel),
            onConfirm = { onAction(EditorAction.OnOpenSettingsClick) },
            onDismiss = { onAction(EditorAction.OnCameraSettingsPromptDismiss) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodSheet(
    selectedMood: Mood,
    onMoodSelect: (Mood) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Opened fully: the whole picker fits, so a half-open stop would only hide moods.
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        MoodPicker(selectedMood = selectedMood, onMoodSelect = onMoodSelect)
    }
}

/** The moods grouped by tone, in the order the picker has always shown them. */
private val PickerSections = listOf(MoodTone.POSITIVE, MoodTone.NEUTRAL, MoodTone.NEGATIVE, MoodTone.MEMO)

@Composable
private fun MoodPicker(
    selectedMood: Mood,
    onMoodSelect: (Mood) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LifeLogTheme.spacing.screenMargin)
                .padding(bottom = LifeLogTheme.spacing.section),
        verticalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
    ) {
        Text(
            text = stringResource(R.string.editor_mood_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        PickerSections.forEach { tone ->
            MoodSectionHeader(tone = tone, modifier = Modifier.padding(top = LifeLogTheme.spacing.small))
            Mood.entries.filter { it.tone == tone }.chunked(MOOD_COLUMNS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small)) {
                    row.forEach { mood ->
                        MoodTile(
                            mood = mood,
                            isSelected = mood == selectedMood,
                            onClick = { onMoodSelect(mood) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(MOOD_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * A section title in the picker. The tone's color marks the dot, not the text: as text it is too
 * faint on the sheet to read.
 */
@Composable
private fun MoodSectionHeader(
    tone: MoodTone,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(SectionDotSize).background(tone.outlineColor, CircleShape))
        Text(
            text = stringResource(tone.sectionLabelRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val MoodTone.sectionLabelRes: Int
    get() =
        when (this) {
            MoodTone.POSITIVE -> R.string.editor_mood_section_positive
            MoodTone.NEUTRAL -> R.string.editor_mood_section_neutral
            MoodTone.NEGATIVE -> R.string.editor_mood_section_negative
            MoodTone.MEMO -> R.string.editor_mood_section_memo
        }

@Composable
private fun MoodTile(
    mood: Mood,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val iconTint = if (isSelected) mood.tone.outlineColor else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier,
        shape = LifeLogTheme.shapes.medium,
        color = if (isSelected) mood.tone.containerColor else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isSelected) mood.tone.outlineColor else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = LifeLogTheme.spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
        ) {
            MoodIcon(mood = mood, size = MoodTileIconSize, tint = iconTint)
            Text(
                text = stringResource(mood.labelRes),
                style = MaterialTheme.typography.labelMedium,
                // Not the tone outline: it is too faint on the tone container to read.
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DateDialog(
    dialog: EditorDateDialogUi,
    onAction: (EditorAction) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onAction(EditorAction.OnDateDismiss) },
        title = { Text(text = stringResource(R.string.editor_date_dialog_title), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                MonthCalendarHeader(
                    month = dialog.month,
                    onPreviousMonthClick = { onAction(EditorAction.OnDialogPreviousMonthClick) },
                    onNextMonthClick = { onAction(EditorAction.OnDialogNextMonthClick) },
                    isNextMonthEnabled = dialog.canShowNextMonth,
                )
                MonthCalendarGrid(
                    month = dialog.month,
                    selectedDate = dialog.selectedDate,
                    today = dialog.today,
                    onDateClick = { onAction(EditorAction.OnDialogDateClick(it)) },
                    lastSelectableDate = dialog.today,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAction(EditorAction.OnDateConfirm) }) {
                Text(stringResource(R.string.editor_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(EditorAction.OnDateDismiss) }) {
                Text(stringResource(R.string.editor_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

private val previewDate = LocalDate.of(2026, 11, 29)

private val previewNewState = EditorState(isNewEntry = true, isLoading = false, date = previewDate, mood = Mood.MEMO)

private val previewEditState =
    EditorState(
        isNewEntry = false,
        isLoading = false,
        date = previewDate,
        mood = Mood.HAPPY,
        photoUris = listOf("content://photo/1", "content://photo/2"),
    )

@Composable
private fun EditorScreenPreview(
    state: EditorState,
    title: String = "",
    content: String = "",
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        EditorScreen(
            state = state,
            titleState = TextFieldState(title),
            contentState = TextFieldState(content),
            onAction = {},
        )
    }
}

@Preview(name = "New entry")
@Composable
private fun EditorScreenNewPreview() {
    EditorScreenPreview(state = previewNewState)
}

@Preview(name = "New entry, dark")
@Composable
private fun EditorScreenNewDarkPreview() {
    EditorScreenPreview(state = previewNewState, darkTheme = true)
}

@Preview(name = "Editing with photos")
@Composable
private fun EditorScreenEditPreview() {
    EditorScreenPreview(state = previewEditState, title = "Evening walk", content = "A quiet walk along the river.")
}

@Preview(name = "Editing with photos, dark")
@Composable
private fun EditorScreenEditDarkPreview() {
    EditorScreenPreview(
        state = previewEditState,
        title = "Evening walk",
        content = "A quiet walk along the river.",
        darkTheme = true,
    )
}

@Preview(name = "Loading")
@Composable
private fun EditorScreenLoadingPreview() {
    EditorScreenPreview(state = previewEditState.copy(isLoading = true))
}

@Preview(name = "Mood picker")
@Composable
private fun MoodPickerPreview() {
    LifeLogTheme {
        Surface { MoodPicker(selectedMood = Mood.HAPPY, onMoodSelect = {}) }
    }
}

@Preview(name = "Mood picker, dark")
@Composable
private fun MoodPickerDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        Surface { MoodPicker(selectedMood = Mood.SAD, onMoodSelect = {}) }
    }
}

@Preview(name = "Date dialog")
@Composable
private fun DateDialogPreview() {
    LifeLogTheme {
        DateDialog(
            dialog = EditorDateDialogUi(month = YearMonth.from(previewDate), selectedDate = previewDate.minusDays(3), today = previewDate),
            onAction = {},
        )
    }
}
