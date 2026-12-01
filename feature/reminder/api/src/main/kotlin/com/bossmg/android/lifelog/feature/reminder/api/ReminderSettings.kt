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
package com.bossmg.android.lifelog.feature.reminder.api

import kotlinx.coroutines.flow.Flow

/**
 * The daily morning reminder notification, which stays off until the user turns it on.
 *
 * The reminder feature owns both the stored flag and the alarm behind it: turning the reminder on
 * or off here also schedules or cancels the alarm, so callers never deal with scheduling.
 */
interface ReminderSettings {
    /**
     * Whether the user turned the reminder on: the stored value first, then every change.
     * `false` until [enable] has been called, and whenever the stored value cannot be read.
     */
    val isEnabled: Flow<Boolean>

    /**
     * Stores the reminder as on and schedules the next one. Calling it while already on is safe
     * and re-arms the alarm.
     *
     * It does not request the notification permission: on API 33+ the caller asks for
     * `POST_NOTIFICATIONS` first. Without that permission the reminder posts nothing.
     *
     * If the flag cannot be stored, nothing is scheduled and [isEnabled] keeps emitting the
     * stored value, so a toggle bound to it shows what actually happened.
     */
    suspend fun enable()

    /**
     * Stores the reminder as off and cancels the pending alarm. Like [enable], it changes nothing
     * when the flag cannot be stored.
     */
    suspend fun disable()
}
