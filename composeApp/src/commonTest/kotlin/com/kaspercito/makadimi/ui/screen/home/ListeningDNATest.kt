package com.kaspercito.makadimi.ui.screen.home

import com.kaspercito.domain.data.entities.analytics.PlaybackEventEntity
import kotlinx.datetime.*
import kotlin.test.*

class ListeningDNATest {
    private val today = LocalDate(2026, 1, 3)

    @Test
    fun replayUsesCompleteCalendarMonths() {
        val (first, last) = replayMonthBounds(today, 1)
        assertEquals(LocalDate(2025, 12, 1).atTime(0, 0), first)
        assertEquals(LocalDate(2025, 12, 31).atTime(23, 59, 59, 999_999_999), last)
        assertEquals(LocalDate(2024, 2, 29), replayMonthBounds(LocalDate(2024, 3, 31), 1).second.date)
        assertEquals(LocalDate(2025, 1, 1), replayMonthBounds(today, 12).first.date)
        assertFailsWith<IllegalArgumentException> { replayMonthBounds(today, 0) }
    }

    @Test
    fun boundariesAndStreak() {
        val rows = listOf(0, 1, 3, 6, 7, 13, 14).mapIndexed { i, delta ->
            PlaybackEventEntity(eventId = i.toLong(), timestamp = today.minus(delta, DateTimeUnit.DAY).atTime(2, 0),
                videoId = "one", durationSecond = 100, listenedSecond = if (i == 1) 50 else 90)
        }
        val report = listeningDNA(rows, emptyList(), today, 7, true)
        assertEquals(320L, report.seconds)
        assertEquals(180L, report.previous)
        assertEquals(2, report.streak)
        assertEquals(4, report.days)
        assertEquals(1, report.unique)
        assertEquals(75, report.completion)
        assertEquals(320L, report.night)
        assertEquals(2, report.hour)
        assertTrue(report.ranking.isEmpty())
    }

    @Test
    fun noHistoryDoesNotMakeUpRankings() {
        val report = listeningDNA(emptyList(), emptyList(), today, 30, false)
        assertNull(report.completion)
        assertNull(report.hour)
        assertTrue(report.artists.isEmpty())
        assertEquals(30, report.rhythm.size)
    }
}
