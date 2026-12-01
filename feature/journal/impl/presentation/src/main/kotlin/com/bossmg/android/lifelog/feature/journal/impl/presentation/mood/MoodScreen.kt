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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.mood

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogCard
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.EntryCard
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.MoodIcon
import com.bossmg.android.lifelog.feature.journal.impl.presentation.containerColor
import com.bossmg.android.lifelog.feature.journal.impl.presentation.labelRes
import com.bossmg.android.lifelog.feature.journal.impl.presentation.outlineColor
import java.time.LocalDate

/** The width of the outlines around the statistics panel and its tiles. */
private val OutlineWidth = 1.dp

/** The size of the mood icon in a statistics tile. */
private val TileIconSize = 24.dp

private const val TILES_PER_ROW = 2

/** Alpha of the outline around a tile that is not selected. */
private const val UNSELECTED_OUTLINE_ALPHA = 0.2f

/** Mood statistics and the entries of the selected mood. Messages go to the app's [snackbarHostState]. */
@Composable
internal fun MoodRoot(
    onEntryClick: (String) -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: MoodViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    state.userMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message.resolve(context))
            viewModel.onAction(MoodAction.OnMessageShown)
        }
    }

    MoodScreen(
        state = state,
        onAction = { action ->
            when (action) {
                is MoodAction.OnEntryClick -> onEntryClick(action.entryId)
                else -> viewModel.onAction(action)
            }
        },
    )
}

@Composable
internal fun MoodScreen(
    state: MoodState,
    onAction: (MoodAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(LifeLogTheme.spacing.medium),
    ) {
        item(key = "statistics", contentType = "statistics") {
            Column {
                Text(
                    text = stringResource(R.string.mood_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (state.moodCounts.isNotEmpty()) {
                    Spacer(Modifier.height(LifeLogTheme.spacing.screenMargin))
                    MoodCountsPanel(
                        moodCounts = state.moodCounts,
                        onMoodClick = { onAction(MoodAction.OnMoodClick(it)) },
                    )
                    Spacer(Modifier.height(LifeLogTheme.spacing.section))
                }
            }
        }

        items(state.entries, key = { it.id }, contentType = { "entry" }) { entry ->
            EntryCard(
                date = entry.date,
                title = entry.title,
                mood = entry.mood,
                thumbnailUri = entry.thumbnailUri,
                onClick = { onAction(MoodAction.OnEntryClick(entry.id)) },
                modifier = Modifier.padding(vertical = LifeLogTheme.spacing.small),
            )
        }
    }
}

/**
 * The tiles in two columns. A plain grid of rows rather than a lazy grid: there are at most
 * fourteen tiles, and a lazy grid cannot sit inside the screen's lazy list.
 */
@Composable
private fun MoodCountsPanel(
    moodCounts: List<MoodCountUi>,
    onMoodClick: (Mood) -> Unit,
) {
    LifeLogCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(LifeLogTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
        ) {
            moodCounts.chunked(TILES_PER_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small)) {
                    row.forEach { moodCount ->
                        MoodCountTile(
                            moodCount = moodCount,
                            onClick = { onMoodClick(moodCount.mood) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(TILES_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MoodCountTile(
    moodCount: MoodCountUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tone = moodCount.mood.tone
    val accent = tone.outlineColor
    val borderColor by animateColorAsState(
        targetValue = if (moodCount.isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = UNSELECTED_OUTLINE_ALPHA),
        label = "moodTileBorder",
    )
    val backgroundColor by animateColorAsState(
        targetValue = if (moodCount.isSelected) tone.containerColor else MaterialTheme.colorScheme.surfaceVariant,
        label = "moodTileBackground",
    )
    val shape = LifeLogTheme.shapes.medium

    Row(
        modifier =
            modifier
                .clip(shape)
                .border(OutlineWidth, borderColor, shape)
                .background(backgroundColor)
                .selectable(selected = moodCount.isSelected, onClick = onClick)
                .padding(horizontal = LifeLogTheme.spacing.screenMargin, vertical = LifeLogTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LifeLogTheme.spacing.small),
    ) {
        MoodIcon(
            mood = moodCount.mood,
            size = TileIconSize,
            tint = if (moodCount.isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(moodCount.mood.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                // Not the tone outline: it is too faint on the tone container to read.
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = moodCount.count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val previewCounts =
    listOf(
        MoodCountUi(Mood.MEMO, count = 1, isSelected = false),
        MoodCountUi(Mood.JOY, count = 2, isSelected = true),
        MoodCountUi(Mood.EXCITED, count = 1, isSelected = false),
        MoodCountUi(Mood.SAD, count = 3, isSelected = false),
        MoodCountUi(Mood.ANXIOUS, count = 2, isSelected = false),
    )

private val previewEntries =
    listOf(
        MoodEntryUi("1", LocalDate.of(2026, 11, 29), "Morning coffee", Mood.JOY, thumbnailUri = null),
        MoodEntryUi("2", LocalDate.of(2026, 11, 20), "Evening walk", Mood.JOY, thumbnailUri = "content://photo/1"),
    )

@Composable
private fun MoodScreenPreview(
    state: MoodState,
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MoodScreen(state = state, onAction = {})
        }
    }
}

@Preview(name = "No entries")
@Composable
private fun MoodScreenEmptyPreview() {
    MoodScreenPreview(state = MoodState(isLoading = false))
}

@Preview(name = "Nothing selected")
@Composable
private fun MoodScreenUnselectedPreview() {
    MoodScreenPreview(
        state = MoodState(isLoading = false, moodCounts = previewCounts.map { it.copy(isSelected = false) }),
    )
}

@Preview(name = "Mood selected")
@Composable
private fun MoodScreenSelectedPreview() {
    MoodScreenPreview(state = MoodState(isLoading = false, moodCounts = previewCounts, entries = previewEntries))
}

@Preview(name = "Mood selected, dark")
@Composable
private fun MoodScreenSelectedDarkPreview() {
    MoodScreenPreview(
        state = MoodState(isLoading = false, moodCounts = previewCounts, entries = previewEntries),
        darkTheme = true,
    )
}
