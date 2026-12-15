package com.kaspercito.makadimi.ui.screen.home

import com.kaspercito.domain.data.entities.analytics.PlaybackEventEntity
import kotlinx.datetime.*
import kotlin.test.*

class ListeningDNATest {
    private val today = LocalDate(2026, 1, 3)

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
