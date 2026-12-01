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
package com.bossmg.android.lifelog.feature.settings.impl.data.datasource

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.IOException

/**
 * The one holder of the "settings" DataStore file, which stores the appearance the user picked.
 * DataStore allows a single instance per file, so the graph builds it once.
 *
 * The language is not stored here: the platform keeps the per-app language itself.
 */
internal class SettingsPreferencesDataSource(
    private val dataStore: DataStore<Preferences>,
) {
    /** The stored theme, then every change; [ThemePreference.SYSTEM] when it was never set or cannot be read. */
    val themePreference: Flow<ThemePreference> =
        dataStore.data
            .catch { e ->
                if (e !is IOException) throw e
                Timber.w("Reading the settings preferences failed: %s", e::class.simpleName)
                emit(emptyPreferences())
            }.map { preferences -> preferences[THEME].toThemePreference() }
            .distinctUntilChanged()

    /** Stores [preference]; when the file cannot be written the stored value stays as it was. */
    suspend fun setThemePreference(preference: ThemePreference): EmptyOutcome<DataError.Local> =
        try {
            dataStore.edit { preferences -> preferences[THEME] = preference.name }
            Outcome.Success(Unit)
        } catch (e: IOException) {
            Timber.w("Writing the settings preferences failed: %s", e::class.simpleName)
            Outcome.Failure(DataError.Local.UNKNOWN)
        }

    private companion object {
        val THEME = stringPreferencesKey("theme")
    }
}

/** A value written by a later version, or by hand, falls back to the default instead of failing. */
private fun String?.toThemePreference(): ThemePreference = ThemePreference.entries.firstOrNull { it.name == this } ?: ThemePreference.SYSTEM
