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

import java.time.LocalDate

/**
 * An entry as the editor submits it. The data layer assigns the id of a new entry and every
 * timestamp, so neither depends on the screen.
 */
data class JournalEntryDraft(
    /** The entry being edited, or `null` for a new one. */
    val id: String?,
    val date: LocalDate,
    val title: String,
    val content: String,
    val mood: Mood,
    val photoUris: List<String>,
)
