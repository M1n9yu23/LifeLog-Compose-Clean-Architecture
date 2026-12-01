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

import com.bossmg.android.lifelog.feature.settings.impl.domain.model.AppLanguage

/**
 * The BCP 47 language tags the platform's per-app language API takes for this language; empty
 * for [AppLanguage.SYSTEM], which clears the app's own choice.
 */
internal fun AppLanguage.toLanguageTags(): String =
    when (this) {
        AppLanguage.SYSTEM -> ""
        AppLanguage.KOREAN -> "ko"
        AppLanguage.ENGLISH -> "en"
    }

/**
 * The language the app shows, from the language of the first locale the app is set to, or
 * `null` when it has none of its own. A language the app has no translation for follows the system.
 */
internal fun appLanguageOf(firstLanguage: String?): AppLanguage =
    when (firstLanguage) {
        "ko" -> AppLanguage.KOREAN
        "en" -> AppLanguage.ENGLISH
        else -> AppLanguage.SYSTEM
    }
