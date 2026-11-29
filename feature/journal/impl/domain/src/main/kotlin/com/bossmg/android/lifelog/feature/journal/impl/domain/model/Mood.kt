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

/** The mood an entry is written in. The declaration order is the order the mood picker shows. */
enum class Mood(val tone: MoodTone) {
    MEMO(MoodTone.MEMO),
    JOY(MoodTone.POSITIVE),
    HAPPY(MoodTone.POSITIVE),
    EXCITED(MoodTone.POSITIVE),
    LOVE(MoodTone.POSITIVE),
    PROUD(MoodTone.POSITIVE),
    OKAY(MoodTone.NEUTRAL),
    WORRIED(MoodTone.NEUTRAL),
    TIRED(MoodTone.NEUTRAL),
    SAD(MoodTone.NEGATIVE),
    ANGRY(MoodTone.NEGATIVE),
    ANXIOUS(MoodTone.NEGATIVE),
    DISAPPOINTED(MoodTone.NEGATIVE),
    EXHAUSTED(MoodTone.NEGATIVE),
}
