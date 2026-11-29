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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.mood

import androidx.compose.runtime.Immutable
import com.bossmg.android.lifelog.core.presentation.UiText

@Immutable
internal data class MoodState(
    /** True until the counts and the entries have loaded once. */
    val isLoading: Boolean = true,
    /** One tile per mood that occurs; at most one is selected. */
    val moodCounts: List<MoodCountUi> = emptyList(),
    /** The entries of the selected mood, newest first; empty while no mood is selected. */
    val entries: List<MoodEntryUi> = emptyList(),
    /** A message to show once; cleared by [MoodAction.OnMessageShown]. */
    val userMessage: UiText? = null,
)
