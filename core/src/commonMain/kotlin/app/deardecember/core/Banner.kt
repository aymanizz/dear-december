package app.deardecember.core

/** Local wall time comes from the same clock as the journal. Never randomise on redraw. */
class Banner(val hour: Int, dayOfYear: Int, name: String?) {
    val period = when (hour) {
        in 5..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..20 -> "evening"
        else -> "night"
    }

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
