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

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import kotlinx.coroutines.launch

/**
 * The app's frame: the bottom navigation bar and the new-entry button on top-level screens,
 * and one snackbar host that every screen shares, so a message outlives the screen that raised it. This scaffold pads for
 * the system bars, so a screen that needs its own scaffold uses the zero-inset `LifeLogScaffold`.
 */
@Composable
fun LifeLogApp(appState: LifeLogAppState = rememberLifeLogAppState()) {
    val snackbarHostState = remember { SnackbarHostState() }
    // Messages from closed screens are shown in the app's scope, which outlives them.
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val currentTopLevelDestination = appState.currentTopLevelDestination

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentTopLevelDestination != null) {
                LifeLogNavigationBar(
                    currentDestination = currentTopLevelDestination,
                    onDestinationClick = appState::navigateToTopLevelDestination,
                )
            }
        },
        floatingActionButton = {
            if (currentTopLevelDestination != null) {
                FloatingActionButton(onClick = { appState.navigateToEditor(entryId = null) }) {
                    Icon(imageVector = LifeLogIcons.Add, contentDescription = stringResource(R.string.cd_new_entry))
                }
            }
        },
    ) { innerPadding ->
        LifeLogNavHost(
            appState = appState,
            snackbarHostState = snackbarHostState,
            onShowMessage = { message ->
                coroutineScope.launch { snackbarHostState.showSnackbar(message.resolve(context)) }
            },
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }
}

@Composable
private fun LifeLogNavigationBar(
    currentDestination: TopLevelDestination,
    onDestinationClick: (TopLevelDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = destination == currentDestination
            NavigationBarItem(
                selected = selected,
                onClick = { onDestinationClick(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        // The label names the item; a description on the icon would be read twice.
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = Color.Transparent,
                    ),
            )
        }
    }
}
