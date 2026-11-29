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

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import org.junit.jupiter.api.Test

class JournalRouteTest {
    // Navigation builds the route string from the serial name; changing one breaks saved back stacks.
    @Test
    fun serialNames_everyRoute_staysPinned() {
        assertThat(HomeRoute.serializer().descriptor.serialName).isEqualTo("journal.home")
        assertThat(CalendarRoute.serializer().descriptor.serialName).isEqualTo("journal.calendar")
        assertThat(MoodRoute.serializer().descriptor.serialName).isEqualTo("journal.mood")
        assertThat(GalleryRoute.serializer().descriptor.serialName).isEqualTo("journal.gallery")
        assertThat(EditorRoute.serializer().descriptor.serialName).isEqualTo("journal.editor")
    }

    @Test
    fun editorRoute_noArgument_writesNewEntry() {
        assertThat(EditorRoute().entryId).isNull()
    }
}
