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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bossmg.android.lifelog.feature.settings.api.AppearanceObserver
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The app-wide state the activity applies: the theme the user picked in the settings. */
@HiltViewModel
class AppViewModel @Inject constructor(
    appearanceObserver: AppearanceObserver,
) : ViewModel() {
    val state: StateFlow<AppState> =
        appearanceObserver.themePreference
            .map<ThemePreference, AppState> { AppState.Ready(it) }
            // Never keep the splash screen up because the preference could not be read.
            .catch { emit(AppState.Ready(ThemePreference.SYSTEM)) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), AppState.Loading)
}
