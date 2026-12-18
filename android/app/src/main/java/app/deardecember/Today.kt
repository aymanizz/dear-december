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
    val list = remember(j, day, today) { j.focus(day, today) }
    BackHandler(past && ui.page == "home" && ui.tab == 0 && ui.logging == null) { dayNumber = today.toEpochDay() }
    if (j.showLandscape) DayBanner(day, ui)
    Column(wide.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WeekStrip(day, today, entries) { dayNumber = it.toEpochDay() }
        if (!past) PlanningPrompt(ui)
        val focus = if (past) day.format(DateTimeFormatter.ofPattern("EEEE")) + "’s focus" else "Today’s focus"
        Section(focus, if (past) "" else "Add goal", icon = R.drawable.ic_plus) { ui.push("start") }
        if (list.isEmpty()) Text(if (past) "No active goals on this date." else "Start a goal or restore one from My goals.")
        list.take(if (expanded) list.size else 4).forEach { goal ->
            key(goal.id, day) { GoalRow(ui, goal, action = true, day = day) }
        }
        if (list.size > 4) TextButton({ expanded = !expanded }) {
            Text(if (expanded) "Show less" else "Show ${list.size-4} more")
        }
        if (day !in entries && list.size == 1) {
            val tip = when (list.single().kind) {
                "daily", "once" -> "Tap the circle to check in."
                "project" -> "Open the checklist to complete a step."
                else -> "Tap + to record progress."
            }
            Text("$tip Tap the goal name for details.", style = MaterialTheme.typography.bodyMedium)
        }
        Section(if (past) "Logged on ${day.format(DateTimeFormatter.ofPattern("d MMM"))}" else "Logged today",
            "History") { ui.push("history") }
        Activities(ui, j.goals, day)
        LetterPrompt(ui)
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
                Text(day.format(DateTimeFormatter.ofPattern("d MMM yyyy")))
            }
            Spacer(Modifier.weight(1f))
            if (day != today) TextButton({ select(today) }) { Text("Today") }
            IconButton({ select(day.minusWeeks(1)) }) {
                Icon(painterResource(R.drawable.ic_previous), "Previous week")
            }
            IconButton({ select(nextWeek(day, today)) }, enabled = !inCurrentWeek(day, today)) {
                Icon(painterResource(R.drawable.ic_next), "Next week")
            }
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
                Text(when {
                    ui.journal.canOpenLetter(ui.today) -> "Ready to open"
                    ui.journal.sealed -> "Sealed until 1 December ${ui.journal.openYear}"
                    else -> "What do you hope to remember?"
                },
                    style = MaterialTheme.typography.bodySmall)
            }
            Image(painterResource(R.drawable.envelope), null, Modifier.padding(start = 10.dp).width(48.dp))
        }
    }
}
