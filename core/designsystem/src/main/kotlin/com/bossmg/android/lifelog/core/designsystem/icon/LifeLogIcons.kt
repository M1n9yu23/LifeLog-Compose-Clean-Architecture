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
package com.bossmg.android.lifelog.core.designsystem.icon

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Every icon the app draws, named by what it depicts rather than by where a feature uses it.
 * Screens never reach for `Icons.*` directly, so swapping the icon source touches this file only.
 */
object LifeLogIcons {
    val Add: ImageVector = Icons.Rounded.Add
    val Bed: ImageVector = Icons.Rounded.Hotel
    val CalendarMonth: ImageVector = Icons.Rounded.CalendarMonth
    val Camera: ImageVector = Icons.Rounded.CameraAlt
    val Check: ImageVector = Icons.Rounded.Check
    val ChevronLeft: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft
    val ChevronRight: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight
    val Close: ImageVector = Icons.Rounded.Close
    val Delete: ImageVector = Icons.Rounded.Delete
    val Heart: ImageVector = Icons.Rounded.Favorite
    val HeartOutline: ImageVector = Icons.Rounded.FavoriteBorder
    val Image: ImageVector = Icons.Outlined.Photo
    val ImageLibrary: ImageVector = Icons.Rounded.PhotoLibrary
    val ListBulleted: ImageVector = Icons.AutoMirrored.Rounded.FormatListBulleted
    val Moon: ImageVector = Icons.Rounded.Bedtime
    val MoreVertical: ImageVector = Icons.Rounded.MoreVert
    val Pencil: ImageVector = Icons.Rounded.Edit
    val QuestionMark: ImageVector = Icons.AutoMirrored.Rounded.Help
    val Search: ImageVector = Icons.Rounded.Search
    val Settings: ImageVector = Icons.Rounded.Settings
    val Smile: ImageVector = Icons.Rounded.Mood
    val FaceDissatisfied: ImageVector = Icons.Rounded.SentimentDissatisfied
    val FaceNeutral: ImageVector = Icons.Rounded.SentimentNeutral
    val FaceVeryDissatisfied: ImageVector = Icons.Rounded.SentimentVeryDissatisfied
    val FaceVerySatisfied: ImageVector = Icons.Rounded.SentimentVerySatisfied
    val Star: ImageVector = Icons.Rounded.Star
    val ThumbDown: ImageVector = Icons.Rounded.ThumbDown
    val Trophy: ImageVector = Icons.Rounded.EmojiEvents
    val Warning: ImageVector = Icons.Rounded.Warning
}
