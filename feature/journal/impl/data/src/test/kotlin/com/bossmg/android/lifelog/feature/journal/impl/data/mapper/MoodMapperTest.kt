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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class MoodMapperTest {
    // The values the existing app stored locally and in the cloud copy; they must never change.
    private val storedKeys =
        mapOf(
            Mood.MEMO to "메모",
            Mood.JOY to "기쁨",
            Mood.HAPPY to "행복",
            Mood.EXCITED to "설렘",
            Mood.LOVE to "사랑",
            Mood.PROUD to "뿌듯함",
            Mood.OKAY to "무난함",
            Mood.WORRIED to "고민",
            Mood.TIRED to "피곤",
            Mood.SAD to "슬픔",
            Mood.ANGRY to "화남",
            Mood.ANXIOUS to "불안함",
            Mood.DISAPPOINTED to "실망함",
            Mood.EXHAUSTED to "피곤함",
        )

    // The values written before the keys lost their emoji prefix.
    private val emojiPrefixedValues =
        mapOf(
            "📝 메모" to Mood.MEMO,
            "😊 기쁨" to Mood.JOY,
            "🥰 행복" to Mood.HAPPY,
            "🤩 설렘" to Mood.EXCITED,
            "😍 사랑" to Mood.LOVE,
            "😎 뿌듯함" to Mood.PROUD,
            "😐 무난함" to Mood.OKAY,
            "🤔 고민" to Mood.WORRIED,
            "😴 피곤" to Mood.TIRED,
            "😢 슬픔" to Mood.SAD,
            "😡 화남" to Mood.ANGRY,
            "😰 불안함" to Mood.ANXIOUS,
            "😞 실망함" to Mood.DISAPPOINTED,
            "😩 피곤함" to Mood.EXHAUSTED,
        )

    @ParameterizedTest
    @EnumSource(Mood::class)
    fun storageKey_everyMood_isTheExistingKey(mood: Mood) {
        assertThat(mood.storageKey).isEqualTo(storedKeys.getValue(mood))
    }

    @ParameterizedTest
    @EnumSource(Mood::class)
    fun toMood_storageKey_roundTrips(mood: Mood) {
        assertThat(mood.storageKey.toMood()).isEqualTo(mood)
    }

    @Test
    fun toMood_emojiPrefixedValue_readsTheMood() {
        emojiPrefixedValues.forEach { (value, mood) ->
            assertThat(value.toMood(), name = value).isEqualTo(mood)
        }
    }

    @Test
    fun toMood_similarKeys_stayDistinct() {
        // "피곤" is a prefix of "피곤함"; a prefix or contains match would mix them up.
        assertThat("피곤".toMood()).isEqualTo(Mood.TIRED)
        assertThat("피곤함".toMood()).isEqualTo(Mood.EXHAUSTED)
        assertThat("😴 피곤".toMood()).isEqualTo(Mood.TIRED)
        assertThat("😩 피곤함".toMood()).isEqualTo(Mood.EXHAUSTED)
    }

    @Test
    fun toMood_surroundingWhitespace_isIgnored() {
        assertThat(" 행복 ".toMood()).isEqualTo(Mood.HAPPY)
    }

    @Test
    fun toMood_unknownValue_readsAsMemo() {
        assertThat("JOY".toMood()).isEqualTo(Mood.MEMO)
        assertThat("😊 Joy".toMood()).isEqualTo(Mood.MEMO)
    }

    @Test
    fun toMood_emptyValue_readsAsMemo() {
        assertThat("".toMood()).isEqualTo(Mood.MEMO)
    }

    @Test
    fun toMoodOrNull_emojiPrefixedValue_readsTheMood() {
        assertThat("😊 기쁨".toMoodOrNull()).isEqualTo(Mood.JOY)
    }

    @Test
    fun toMoodOrNull_unknownValue_isNull() {
        assertThat("JOY".toMoodOrNull()).isNull()
    }
}
