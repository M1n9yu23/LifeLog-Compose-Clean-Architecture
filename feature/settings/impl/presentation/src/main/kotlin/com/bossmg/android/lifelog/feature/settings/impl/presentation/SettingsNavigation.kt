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
package com.bossmg.android.lifelog.feature.settings.impl.presentation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.bossmg.android.lifelog.feature.settings.api.SettingsRoute
import com.bossmg.android.lifelog.feature.settings.impl.presentation.settings.SettingsRoot

/**
 * Registers the settings.
 *
 * @param navController closes the settings.
 * @param googleServerClientId the OAuth web client id Google ID tokens are issued for, from the
 *   app's build configuration; empty when the build has none.
 */
fun NavGraphBuilder.settingsGraph(
    navController: NavController,
    googleServerClientId: String,
) {
    composable<SettingsRoute> { entry ->
        SettingsRoot(
            googleServerClientId = googleServerClientId,
            onBack = {
                // Only while on top, so a second tap cannot pop the screen below.
                if (navController.currentBackStackEntry?.id == entry.id) navController.popBackStack()
            },
        )
    }
}
