package com.kaspercito.makadimi.ui.screen.other

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportTest {
    @Test
    fun secretsAreRemovedWithoutDroppingDiagnostics() {
        val report = redactSecrets(
            listOf(
                """{"password": "hidden value", "api_key": "hidden"}""",
                "Cookie: SID=hidden; HSID=hidden",
                "Authorization: Bearer hidden",
                "https://test.invalid/audio?ip=192.0.2.1&sig=hidden",
                "E/player: timeout 504",
            ).joinToString("\n"),
        )
        assertFalse("hidden" in report || "value" in report || "192.0.2.1" in report)
        assertTrue("E/player: timeout 504" in report)
        assertEquals("", redactSecrets(""))
    }
}
