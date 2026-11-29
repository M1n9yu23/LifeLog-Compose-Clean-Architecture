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
import androidx.datastore.preferences.core.emptyPreferences
import app.cash.turbine.test
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.IOException

class ReminderPreferencesDataSourceTest {
    private val dataStore = FakePreferencesDataStore()
    private val dataSource = ReminderPreferencesDataSource(dataStore)

    @Test
    fun isEnabled_nothingStored_emitsFalse() =
        runTest {
            assertThat(dataSource.isEnabled.first()).isFalse()
        }

    @Test
    fun setEnabled_true_storesAndEmitsTrue() =
        runTest {
            val stored = dataSource.setEnabled(true)

            assertThat(stored).isTrue()
            assertThat(dataSource.isEnabled.first()).isTrue()
        }

    @Test
    fun setEnabled_falseAfterTrue_emitsFalse() =
        runTest {
            dataSource.setEnabled(true)

            val stored = dataSource.setEnabled(false)

            assertThat(stored).isTrue()
            assertThat(dataSource.isEnabled.first()).isFalse()
        }

    @Test
    fun isEnabled_valueChanges_emitsEachDistinctValue() =
        runTest {
            dataSource.isEnabled.test {
                assertThat(awaitItem()).isFalse()

                dataSource.setEnabled(true)
                assertThat(awaitItem()).isTrue()

                dataSource.setEnabled(true)
                expectNoEvents()

                dataSource.setEnabled(false)
                assertThat(awaitItem()).isFalse()
            }
        }

    @Test
    fun isEnabled_readFailsWithIoException_emitsFalse() =
        runTest {
            dataSource.setEnabled(true)
            dataStore.readFailure = IOException("unreadable")

            assertThat(dataSource.isEnabled.first()).isFalse()
        }

    @Test
    fun isEnabled_readFailsWithOtherException_rethrows() =
        runTest {
            dataStore.readFailure = IllegalStateException("bug")

            assertFailure { dataSource.isEnabled.first() }.isInstanceOf(IllegalStateException::class)
        }

    @Test
    fun setEnabled_writeFails_returnsFalseAndKeepsStoredValue() =
        runTest {
            dataSource.setEnabled(true)
            dataStore.writeFailure = IOException("disk full")

            val stored = dataSource.setEnabled(false)

            assertThat(stored).isFalse()
            assertThat(dataSource.isEnabled.first()).isTrue()
        }
}

/** In-memory DataStore that fails the way the file-backed one does. */
private class FakePreferencesDataStore : DataStore<Preferences> {
    private val preferences = MutableStateFlow(emptyPreferences())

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
