package app.deardecember

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import app.deardecember.core.*
import java.time.*

@Composable fun Section(title: String, link: String="", icon: Int? = null, onClick:()->Unit = {}) {
    Row(wide,verticalAlignment=Alignment.CenterVertically){
        Text(title, Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
        if (link.isNotEmpty()) TextButton(onClick) {
            if (icon != null) {
                Icon(painterResource(icon), null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(link)
        }
    }
}

@Composable fun Art(goal: Goal) {
    val id = goalDrawable(goal.displayIcon.key)
    Image(painterResource(id), null, Modifier.size(38.dp))
}
private fun caption(g:Goal, p:PlanProgress):String = when(g.kind){
    "daily" -> if(p.done) "Done today" else "Daily check-in"
    "once" -> if(p.done) "Completed" else "By ${g.deadline}"
    "limit" -> {
        val diff = g.target - p.value.toBigDecimal()
        "${p.value} ${g.unit} spent · ${diff.abs()} ${if(diff.signum()<0) "over" else "left"}"
    }
    "linked" -> if(p.target=="0") "Waiting for source activity" else "${p.value} of ${p.target} ${g.unit}"
    "weekly" -> "${p.value} of ${p.target} this week"
    "monthly" -> "${p.value} of ${p.target} this month"
    else -> "${p.value} of ${p.target} ${g.unit}"
}
@Composable
fun GoalRow(ui: ScreenState, g: Goal, action: Boolean = false, day: LocalDate = ui.today) {
    val p = ui.journal.stats(g, day)
    var checklist by remember { mutableStateOf(false) }
    val priorOnce = g.kind == "once" && g.entries.any { it.day != day }
    val binary = g.habit || g.kind == "once"
    val open = { ui.push("detail:${g.id}") }
    Card(onClick = open, shape = RoundedCornerShape(16.dp), modifier = wide,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Art(g)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(g.title, fontWeight = FontWeight.SemiBold)
                val summary = when {
                    priorOnce -> "Completed on ${g.entries.first().day}"
                    g.habit && p.done && day != ui.today -> "Checked in"
                    else -> caption(g,p)
                }
                Text(listOf(g.reminder, summary).filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall)
                if (!binary) LinearProgressIndicator(progress = { p.fraction.toFloat() }, modifier = wide)
            }
            if (action && g.kind == "project") {
                IconButton({ checklist = true }) { Icon(painterResource(R.drawable.ic_checklist), "Checklist · ${g.title}") }
            } else if (action && !priorOnce && (!p.done || binary)) {
                val verb = when {
                    p.done -> "Undo check-in"
                    binary -> "Check in"
                    else -> "Log activity"
                }
                IconButton({ ui.log(g, day) }, enabled = !ui.store.busy,
                    modifier = Modifier.semantics { contentDescription = "$verb · ${g.title}" }) {
                    val color = MaterialTheme.colorScheme.primary
                    if (binary && !p.done) {
                        Icon(painterResource(R.drawable.ic_circle), null, Modifier.size(36.dp), tint = color)
                    } else {
                        Box(Modifier.size(34.dp).background(color, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(painterResource(if (p.done) R.drawable.ic_check else R.drawable.ic_plus),
                                null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            } else {
                Icon(painterResource(R.drawable.ic_next), null)
            }
        }
    }
    if (checklist) {
        AlertDialog(onDismissRequest = { checklist = false },
            title = { Text(g.title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(day.toString())
                    g.steps.forEach { step ->
                        val entry = g.entries.find { it.step == step }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(entry != null && entry.day <= day, {
                                val updated = entry?.let { g.remove(it.id) }
                                    ?: g.record(Entry(day, 1.toBigDecimal(), step = step), ui.today)
                                ui.commit(g, updated)
                            }, enabled = !ui.store.busy && (entry == null || entry.day == day))
                            Text(if (entry != null && entry.day != day) "$step · ${entry.day}" else step)
                        }
                    }
                }
            }, confirmButton = { TextButton({ checklist = false }) { Text("Done") } })
    }
}
@Composable fun Goals(ui:ScreenState){
    val j=ui.journal
    var manage by remember { mutableStateOf(false) }
    Section("In focus",if(manage)"Done" else "Manage"){manage=!manage}
    if(manage){
        Text("Choose up to three goals.")
        j.goals.filter { it.active(ui.today) && !it.upcoming(ui.today) }.forEach { g ->
            Row(verticalAlignment=Alignment.CenterVertically){
                val on=g.id in j.pins
                Checkbox(on, { ui.store.save(j.copy(pins=if(on)j.pins-g.id else j.pins+g.id)) }, enabled=on || j.pins.size<3)
                Text(g.title)
            }
        }
    }else j.pins.mapNotNull(j::find).filter{it.active(ui.today) && !it.upcoming(ui.today)}.forEach { GoalRow(ui,it) }
    Section("All goals","History"){ui.push("history")}
    val groups=j.goals.groupBy{when{
        it.archived -> "Archived"
        !it.active(ui.today) -> "Paused"
        it.upcoming(ui.today) -> "Upcoming"
        j.stats(it,ui.today).done -> "Completed"
        else -> it.category
    }}
    groups.forEach { (group, goals) ->
        key(group){
            var show by remember { mutableStateOf(false) }
            OutlinedButton({show=!show},wide){Text("$group · ${goals.size}  "+if(show)"−" else "+")}
            if(show)goals.forEach { GoalRow(ui,it) }
        }
    }
}
@Composable fun Activities(ui:ScreenState, goals:List<Goal>, day:LocalDate?=null, count:Int=Int.MAX_VALUE){
    val rows=goals.flatMap{g -> g.entries.map{g to it}}.filter{day==null || it.second.day==day}
        .asReversed().sortedByDescending{it.second.day}.take(count)
    if(rows.isEmpty())Text("No activity yet.",color=MaterialTheme.colorScheme.onSurfaceVariant)
    rows.forEach{(g,e)->
        Card(onClick = { ui.open(g,e) }, shape = RoundedCornerShape(16.dp), modifier = wide,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(wide.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(g.title, fontWeight = FontWeight.SemiBold)
                    Text("${e.day} · "+if(g.kind in amounts)"${e.value.toPlainString()} ${g.unit}" else e.step.ifBlank{"Checked in"},
                        style = MaterialTheme.typography.bodySmall)
                    if(e.note.isNotBlank())Text(e.note)
                }
                Icon(painterResource(R.drawable.ic_next), "Edit activity")
            }
        }
    }
}
@Composable fun History(ui:ScreenState, routeKey:String){
    val g=ui.journal.find(routeKey)
    if(g!=null && !g.upcoming(ui.today) && g.kind!="project")Button({ui.open(g)}){Text("Add a past activity")}
    Activities(ui,ui.journal.goals.filter{g==null || it.id==g.id || it.parent==g.id})
}
@Composable fun DayReview(ui:ScreenState, routeKey:String){
    val day=LocalDate.parse(routeKey)
    heading(day.toString())
    Activities(ui,ui.journal.goals,day)
    ui.journal.goals.filter{it.kind!="project" && !it.upcoming(ui.today)}.forEach { g ->
        OutlinedButton({ui.open(g,day=day)},wide) {
            Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(g.title)
        }
    }
}
@Composable fun Details(ui:ScreenState, routeKey:String){
    val j=ui.journal
    val g=ui.journal.find(routeKey) ?: return
    val day=ui.today
    val p=j.stats(g,day)
    var pause by remember { mutableStateOf(false) }
    var adjust by remember { mutableStateOf(false) }
    var pace by remember { mutableStateOf(g.pace.ifEmpty { p.pace }) }
    fun update(goal:Goal){ ui.store.save(j.replace(goal)) }
    Section(g.title,"Edit"){ui.begin(g)}
    Text("${kinds[g.kind]} · ${g.category} · ${g.reminder}")
    heading(caption(g,p))
    LinearProgressIndicator(progress={p.fraction.toFloat()},modifier=wide)
    if(g.kind=="target"){
        Text("This week · ${p.week} ${g.unit}   /   This month · ${p.month}")
        if(g.sessions>0) Text("${p.sessions} of ${g.sessions} sessions this week")
        if(!p.done){
            Text("Plan · ${g.pace.ifBlank { p.pace }} ${g.unit} per ${g.period} until ${g.deadline}")
            TextButton({adjust=!adjust}){Text("Adjust my plan")}
            if(adjust){
                Field("Per ${g.period}",pace,true){pace=it}
                TextButton({pace=p.pace}){Text("Spread evenly · ${p.pace}")}
                if(p.catchUp.isNotEmpty())TextButton({pace=p.catchUp}){Text("Four-week catch-up pace · ${p.catchUp}")}
                if(decimal(pace)!=null && decimal(pace)!! < (p.pace.toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO))Text("This pace falls short of your target.")
                Button({update(g.copy(pace=if(pace==p.pace)"" else pace.replace(',','.')));adjust=false},enabled=decimal(pace)!=null){Text("Save pace")}
            }
        }
    }
    if(g.upcoming(day)) Text("Starts ${g.created}") else if(g.kind=="project")g.steps.forEach { step ->
        val existing=g.entries.find { it.step==step }
        Row(verticalAlignment=Alignment.CenterVertically){
            Checkbox(existing!=null,{
                ui.commit(g, existing?.let { g.remove(it.id) } ?: g.record(Entry(day,1.toBigDecimal(),step=step),day))
            })
            Text(step)
        }
    }else Button({ui.log(g)},wide){Text(if((g.habit||g.kind=="once")&&p.done)"Undo check-in" else "Log activity")}
    j.find(g.source)?.let{Text("${g.target} ${g.unit} per ${it.unit} of ${it.title}")}
    j.find(g.parent)?.let{Text("Connected to ${it.title}")}
    if(g.reward.isNotBlank())Text("Reward · ${g.reward}")
    j.goals.filter{it.parent==g.id}.forEach{GoalRow(ui,it)}
    Section("Recent activity","See all"){ui.push("history:${g.id}")}
    Activities(ui,j.goals.filter{it.id==g.id || it.parent==g.id},count=3)
    if(g.active(day)){
        Row {
            TextButton({pause=!pause}){Text("Pause")}
            TextButton({update(g.copy(archived=true))}){Text("Archive")}
        }
        if(pause){
            DateButton("Pause until",day.plusWeeks(1),day.plusDays(1)){update(g.copy(paused=it.toString()))}
            TextButton({update(g.copy(paused="9999-12-31"))}){Text("Until I’m ready")}
        }
    }else Button({update(g.copy(archived=false,paused=""))}){Text("Resume")}
}
