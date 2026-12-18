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

    @Test fun landscapeDefaultsAndAllTransitions() {
        assertEquals("coastal_escape", Landscapes.resolve(null).key)
        assertEquals("coastal_escape", Landscapes.resolve("retired").key)
        val assets = mutableSetOf<String>()
        for (scene in Landscapes.choices) {
            for (hour in 0..23) {
                val period = when (hour) {
                    in 5..11 -> "morning"
                    in 12..16 -> "noon"
                    in 17..20 -> "evening"
                    else -> "night"
                }
                val asset = Landscapes.artwork(scene.key, hour)
                assertEquals("scene_${scene.key}_$period", asset)
                assets.add(asset)
            }
        }
        assertEquals(28, assets.size)
    }
}
