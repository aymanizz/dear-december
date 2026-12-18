package app.deardecember.core

import kotlin.math.ceil

/** Calendar dates and quantities are canonical strings at the native boundary. */
class PlanSpec(
    val kind: String, val unit: String, val target: String, val initial: String,
    val end: String, val period: String, val sessions: Int, val factor: String
)

class PlanProgress(
    val value: String, val target: String, val fraction: Double, val done: Boolean,
    val week: String, val month: String, val sessions: Int, val pace: String, val catchUp: String
)

object Planner {
    private val words = mapOf("once" to "1", "one" to "1", "two" to "2", "twice" to "2",
        "three" to "3", "four" to "4", "five" to "5", "six" to "6", "seven" to "7",
        "eight" to "8", "nine" to "9", "ten" to "10", "eleven" to "11", "twelve" to "12")
    private val named = Regex("""\b(${words.keys.joinToString("|")})\b""")
    private val number = Regex("""[0-9]+(?:\.[0-9]+)?""")
    private val decimal = Regex("""[0-9]{1,50}(?:\.[0-9]{1,38})?""")

    fun suggest(text: String, today: String): PlanSpec {
        val plain = text.lowercase().trim()
            .replace(Regex(""",(?=[0-9]{3}(?:\D|$))"""), "").replace(',', '.')
        val s = named.replace(plain) { words.getValue(it.value) }
        val prior = GoalEngine.suggest(s)
        val n = number.find(s)?.value
        val reading = "book" in s || "read" in s
        val money = listOf("sav", "debt", "spend", "budget", "£", "$", "€").any { it in s }
        val frequency = Regex("""(\d+)\s*(?:times|sessions|days|runs|workouts)\b""").find(s)?.groupValues?.get(1)
        val distance = Regex("""(\d+(?:\.\d+)?)\s*(km|kilomet\w*|miles?|mi)\b""").find(s)
        val k = when {
            listOf("limit", "at most", "no more", "under ", "spend less", "don't spend", "budget", "eat out", "takeaway").any { it in s } -> "limit"
            "per hour" in s || "for every" in s -> "linked"
            "daily" in s || "every day" in s || "each day" in s || "a day" in s -> "daily"
            "week" in s && distance == null -> "weekly"
            "month" in s && !money && distance == null -> "monthly"
            listOf("job", "portfolio", "certification").any { it in s } -> "project"
            "weigh" in s || "measurement" in s || " kg" in s -> "measure"
            money || reading || distance != null -> "target"
            listOf("visit", "trip", "travel", "enter ", "buy ", "go to").any { it in s } -> "once"
            n != null && prior.unit.isNotBlank() -> "target"
            else -> "daily"
        }
        val unit = when {
            k in listOf("daily", "once", "weekly", "monthly") -> "times"
            k == "project" -> "steps"
            k == "measure" -> if ("lb" in s) "lb" else "kg"
            k == "linked" && "minute" in s -> "minutes"
            money -> when {
                "$" in s || "usd" in s -> "USD"
                "€" in s || "eur" in s -> "EUR"
                else -> "GBP"
            }
            reading -> "books"
            distance != null -> if (distance.groupValues[2].startsWith("k")) "km" else "miles"
            else -> prior.unit.ifEmpty { "times" }
        }
        val target = when (k) {
            "daily", "once" -> "1"
            "weekly", "monthly" -> frequency ?: n ?: "1"
            "project" -> "3"
            else -> distance?.groupValues?.get(1) ?: n ?: when {
                reading -> "12"
                money -> if (k == "limit") "500" else "3000"
                else -> "1"
            }
        }
        val sessions = if (k == "target" && distance != null)
            frequency?.toIntOrNull() ?: prior.sessions else 0
        return PlanSpec(k, unit, target, "0", today.take(4) + "-12-31",
            if (k == "monthly" || k == "limit" || money || reading && k == "target") "month" else "week",
            sessions, if (k == "linked") target else "1")
    }

