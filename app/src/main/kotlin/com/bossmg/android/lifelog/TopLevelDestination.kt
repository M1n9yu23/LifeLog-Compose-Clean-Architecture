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
package com.bossmg.android.lifelog

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.feature.journal.api.CalendarRoute
import com.bossmg.android.lifelog.feature.journal.api.GalleryRoute
import com.bossmg.android.lifelog.feature.journal.api.HomeRoute
import com.bossmg.android.lifelog.feature.journal.api.JournalRoute
import com.bossmg.android.lifelog.feature.journal.api.MoodRoute

/** The destinations of the bottom navigation bar, in the order it shows them. */
enum class TopLevelDestination(
    val route: JournalRoute,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(
        route = HomeRoute,
        labelRes = R.string.destination_home,
        selectedIcon = LifeLogIcons.ListBulleted,
        unselectedIcon = LifeLogIcons.ListBulleted,
    ),
    CALENDAR(
        route = CalendarRoute,
        labelRes = R.string.destination_calendar,
        selectedIcon = LifeLogIcons.CalendarMonth,
        unselectedIcon = LifeLogIcons.CalendarMonth,
    ),
    MOOD(
        route = MoodRoute,
        labelRes = R.string.destination_mood,
        selectedIcon = LifeLogIcons.Smile,
        unselectedIcon = LifeLogIcons.Smile,
    ),
    GALLERY(
        route = GalleryRoute,
        labelRes = R.string.destination_gallery,
        selectedIcon = LifeLogIcons.Image,
        unselectedIcon = LifeLogIcons.Image,
    ),
}
