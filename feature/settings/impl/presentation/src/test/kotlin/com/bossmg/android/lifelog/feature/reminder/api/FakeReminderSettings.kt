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

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** A [ReminderSettings] that stores the flag in memory. A gate, when set, suspends the call until the test completes it. */
class FakeReminderSettings : ReminderSettings {
    override val isEnabled: MutableStateFlow<Boolean> = MutableStateFlow(false)

    var gate: CompletableDeferred<Unit>? = null

    var enableCount: Int = 0
        private set

    var disableCount: Int = 0
        private set

    override suspend fun enable() {
        enableCount++
        gate?.await()
        isEnabled.value = true
    }

    override suspend fun disable() {
        disableCount++
        gate?.await()
        isEnabled.value = false
    }
}
