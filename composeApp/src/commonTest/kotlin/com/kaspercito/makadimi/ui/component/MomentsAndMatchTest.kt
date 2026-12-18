package com.kaspercito.makadimi.ui.component

import com.kaspercito.makadimi.ui.screen.home.RemoteSong
import com.kaspercito.makadimi.ui.screen.home.sharedTaste
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MomentsAndMatchTest {
    @Test
    fun malformedDuplicateAndExpiredMomentsAreIgnored() {
        assertEquals(listOf<Pair<Long, Long?>>(0L to null, 3000L to 5500L),
            decodeMoments("3000:5500,0,0,abc,-5,9000:9999,8000:5000,1:4,99999", 10000L))
        assertEquals(12, decodeMoments((1..16).joinToString(","), 20000L).size)
    }

    @Test
    fun sharedTasteUsesUniqueSongsAndDoesNotSplitCredits() {
        val a = RemoteSong("A", "One", "A, B", false)
        val b = RemoteSong("B", "Two", "C", false)
        val c = RemoteSong("C", "Three", "a, b", false)
        val report = sharedTaste(listOf(a, a, b), listOf(a, c, c))
        assertEquals(33, report.percent)
        assertEquals(listOf(a), report.shared)
        assertEquals(listOf(c), report.discoveries)
        assertEquals(listOf("A, B"), report.artists)
        assertEquals(listOf(a, b, c), report.blend)
        assertTrue(sharedTaste(emptyList(), emptyList()).blend.isEmpty())
        assertEquals(100, sharedTaste(listOf(a), listOf(a)).percent)
    }
}
