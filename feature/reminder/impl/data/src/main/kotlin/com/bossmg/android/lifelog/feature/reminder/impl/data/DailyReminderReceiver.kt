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
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Woken by the reminder alarm: posts the reminder and arms the alarm for the next day. */
@AndroidEntryPoint
class DailyReminderReceiver : BroadcastReceiver() {
    @Inject internal lateinit var notifier: ReminderNotifier

    @Inject internal lateinit var scheduler: AlarmManagerReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        notifier.notifyDailyReminder()
        scheduler.scheduleNext()
    }
}
