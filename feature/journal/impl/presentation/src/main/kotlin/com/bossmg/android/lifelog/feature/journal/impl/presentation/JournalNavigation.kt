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
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.bossmg.android.lifelog.feature.journal.api.CalendarRoute
import com.bossmg.android.lifelog.feature.journal.api.GalleryRoute
import com.bossmg.android.lifelog.feature.journal.api.HomeRoute
import com.bossmg.android.lifelog.feature.journal.api.MoodRoute
import com.bossmg.android.lifelog.feature.journal.impl.presentation.calendar.CalendarRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.gallery.GalleryRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.home.HomeRoot
import com.bossmg.android.lifelog.feature.journal.impl.presentation.mood.MoodRoot

/**
 * Registers the journal's destinations.
 *
 * @param snackbarHostState the app's host. The journal's top-level screens share the app's
 *   scaffold, so their messages are shown there, above its bottom bar.
 * @param onEntryClick opens the entry with the given id.
 * @param onSettingsClick opens the settings; while it is `null` the home screen shows no
 *   settings button.
 */
fun NavGraphBuilder.journalGraph(
    snackbarHostState: SnackbarHostState,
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
}
