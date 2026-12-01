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
package com.bossmg.android.lifelog.feature.reminder.impl.data

import com.bossmg.android.lifelog.feature.reminder.api.ReminderSettings
import com.bossmg.android.lifelog.feature.reminder.impl.data.datasource.ReminderPreferencesDataSource
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * [ReminderSettings] over the stored flag and an AlarmManager alarm.
 *
 * The flag is written first and the alarm follows only when the write succeeded, so the alarm
 * never disagrees with what [isEnabled] reports.
 */
internal class AlarmReminderSettings @Inject constructor(
    private val preferences: ReminderPreferencesDataSource,
    private val scheduler: AlarmManagerReminderScheduler,
) : ReminderSettings {
    override val isEnabled: Flow<Boolean> = preferences.isEnabled

    override suspend fun enable() {
        if (preferences.setEnabled(true)) scheduler.scheduleNext()
    }

    override suspend fun disable() {
        if (preferences.setEnabled(false)) scheduler.cancel()
    }
}
