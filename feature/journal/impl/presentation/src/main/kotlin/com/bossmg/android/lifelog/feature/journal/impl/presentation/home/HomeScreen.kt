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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogSearchField
import com.bossmg.android.lifelog.core.designsystem.component.LoadingContent
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.EmptyContent
import com.bossmg.android.lifelog.feature.journal.impl.presentation.component.EntryCard
import java.time.LocalDate

/**
 * The entry list with search. Messages go to [snackbarHostState], the app's host, so they sit
 * above the app's bottom bar and floating action button. Without [onSettingsClick] the
 * settings button is hidden.
 */
@Composable
internal fun HomeRoot(
    onEntryClick: (String) -> Unit,
    onSettingsClick: (() -> Unit)?,
    snackbarHostState: SnackbarHostState,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    state.userMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message.resolve(context))
            viewModel.onAction(HomeAction.OnMessageShown)
        }
    }

    HomeScreen(
        state = state,
        searchFieldState = viewModel.searchFieldState,
        showSettingsButton = onSettingsClick != null,
        onAction = { action ->
            when (action) {
                is HomeAction.OnEntryClick -> onEntryClick(action.entryId)
                HomeAction.OnSettingsClick -> onSettingsClick?.invoke()
                else -> viewModel.onAction(action)
            }
        },
    )
}

@Composable
internal fun HomeScreen(
    state: HomeState,
    searchFieldState: TextFieldState,
    showSettingsButton: Boolean,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        LifeLogSearchField(
            state = searchFieldState,
            placeholder = stringResource(R.string.home_search_placeholder),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LifeLogTheme.spacing.screenMargin, vertical = LifeLogTheme.spacing.small),
            trailingContent = {
                if (searchFieldState.text.isNotEmpty()) {
                    IconButton(onClick = { onAction(HomeAction.OnClearSearchClick) }) {
                        Icon(
                            imageVector = LifeLogIcons.Close,
                            contentDescription = stringResource(R.string.home_cd_close_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (showSettingsButton) {
                    IconButton(onClick = { onAction(HomeAction.OnSettingsClick) }) {
                        Icon(
                            imageVector = LifeLogIcons.Settings,
                            contentDescription = stringResource(R.string.home_cd_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )

        Box(modifier = Modifier.weight(1f)) {
            if (state.isLoading) {
                LoadingContent()
                return@Box
            }
            when (val search = state.search) {
                HomeSearchUi.Inactive -> {
                    if (state.entries.isEmpty()) {
                        EmptyContent(
                            title = stringResource(R.string.home_empty_title),
                            body = stringResource(R.string.home_empty_body),
                        )
                    } else {
                        EntryList(entries = state.entries, onAction = onAction)
                    }
                }

                HomeSearchUi.BlankQuery -> {
                    SearchMessage(text = stringResource(R.string.home_search_hint))
                }

                is HomeSearchUi.Results -> {
                    if (search.entries.isEmpty()) {
                        SearchMessage(text = stringResource(R.string.home_search_empty, search.query))
                    } else {
                        EntryList(entries = search.entries, onAction = onAction)
                    }
                }

                // The snackbar explains the failure; the area stays empty.
                HomeSearchUi.Failed -> {
                    Unit
                }
            }
        }
    }
}

@Composable
private fun EntryList(
    entries: List<HomeEntryUi>,
    onAction: (HomeAction) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = LifeLogTheme.spacing.medium),
    ) {
        items(entries, key = { it.id }) { entry ->
            EntryCard(
                date = entry.date,
                title = entry.title,
                mood = entry.mood,
                thumbnailUri = entry.thumbnailUri,
                onClick = { onAction(HomeAction.OnEntryClick(entry.id)) },
                modifier = Modifier.padding(vertical = LifeLogTheme.spacing.small),
            )
        }
    }
}

@Composable
private fun SearchMessage(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(LifeLogTheme.spacing.section),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
    }
}

private val previewEntries =
    listOf(
        HomeEntryUi("1", LocalDate.of(2026, 11, 29), "Morning coffee", Mood.HAPPY, thumbnailUri = null),
        HomeEntryUi("2", LocalDate.of(2026, 11, 28), "Lunch break", Mood.TIRED, thumbnailUri = "content://photo/1"),
        HomeEntryUi("3", LocalDate.of(2026, 11, 27), "Evening walk", Mood.OKAY, thumbnailUri = null),
        HomeEntryUi("4", LocalDate.of(2026, 11, 26), "Groceries", Mood.MEMO, thumbnailUri = null),
    )

@Composable
private fun HomeScreenPreview(
    state: HomeState,
    query: String = "",
    darkTheme: Boolean = false,
) {
    LifeLogTheme(darkTheme = darkTheme) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(
                state = state,
                searchFieldState = TextFieldState(query),
                showSettingsButton = true,
                onAction = {},
            )
        }
    }
}

@Preview(name = "Loading")
@Composable
private fun HomeScreenLoadingPreview() {
    HomeScreenPreview(state = HomeState(isLoading = true))
}

@Preview(name = "Empty")
@Composable
private fun HomeScreenEmptyPreview() {
    HomeScreenPreview(state = HomeState(isLoading = false))
}

@Preview(name = "Empty, dark")
@Composable
private fun HomeScreenEmptyDarkPreview() {
    HomeScreenPreview(state = HomeState(isLoading = false), darkTheme = true)
}

@Preview(name = "Entries")
@Composable
private fun HomeScreenEntriesPreview() {
    HomeScreenPreview(state = HomeState(isLoading = false, entries = previewEntries))
}

@Preview(name = "Entries, dark")
@Composable
private fun HomeScreenEntriesDarkPreview() {
    HomeScreenPreview(state = HomeState(isLoading = false, entries = previewEntries), darkTheme = true)
}

@Preview(name = "Search results")
@Composable
private fun HomeScreenSearchResultsPreview() {
    HomeScreenPreview(
        state =
            HomeState(
                isLoading = false,
                entries = previewEntries,
                search = HomeSearchUi.Results(query = "walk", entries = previewEntries.takeLast(2)),
            ),
        query = "walk",
    )
}

@Preview(name = "Search without results")
@Composable
private fun HomeScreenNoResultsPreview() {
    HomeScreenPreview(
        state =
            HomeState(
                isLoading = false,
                entries = previewEntries,
                search = HomeSearchUi.Results(query = "piano", entries = emptyList()),
            ),
        query = "piano",
    )
}

@Preview(name = "Blank query")
@Composable
private fun HomeScreenBlankQueryPreview() {
    HomeScreenPreview(
        state = HomeState(isLoading = false, entries = previewEntries, search = HomeSearchUi.BlankQuery),
        query = " ",
    )
}
