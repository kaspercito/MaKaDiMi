package com.kaspercito.makadimi.ui.component

import com.kaspercito.domain.data.entities.SongEntity
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PulseMixTest {
    private fun song(id: Int) = SongEntity(
        videoId = id.toString(), title = "song " + id, artistName = listOf("artist " + id % 20),
        duration = "3:00", durationSeconds = 180, isAvailable = true, isExplicit = false,
        likeStatus = "", videoType = "", category = null, resultType = null,
    )

    @Test
    fun rotatesArtistsAndSkipsBlockedSongs() {
        val library = List(10_000) { song(it) }
        val blocked = (0..99).map { it.toString() }.toSet()
        val recent = (100..199).map { it.toString() }.toSet()
        val start = kotlin.time.TimeSource.Monotonic.markNow()
        val tracks = pulseMix(library, blocked, recent, random = Random(42))
        println("Pulse 10000: " + start.elapsedNow())
        assertEquals(40, tracks.size)
        assertEquals(40, tracks.distinctBy { it.videoId }.size)
        assertTrue(tracks.none { it.videoId in blocked || it.videoId in recent })
        assertTrue(tracks.windowed(4).all { batch -> batch.distinctBy { it.artistName }.size == 4 })
    }

    @Test
    fun preservesDifferentVersionsAndWorksWithOneArtist() {
        val first = song(1)
        val duplicate = first.copy(videoId = "other", title = " SONG 1 ")
        val live = duplicate.copy(videoId = "live", durationSeconds = 250)
        val mix = pulseMix(listOf(first, first, duplicate, live), emptySet(), emptySet())
        assertEquals(setOf("1", "live"), mix.map { it.videoId }.toSet())
        assertTrue(pulseMix(emptyList(), emptySet(), emptySet()).isEmpty())
    }
}
