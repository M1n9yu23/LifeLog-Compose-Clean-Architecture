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
package com.bossmg.android.lifelog.feature.settings.impl.data.mapper

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class AppLanguageMapperTest {
    @Test
    fun toLanguageTags_system_isEmptySoTheAppFollowsTheDevice() {
        assertThat(AppLanguage.SYSTEM.toLanguageTags()).isEqualTo("")
    }

    @Test
    fun toLanguageTags_korean_isKo() {
        assertThat(AppLanguage.KOREAN.toLanguageTags()).isEqualTo("ko")
    }

    @Test
    fun toLanguageTags_english_isEn() {
        assertThat(AppLanguage.ENGLISH.toLanguageTags()).isEqualTo("en")
    }

    @Test
    fun appLanguageOf_noAppLocale_isSystem() {
        assertThat(appLanguageOf(null)).isEqualTo(AppLanguage.SYSTEM)
    }

    @Test
    fun appLanguageOf_untranslatedLanguage_isSystem() {
        assertThat(appLanguageOf("fr")).isEqualTo(AppLanguage.SYSTEM)
    }

    @ParameterizedTest
    @EnumSource(AppLanguage::class)
    fun appLanguageOf_tagWrittenForALanguage_readsTheSameLanguageBack(language: AppLanguage) {
        val firstLanguage = language.toLanguageTags().ifEmpty { null }

        assertThat(appLanguageOf(firstLanguage)).isEqualTo(language)
    }
}
