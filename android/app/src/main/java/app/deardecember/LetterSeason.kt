package app.deardecember

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.sin

@Composable
internal fun LetterSeason(ui: ScreenState) {
    val journal = ui.journal
    val today = ui.today
    var editor by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var draft by remember(journal.letter) { mutableStateOf(if (journal.sealed) "" else journal.letter) }
    var opened by remember { mutableStateOf<OpenedLetter?>(null) }
    var reading by remember { mutableStateOf<OpenedLetter?>(null) }
    val target = letterYear(today)
    heading("A letter to future me")
    Box(wide, contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.envelope), null, Modifier.height(114.dp))
        if (opened != null) Confetti()
    }
    when {
        journal.sealed -> {
            editor = false
            val ready = journal.canOpenLetter(today)
            Text(if (ready) "Your December ${journal.openYear} letter is ready."
                else "Sealed until 1 December ${journal.openYear}")
            if (ready) Button({
                val next = journal.openLetter(today)
                ui.store.save(next) { opened = next.archive.last() }
            }, wide, enabled = !ui.store.busy) { Text("Open my letter") }
        }
        opened != null -> {
            Text("Dear December ${opened?.year}", style = MaterialTheme.typography.titleLarge)
            Text(opened?.body.orEmpty(), fontFamily = FontFamily.Serif)
            Text("Saved to your letter archive.")
            Button({ opened = null; editor = true }, wide) { Text("Write for December $target") }
            TextButton({ opened = null }) { Text("Close letter") }
        }
        editor -> {
            Field("Dear December…", draft, lines = 7) { draft = it }
            Button({ confirm = true }, wide, enabled = draft.isNotBlank() && !ui.store.busy) {
                Text("Seal for 1 December $target")
            }
            TextButton({ ui.store.save(journal.writeLetter(draft, false, today)) { editor = false } },
                enabled = draft.isNotBlank() && !ui.store.busy) { Text("Save draft") }
            if (confirm) AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("Seal this letter?") },
                text = { Text("You won’t be able to read or change it until 1 December $target.") },
                confirmButton = { TextButton({
                    confirm = false
                    ui.store.save(journal.writeLetter(draft, true, today)) { editor = false; draft = "" }
                }) { Text("Seal letter") } },
                dismissButton = { TextButton({ confirm = false }) { Text("Keep writing") } }
            )
        }
        else -> {
            Text("What do you hope to remember on 1 December $target?")
            Button({ editor = true }, wide) {
                Text(if (journal.letter.isBlank()) "Write my letter" else "Continue draft")
            }
        }
    }
    if (journal.archive.isNotEmpty()) {
        Section("Letter archive")
        journal.archive.asReversed().forEach { record ->
            Card(onClick = { reading = record }, modifier = wide) {
                ListItem(
                    headlineContent = { Text("December ${record.year}") },
                    supportingContent = { Text("Opened " + record.openedOn.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))) }
                )
            }
        }
        reading?.let { record ->
            AlertDialog(
                onDismissRequest = { reading = null },
                title = { Text("December ${record.year}") },
                text = { ArchivedBody(record.body) },
                confirmButton = { TextButton({ reading = null }) { Text("Close") } }
            )
        }
    }
}

@Composable
private fun ArchivedBody(body: String) {
    Text(body, Modifier.verticalScroll(rememberScrollState()), fontFamily = FontFamily.Serif)
}

@Composable
private fun Confetti() {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2000, easing = LinearEasing)) }
    val colors = listOf(Color(0xff579d78), Color(0xffe0a84d), Color(0xffd58063), Color(0xff8eaebe))
    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        repeat(54) { i ->
            val phase = t * 1.5f - (i % 11) * .045f
            if (phase !in 0f..1f) return@repeat
            val x = size.width * ((i * 23 % 53) / 53f) + 10.dp.toPx() * sin(phase * 7f + i)
            val y = size.height * phase
            rotate(phase * 400 + i * 13f, Offset(x, y)) {
                drawRect(colors[i % colors.size], Offset(x, y), Size(4.dp.toPx(), 9.dp.toPx()), alpha = 1f - phase * phase)
            }
        }
    }
}
