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
package com.bossmg.android.lifelog.feature.journal.impl.domain.model

import assertk.assertThat
import assertk.assertions.containsExactly
import org.junit.jupiter.api.Test

class MoodTest {
    @Test
    fun entries_pickerOrder_matchesTheExistingApp() {
        assertThat(Mood.entries).containsExactly(
            Mood.MEMO,
            Mood.JOY,
            Mood.HAPPY,
            Mood.EXCITED,
            Mood.LOVE,
            Mood.PROUD,
            Mood.OKAY,
            Mood.WORRIED,
            Mood.TIRED,
            Mood.SAD,
            Mood.ANGRY,
            Mood.ANXIOUS,
            Mood.DISAPPOINTED,
            Mood.EXHAUSTED,
        )
    }

    @Test
    fun tone_eachMood_groupsAsTheExistingApp() {
        fun moodsOf(tone: MoodTone) = Mood.entries.filter { it.tone == tone }

        assertThat(moodsOf(MoodTone.MEMO)).containsExactly(Mood.MEMO)
        assertThat(moodsOf(MoodTone.POSITIVE)).containsExactly(Mood.JOY, Mood.HAPPY, Mood.EXCITED, Mood.LOVE, Mood.PROUD)
        assertThat(moodsOf(MoodTone.NEUTRAL)).containsExactly(Mood.OKAY, Mood.WORRIED, Mood.TIRED)
        assertThat(moodsOf(MoodTone.NEGATIVE))
            .containsExactly(Mood.SAD, Mood.ANGRY, Mood.ANXIOUS, Mood.DISAPPOINTED, Mood.EXHAUSTED)
    }
}
