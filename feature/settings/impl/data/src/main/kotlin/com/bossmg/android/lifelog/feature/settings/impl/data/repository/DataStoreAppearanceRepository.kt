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
package com.bossmg.android.lifelog.feature.settings.impl.data.repository

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.bossmg.android.lifelog.core.domain.DataError
import com.bossmg.android.lifelog.core.domain.EmptyOutcome
import com.bossmg.android.lifelog.feature.settings.api.AppearanceObserver
import com.bossmg.android.lifelog.feature.settings.api.ThemePreference
import com.bossmg.android.lifelog.feature.settings.impl.data.datasource.SettingsPreferencesDataSource
import com.bossmg.android.lifelog.feature.settings.impl.data.mapper.appLanguageOf
import com.bossmg.android.lifelog.feature.settings.impl.data.mapper.toLanguageTags
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import com.bossmg.android.lifelog.feature.settings.impl.domain.repository.AppearanceRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * The theme lives in the feature's DataStore file; the language is the platform's per-app
 * language, which AppCompat applies and persists on every API level (with the app's
 * `autoStoreLocales` service below API 33).
 *
 * Nothing is cached here, so the class holds no state and needs no scope: the language is read
 * from AppCompat on every call and can never disagree with what the screens show.
 */
internal class DataStoreAppearanceRepository @Inject constructor(
    private val preferences: SettingsPreferencesDataSource,
) : AppearanceRepository,
    AppearanceObserver {
    override val themePreference: Flow<ThemePreference> = preferences.themePreference

    override suspend fun setThemePreference(preference: ThemePreference): EmptyOutcome<DataError.Local> =
        preferences.setThemePreference(preference)

    override fun currentLanguage(): AppLanguage = appLanguageOf(AppCompatDelegate.getApplicationLocales()[0]?.language)

    override fun setLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.toLanguageTags()))
    }
}
