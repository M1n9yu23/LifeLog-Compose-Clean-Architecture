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
package com.bossmg.android.lifelog.feature.reminder.impl.data.datasource

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import timber.log.Timber
import java.io.IOException

/**
 * The one holder of the "reminder" DataStore file, which stores whether the user turned the
 * daily reminder on. DataStore allows a single instance per file, so the graph builds it once.
 */
internal class ReminderPreferencesDataSource(
    private val dataStore: DataStore<Preferences>,
) {
    /** The stored flag, then every change; `false` when it was never set or cannot be read. */
    val isEnabled: Flow<Boolean> =
        dataStore.data
            .catch { e ->
                if (e !is IOException) throw e
                Timber.w("Reading the reminder preferences failed: %s", e::class.simpleName)
                emit(emptyPreferences())
            }
            .map { preferences -> preferences[ENABLED] ?: false }
            .distinctUntilChanged()

    /** Stores [enabled]. Returns `false`, leaving the stored value as it was, when the file cannot be written. */
    suspend fun setEnabled(enabled: Boolean): Boolean =
        try {
            dataStore.edit { preferences -> preferences[ENABLED] = enabled }
            true
        } catch (e: IOException) {
            Timber.w("Writing the reminder preferences failed: %s", e::class.simpleName)
            false
        }

    private companion object {
        val ENABLED = booleanPreferencesKey("enabled")
    }
}
