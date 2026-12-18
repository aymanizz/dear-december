package app.deardecember

import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import java.time.*
import java.math.BigDecimal

val wide = Modifier.fillMaxWidth()
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Segments(options: List<String>, selected: Int, select: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = wide) {
        options.forEachIndexed { index, title ->
            SegmentedButton(
                selected = selected == index,
                onClick = { select(index) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size)
            ) { Text(title) }
        }
    }
}

@Composable fun Pick(label: String, value: String, choices: Map<String,String>, set: (String)->Unit) {
    val keys = choices.keys.toList()
    if (label == "Appearance" || label == "Break down by") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Segments(choices.values.toList(), keys.indexOf(value)) { set(keys[it]) }
        }
        return
    }
    var expanded by remember { mutableStateOf(false) }
    Surface(onClick = { expanded = true }, shape = MaterialTheme.shapes.medium, modifier = wide) {
        ListItem(
            overlineContent = { Text(label) },
            headlineContent = { Text(choices[value] ?: value) },
            trailingContent = { Text("Change", color = MaterialTheme.colorScheme.primary) }
        )
    }
    if (expanded) AlertDialog(
        onDismissRequest = { expanded = false },
        title = { Text(label) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                choices.forEach { (key, title) ->
                    Row(
                        wide.heightIn(min = 48.dp).selectable(
                            selected = value == key,
                            role = Role.RadioButton,
                            onClick = { expanded = false; set(key) }
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == key, onClick = null)
                        Text(title, Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton({ expanded = false }) { Text("Cancel") } }
    )
}
@Composable fun Field(label: String, value: String, number: Boolean = false, lines: Int = 1, set: (String)->Unit) {
    OutlinedTextField(value, set, wide, label = { Text(label) }, minLines = lines, singleLine = lines == 1,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text))
}
@Composable fun Editor(ui: ScreenState) {
    val journal = ui.journal
    val original = ui.draft
    val edit = journal.find(original.id) != null
    var g by remember(original) { mutableStateOf(original) }
    var target by remember(original) { mutableStateOf(original.target.toPlainString()) }
    var baseline by remember(original) { mutableStateOf(original.initial.toPlainString()) }
    var sessions by remember(original) { mutableStateOf(original.sessions.takeIf { it > 0 }?.toString().orEmpty()) }
    var steps by remember(original) { mutableStateOf(original.steps.joinToString("\n")) }
    var options by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (!it) message = "Notifications are disabled. You can allow reminders in system settings."
    }
    val sources = journal.goals.filter { it.id != g.id && it.kind == "target" && it.parent.isBlank() }
        .associate { it.id to it.title }
    heading(if (edit) "Edit your plan" else "Your suggested plan")
    PlanningYear(ui,g){ g=it }
    Field("Goal",g.title){ g = g.copy(title=it) }
    if (!edit) Pick("Track as",g.kind,kinds.filterKeys { it != "linked" || sources.isNotEmpty() }) { kind ->
        g = g.copy(kind=kind, parent="", source="", unit=when(kind) {
            "daily","once" -> ""
            "weekly","monthly" -> "times"
            "project" -> "steps"
            else -> original.unit
        })
        target = if (original.kind == kind) original.target.toPlainString() else "1"
    }
    if (g.kind == "linked") Pick("For each unit of",g.source, mapOf("" to "Choose goal")+sources) { g = g.copy(source=it) }
    if (g.kind in amounts || g.kind == "weekly" || g.kind == "monthly") {
        Field(when(g.kind) {
            "limit" -> "Monthly cap"
            "linked" -> "Amount per source unit"
            "weekly" -> "Times per week"
            "monthly" -> "Times per month"
            else -> "Target"
        }, target,true){ target = it }
    }
    if (g.kind == "measure") Field("Starting amount",baseline,true){ baseline = it }
    if (g.kind in amounts) {
        if (edit && g.entries.isNotEmpty()) Text("Unit · ${g.unit}")
        else Field("Unit",g.unit){ g = g.copy(unit=it) }
    }
    if (g.kind == "project") Field("One step per line",steps,lines=4){ steps = it }
    if (g.kind == "target") {
        Pick("Break down by",g.period,mapOf("week" to "Week","month" to "Month")) { g = g.copy(period=it) }
        Field("Sessions per week (optional)",sessions,true){ sessions=it }
        decimal(target)?.let { t ->
            val progress = journal.stats(g.copy(target=t), ui.today)
            if (progress.pace.isNotBlank()) Text("Aim for ${progress.pace} ${g.unit} per ${g.period} by ${g.deadline}.")
        }
    }
    TextButton({ options = !options }) { Text(if (options) "Fewer options ↑" else "More options ↓") }
    if (options) {
        Pick("Category",g.category,categories.associateWith { it }){ g=g.copy(category=it) }
        if (g.kind !in schedules && g.kind!="limit") DateButton("Finish by",g.deadline,maxOf(g.created,ui.today)){ g=g.copy(deadline=it) }
        if ((g.habit || g.kind=="target") && sources.isNotEmpty() && journal.goals.none { it.parent==g.id }) {
            Pick(if (g.habit) "Supports" else "Also count towards",g.parent,mapOf("" to "Standalone")+sources){ g=g.copy(parent=it) }
        }
        OutlinedButton({
            val at = g.reminder.takeIf { it.isNotEmpty() }?.let { LocalTime.parse(it) } ?: LocalTime.of(9,0)
            TimePickerDialog(context, { _,hour,minute ->
                g=g.copy(reminder=LocalTime.of(hour,minute).toString())
                if (Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            },at.hour,at.minute,true).show()
        },wide){ Text("Daily reminder · ${g.reminder.ifBlank { "Off" }}") }
        if (g.reminder.isNotBlank()) TextButton({ g=g.copy(reminder="") }) { Text("Turn off reminder") }
        Field("Reward (optional)",g.reward){ g=g.copy(reward=it) }
    }
    if(message.isNotBlank()) Text(message,color=MaterialTheme.colorScheme.error)
    Button({
        val list = steps.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val t = when(g.kind) {
            "daily","once" -> BigDecimal.ONE
            "project" -> list.size.toBigDecimal()
            "limit" -> if(target=="0") BigDecimal.ZERO else decimal(target)
            else -> decimal(target)
        }
        val start = baseline.replace(',','.').toBigDecimalOrNull()
        val frequency = sessions.ifBlank { "0" }.toIntOrNull()
        when {
            g.title.isBlank() -> message="Give your goal a name."
            g.kind=="project" && (list.isEmpty() || list.distinct().size!=list.size) -> message="Enter distinct project steps."
            g.kind=="project" && g.entries.any { it.step !in list } -> message="Undo completed steps before removing or renaming them."
            t==null || (g.kind in schedules && t.stripTrailingZeros().scale()>0) -> message="Check the target. Routines need a whole number."
            g.kind in amounts && g.unit.isBlank() -> message="Choose a unit."
            g.kind=="measure" && (start==null || start.compareTo(t)==0) -> message="Choose a different starting value."
            g.kind=="target" && (frequency==null || frequency !in 0..99) -> message="Use 0 to 99 sessions."
            g.kind=="linked" && g.source.isBlank() -> message="Choose a source goal."
            g.kind=="target" && ((g.parent.isNotBlank() && journal.find(g.parent)?.unit != g.unit.trim()) ||
                journal.goals.any { it.parent==g.id && !it.habit && it.unit!=g.unit.trim() }) -> message="Connected totals need identical units."
            else -> {
                val goal = g.copy(title=g.title.trim(), target=t, unit=g.unit.trim(), initial=start ?: BigDecimal.ZERO,
                    steps=list, sessions=if(g.kind=="target") frequency ?: 0 else 0, pace="")
                val next = if(edit) journal.replace(goal) else journal.copy(started=true,goals=journal.goals+goal,
                    pins=if(goal.upcoming(ui.today)) journal.pins else (journal.pins+goal.id).take(3))
                ui.store.save(next){ if(edit) ui.back() else ui.home() }
            }
        }
    },wide,enabled=!ui.store.busy){ Text(if(edit) "Save changes" else "Start this goal") }
}
