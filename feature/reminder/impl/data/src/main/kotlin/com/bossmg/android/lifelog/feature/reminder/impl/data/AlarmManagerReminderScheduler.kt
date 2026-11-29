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

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject

/**
 * Sets the single alarm that wakes [DailyReminderReceiver] at the next reminder time.
 *
 * The alarm is exact while the user allows exact alarms (always below API 31) and inexact
 * otherwise. It is a one-shot that the receiver re-arms each day, so it stays at the same local
 * time across daylight saving changes instead of drifting with a fixed repeat interval.
 */
internal class AlarmManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock,
) {
    private val alarmManager: AlarmManager
        get() = checkNotNull(context.getSystemService<AlarmManager>())

    /** Schedules the next reminder, replacing any pending one. */
    fun scheduleNext() {
        val alarmManager = alarmManager
        val triggerAtMillis = nextReminderTriggerAt(ZonedDateTime.now(clock)).toInstant().toEpochMilli()
        val operation = reminderAlarmIntent()
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (exact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation)
        }
        Timber.d("Daily reminder scheduled (exact: %s)", exact)
    }

    /** Cancels the pending reminder, if any. */
    fun cancel() {
        alarmManager.cancel(reminderAlarmIntent())
    }

    // The same request code and target identify the alarm, so scheduling again replaces it.
    private fun reminderAlarmIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, DailyReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private companion object {
        const val REQUEST_CODE = 1001
    }
}
