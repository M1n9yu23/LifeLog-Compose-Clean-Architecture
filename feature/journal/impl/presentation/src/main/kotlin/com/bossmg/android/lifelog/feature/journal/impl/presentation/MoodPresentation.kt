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
package com.bossmg.android.lifelog.feature.journal.impl.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.MoodTone

// How a mood looks on screen. Every journal screen reads its icon, label and tone colors from
// here, so a mood is presented the same way everywhere.

/** The icon drawn for this mood. */
internal val Mood.icon: ImageVector
    get() =
        when (this) {
            Mood.MEMO -> LifeLogIcons.Pencil
            Mood.JOY -> LifeLogIcons.FaceVerySatisfied
            Mood.HAPPY -> LifeLogIcons.Heart
            Mood.EXCITED -> LifeLogIcons.Star
            Mood.LOVE -> LifeLogIcons.HeartOutline
            Mood.PROUD -> LifeLogIcons.Trophy
            Mood.OKAY -> LifeLogIcons.FaceNeutral
            Mood.WORRIED -> LifeLogIcons.QuestionMark
            Mood.TIRED -> LifeLogIcons.Bed
            Mood.SAD -> LifeLogIcons.FaceDissatisfied
            Mood.ANGRY -> LifeLogIcons.FaceVeryDissatisfied
            Mood.ANXIOUS -> LifeLogIcons.Warning
            Mood.DISAPPOINTED -> LifeLogIcons.ThumbDown
            Mood.EXHAUSTED -> LifeLogIcons.Moon
        }

/** The user-facing name of this mood. */
@get:StringRes
internal val Mood.labelRes: Int
    get() =
        when (this) {
            Mood.MEMO -> R.string.mood_label_memo
            Mood.JOY -> R.string.mood_label_joy
            Mood.HAPPY -> R.string.mood_label_happy
            Mood.EXCITED -> R.string.mood_label_excited
            Mood.LOVE -> R.string.mood_label_love
            Mood.PROUD -> R.string.mood_label_proud
            Mood.OKAY -> R.string.mood_label_okay
            Mood.WORRIED -> R.string.mood_label_worried
            Mood.TIRED -> R.string.mood_label_tired
            Mood.SAD -> R.string.mood_label_sad
            Mood.ANGRY -> R.string.mood_label_angry
            Mood.ANXIOUS -> R.string.mood_label_anxious
            Mood.DISAPPOINTED -> R.string.mood_label_disappointed
            Mood.EXHAUSTED -> R.string.mood_label_exhausted
        }

/** The background of content written in this tone, such as an entry card. */
internal val MoodTone.containerColor: Color
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            MoodTone.POSITIVE -> LifeLogTheme.toneColors.positiveContainer
            MoodTone.NEUTRAL -> LifeLogTheme.toneColors.neutralContainer
            MoodTone.NEGATIVE -> LifeLogTheme.toneColors.negativeContainer
            MoodTone.MEMO -> LifeLogTheme.toneColors.informativeContainer
        }

/** The accent of this tone: the border and tint of a selected mood. */
internal val MoodTone.outlineColor: Color
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            MoodTone.POSITIVE -> LifeLogTheme.toneColors.positiveOutline
            MoodTone.NEUTRAL -> LifeLogTheme.toneColors.neutralOutline
            MoodTone.NEGATIVE -> LifeLogTheme.toneColors.negativeOutline
            MoodTone.MEMO -> LifeLogTheme.toneColors.informativeOutline
        }
