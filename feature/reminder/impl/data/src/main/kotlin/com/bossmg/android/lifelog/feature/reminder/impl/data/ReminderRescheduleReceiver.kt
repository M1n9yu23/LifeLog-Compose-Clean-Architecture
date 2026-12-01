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

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bossmg.android.lifelog.core.domain.ApplicationScope
import com.bossmg.android.lifelog.feature.reminder.impl.data.datasource.ReminderPreferencesDataSource
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Re-arms the reminder after a reboot, which clears every alarm, and after the clock or time zone
 * changes, because the alarm is set in wall-clock time.
 *
 * It does so only while the user has the reminder on and notifications are allowed; otherwise
 * the reminder stays unarmed until it is turned on again.
 */
@AndroidEntryPoint
class ReminderRescheduleReceiver : BroadcastReceiver() {
    @Inject internal lateinit var preferences: ReminderPreferencesDataSource

    @Inject internal lateinit var notifier: ReminderNotifier

    @Inject internal lateinit var scheduler: AlarmManagerReminderScheduler

    @Inject @ApplicationScope
    internal lateinit var applicationScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action !in RESCHEDULE_ACTIONS) return

        // Reading the stored flag suspends; goAsync keeps the broadcast alive until it is done.
        val pendingResult = goAsync()
        applicationScope.launch {
            try {
                val rearmed =
                    rearmReminderIfEnabled(
                        canPostNotifications = notifier::canPostNotifications,
                        isEnabled = { preferences.isEnabled.first() },
                        scheduleNext = scheduler::scheduleNext,
                    )
                if (rearmed) Timber.i("Daily reminder rescheduled after %s", action)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val RESCHEDULE_ACTIONS =
            setOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )
    }
}
