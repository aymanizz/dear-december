package app.deardecember

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import java.time.LocalDate

val amounts = listOf("target","linked","limit","measure")
val schedules = listOf("daily","weekly","monthly")
val kinds = linkedMapOf("daily" to "Daily habit", "weekly" to "Weekly routine", "monthly" to "Monthly routine",
    "target" to "Amount by a date", "limit" to "Monthly limit", "once" to "One-off experience",
    "project" to "Project steps", "linked" to "Linked amount", "measure" to "Measurement")
val categories = listOf("Personal","Health","Home","Creative","Work","Social")

class ScreenState(val store: LocalStore) {
    val journal get() = store.data!!
    var now by mutableStateOf(appNow(store.getApplication<android.app.Application>()).toLocalDateTime())
        private set
    val today: LocalDate get() = now.toLocalDate()
    fun refreshClock() { now = appNow(store.getApplication<android.app.Application>()).toLocalDateTime() }
    var tab by mutableIntStateOf(0)
    val notices = SnackbarHostState()
    val stack = mutableStateListOf<String>()
    val page get() = stack.lastOrNull()?.substringBefore(":") ?: if (journal.started) "home" else "start"
    val key get() = stack.lastOrNull()?.substringAfter(":", "").orEmpty()
    val selected get() = journal.find(key)!!
    var wish by mutableStateOf("")
    var draft by mutableStateOf(Goal(""))
    var logging by mutableStateOf<String?>(null)
    var editing by mutableStateOf<String?>(null)
    var entryDay by mutableStateOf(today)
    fun back() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    fun push(route: String) { stack.add(route); store.error = "" }
    fun home(index: Int = 0) { stack.clear(); tab = index; wish = "" }
    fun startPlan(text: String) {
        wish = text
        draft = app.deardecember.draft(text, today)
        if (text.contains("read", true) && text.none { it.isDigit() } && !text.contains("daily", true)) push("clarify")
        else push("plan")
    }
    fun begin(g: Goal) { draft = g; push("plan") }
    fun open(g: Goal, entry: Entry? = null, day: LocalDate = today) {
        if (g.upcoming(today) || day > today) return
        entryDay = day; editing = entry?.id; logging = g.id; store.error = ""
    }
    fun commit(g: Goal, updated: Goal, after: () -> Unit = {}) {
        val next = journal.replace(updated)
        val celebrate = !g.habit && !journal.stats(g,today).done && next.stats(updated,today).done
        store.save(next) { after(); if (celebrate) push("celebrate:${g.id}") }
    }
    fun log(g: Goal, day: LocalDate = today) {
        if (g.upcoming(today) || day > today) return
        when(g.kind) {
            "daily" -> commit(g, g.toggle(day))
            "once" -> {
                val prior = g.entries.firstOrNull()
                if (prior != null && prior.day > day) open(g, prior, prior.day)
                else commit(g, prior?.let { g.remove(it.id) } ?: g.record(Entry(day, 1.toBigDecimal()),today))
            }
            "project" -> push("detail:${g.id}")
            else -> open(g, day = day)
        }
    }
}

@Composable fun PlanningYear(ui: ScreenState, g: Goal, change: (Goal) -> Unit) {
    if (g.entries.isNotEmpty()) return
    val year = ui.today.year
    val years = listOf(year, year+1).associate { it.toString() to it.toString() }
    Pick("Plan for", g.created.year.toString(), years) { change(g.planFor(it.toInt(), ui.today)) }
    if (g.upcoming(ui.today)) androidx.compose.material3.Text("Starts 1 January ${g.created.year}. Find it in Goals until then.")
}
