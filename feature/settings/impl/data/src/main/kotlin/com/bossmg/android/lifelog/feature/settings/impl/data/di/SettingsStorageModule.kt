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
package com.bossmg.android.lifelog.feature.settings.impl.data.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.bossmg.android.lifelog.feature.settings.impl.data.datasource.SettingsPreferencesDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object SettingsStorageModule {
    /**
     * A singleton because DataStore allows one instance per file. Unlike the journal and the
     * reminder files, this one is backed up: a restored theme is still right on a new device.
     */
    @Provides
    @Singleton
    fun settingsPreferences(
        @ApplicationContext context: Context,
    ): SettingsPreferencesDataSource =
        SettingsPreferencesDataSource(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") },
        )
}
