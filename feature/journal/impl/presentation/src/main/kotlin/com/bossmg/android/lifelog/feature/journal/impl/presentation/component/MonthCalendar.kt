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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bossmg.android.lifelog.core.designsystem.icon.LifeLogIcons
import com.bossmg.android.lifelog.core.designsystem.theme.LifeLogTheme
import com.bossmg.android.lifelog.feature.journal.impl.presentation.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** The circle drawn behind a day number for today and the selected day. */
private val DayCircleSize = 36.dp

/** The dot under a day that has entries. */
private val MarkerSize = 4.dp

/** Weeks start on Sunday, as they always have in this app. */
private val FirstDayOfWeek = DayOfWeek.SUNDAY

private const val DAYS_PER_WEEK = 7

/** The Material opacity of disabled content, for days that cannot be picked. */
private const val DISABLED_DAY_ALPHA = 0.38f

/**
 * The month's name and year between buttons that move to the previous and next month. The next
 * button is disabled while [isNextMonthEnabled] is false.
 */
@Composable
internal fun MonthCalendarHeader(
    month: YearMonth,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    modifier: Modifier = Modifier,
    isNextMonthEnabled: Boolean = true,
) {
    val locale = LocalLocale.current.platformLocale
    // The platform picks the order and wording of month and year per locale ("2026년 11월", "November 2026").
    val monthFormatter =
        remember(locale) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale)
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPreviousMonthClick) {
            Icon(
                imageVector = LifeLogIcons.ChevronLeft,
                contentDescription = stringResource(R.string.calendar_cd_previous_month),
            )
        }
        Text(
            text = month.format(monthFormatter),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        IconButton(onClick = onNextMonthClick, enabled = isNextMonthEnabled) {
            Icon(
                imageVector = LifeLogIcons.ChevronRight,
                contentDescription = stringResource(R.string.calendar_cd_next_month),
            )
        }
    }
}

/**
 * The days of [month] under a row of weekday names. [today] gets a tinted circle, the
 * [selectedDate] a filled one, and every day in [markedDates] a dot underneath. Days after
 * [lastSelectableDate] are dimmed and cannot be clicked.
 */
@Composable
internal fun MonthCalendarGrid(
    month: YearMonth,
    selectedDate: LocalDate?,
    today: LocalDate,
    onDateClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    markedDates: Set<LocalDate> = emptySet(),
    lastSelectableDate: LocalDate? = null,
) {
    val locale = LocalLocale.current.platformLocale
    val weekdayNames =
        remember(locale) {
            List(DAYS_PER_WEEK) { FirstDayOfWeek.plus(it.toLong()).getDisplayName(TextStyle.SHORT, locale) }
        }
    val leadingBlanks = (month.atDay(1).dayOfWeek.value - FirstDayOfWeek.value + DAYS_PER_WEEK) % DAYS_PER_WEEK
    val weeks = (leadingBlanks + month.lengthOfMonth() + DAYS_PER_WEEK - 1) / DAYS_PER_WEEK

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayNames.forEach { name ->
                Text(
                    text = name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(Modifier.height(LifeLogTheme.spacing.small))

        repeat(weeks) { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(DAYS_PER_WEEK) { column ->
                    val day = week * DAYS_PER_WEEK + column - leadingBlanks + 1
                    if (day < 1 || day > month.lengthOfMonth()) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val date = month.atDay(day)
                        DayCell(
                            day = day,
                            isSelected = date == selectedDate,
                            isToday = date == today,
                            isMarked = date in markedDates,
                            isEnabled = lastSelectableDate == null || !date.isAfter(lastSelectableDate),
                            onClick = { onDateClick(date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    isMarked: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .size(DayCircleSize)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                            else -> Color.Transparent
                        },
                    ).selectable(selected = isSelected, enabled = isEnabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color =
                    when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isEnabled -> MaterialTheme.colorScheme.onBackground
                        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = DISABLED_DAY_ALPHA)
                    },
            )
        }
        if (isMarked) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(MarkerSize)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

private val PreviewMonth = YearMonth.of(2026, 11)

@Preview(name = "Today selected, marked days")
@Composable
private fun MonthCalendarPreview() {
    LifeLogTheme {
        Surface {
            Column {
                MonthCalendarHeader(month = PreviewMonth, onPreviousMonthClick = {}, onNextMonthClick = {})
                MonthCalendarGrid(
                    month = PreviewMonth,
                    selectedDate = PreviewMonth.atDay(29),
                    today = PreviewMonth.atDay(29),
                    markedDates = setOf(PreviewMonth.atDay(3), PreviewMonth.atDay(14), PreviewMonth.atDay(29)),
                    onDateClick = {},
                )
            }
        }
    }
}

@Preview(name = "Another day selected, dark")
@Composable
private fun MonthCalendarDarkPreview() {
    LifeLogTheme(darkTheme = true) {
        Surface {
            Column {
                MonthCalendarHeader(month = PreviewMonth, onPreviousMonthClick = {}, onNextMonthClick = {})
                MonthCalendarGrid(
                    month = PreviewMonth,
                    selectedDate = PreviewMonth.atDay(12),
                    today = PreviewMonth.atDay(29),
                    markedDates = setOf(PreviewMonth.atDay(12), PreviewMonth.atDay(20)),
                    onDateClick = {},
                )
            }
        }
    }
}
