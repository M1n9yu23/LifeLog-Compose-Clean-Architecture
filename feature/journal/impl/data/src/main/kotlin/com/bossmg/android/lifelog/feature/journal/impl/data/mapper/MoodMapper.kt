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
package com.bossmg.android.lifelog.feature.journal.impl.data.mapper

import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood

/**
 * The value stored for a mood, locally and in the cloud copy. These are the keys the existing
 * app wrote, so entries already in the cloud keep their mood; they are storage values, never
 * labels shown on screen.
 */
internal val Mood.storageKey: String
    get() =
        when (this) {
            Mood.MEMO -> "메모"
            Mood.JOY -> "기쁨"
            Mood.HAPPY -> "행복"
            Mood.EXCITED -> "설렘"
            Mood.LOVE -> "사랑"
            Mood.PROUD -> "뿌듯함"
            Mood.OKAY -> "무난함"
            Mood.WORRIED -> "고민"
            Mood.TIRED -> "피곤"
            Mood.SAD -> "슬픔"
            Mood.ANGRY -> "화남"
            Mood.ANXIOUS -> "불안함"
            Mood.DISAPPOINTED -> "실망함"
            Mood.EXHAUSTED -> "피곤함"
        }

private val moodsByStorageKey: Map<String, Mood> = Mood.entries.associateBy { it.storageKey }

/**
 * The mood a stored value names, or `null` when it names none. Older app versions stored an emoji
 * before the key ("😊 기쁨"), so the part after the last space is tried too.
 */
internal fun String.toMoodOrNull(): Mood? {
    val value = trim()
    return moodsByStorageKey[value] ?: moodsByStorageKey[value.substringAfterLast(' ')]
}

/** The mood a stored value names (see [toMoodOrNull]); anything unknown reads as [Mood.MEMO] rather than dropping the entry. */
internal fun String.toMood(): Mood = toMoodOrNull() ?: Mood.MEMO
