package app.deardecember

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

fun Journal.needsDecemberPlan(day: LocalDate): Boolean =
    day.monthValue == 12 && goals.none { !it.archived && it.created.year == day.year + 1 }

fun Journal.nextPlanningAlert(now: ZonedDateTime, lastPlanYear: Int): ZonedDateTime? {
    if (!planningReminder) return null
    val december = LocalDate.of(now.year, 12, 1)
    val day = now.toLocalDate()
    val thisSeason = day <= december && lastPlanYear < now.year + 1 && needsDecemberPlan(december)
    val year = if (thisSeason) now.year else maxOf(now.year + 1, lastPlanYear)
    return maxOf(LocalDate.of(year, 12, 1).atTime(LocalTime.of(9, 0)).atZone(now.zone), now.plusSeconds(10))
}
