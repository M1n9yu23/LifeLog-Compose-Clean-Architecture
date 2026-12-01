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
package com.bossmg.android.lifelog.feature.journal.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The journal's destinations. Each route pins its serial name, so moving a class to another
 * package or module does not change the route string Navigation stores.
 */
@Serializable
sealed interface JournalRoute

/** The list of entries, newest first, with search. */
@Serializable
@SerialName("journal.home")
data object HomeRoute : JournalRoute

/** A month grid with the entries of the selected day. */
@Serializable
@SerialName("journal.calendar")
data object CalendarRoute : JournalRoute

/** How often each mood occurs, and the entries of one mood. */
@Serializable
@SerialName("journal.mood")
data object MoodRoute : JournalRoute

/** Every photo attached to an entry. */
@Serializable
@SerialName("journal.gallery")
data object GalleryRoute : JournalRoute

/** Writes a new entry when [entryId] is null, otherwise edits that entry. */
@Serializable
@SerialName("journal.editor")
data class EditorRoute(val entryId: String? = null) : JournalRoute
