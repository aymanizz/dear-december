package app.deardecember

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.DateTimeFormatter

@Composable fun YearView(ui:ScreenState){
    val day=ui.today
    val j=ui.journal
    var mode by remember { mutableStateOf(0) }
    heading("My year")
    Row(wide,horizontalArrangement=Arrangement.SpaceBetween){
        listOf("Pixels","Bingo","Timeline").forEachIndexed { i,t ->
            FilterChip(mode==i,{mode=i},{Text(t)})
        }
    }
    when(mode){
        0 -> {
            val dates=j.goals.flatMap{it.entries}.map{it.day}.filter{it.year==day.year}.toSet()
            Text("${day.year} · ${activeDayCount(dates.size)}")
            val first=day.withDayOfYear(1)
            Column {
                (0 until day.lengthOfYear()).chunked(19).forEach { week ->
                    Row(wide){
                        week.forEach{ i ->
                            val d=first.plusDays(i.toLong())
                            val active=d in dates
                            val color=when {
                                active -> MaterialTheme.colorScheme.primary
                                d>day -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.45f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(1.dp)
                                .background(color,RoundedCornerShape(2.dp))
                                .semantics { contentDescription="$d "+if(active)"active" else "no activity" }
                                .clickable(enabled=d<=day){ui.push("date:$d")})
                        }
                        if(week.size<19)Spacer(Modifier.weight((19-week.size).toFloat()))
                    }
                }
            }
            Text("One square per day from 1 January. Green marks a day with a check-in.")
            DateButton("Review a day",day,max=day){ui.push("date:$it")}
        }
        1 -> Bingo(ui)
        else -> {
            Section("Upcoming deadlines")
            val list=j.goals.filter{it.active(day)&&it.kind !in schedules && it.kind!="limit" && !j.stats(it,day).done}.sortedBy{it.deadline}
            if(list.isEmpty())Text("No upcoming deadlines.")
            list.forEach { Text(it.deadline.toString()); GoalRow(ui,it) }
        }
    }
}
@Composable fun Bingo(ui:ScreenState){
    val j=ui.journal
    var editing by remember { mutableStateOf<Square?>(null) }
    val board=List(9){ i ->
        val goal=j.goals.getOrNull(if(i>4)i-1 else i)
        j.board.find{it.position==i} ?: Square(i,goal?.id.orEmpty(),"",false)
    }
    val done=board.map { b -> b.position==4 || (j.find(b.goal)?.let{ j.stats(it,ui.today).done } ?: b.checked) }
    val lines=listOf("012","345","678","036","147","258","048","246").count { line -> line.all { done[it-'0'] } }
    Section("Resolution bingo")
    board.chunked(3).forEach { row ->
        Row(wide,horizontalArrangement=Arrangement.spacedBy(6.dp)){
            row.forEach { b ->
                val title=if(b.position==4)"Free" else j.find(b.goal)?.title ?: b.label.ifBlank{"+"}
                Surface(onClick={editing=b},enabled=b.position!=4,
                    shape=RoundedCornerShape(16.dp),
                    color=if(done[b.position])MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier=Modifier.weight(1f).heightIn(min=96.dp)){
                    Text((if(done[b.position])"✓ " else "")+title,Modifier.padding(10.dp),style=MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    Text(if(lines>0)"Completed lines · $lines" else "Three in a row. Tap a square to personalise it.")
    editing?.let { b ->
        AlertDialog(onDismissRequest={editing=null},title={Text("Bingo square")},text={
            Column {
                Pick("Goal",b.goal,mapOf("" to "Custom")+j.goals.associate{it.id to it.title}){editing=b.copy(goal=it)}
                if(b.goal.isEmpty()){
                    Field("Square",b.label){editing=b.copy(label=it)}
                    Row(verticalAlignment=Alignment.CenterVertically){Checkbox(b.checked,{editing=b.copy(checked=it)}); Text("Completed")}
                }
            }
        },confirmButton={
            TextButton({ui.store.save(j.copy(board=j.board.filter{it.position!=b.position}+b)){editing=null}}){Text("Save")}
        },dismissButton={TextButton({editing=null}){Text("Cancel")}})
    }
}

@Composable fun Insights(ui:ScreenState){
    val j=ui.journal
    val day=ui.today
    val records=j.goals.flatMap { it.entries }.map{it.day}.filter{it<=day}
    val recent=records.count{it>day.minusDays(7)}
    val previous=records.count{it>day.minusDays(14)&&it<=day.minusDays(7)}
    heading("Insights")
    if(records.isEmpty()){
        Text("Log a habit or activity to see your progress.")
        Button({ui.home()}){Text("Go to Today")}
    }else{
        val entries = if (recent == 1) "1 entry" else "$recent entries"
        Text("${activeDayCount(records.distinct().size)} · $entries in the last seven days")
        if(records.any{it<=day.minusDays(13)})Text("You logged $previous in the previous seven days.")
        val months=(1..day.monthValue).map{m -> YearMonth.of(day.year,m)}
        Section("Active days · ${day.year}")
        months.forEach { m ->
            val n=records.filter{YearMonth.from(it)==m}.distinct().size
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(m.format(DateTimeFormatter.ofPattern("MMM")),Modifier.width(50.dp))
                LinearProgressIndicator(progress={n.toFloat()/m.lengthOfMonth()},modifier=Modifier.weight(1f))
                Text("  $n")
            }
        }
    }
    val targets=j.goals.filter{it.kind=="target"&&it.active(day)}
    if(targets.isNotEmpty()){
        var choice by remember{mutableStateOf(targets.first().id)}
        val g=targets.find{it.id==choice} ?: targets.first()
        Pick("Target",g.id,targets.associate{it.id to it.title}){choice=it}
        GoalRow(ui,g)
        val pace=g.pace.ifBlank{ j.stats(g,day).pace }
        if(pace.isNotBlank()) Text("Aim for $pace ${g.unit} per ${g.period} through ${g.deadline}.")
        TextButton({ui.push("detail:${g.id}")}){Text("Review my plan")}
    }
    Button({ui.push("reflect")},wide){Text(day.format(DateTimeFormatter.ofPattern("MMMM"))+" reflection")}
    TextButton({ui.push("history")}){Text("Review activity history")}
}

@Composable fun Letter(ui:ScreenState){
    val j=ui.journal
    var writing by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }
    var text by remember(j.letter){mutableStateOf(j.letter)}
    val open=ui.today.dayOfYear==ui.today.lengthOfYear()
    heading("A letter to future me")
    Image(painterResource(R.drawable.envelope),null,wide.height(114.dp))
    if(writing){
        Field("Dear December…",text,lines=7){text=it}
        Button({ui.store.save(j.copy(letter=text,sealed=true)){writing=false}},wide,enabled=text.isNotBlank()){Text("Seal letter")}
        TextButton({ui.store.save(j.copy(letter=text,sealed=false)){writing=false}}){Text("Save draft")}
    }else{
        Text(if(j.sealed)if(open)"Opening day" else "Sealed until 31 December" else "What would you love to remember?")
        if((preview||open)&&j.sealed)Text(j.letter,fontFamily=FontFamily.Serif)
        Button({writing=true},wide){Text(if(j.letter.isBlank())"Write my letter" else "Edit my letter")}
        if(j.sealed && !open) TextButton({preview=!preview}){Text(if(preview)"Close preview" else "Preview opening day")}
    }
    Section("December memories","+ Add"){ui.push("reflect")}
    j.memories.asReversed().forEach { m ->
        Text("${m.title} · ${m.day}",style=MaterialTheme.typography.titleMedium)
        Text(m.note,fontFamily=FontFamily.Serif)
    }
}

@Composable fun Reflection(ui:ScreenState){
    val title=ui.journal.find(ui.key)?.title ?: ui.today.format(DateTimeFormatter.ofPattern("MMMM"))+" reflection"
    var body by remember { mutableStateOf("") }
    heading(title)
    Field("What would you like to remember?",body,lines=5){body=it}
    Button({ui.store.save(ui.journal.copy(memories=ui.journal.memories+Memory(title,body,ui.today.toString()))){ui.home(4)}},
        wide,enabled=body.isNotBlank()){Text("Add to December memories")}
}
@Composable fun Celebration(ui:ScreenState){
    val g=ui.selected
    Image(painterResource(R.drawable.star),null,wide.height(100.dp))
    heading("You did it!")
    Text(g.title)
    if(g.reward.isNotBlank())Text("Your reward · ${g.reward}")
    Button({ui.push("reflect:${g.id}")},wide){Text("Save a December memory")}
    TextButton({ui.back()}){Text("Done")}
}
@Composable fun Profile(ui:ScreenState){
    val j=ui.journal
    var name by remember { mutableStateOf(j.name) }
    var theme by remember { mutableStateOf(j.theme) }
    heading("My preferences")
    Field("First name",name){name=it.take(24)}
    Pick("Appearance",theme,listOf("System","Light","Dark").associateWith{it}){theme=it}
    Button({ui.store.save(j.copy(name=name.trim(),theme=theme)){ui.back()}},wide){Text("Save preferences")}
    DebugClockPanel(ui)
    TextButton({ui.push("start")}){Text("Replay onboarding")}
    Text("Saved on this device. Reminders follow your local time and may be delayed by Android.")
}

private fun activeDayCount(count: Int) = if (count == 1) "1 active day" else "$count active days"
