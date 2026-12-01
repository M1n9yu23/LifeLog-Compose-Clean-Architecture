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
package com.bossmg.android.lifelog.feature.settings.api

import kotlinx.coroutines.flow.Flow

/** The appearance the user picked in the settings, for the app to apply. */
interface AppearanceObserver {
    /**
     * The stored theme preference first, then every change. [ThemePreference.SYSTEM] when nothing
     * is stored or the stored value cannot be read.
     */
    val themePreference: Flow<ThemePreference>
}
