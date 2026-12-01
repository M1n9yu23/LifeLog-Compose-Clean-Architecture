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
package com.bossmg.android.lifelog

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import com.bossmg.android.lifelog.core.presentation.UiText
import com.bossmg.android.lifelog.feature.journal.api.HomeRoute
import com.bossmg.android.lifelog.feature.journal.impl.presentation.journalGraph
import com.bossmg.android.lifelog.feature.settings.impl.presentation.settingsGraph

/**
 * Every destination of the app, assembled from the features' graphs.
 *
 * @param onShowMessage shows a message on the app's snackbar, even after the screen that raised
 *   it has closed.
 */
@Composable
fun LifeLogNavHost(
    appState: LifeLogAppState,
    snackbarHostState: SnackbarHostState,
    onShowMessage: (UiText) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The OAuth web client Google ID tokens are issued for, generated from google-services.json.
    val googleServerClientId = stringResource(R.string.default_web_client_id)
    NavHost(
        navController = appState.navController,
        startDestination = HomeRoute,
        modifier = modifier,
    ) {
        journalGraph(
            navController = appState.navController,
            snackbarHostState = snackbarHostState,
            onShowMessage = onShowMessage,
            onEntryClick = appState::navigateToEditor,
            onSettingsClick = appState::navigateToSettings,
        )
        settingsGraph(
            navController = appState.navController,
            googleServerClientId = googleServerClientId,
        )
    }
}
