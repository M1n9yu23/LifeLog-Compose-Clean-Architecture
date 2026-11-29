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

import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * The first moment strictly after [now] at which the local time in [now]'s zone is [at]: today
 * while [at] is still ahead, otherwise tomorrow.
 *
 * It is built from the local date rather than by adding 24 hours, so the reminder keeps its
 * wall-clock time across daylight saving changes. A time skipped by a DST gap resolves to the
 * same distance after the gap (02:30 on a spring-forward night becomes 03:30); a time repeated by
 * an overlap resolves to its earlier occurrence.
 */
internal fun nextReminderTriggerAt(now: ZonedDateTime, at: LocalTime = LocalTime.of(8, 0)): ZonedDateTime {
    val today = now.toLocalDate().atTime(at).atZone(now.zone)
    return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(at).atZone(now.zone)
}
