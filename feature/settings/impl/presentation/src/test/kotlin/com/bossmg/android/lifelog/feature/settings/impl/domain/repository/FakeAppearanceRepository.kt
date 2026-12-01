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
import com.bossmg.android.lifelog.core.domain.Outcome
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow

/** An [AppearanceRepository] in memory; [setThemeOutcome] makes theme writes fail. */
class FakeAppearanceRepository : AppearanceRepository {
    override val themePreference: MutableStateFlow<ThemePreference> = MutableStateFlow(ThemePreference.SYSTEM)

    var setThemeOutcome: EmptyOutcome<DataError.Local> = Outcome.Success(Unit)

    /** The language the platform reports; tests change it to simulate the system settings. */
    var platformLanguage: AppLanguage = AppLanguage.SYSTEM

    /** Every language applied through [setLanguage], in call order. */
    val appliedLanguages = mutableListOf<AppLanguage>()

    override suspend fun setThemePreference(preference: ThemePreference): EmptyOutcome<DataError.Local> {
        val outcome = setThemeOutcome
        if (outcome is Outcome.Success) themePreference.value = preference
        return outcome
    }

    override fun currentLanguage(): AppLanguage = platformLanguage

    override fun setLanguage(language: AppLanguage) {
        appliedLanguages += language
        platformLanguage = language
    }
}
