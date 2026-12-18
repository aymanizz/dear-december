package app.deardecember.core

private fun periodAt(hour: Int) = when (hour) {
    in 5..11 -> "morning"
    in 12..16 -> "afternoon"
    in 17..20 -> "evening"
    else -> "night"
}

/** Only the current local day is persisted. No greeting text or personal data enters this cache. */
class DailyBanner(today: String, previous: String?) {
    private val saved = previous.orEmpty().split('|')
    private val oldScene = Landscapes.choices.firstOrNull { it.key == saved.getOrNull(1) }
    private val oldPicks = saved.getOrNull(2)?.takeIf { it.length == 4 && it.all { n -> n in '0'..'3' } }
    private val reuse = saved.first() == today && oldScene != null && oldPicks != null
    private val scene = if (reuse) checkNotNull(oldScene)
        else Landscapes.choices.filterNot { it == oldScene }.random()
    private val picks = if (reuse) checkNotNull(oldPicks) else (0..3).map { i ->
        ('0'..'3').filterNot { it == oldPicks?.get(i) }.random()
    }.joinToString("")
    val encoded = "$today|${scene.key}|$picks"

    fun landscape(preference: String?): Landscape =
        if (preference == "shuffle") scene else Landscapes.resolve(preference)

    fun greeting(hour: Int, name: String?): Banner {
        val slot = when (periodAt(hour)) {
            "morning" -> 0
            "afternoon" -> 1
            "evening" -> 2
            else -> 3
        }
        return Banner(hour, picks[slot].digitToInt(), name)
    }
}

class Banner internal constructor(hour: Int, variation: Int, name: String?) {
    val period = periodAt(hour)
    private val personal = name?.trim()?.takeIf { it.isNotEmpty() && it.length <= 14 }
    private val lines = when (period) {
        "morning" -> listOf("A fresh" to "start.", "Good" to "morning.",
            "Rise and" to "shine.", if (personal != null) "Morning," to personal else "A new" to "day.")
        "afternoon" -> listOf("A little" to "progress.", "One small" to "step.",
            "Keep" to "going.", if (personal != null) "Hello," to personal else "At your" to "pace.")
        "evening" -> listOf("Good" to "evening.", "A quiet" to "moment.",
            "Take a" to "breath.", if (personal != null) "Evening," to personal else "Time to" to "unwind.")
        else -> listOf("Time to" to "reflect.", "Rest" to "well.",
            "Sweet" to "dreams.", if (personal != null) "Sleep well," to personal else "Good" to "night.")
    }[variation]
    val lead = lines.first
    val accent = lines.second
}

/** Stable journal keys are independent of translated display names and filenames. */
class Landscape(val key: String, val title: String)

object Landscapes {
    val choices = listOf(
        Landscape("coastal_escape", "Coastal Escape"),
        Landscape("mountain_journey", "Mountain Journey"),
        Landscape("winter_stillness", "Winter Stillness"),
        Landscape("spring_awakening", "Spring Awakening"),
        Landscape("autumn_reflections", "Autumn Reflections"),
        Landscape("desert_serenity", "Desert Serenity"),
        Landscape("japanese_garden", "Japanese Garden")
    )

    fun resolve(key: String?): Landscape = choices.firstOrNull { it.key == key } ?: choices.first()

    fun artwork(key: String?, hour: Int): String {
        val period = when (val p = periodAt(hour)) {
            "afternoon" -> "noon"
            else -> p
        }
        return "scene_${resolve(key).key}_$period"
    }
}
