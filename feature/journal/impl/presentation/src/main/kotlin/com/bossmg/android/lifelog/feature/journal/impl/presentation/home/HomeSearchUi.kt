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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.home

import androidx.compose.runtime.Immutable

/** What the home screen shows for the text in its search field. */
@Immutable
internal sealed interface HomeSearchUi {
    /** The field is empty: the screen lists every entry. */
    data object Inactive : HomeSearchUi

    /** Only whitespace was typed: nothing is searched, the screen asks for a keyword. */
    data object BlankQuery : HomeSearchUi

    /** The entries matching [query], best match first; empty when nothing matches. */
    @Immutable
    data class Results(
        val query: String,
        val entries: List<HomeEntryUi>,
    ) : HomeSearchUi

    /** The search could not run; a message tells the user why. */
    data object Failed : HomeSearchUi
}
