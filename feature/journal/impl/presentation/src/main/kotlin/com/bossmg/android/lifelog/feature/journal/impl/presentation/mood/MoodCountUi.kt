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
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood

/** How many entries use [mood], as one tile of the mood statistics. */
@Immutable
internal data class MoodCountUi(
    val mood: Mood,
    val count: Int,
    val isSelected: Boolean,
)

/** One tile per mood that occurs, in the mood picker's order. */
internal fun Map<Mood, Int>.toMoodCountUis(selectedMood: Mood?): List<MoodCountUi> =
    Mood.entries.mapNotNull { mood ->
        this[mood]?.let { count -> MoodCountUi(mood = mood, count = count, isSelected = mood == selectedMood) }
    }
