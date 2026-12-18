package app.deardecember.core

import kotlin.test.*

class BannerTest {
    @Test fun wallClockBoundaries() {
        for ((period, hours) in mapOf("morning" to 5..11, "afternoon" to 12..16, "evening" to 17..20)) {
            for (h in hours) assertEquals(period, Banner(h, 1, null).period)
        }
        for (h in (21..23) + (0..4)) assertEquals("night", Banner(h, 366, null).period)
    }

    @Test fun stableDailyVariation() {
        for (hour in listOf(7, 13, 18, 23)) {
            assertNotEquals(Banner(hour, 5, "").accent, Banner(hour, 6, " ").accent)
            assertEquals(Banner(hour, 6, null).accent, Banner(hour, 6, "").accent)
        }
        assertEquals("Alex", Banner(7, 2, "  Alex ").accent)
    }
}
