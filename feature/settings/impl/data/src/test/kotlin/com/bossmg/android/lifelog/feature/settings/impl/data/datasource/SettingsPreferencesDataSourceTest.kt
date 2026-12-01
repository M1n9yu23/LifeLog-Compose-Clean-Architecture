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
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.io.IOException

class SettingsPreferencesDataSourceTest {
    private val dataStore = FakePreferencesDataStore()
    private val dataSource = SettingsPreferencesDataSource(dataStore)

    @Test
    fun themePreference_nothingStored_emitsSystem() =
        runTest {
            assertThat(dataSource.themePreference.first()).isEqualTo(ThemePreference.SYSTEM)
        }

    @ParameterizedTest
    @EnumSource(ThemePreference::class)
    fun setThemePreference_eachValue_storesAndEmitsIt(preference: ThemePreference) =
        runTest {
            val outcome = dataSource.setThemePreference(preference)

            assertThat(outcome).isEqualTo(Outcome.Success(Unit))
            assertThat(dataSource.themePreference.first()).isEqualTo(preference)
        }

    @Test
    fun themePreference_valueChanges_emitsEachDistinctValue() =
        runTest {
            dataSource.themePreference.test {
                assertThat(awaitItem()).isEqualTo(ThemePreference.SYSTEM)

                dataSource.setThemePreference(ThemePreference.DARK)
                assertThat(awaitItem()).isEqualTo(ThemePreference.DARK)

                dataSource.setThemePreference(ThemePreference.DARK)
                expectNoEvents()

                dataSource.setThemePreference(ThemePreference.LIGHT)
                assertThat(awaitItem()).isEqualTo(ThemePreference.LIGHT)
            }
        }

    @Test
    fun themePreference_unknownStoredValue_emitsSystem() =
        runTest {
            dataStore.preferences.value = mutablePreferencesOf(stringPreferencesKey("theme") to "SEPIA")

            assertThat(dataSource.themePreference.first()).isEqualTo(ThemePreference.SYSTEM)
        }

    @Test
    fun themePreference_readFailsWithIoException_emitsSystem() =
        runTest {
            dataSource.setThemePreference(ThemePreference.DARK)
            dataStore.readFailure = IOException("unreadable")

            assertThat(dataSource.themePreference.first()).isEqualTo(ThemePreference.SYSTEM)
        }

    @Test
    fun themePreference_readFailsWithOtherException_rethrows() =
        runTest {
            dataStore.readFailure = IllegalStateException("bug")

            assertFailure { dataSource.themePreference.first() }.isInstanceOf(IllegalStateException::class)
        }

    @Test
    fun setThemePreference_writeFails_returnsLocalErrorAndKeepsStoredValue() =
        runTest {
            dataSource.setThemePreference(ThemePreference.DARK)
            dataStore.writeFailure = IOException("disk full")

            val outcome = dataSource.setThemePreference(ThemePreference.LIGHT)

            assertThat(outcome).isEqualTo(Outcome.Failure(DataError.Local.UNKNOWN))
            assertThat(dataSource.themePreference.first()).isEqualTo(ThemePreference.DARK)
        }
}

/** In-memory DataStore that fails the way the file-backed one does. */
private class FakePreferencesDataStore : DataStore<Preferences> {
    val preferences = MutableStateFlow(emptyPreferences())

    var readFailure: Throwable? = null
    var writeFailure: IOException? = null

    override val data: Flow<Preferences> =
        flow {
            readFailure?.let { throw it }
            emitAll(preferences)
        }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        writeFailure?.let { throw it }
        return transform(preferences.value).also { preferences.value = it }
    }
}
