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
package com.bossmg.android.lifelog.feature.reminder.impl.data.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.bossmg.android.lifelog.feature.reminder.impl.data.datasource.ReminderPreferencesDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object ReminderStorageModule {
    /**
     * A singleton because DataStore allows one instance per file. The file is excluded from
     * backups in the app's backup rules: the alarm it describes is not restored with it.
     */
    @Provides
    @Singleton
    fun reminderPreferences(
        @ApplicationContext context: Context,
    ): ReminderPreferencesDataSource =
        ReminderPreferencesDataSource(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("reminder") },
        )
}
