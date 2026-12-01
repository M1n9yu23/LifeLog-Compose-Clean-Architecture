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

/**
 * Arms the reminder alarm again when the user has the reminder on and notifications are allowed,
 * and returns whether it did. Otherwise the reminder stays unarmed until it is turned on again.
 *
 * Scheduling replaces any pending alarm for the same time, so calling this while the alarm is
 * still set changes nothing. The stored flag is read only when notifications are allowed.
 */
internal suspend fun rearmReminderIfEnabled(
    canPostNotifications: () -> Boolean,
    isEnabled: suspend () -> Boolean,
    scheduleNext: () -> Unit,
): Boolean {
    if (!canPostNotifications() || !isEnabled()) return false
    scheduleNext()
    return true
}
