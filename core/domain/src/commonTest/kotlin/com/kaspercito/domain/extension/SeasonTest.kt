package com.kaspercito.domain.extension

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class SeasonTest {
    @Test
    fun calendarUsesLocalDatesAndRepeats() {
        val boundaries = mapOf(
            "01-01" to Season.NewYear, "01-05" to Season.NewYear, "01-06" to Season.Off,
            "02-09" to Season.Off, "02-10" to Season.Valentine, "02-15" to Season.Valentine, "02-16" to Season.Off,
            "03-19" to Season.Off, "03-20" to Season.Spring, "03-31" to Season.Spring, "04-01" to Season.Off,
            "06-20" to Season.Off, "06-21" to Season.Ocean, "07-31" to Season.Ocean, "08-01" to Season.Off,
            "10-23" to Season.Off, "10-24" to Season.Halloween, "10-31" to Season.Halloween, "11-01" to Season.Off,
            "11-30" to Season.Off, "12-01" to Season.Christmas, "12-25" to Season.Christmas,
            "12-30" to Season.Christmas, "12-31" to Season.NewYear,
        )
        for (year in 2026..2028) for ((day, expected) in boundaries) {
            val date = LocalDate.parse("$year-$day")
            assertEquals(expected, seasonFor("auto", date))
            assertEquals(expected, seasonFor(null, date))
            for (manual in Season.entries) assertEquals(manual, seasonFor(manual.id, date))
        }
    }
}
