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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ReminderRearmTest {
    private var scheduleCount = 0
    private var flagReads = 0

    private suspend fun rearm(
        canPost: Boolean,
        enabled: Boolean,
    ): Boolean =
        rearmReminderIfEnabled(
            canPostNotifications = { canPost },
            isEnabled = {
                flagReads++
                enabled
            },
            scheduleNext = { scheduleCount++ },
        )

    @Test
    fun rearm_enabledAndAllowed_schedulesOnce() =
        runTest {
            val rearmed = rearm(canPost = true, enabled = true)

            assertThat(rearmed).isTrue()
            assertThat(scheduleCount).isEqualTo(1)
        }

    @Test
    fun rearm_turnedOff_schedulesNothing() =
        runTest {
            val rearmed = rearm(canPost = true, enabled = false)

            assertThat(rearmed).isFalse()
            assertThat(scheduleCount).isEqualTo(0)
        }

    @Test
    fun rearm_notificationsNotAllowed_schedulesNothingAndSkipsTheFlag() =
        runTest {
            val rearmed = rearm(canPost = false, enabled = true)

            assertThat(rearmed).isFalse()
            assertThat(scheduleCount).isEqualTo(0)
            assertThat(flagReads).isEqualTo(0)
        }

    @Test
    fun rearm_everyStart_schedulesEachTime() =
        runTest {
            rearm(canPost = true, enabled = true)
            rearm(canPost = true, enabled = true)

            // The scheduler replaces the pending alarm, so repeating this is harmless.
            assertThat(scheduleCount).isEqualTo(2)
        }
}
