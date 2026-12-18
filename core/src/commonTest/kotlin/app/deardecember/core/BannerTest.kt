package app.deardecember.core

import kotlin.test.*

class BannerTest {
    @Test fun wallClockBoundaries() {
        for ((period, hours) in mapOf("morning" to 5..11, "afternoon" to 12..16, "evening" to 17..20)) {
            for (h in hours) assertEquals(period, Banner(h, 1, null).period)
        }
        for (h in (21..23) + (0..4)) assertEquals("night", Banner(h, 1, null).period)
    }

    @Test fun dailySelectionSurvivesRelaunchAndRotatesAtMidnight() {
        val first = DailyBanner("2026-12-31", null)
        val restart = DailyBanner("2026-12-31", first.encoded)
        val next = DailyBanner("2027-01-01", first.encoded)
        assertEquals(first.encoded, restart.encoded)
        assertNotEquals(first.landscape("shuffle").key, next.landscape("shuffle").key)
        assertEquals("japanese_garden", first.landscape("japanese_garden").key)
        for (hour in 0..23) {
            val words = first.greeting(hour, "Alex")
            assertEquals(words.accent, restart.greeting(hour, "Alex").accent)
            assertNotEquals(words.accent, next.greeting(hour, "Alex").accent)
        }
        assertEquals(first.greeting(5,null).accent,first.greeting(11,null).accent)
        assertEquals(first.greeting(0,null).accent,first.greeting(23,null).accent)
    }

    @Test fun invalidCacheRecoversAndNameIsNeverStored() {
        val day = DailyBanner("2026-12-18","2026-12-18|invalid|xxxx")
        assertEquals(3, day.encoded.split('|').size)
        val fixed = DailyBanner("2026-12-18", "2026-12-18|coastal_escape|3333")
        assertEquals("Alex",fixed.greeting(8," Alex ").accent)
        assertFalse("Alex" in fixed.encoded)
    }

    @Test fun decemberPlansForNextYear() {
        assertEquals(2026, Season.planningYear(2026,11))
        assertEquals(2027, Season.planningYear(2026,12))
        assertEquals(2027, Season.planningYear(2027,1))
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
