package com.kaspercito.domain.extension

import kotlinx.datetime.Month

fun isDoomSeason(): Boolean = now().let { it.month == Month.DECEMBER && it.day < 25 }
