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

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.bossmg.android.lifelog.feature.settings.api.FakeAppearanceObserver
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    private val appearanceObserver = FakeAppearanceObserver()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): AppViewModel {
        val viewModel = AppViewModel(appearanceObserver)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        return viewModel
    }

    @Test
    fun state_preferenceNotReadYet_isLoading() =
        runTest {
            assertThat(viewModel().state.value).isEqualTo(AppState.Loading)
        }

    @Test
    fun state_storedPreference_isReadyWithIt() =
        runTest {
            appearanceObserver.preferences.emit(ThemePreference.DARK)

            assertThat(viewModel().state.value).isEqualTo(AppState.Ready(ThemePreference.DARK))
        }

    @Test
    fun state_preferenceChanges_followsIt() =
        runTest {
            appearanceObserver.preferences.emit(ThemePreference.DARK)
            val viewModel = viewModel()

            appearanceObserver.preferences.emit(ThemePreference.LIGHT)

            assertThat(viewModel.state.value).isEqualTo(AppState.Ready(ThemePreference.LIGHT))
        }

    @Test
    fun state_readFails_isReadyWithTheSystemTheme() =
        runTest {
            appearanceObserver.readFailure = IOException("unreadable")

            assertThat(viewModel().state.value).isEqualTo(AppState.Ready(ThemePreference.SYSTEM))
        }
}
