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
package com.bossmg.android.lifelog.feature.journal.impl.presentation.component

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.bossmg.android.lifelog.core.designsystem.component.LifeLogCard
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.domain.model.Mood
import com.bossmg.android.lifelog.feature.journal.impl.presentation.containerColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** The edge of the square photo thumbnail at the end of a card. */
private val ThumbnailSize = 80.dp

/**
 * One journal entry in a list: the day and weekday, the date, the title, the mood it was written
 * in and the first attached photo. The card is tinted with the mood's tone.
 *
 * Dates are formatted here, in composition, so they follow a locale change.
 */
@Composable
internal fun EntryCard(
    date: LocalDate,
    title: String,
    mood: Mood,
    thumbnailUri: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    // Without the weekday, which the column beside it already shows, the date fits on one line
    // of a narrow phone in every language ("Dec 14, 2026", "2026년 12월 14일").
    val dateFormatter =
        remember(locale) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMd"), locale)
        }

    LifeLogCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = mood.tone.containerColor,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(LifeLogTheme.spacing.screenMargin),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.width(LifeLogTheme.spacing.screenMargin))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = date.format(dateFormatter),
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(LifeLogTheme.spacing.extraSmall))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(LifeLogTheme.spacing.extraSmall))
                MoodBadge(mood = mood)
            }

            if (thumbnailUri != null) {
                Spacer(Modifier.width(LifeLogTheme.spacing.small))
                EntryThumbnail(uri = thumbnailUri)
            }
        }
    }
}

@Composable
private fun EntryThumbnail(uri: String) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { ThumbnailSize.roundToPx() }
    val request =
        remember(uri, sizePx) {
            ImageRequest.Builder(context)
                .data(uri)
                .size(sizePx)
                .crossfade(true)
                .build()
        }
    val placeholderColor = MaterialTheme.colorScheme.surfaceVariant
    val placeholder = remember(placeholderColor) { ColorPainter(placeholderColor) }
    AsyncImage(
        model = request,
        // Decorative: the card's title and date already describe the entry.
        contentDescription = null,
        modifier = Modifier.size(ThumbnailSize).clip(LifeLogTheme.shapes.medium),
        placeholder = placeholder,
        error = placeholder,
        contentScale = ContentScale.Crop,
    )
}

@Preview(name = "Without photo")
@Composable
private fun EntryCardPreview() {
    LifeLogTheme {
        EntryCard(
            date = LocalDate.of(2026, 11, 29),
            title = "Evening walk along the river",
            mood = Mood.JOY,
            thumbnailUri = null,
            onClick = {},
        )
    }
}

@Preview(name = "With photo, long title")
@Composable
private fun EntryCardPhotoPreview() {
    LifeLogTheme {
        EntryCard(
            date = LocalDate.of(2026, 11, 28),
            title = "A very long title that does not fit on a single line of the card",
            mood = Mood.TIRED,
            thumbnailUri = "content://media/picker/0/photo",
            onClick = {},
        )
    }
}

@Preview(name = "Dark")
@Composable
private fun EntryCardDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        EntryCard(
            date = LocalDate.of(2026, 11, 27),
            title = "Rainy afternoon",
            mood = Mood.SAD,
            thumbnailUri = "content://media/picker/0/photo",
            onClick = {},
        )
    }
}
