package app.deardecember.core

/** Platform repositories supply identifiers, local calendar days and canonical decimal strings. */
class ActivityRecord(val id: String, val day: String, val amount: String, val note: String)
class Suggestion(val title: String, val unit: String, val target: String, val sessions: Int, val art: String) {
    val habit: Boolean get() = unit.isEmpty()
}
class ProgressSummary(val total: String, val weekTotal: String, val sessions: Int, val checked: Boolean, val fraction: Double)

object GoalEngine {
    private val numeric = Regex("""[0-9]{1,38}(?:\.[0-9]{1,38})?""")
    private val numberInText = Regex("""[0-9]+(?:[.,][0-9]+)*""")
    private fun positive(value: String) = numeric.matches(value) && value.any { it in '1'..'9' }

    fun suggest(text: String): Suggestion {
        val title = text.trim()
        val lower = title.lowercase()
        val raw = numberInText.find(lower)?.value
        val count = raw?.let {
            when {
                it.matches(Regex("""[0-9]{1,3}(?:,[0-9]{3})+(?:\.[0-9]+)?""")) -> it.replace(",", "")
                else -> it.replace(',', '.')
            }
        }?.takeIf(::positive)
        val running = Regex("""\b(run|running|jog|jogging)\b""").containsMatchIn(lower)
        val reading = "book" in lower || "read" in lower
        val currency = when {
            '$' in lower || "usd" in lower -> "USD"
            '€' in lower || "eur" in lower -> "EUR"
            '£' in lower || "gbp" in lower || "save" in lower -> "GBP"
            else -> ""
        }
        val art = when {
            running -> "shoe"
            reading -> "book"
            "water" in lower -> "water"
            currency.isNotEmpty() -> "star"
            else -> "lotus"
        }
        val unit = when {
            "daily" in lower || "each day" in lower || "every day" in lower || "water" in lower -> ""
            currency.isNotEmpty() -> currency
            reading && count != null && "book" in lower -> "books"
            count != null && ("km" in lower || "kilomet" in lower) -> "km"
            count != null && ("mile" in lower || running) -> "miles"
            else -> ""
        }
        return Suggestion(title, unit, if (unit.isEmpty()) "1" else count ?: "3000",
            if (running && unit in listOf("km", "miles")) 3 else 0, art)
    }

    // Day 1 of the proleptic Gregorian calendar is Monday. No timezone conversions.
    private fun ordinal(iso: String): Int? {
        if (iso.length != 10 || iso[4] != '-' || iso[7] != '-' ||
            iso.indices.any { it != 4 && it != 7 && iso[it] !in '0'..'9' }) return null
        val y = iso.substring(0, 4).toInt()
        val m = iso.substring(5, 7).toInt()
        val d = iso.substring(8).toInt()
        val leap = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
        val lengths = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        if (y == 0 || m !in 1..12 || d !in 1..lengths[m-1]) return null
        val p = y - 1
        var result = p * 365 + p / 4 - p / 100 + p / 400 + d
        for (i in 0 until m-1) result += lengths[i]
        return result
    }

    /** Decimal addition with no binary rounding. Float conversion is confined to the display bar. */
    private fun sum(values: List<ActivityRecord>): String {
        if (values.isEmpty()) return "0"
        val scale = values.maxOf { it.amount.substringAfter('.', "").length }
        val digits = IntArray(50 + scale)
        for (record in values) {
            val amount = record.amount
            var i = scale - amount.substringAfter('.', "").length
            var carry = 0
            for (pos in amount.indices.reversed()) {
                if (amount[pos] == '.') continue
                val next = digits[i] + (amount[pos]-'0') + carry
                digits[i++] = next % 10
                carry = next / 10
            }
            while (carry > 0) {
                val next = digits[i] + carry
                digits[i++] = next % 10
                carry = next / 10
            }
        }
        val s = digits.reversed().joinToString("")
        val whole = s.dropLast(scale).trimStart('0').ifEmpty { "0" }
        val part = s.takeLast(scale).trimEnd('0')
        return if (part.isEmpty()) whole else "$whole.$part"
    }

    fun summary(records: List<ActivityRecord>, today: String, target: String): ProgressSummary {
        val day = ordinal(today) ?: return ProgressSummary("0","0",0,false,0.0)
        val monday = day - (day-1) % 7
        val valid = records.distinctBy { it.id }.filter { it.day <= today && ordinal(it.day) != null && positive(it.amount) }
        val week = valid.filter { (ordinal(it.day) ?: 0) >= monday }
        val total = sum(valid)
        return ProgressSummary(total, sum(week), week.size, week.any { it.day == today },
            if (positive(target)) (total.toDouble() / target.toDouble()).coerceIn(0.0, 1.0) else 0.0)
    }

    fun upsert(records: List<ActivityRecord>, entry: ActivityRecord, today: String, habit: Boolean): List<ActivityRecord> {
        if (entry.id.isBlank() || ordinal(today) == null || ordinal(entry.day) == null ||
            entry.day > today || !positive(entry.amount)) return records
        if (habit && (entry.amount != "1" || records.any { it.id != entry.id && it.day == entry.day })) return records
        val index = records.indexOfFirst { it.id == entry.id }
        if (index < 0) return records + entry
        return records.toMutableList().also { it[index] = entry }
    }

    fun remove(records: List<ActivityRecord>, id: String): List<ActivityRecord> = records.filterNot { it.id == id }

    fun toggle(records: List<ActivityRecord>, today: String, id: String): List<ActivityRecord> {
        if (records.any { it.id == id }) return records
        val done = records.firstOrNull { it.day == today }
        return if (done == null) upsert(records, ActivityRecord(id,today,"1",""), today,true)
            else remove(records, done.id)
    }
}
