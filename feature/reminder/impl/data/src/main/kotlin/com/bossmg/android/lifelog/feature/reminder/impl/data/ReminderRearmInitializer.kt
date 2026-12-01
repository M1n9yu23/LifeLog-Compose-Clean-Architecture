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

import android.content.Context
import androidx.startup.Initializer
import com.bossmg.android.lifelog.core.domain.ApplicationScope
import com.bossmg.android.lifelog.feature.reminder.impl.data.datasource.ReminderPreferencesDataSource
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Re-arms the reminder every time the app starts. A force stop clears the app's alarms without
 * telling it, and no broadcast arrives until the user opens the app again, so the toggle would
 * stay on while no reminder ever fires.
 *
 * App Startup runs this before `Application.onCreate`. The Hilt graph is built on first use, so
 * the entry point already works here; the work itself runs off the main thread.
 */
class ReminderRearmInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        val entryPoint = EntryPointAccessors.fromApplication(context.applicationContext, ReminderRearmEntryPoint::class.java)
        entryPoint.applicationScope().launch {
            val preferences = entryPoint.preferences()
            val notifier = entryPoint.notifier()
            val scheduler = entryPoint.scheduler()
            val rearmed =
                rearmReminderIfEnabled(
                    canPostNotifications = notifier::canPostNotifications,
                    isEnabled = { preferences.isEnabled.first() },
                    scheduleNext = scheduler::scheduleNext,
                )
            if (rearmed) Timber.i("Daily reminder re-armed at app start")
        }
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface ReminderRearmEntryPoint {
        fun preferences(): ReminderPreferencesDataSource

        fun notifier(): ReminderNotifier

        fun scheduler(): AlarmManagerReminderScheduler

        @ApplicationScope
        fun applicationScope(): CoroutineScope
    }
}
