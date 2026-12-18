package com.kaspercito.domain.dj

import kotlin.test.*

class DjCommentTest {
    @Test fun voiceSelection() {
        assertEquals(DjVoice.Gloria, DjVoice.selected(null))
        assertEquals(DjVoice.Selena, DjVoice.selected("Selena"))
        assertEquals(DjVoice.Gloria, DjVoice.selected("unknown"))
    }

    @Test fun avoidRepeatedLines() {
        val recent = listOf("¿Te quedas una más? Escucha Primavera.")
        assertFalse(freshComment("Te quedas una más, escucha Otra.", recent))
        assertFalse(freshComment("Mira esto https://example.org", recent))
        assertTrue(freshComment("Quiero empezar con Primavera, de Joanna.", recent))
        val lines = mutableListOf<String>()
        repeat(8) { lines.add(localComment("Primavera", "Joanna", false, true, lines)) }
        assertEquals(8, lines.distinct().size)
    }
}
