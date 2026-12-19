package com.kaspercito.makadimi.ui.component

import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.data.entities.analytics.PlaybackEventEntity
import com.kaspercito.domain.data.player.OutputCurve
import com.kaspercito.makadimi.ui.screen.home.spaceOrder
import com.kaspercito.makadimi.ui.screen.home.spaceProfileIndex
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
    fun profilesRecoverInvalidValues() {
        assertEquals("sq", spaceOrder("s?sqq", 1))
        assertEquals("pd", spaceOrder("", -1))
        assertEquals("pd", spaceOrder(null, 400))
        assertEquals(0, spaceProfileIndex(null))
        assertEquals(0, spaceProfileIndex(Int.MIN_VALUE))
        assertEquals(0, spaceProfileIndex(Int.MAX_VALUE))
        assertEquals("ps", spaceOrder(null, 3))
        assertEquals("qpd", spaceOrder(null, 4))
        assertEquals(4, spaceProfileIndex(4))
        assertEquals("sq", spaceOrder("s?sqq", 400))
    }

    @Test
    fun curveRejectsCorruptDeviceSettings() {
        val curve = OutputCurve(List(10) { it.toFloat() }, -3f)
        assertEquals(curve, OutputCurve.parse(curve.encode()))
        assertEquals(null, OutputCurve.parse("1,2"))
        assertEquals(null, OutputCurve.parse(curve.copy(preamp = Float.NaN).encode()))
        assertEquals(null, OutputCurve.parse(curve.copy(bands = List(10) { 13f }).encode()))
    }

    @Test
    fun discoveryPrefersUnheardSongsWhileFamiliarModeRewardsCompletion() {
        val songs = listOf(song(1), song(2))
        val events = listOf(PlaybackEventEntity(videoId = "1", durationSecond = 180, listenedSecond = 175))
        val familiar = djWeights(songs, events, emptyMap(), 23, 0)
        val explore = djWeights(songs, events, emptyMap(), 23, 2)
        assertTrue(familiar.getValue("1") > familiar.getValue("2"))
        assertTrue(explore.getValue("1") < explore.getValue("2"))
    }

    @Test
    fun dailyPicksAreStableAndBounded() {
        val library = List(250) { song(it) }
        fun pick(seed: Int) = pulseMix(library, setOf("1", "2"), emptySet(), limit = 12, random = Random(seed))
        val mix = pick(1217)
        assertEquals(12, mix.size)
        assertEquals(mix, pick(1217))
        assertTrue(mix != pick(1218))
        assertTrue(mix.none { it.videoId in setOf("1", "2") })
    }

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
