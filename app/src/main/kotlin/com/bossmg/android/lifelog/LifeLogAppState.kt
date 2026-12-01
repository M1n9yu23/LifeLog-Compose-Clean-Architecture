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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bossmg.android.lifelog.feature.journal.api.EditorRoute
import com.bossmg.android.lifelog.feature.settings.api.SettingsRoute

@Composable
fun rememberLifeLogAppState(navController: NavHostController = rememberNavController()): LifeLogAppState =
    remember(navController) { LifeLogAppState(navController) }

/** Where the app is and how it moves between its screens. */
@Stable
class LifeLogAppState(
    val navController: NavHostController,
) {
    val currentDestination: NavDestination?
        @Composable get() {
            val currentEntry by navController.currentBackStackEntryAsState()
            return currentEntry?.destination
        }

    /**
     * The bottom-bar destination being shown, or `null` on any other screen. Before the
     * navigation host has placed its first destination this is the start destination, so the
     * bottom bar does not pop in after the first frame.
     */
    val currentTopLevelDestination: TopLevelDestination?
        @Composable get() {
            val destination = currentDestination ?: return TopLevelDestination.HOME
            return TopLevelDestination.entries.firstOrNull { destination.hasRoute(it.route::class) }
        }

    /**
     * Switches tabs: one copy of each tab on the back stack, the tab left behind keeps its
     * state, and back from any tab returns to the start destination.
     */
    fun navigateToTopLevelDestination(destination: TopLevelDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    /** Opens the editor for [entryId], or for a new entry when it is `null`. */
    fun navigateToEditor(entryId: String?) {
        navController.navigate(EditorRoute(entryId))
    }

    /** Opens the settings; a second tap while they open does not stack another copy. */
    fun navigateToSettings() {
        navController.navigate(SettingsRoute) { launchSingleTop = true }
    }
}