    // Rata Die, obtained without timezone-sensitive conversions.
    private fun serial(iso: String): Int? {
        if (iso.length != 10 || iso[4] != '-' || iso[7] != '-') return null
        val year = iso.take(4).toIntOrNull() ?: return null
        val month = iso.substring(5,7).toIntOrNull() ?: return null
        val day = iso.takeLast(2).toIntOrNull() ?: return null
        val leap = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)
        val lengths = intArrayOf(31,if (leap) 29 else 28,31,30,31,30,31,31,30,31,30,31)
        if (year < 1 || month !in 1..12 || day !in 1..lengths[month-1]) return null
        val y = year-1
        var result = 365*y + y/4 - y/100 + y/400 + day
        for (i in 0 until month-1) result += lengths[i]
        return result
    }

    fun priority(pinned: Boolean, due: String, reminder: String, today: String): Int {
        val deadline = serial(due)
        val current = serial(today)
        val urgent = deadline != null && current != null && deadline - current <= 2
        return (if (urgent) 8 else 0) + (if (pinned) 5 else 0) + (if (reminder.isNotBlank()) 3 else 0)
    }

    // Preserve the exact decimal product when a source drives a second goal's required amount.
    private fun product(a: String, b: String): String {
        if (!decimal.matches(a) || !decimal.matches(b)) return "0"
        val scale = a.substringAfter('.', "").length + b.substringAfter('.', "").length
        val x = a.replace(".","").reversed()
        val y = b.replace(".","").reversed()
        val digits = IntArray(x.length + y.length)
        for (i in x.indices) for (j in y.indices) digits[i+j] += (x[i]-'0') * (y[j]-'0')
        for (i in 0 until digits.lastIndex) {
            digits[i+1] += digits[i]/10
            digits[i] %= 10
        }
        val raw = digits.reversed().joinToString("")
        val integer = raw.dropLast(scale).trimStart('0').ifEmpty { "0" }
        val fraction = raw.takeLast(scale).trimEnd('0')
        return if (fraction.isEmpty()) integer else "$integer.$fraction"
    }

    private fun String.numeric() = toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
    private fun rate(v: Double, unit: String): String {
        val scale = if (unit == "books") 1 else 10
        val tenths = ceil(v * scale - 1e-10).coerceAtLeast(0.0)
        if (tenths >= Long.MAX_VALUE.toDouble()) return (tenths / scale).toString()
        val n = tenths.toLong()
        return if (scale == 1 || n % 10 == 0L) (n / scale).toString() else "${n / 10}.${n % 10}"
    }

    /** records already include contributing children. sourceTotal covers just the selected source. */
    fun progress(plan: PlanSpec, records: List<ActivityRecord>, today: String, sourceTotal: String): PlanProgress {
        val visible = records.distinctBy { it.id }.filter { it.day <= today && serial(it.day) != null }
        val summary = GoalEngine.summary(visible, today, plan.target)
        val monthRecords = visible.filter { it.day.take(7) == today.take(7) }
        val month = GoalEngine.summary(monthRecords, today, plan.target).total
        val target = when (plan.kind) {
            "daily", "once" -> "1"
            "linked" -> product(sourceTotal, plan.factor)
            else -> plan.target
        }
        val value = when (plan.kind) {
            "daily" -> if (summary.checked) "1" else "0"
            "once" -> if (visible.isNotEmpty()) "1" else "0"
            "weekly" -> summary.sessions.toString()
            "monthly" -> monthRecords.size.toString()
            "limit" -> month
            "project" -> visible.size.toString()
            "measure" -> visible.fold(null as ActivityRecord?) { a, b ->
                if (a == null || a.day <= b.day) b else a
            }?.amount ?: plan.initial
            else -> summary.total
        }
        val initial = if (plan.kind == "measure") plan.initial.numeric() else 0.0
        val goal = target.numeric()
        val current = value.numeric()
        val ratio = if (goal != initial && current != initial) (current-initial)/(goal-initial) else 0.0
        val done = plan.kind != "limit" && ratio >= 1.0
        val now = serial(today) ?: 0
        val days = (serial(plan.end) ?: now) - now + 1
        val remaining = (goal-current).coerceAtLeast(0.0)
        val monthly = plan.period == "month"
        var pace = ""
        var recovery = ""
        if (days > 0 && plan.kind == "target" && remaining > 0) {
            val periods = if (monthly) {
                val months = (plan.end.take(4).toInt()-today.take(4).toInt())*12 +
                    plan.end.substring(5,7).toInt()-today.substring(5,7).toInt()+1
                months.coerceAtLeast(1).toDouble()
            } else (days / 7.0).coerceAtLeast(1.0)
            pace = rate(remaining / periods, plan.unit)
            if (!monthly && days >= 28) {
                val elapsed = now - (serial(today.take(4)+"-01-01") ?: now)
                val daily = goal / (elapsed+days)
                val deficit = elapsed*daily-current
                if (deficit > 1e-10) recovery = rate(daily*7 + deficit/4, plan.unit)
            }
        }
        return PlanProgress(value,target,ratio.coerceIn(0.0,1.0),done,
            summary.weekTotal,month,summary.sessions,pace,recovery)
    }
}
