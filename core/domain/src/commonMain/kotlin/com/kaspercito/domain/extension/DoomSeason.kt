package com.kaspercito.domain.extension

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

const val SEASON_KEY = "studio_season"

enum class Season(val id: String) {
    Off("off"), Christmas("winter"), NewYear("newyear"), Valentine("valentine"),
    Spring("spring"), Ocean("ocean"), Halloween("halloween"), Midnight("midnight"),
    Rain("rain"), Doom("doom"),
}

fun seasonFor(mode: String?, date: LocalDate): Season {
    Season.entries.firstOrNull { it.id == mode }?.let { return it }
    return when {
        date.month == Month.DECEMBER && date.day < 31 -> Season.Christmas
        date.month == Month.DECEMBER || (date.month == Month.JANUARY && date.day <= 5) -> Season.NewYear
        date.month == Month.FEBRUARY && date.day in 10..15 -> Season.Valentine
        date.month == Month.MARCH && date.day >= 20 -> Season.Spring
        date.month == Month.JUNE && date.day >= 21 -> Season.Ocean
        date.month == Month.JULY -> Season.Ocean
        date.month == Month.OCTOBER && date.day >= 24 -> Season.Halloween
        else -> Season.Off
    }
}
