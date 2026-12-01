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
package com.bossmg.android.lifelog.feature.settings.impl.domain.repository

import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import kotlinx.coroutines.flow.Flow

/** How the app looks: its theme and its language. */
interface AppearanceRepository {
    /** The stored theme preference first, then every change; [ThemePreference.SYSTEM] when none can be read. */
    val themePreference: Flow<ThemePreference>

    /** Stores [preference]; on failure the stored value and [themePreference] stay as they were. */
    suspend fun setThemePreference(preference: ThemePreference): EmptyOutcome<DataError.Local>

    /**
     * The language the app is shown in now. The platform keeps it, and the user can also change
     * it in the system settings, so it is read on every call rather than cached.
     */
    fun currentLanguage(): AppLanguage

    /**
     * Shows the app in [language] from now on. The platform stores the choice and reconfigures
     * the running screens, so call it on the main thread, from a user action.
     */
    fun setLanguage(language: AppLanguage)
}
