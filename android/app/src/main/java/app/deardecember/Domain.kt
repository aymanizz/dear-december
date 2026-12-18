package app.deardecember

import app.deardecember.core.ActivityRecord
import app.deardecember.core.GoalEngine
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

// The Android v1 persistence shape stays stable. Only this boundary maps it to the shared model.
data class Entry(
    val day: LocalDate,
    val value: BigDecimal,
    val id: String = UUID.randomUUID().toString(),
    val note: String = "",
    val step: String = ""
) {
    fun record() = ActivityRecord(id, day.toString(), value.toPlainString(), note)
}

data class Goal(
    val title: String,
    val unit: String = "",
    val target: BigDecimal = BigDecimal.ONE,
    val sessions: Int = 0,
    val entries: List<Entry> = emptyList(),
    val id: String = UUID.randomUUID().toString(),
    val kind: String = if (unit.isBlank()) "daily" else "target",
    val category: String = "Personal",
    val deadline: LocalDate = LocalDate.now().withMonth(12).withDayOfMonth(31),
    val created: LocalDate = LocalDate.now(),
    val reminder: String = "",
    val reward: String = "",
    val parent: String = "",
    val source: String = "",
    val steps: List<String> = emptyList(),
    val initial: BigDecimal = BigDecimal.ZERO,
    val pace: String = "",
    val period: String = "week",
    val paused: String = "",
    val archived: Boolean = false,
    // Older journals used January 1 as the marker for goals planned ahead.
    val scheduledStart: Boolean = created.dayOfYear == 1,
    val art: String? = null
) {
    val displayIcon get() = app.deardecember.core.GoalIcons.resolve(art, title)
    val habit get() = kind == "daily"
    fun upcoming(day: LocalDate) = created.isAfter(day)
    fun availableOn(day: LocalDate, today: LocalDate) =
        day <= today && !upcoming(today) && (!scheduledStart || !upcoming(day))

    fun planFor(year: Int, today: LocalDate): Goal {
        if (entries.isNotEmpty() || year !in today.year..today.year + 1) return this
        val start = if (year == today.year) today else LocalDate.of(year,1,1)
        return copy(created=start, scheduledStart=year > today.year, deadline=LocalDate.of(year,12,31), pace="")
    }
    fun active(day: LocalDate) = !archived && (paused.isEmpty() || paused <= day.toString())
    private fun records() = entries.map { it.record() }
    private fun mapped(next: List<ActivityRecord>) = copy(entries = next.map {
        Entry(LocalDate.parse(it.day), it.amount.toBigDecimal(), it.id, it.note, entries.find { e -> e.id == it.id }?.step.orEmpty())
    })
    fun progress(today: LocalDate) = GoalEngine.summary(records(), today.toString(), target.toPlainString())
    fun record(entry: Entry, today: LocalDate) =
        mapped(GoalEngine.upsert(records(), entry.record(), today.toString(), habit)).let { result ->
            if (entry.step.isEmpty()) result else result.copy(entries = result.entries.map { if (it.id == entry.id) entry else it })
        }
    fun toggle(today: LocalDate) =
        mapped(GoalEngine.toggle(records(), today.toString(), UUID.randomUUID().toString()))
    fun remove(entryId: String) = mapped(GoalEngine.remove(records(), entryId))
}

fun suggest(raw: String): Goal = GoalEngine.suggest(raw).let {
    Goal(it.title, it.unit, it.target.toBigDecimal(), it.sessions)
}

data class Memory(val title: String, val note: String, val day: String)
data class Square(val position: Int, val goal: String, val label: String, val checked: Boolean)
data class Journal(
    val started: Boolean = false,
    val goals: List<Goal> = emptyList(),
    val name: String = "",
    val theme: String = "System",
    val pins: List<String> = emptyList(),
    val letter: String = "",
    val sealed: Boolean = false,
    val memories: List<Memory> = emptyList(),
    val board: List<Square> = emptyList(),
    val landscape: String? = null,
    val showLandscape: Boolean = true,
    val openYear: Int? = null,
    val archive: List<OpenedLetter> = emptyList(),
    val planningReminder: Boolean = false
) {
    fun replace(goal: Goal) = copy(goals = goals.map { if (it.id == goal.id) goal else it })
    fun find(id: String) = goals.find { it.id == id }
}

fun draft(wish: String, today: LocalDate): Goal {
    val plan = app.deardecember.core.Planner.suggest(wish, today.toString())
    return Goal(wish.trim(), plan.unit, plan.target.toBigDecimal(), plan.sessions,
        kind = plan.kind, period = plan.period, initial = plan.initial.toBigDecimal(),
        deadline = LocalDate.parse(plan.end), created = today, scheduledStart = false)
        .planFor(app.deardecember.core.Season.planningYear(today.year, today.monthValue), today)
}

fun Journal.stats(g: Goal, day: LocalDate): app.deardecember.core.PlanProgress {
    val projectionDay = if (g.scheduledStart) maxOf(day, g.created) else day
    fun events(goal: Goal) = (goal.entries + goals.filter {
        it.parent == goal.id && it.kind == "target"
    }.flatMap { it.entries }).filter { it.day <= day && (!goal.scheduledStart || it.day >= goal.created) }.distinctBy { it.id }.map { it.record() }
    val plan = app.deardecember.core.PlanSpec(g.kind, g.unit, g.target.toPlainString(),
        g.initial.toPlainString(), g.deadline.toString(), g.period.lowercase(), g.sessions, g.target.toPlainString())
    val source = find(g.source)?.let {
        GoalEngine.summary(events(it), day.toString(), it.target.toPlainString()).total
    } ?: "0"
    return app.deardecember.core.Planner.progress(plan, events(g), projectionDay.toString(), source)
}

internal fun nextWeek(day: LocalDate, today: LocalDate) = minOf(day.plusWeeks(1), today)
internal fun inCurrentWeek(day: LocalDate, today: LocalDate) =
    day >= today.minusDays(today.dayOfWeek.value - 1L)

/** Preserve urgency, pin priority and insertion order within each group. */
internal fun Journal.focus(day: LocalDate, today: LocalDate): List<Goal> {
    val ranked = goals.filter { it.active(today) && it.availableOn(day, today) }.sortedByDescending {
        val routine = it.kind in listOf("daily", "weekly", "monthly")
        app.deardecember.core.Planner.priority(it.id in pins, if (routine) "" else it.deadline.toString(), it.reminder, day.toString())
    }
    val logged = goals.filter { goal -> goal.entries.any { it.day == day } }
        .flatMap { if (it.kind == "target") listOf(it.id, it.parent) else listOf(it.id) }.toSet()
    val (finished, pending) = ranked.partition { it.id in logged || stats(it, day).done }
    return pending + finished
}
