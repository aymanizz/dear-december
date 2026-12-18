package app.deardecember.core

private fun periodAt(hour: Int) = when (hour) {
    in 5..11 -> "morning"
    in 12..16 -> "afternoon"
    in 17..20 -> "evening"
    else -> "night"
}

/** Local wall time comes from the same clock as the journal. Never randomise on redraw. */
class Banner(val hour: Int, dayOfYear: Int, name: String?) {
    val period = periodAt(hour)

    private val personal = name?.trim()?.takeIf { it.isNotEmpty() && it.length <= 14 }
    private val lines = when {
        personal != null && dayOfYear % 2 == 0 -> when (period) {
            "morning" -> "Morning," to personal
            "afternoon" -> "Hello," to personal
            "evening" -> "Evening," to personal
            else -> "Sleep well," to personal
        }
        period == "morning" -> if (dayOfYear % 2 == 0) "A fresh" to "start." else "Good" to "morning."
        period == "afternoon" -> if (dayOfYear % 2 == 0) "A little" to "progress." else "One small" to "step."
        period == "evening" -> if (dayOfYear % 2 == 0) "Good" to "evening." else "A quiet" to "moment."
        else -> if (dayOfYear % 2 == 0) "Time to" to "reflect." else "Rest" to "well."
    }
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
