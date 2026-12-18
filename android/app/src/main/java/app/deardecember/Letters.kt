package app.deardecember

import app.deardecember.core.Season
import java.time.LocalDate

data class OpenedLetter(val body: String, val year: Int, val openedOn: LocalDate)

fun letterYear(day: LocalDate) = Season.planningYear(day.year, day.monthValue)

fun Journal.writeLetter(text: String, seal: Boolean, today: LocalDate): Journal {
    if (sealed || text.isBlank()) return this
    return copy(letter = text, sealed = seal, openYear = if (seal) letterYear(today) else null)
}

fun Journal.canOpenLetter(day: LocalDate): Boolean =
    sealed && openYear != null && day >= LocalDate.of(openYear, 12, 1)

fun Journal.openLetter(day: LocalDate): Journal {
    if (!canOpenLetter(day)) return this
    val record = OpenedLetter(letter, requireNotNull(openYear), day)
    return copy(letter = "", sealed = false, openYear = null, archive = archive + record)
}

// Only the explicit opening transition may replace a sealed letter or append to the archive.
fun Journal.acceptsLetterChange(next: Journal, day: LocalDate): Boolean {
    if (next.archive != archive) {
        if (!canOpenLetter(day)) return false
        val expected = openLetter(day)
        return next.archive == expected.archive && !next.sealed && next.letter.isEmpty() && next.openYear == null
    }
    if (sealed) return next.sealed && next.letter == letter && next.openYear == openYear
    return !next.sealed || (next.openYear == letterYear(day) && next.letter.isNotBlank())
}
