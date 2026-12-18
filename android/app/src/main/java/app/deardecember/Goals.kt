package app.deardecember

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import app.deardecember.core.*
import java.time.*
import java.time.format.DateTimeFormatter

@Composable fun Section(title: String, link: String="", onClick:()->Unit = {}) {
    Row(wide,verticalAlignment=Alignment.CenterVertically){
        Text(title, Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
        if(link.isNotEmpty()) TextButton(onClick){Text(link)}
    }
}

@Composable fun Art(goal: Goal) {
    val id=when(GoalEngine.suggest(goal.title).art){
        "book" -> R.drawable.book
        "water" -> R.drawable.water
        "shoe" -> R.drawable.shoe
        "lotus" -> R.drawable.lotus
        else -> R.drawable.star
    }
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
@Composable fun GoalRow(ui:ScreenState, g:Goal, action:Boolean=false){
    val p = ui.journal.stats(g,ui.today)
    Surface(shape=RoundedCornerShape(16.dp),modifier=wide) {
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Row(Modifier.weight(1f).clickable { ui.push("detail:${g.id}") },verticalAlignment=Alignment.CenterVertically){
                Art(g)
                Column(Modifier.padding(horizontal=10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Text(g.title,fontWeight=FontWeight.SemiBold)
                    Text(listOf(g.reminder,caption(g,p)).filter(String::isNotBlank).joinToString(" · "),style=MaterialTheme.typography.bodySmall)
                    if(g.kind!="daily" && g.kind!="once") LinearProgressIndicator(progress={p.fraction.toFloat()},modifier=wide)
                }
            }
            if(action) {
                val binary = g.habit || g.kind=="once"
                FilledTonalButton({ ui.log(g) },contentPadding=PaddingValues(8.dp), enabled=!ui.store.busy){
                    Text(if(binary) if(p.done) "Undo" else "Check" else if(g.kind=="project") "Steps" else "+ Log")
                }
            }else TextButton({ui.push("detail:${g.id}")}){Text("View")}
        }
    }
}
@Composable fun Today(ui:ScreenState){
    val j=ui.journal
    val today=ui.today
    var expanded by remember { mutableStateOf(false) }
    val list=j.goals.filter { it.active(today) && !it.upcoming(today) }.sortedByDescending {
        Planner.priority(it.id in j.pins, if(it.kind in schedules) "" else it.deadline.toString(), it.reminder, today.toString())
    }
    Box(wide){
        Image(painterResource(R.drawable.landscape),null,wide.aspectRatio(1.85f),contentScale=ContentScale.Crop)
        Text(if(j.name.isBlank()) "A fresh start." else "Hello,\n${j.name}",Modifier.padding(14.dp),
            color=androidx.compose.ui.graphics.Color(0xff193927),fontFamily=FontFamily.Serif,fontSize=26.sp)
    }
    Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")))
    Row(wide,horizontalArrangement=Arrangement.SpaceEvenly) {
        for(i in 1..7) {
            val date=today.plusDays((i-today.dayOfWeek.value).toLong())
            TextButton({ui.push("date:$date")},Modifier.weight(1f),enabled=date<=today,contentPadding=PaddingValues(0.dp)){
                Text(date.dayOfMonth.toString(),fontWeight=if(date==today) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    Section("Today’s focus","+ Add goal"){ui.push("start")}
    if(list.isEmpty())Text("Your first goal can be as simple as a glass of water.")
    list.take(if(expanded) list.size else 4).forEach { GoalRow(ui,it,true) }
    if(list.size>4)TextButton({expanded=!expanded}){Text(if(expanded)"Show less" else "Show ${list.size-4} more")}
    Section("Logged today","History"){ui.push("history")}
    Activities(ui,j.goals,today,3)
    OutlinedButton({ui.home(4)},wide){
        Image(painterResource(R.drawable.envelope),null,Modifier.size(34.dp))
        Text("  Your December letter →")
    }
}
@Composable fun Goals(ui:ScreenState){
    val j=ui.journal
    var manage by remember { mutableStateOf(false) }
    Section("My goals","+ New"){ui.push("start")}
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
        Surface(onClick={ui.open(g,e)},shape=RoundedCornerShape(16.dp),modifier=wide){
            Column(Modifier.padding(14.dp)){
                Text(g.title,fontWeight=FontWeight.SemiBold)
                Text("${e.day} · "+if(g.kind in amounts)"${e.value.toPlainString()} ${g.unit}" else e.step.ifBlank{"Checked in"})
                if(e.note.isNotBlank())Text(e.note)
                Text("Edit activity",color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}
@Composable fun History(ui:ScreenState){
    heading("Activity history")
    val g=ui.journal.find(ui.key)
    if(g!=null && !g.upcoming(ui.today) && g.kind!="project")Button({ui.open(g)}){Text("Add a past activity")}
    Activities(ui,ui.journal.goals.filter{g==null || it.id==g.id || it.parent==g.id})
}
@Composable fun DayReview(ui:ScreenState){
    val day=LocalDate.parse(ui.key)
    heading(day.toString())
    Activities(ui,ui.journal.goals,day)
    ui.journal.goals.filter{it.kind!="project" && !it.upcoming(ui.today)}.forEach { g ->
        OutlinedButton({ui.open(g,day=day)},wide){Text("+ ${g.title}")}
    }
}
@Composable fun Details(ui:ScreenState){
    val j=ui.journal
    val g=ui.selected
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
