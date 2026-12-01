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
package com.bossmg.android.lifelog.feature.reminder.impl.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isIn
import assertk.assertions.isLessThanOrEqualTo
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderTimeTest {
    private val seoul = ZoneId.of("Asia/Seoul")

    // Daylight saving time in 2026 starts on March 8 at 02:00 and ends on November 1 at 02:00.
    private val newYork = ZoneId.of("America/New_York")
    private val eastern = ZoneOffset.ofHours(-5)
    private val easternDaylight = ZoneOffset.ofHours(-4)

    @Test
    fun nextReminderTriggerAt_beforeEightAm_returnsEightAmToday() {
        val now = seoulTime(2026, 6, 15, 6, 30)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 15, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_lastNanosecondBeforeEightAm_returnsEightAmToday() {
        val now = ZonedDateTime.of(2026, 6, 15, 7, 59, 59, 999_999_999, seoul)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 15, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_exactlyEightAm_returnsEightAmTomorrow() {
        val now = seoulTime(2026, 6, 15, 8, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 16, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_firstNanosecondAfterEightAm_returnsEightAmTomorrow() {
        val now = ZonedDateTime.of(2026, 6, 15, 8, 0, 0, 1, seoul)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 16, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_afternoon_returnsEightAmTomorrow() {
        val now = seoulTime(2026, 6, 15, 14, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 16, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_midnight_returnsEightAmSameDay() {
        val now = seoulTime(2026, 6, 15, 0, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 15, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_lastSecondOfDay_returnsEightAmTomorrow() {
        val now = ZonedDateTime.of(2026, 6, 15, 23, 59, 59, 0, seoul)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 6, 16, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_lastDayOfThirtyDayMonth_returnsFirstOfNextMonth() {
        val now = seoulTime(2026, 4, 30, 21, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 5, 1, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_lastDayOfThirtyOneDayMonth_returnsFirstOfNextMonth() {
        val now = seoulTime(2026, 1, 31, 9, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2026, 2, 1, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_february28InCommonYear_returnsMarch1() {
        val now = seoulTime(2027, 2, 28, 9, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2027, 3, 1, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_february28InLeapYear_returnsFebruary29() {
        val now = seoulTime(2028, 2, 28, 9, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2028, 2, 29, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_newYearsEveAfterEightAm_returnsNewYearsDay() {
        val now = seoulTime(2026, 12, 31, 22, 0)

        assertThat(nextReminderTriggerAt(now)).isEqualTo(seoulTime(2027, 1, 1, 8, 0))
    }

    @Test
    fun nextReminderTriggerAt_anyNow_keepsTheZoneOfNow() {
        val now = ZonedDateTime.of(2026, 6, 15, 9, 0, 0, 0, newYork)

        assertThat(nextReminderTriggerAt(now).zone).isEqualTo(newYork)
    }

    @Test
    fun nextReminderTriggerAt_customTime_usesIt() {
        val now = seoulTime(2026, 6, 15, 21, 0)

        assertThat(nextReminderTriggerAt(now, at = LocalTime.of(21, 30))).isEqualTo(seoulTime(2026, 6, 15, 21, 30))
    }

    @Test
    fun nextReminderTriggerAt_dstStartDayBeforeTransition_returnsEightAmDaylightTime() {
        val now = ZonedDateTime.of(2026, 3, 8, 1, 0, 0, 0, newYork)

        val next = nextReminderTriggerAt(now)

        assertThat(next.toOffsetDateTime()).isEqualTo(OffsetDateTime.of(2026, 3, 8, 8, 0, 0, 0, easternDaylight))
        assertThat(Duration.between(now, next)).isEqualTo(Duration.ofHours(6))
    }

    @Test
    fun nextReminderTriggerAt_dayBeforeDstStart_keepsEightAmTwentyThreeHoursLater() {
        val now = ZonedDateTime.of(2026, 3, 7, 8, 0, 0, 0, newYork)

        val next = nextReminderTriggerAt(now)

        assertThat(next.toOffsetDateTime()).isEqualTo(OffsetDateTime.of(2026, 3, 8, 8, 0, 0, 0, easternDaylight))
        assertThat(Duration.between(now, next)).isEqualTo(Duration.ofHours(23))
    }

    @Test
    fun nextReminderTriggerAt_dayBeforeDstEnd_keepsEightAmTwentyFiveHoursLater() {
        val now = ZonedDateTime.of(2026, 10, 31, 8, 0, 0, 0, newYork)

        val next = nextReminderTriggerAt(now)

        assertThat(next.toOffsetDateTime()).isEqualTo(OffsetDateTime.of(2026, 11, 1, 8, 0, 0, 0, eastern))
        assertThat(Duration.between(now, next)).isEqualTo(Duration.ofHours(25))
    }

    @Test
    fun nextReminderTriggerAt_timeSkippedByDstGap_resolvesAfterTheGap() {
        val now = ZonedDateTime.of(2026, 3, 8, 0, 0, 0, 0, newYork)

        val next = nextReminderTriggerAt(now, at = LocalTime.of(2, 30))

        assertThat(next.toOffsetDateTime()).isEqualTo(OffsetDateTime.of(2026, 3, 8, 3, 30, 0, 0, easternDaylight))
    }

    @Test
    fun nextReminderTriggerAt_timeRepeatedByDstOverlap_usesEarlierOccurrence() {
        val now = ZonedDateTime.of(2026, 11, 1, 0, 0, 0, 0, newYork)

        val next = nextReminderTriggerAt(now, at = LocalTime.of(1, 30))

        assertThat(next.toOffsetDateTime()).isEqualTo(OffsetDateTime.of(2026, 11, 1, 1, 30, 0, 0, easternDaylight))
    }

    @Test
    fun nextReminderTriggerAt_inOverlapAfterEarlierOccurrence_returnsTomorrow() {
        // 01:15 standard time is the second pass through 01:xx; the 01:30 reminder already went off.
        val now = ZonedDateTime.ofStrict(LocalDateTime.of(2026, 11, 1, 1, 15), eastern, newYork)

        val next = nextReminderTriggerAt(now, at = LocalTime.of(1, 30))

        assertThat(next.toOffsetDateTime()).isEqualTo(OffsetDateTime.of(2026, 11, 2, 1, 30, 0, 0, eastern))
    }

    @Test
    fun nextReminderTriggerAt_everyQuarterHourAroundDstChanges_isLaterAtEightAmWithinADay() {
        val windows =
            listOf(
                ZonedDateTime.of(2026, 3, 6, 0, 0, 0, 0, newYork),
                ZonedDateTime.of(2026, 10, 30, 0, 0, 0, 0, newYork),
            )
        for (start in windows) {
            var now = start
            while (now.isBefore(start.plusDays(4))) {
                val next = nextReminderTriggerAt(now)

                assertThat(next.isAfter(now), "after $now").isTrue()
                assertThat(next.toLocalTime(), "time for $now").isEqualTo(LocalTime.of(8, 0))
                assertThat(next.toLocalDate(), "date for $now").isIn(now.toLocalDate(), now.toLocalDate().plusDays(1))
                assertThat(Duration.between(now, next), "delay for $now").isLessThanOrEqualTo(Duration.ofHours(25))

                now = now.plusMinutes(15)
            }
        }
    }

    private fun seoulTime(year: Int, month: Int, day: Int, hour: Int, minute: Int): ZonedDateTime =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, seoul)
}
