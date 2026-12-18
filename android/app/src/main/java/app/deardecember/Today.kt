package app.deardecember

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.deardecember.core.Planner
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun Today(ui: ScreenState) {
    val j = ui.journal
    val today = ui.today
    var dayNumber by rememberSaveable(today) { mutableLongStateOf(today.toEpochDay()) }
    val day = LocalDate.ofEpochDay(dayNumber)
    val past = day != today
    var expanded by rememberSaveable(dayNumber) { mutableStateOf(false) }
    val entries = remember(j.goals) { j.goals.flatMap { it.entries }.map { it.day }.toSet() }
    val list = j.goals.filter { it.active(today) && !it.upcoming(today) }.sortedByDescending {
        Planner.priority(it.id in j.pins, if (it.kind in schedules) "" else it.deadline.toString(), it.reminder, today.toString())
    }
    BackHandler(past && ui.logging == null) { dayNumber = today.toEpochDay() }
    DayBanner(day, ui.now.hour, j.name.takeIf { it.isNotBlank() })
    Column(wide.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WeekStrip(day, today, entries) { dayNumber = it.toEpochDay() }
        if (past) {
            Section("Logged on ${day.format(DateTimeFormatter.ofPattern("d MMM"))}", "History") { ui.push("history") }
            Activities(ui, j.goals, day)
            val available = list.filter { !it.upcoming(day) && it.kind != "project" }
            if (available.isNotEmpty()) Section("Add a past activity")
            available.forEach { goal ->
                val existing = goal.entries.firstOrNull { goal.kind == "once" || goal.habit && it.day == day }
                if (existing == null) {
                    OutlinedButton(onClick = { ui.open(goal, day = day) }, modifier = wide) {
                        Icon(painterResource(R.drawable.ic_plus), null)
                        Text(goal.title)
                    }
                }
            }
        } else {
            Section("Today’s focus", "＋ Add goal") { ui.push("start") }
            if (list.isEmpty()) Text("Start a goal or restore one from My goals.")
            list.take(if (expanded) list.size else 4).forEach { GoalRow(ui, it, true) }
            if (list.size > 4) TextButton({ expanded = !expanded }) {
                Text(if (expanded) "Show less" else "Show ${list.size-4} more")
            }
            if (day in entries) {
                Section("Logged today", "History") { ui.push("history") }
                Activities(ui, j.goals, day, 2)
            } else if (list.size == 1) {
                val tip = when (list.single().kind) {
                    "daily", "once" -> "Tap the circle to check in."
                    "project" -> "Open the goal to complete a step."
                    else -> "Tap + to record progress."
                }
                Text("$tip Tap the goal name for details.", style = MaterialTheme.typography.bodyMedium)
            }
            LetterPrompt(ui)
        }
    }
}

@Composable
private fun WeekStrip(day: LocalDate, today: LocalDate, entries: Set<LocalDate>, select: (LocalDate) -> Unit) {
    var calendar by rememberSaveable { mutableStateOf(false) }
    val monday = day.minusDays(day.dayOfWeek.value - 1L)
    val colors = MaterialTheme.colorScheme
    Column {
        Row(wide, verticalAlignment = Alignment.CenterVertically) {
            TextButton({ calendar = true }) {
                Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(day.format(DateTimeFormatter.ofPattern("MMMM yyyy")))
            }
            Spacer(Modifier.weight(1f))
            if (day != today) TextButton({ select(today) }) { Text("Today") }
        }
        Row(wide.selectableGroup()) {
            repeat(7) { i ->
                val date = monday.plusDays(i.toLong())
                val current = date == day
                val enabled = date <= today
                val label = date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy"))
                Column(
                    Modifier.weight(1f).selectable(
                        selected = current, enabled = enabled, role = Role.RadioButton,
                        onClick = { select(date) }
                    ).semantics { contentDescription = label + if (date in entries) ", activity logged" else "" }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(date.format(DateTimeFormatter.ofPattern("EEEEE")),
                        color = colors.onSurfaceVariant.copy(alpha = if (enabled) 1f else .45f),
                        style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.size(34.dp).background(if (current) colors.primary else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center) {
                        Text(date.dayOfMonth.toString(), fontWeight = FontWeight.Medium,
                            color = if (current) colors.onPrimary else colors.onSurface.copy(alpha = if (enabled) 1f else .4f))
                    }
                    Box(Modifier.size(4.dp).background(if (date in entries) colors.primary else Color.Transparent, CircleShape))
                }
            }
        }
    }
    if (calendar) CalendarPicker(day, max = today, dismiss = { calendar = false }, select = select)
}

@Composable
private fun LetterPrompt(ui: ScreenState) {
    val dark = ui.journal.theme == "Dark" || ui.journal.theme == "System" && isSystemInDarkTheme()
    Card(onClick = { ui.home(4) }, modifier = wide, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (dark) Color(0xff402f22) else Color(0xfff6e9d4),
            contentColor = MaterialTheme.colorScheme.onSurface
        )) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Your December letter", style = MaterialTheme.typography.titleMedium)
                Text(if (ui.journal.sealed) "Sealed until 31 December" else "What do you hope to remember?",
                    style = MaterialTheme.typography.bodySmall)
            }
            Image(painterResource(R.drawable.envelope), null, Modifier.padding(start = 10.dp).width(48.dp))
        }
    }
}
