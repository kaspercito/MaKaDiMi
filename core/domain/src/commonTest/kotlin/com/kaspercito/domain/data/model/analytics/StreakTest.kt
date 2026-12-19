package com.kaspercito.domain.data.model.analytics

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class StreakTest {
    @Test
    fun longestRunCountsCalendarDaysAcrossYearBoundaries() {
        assertEquals(0, AnalyticsPeriodStats().longestStreak)
        val days = mapOf(
            LocalDate(2027, 1, 2) to 4,
            LocalDate(2026, 12, 31) to 8,
            LocalDate(2027, 1, 1) to 1,
            LocalDate(2027, 1, 3) to 0,
            LocalDate(2027, 1, 4) to 5,
        )
        assertEquals(3, AnalyticsPeriodStats(playsByDate = days).longestStreak)
    }
}
