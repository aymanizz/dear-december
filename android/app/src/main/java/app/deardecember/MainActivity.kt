package app.deardecember

import android.os.Bundle
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import android.content.pm.ActivityInfo
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val store by viewModels<LocalStore>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (resources.configuration.smallestScreenWidthDp < 600 && !isInMultiWindowMode) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        enableEdgeToEdge()
        setContent {
            val dark = store.data?.theme == "Dark" || store.data?.theme != "Light" && isSystemInDarkTheme()
            LaunchedEffect(dark) {
                val bars = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                bars.isAppearanceLightStatusBars = !dark
                bars.isAppearanceLightNavigationBars = !dark
            }
            val colors = if (dark) darkColorScheme(
                secondary = Color(0xff9edbb8), primaryContainer = Color(0xff253f31),
                secondaryContainer = Color(0xff253f31), onPrimaryContainer = Color(0xfff0f5ef),
                onSecondaryContainer = Color(0xfff0f5ef), surfaceVariant = Color(0xff394b40),
                background = Color(0xff101913), surface = Color(0xff1c2921),
                primary = Color(0xff9edbb8), onPrimary = Color(0xff133424),
                onBackground = Color(0xfff0f5ef), onSurface = Color(0xfff0f5ef),
                onSurfaceVariant = Color(0xffbbcbc0)
            ) else lightColorScheme(
                secondary = Color(0xff216a4d), primaryContainer = Color(0xffddeee0),
                secondaryContainer = Color(0xffddeee0), onPrimaryContainer = Color(0xff19201c),
                onSecondaryContainer = Color(0xff19201c), surfaceVariant = Color(0xffdce3da),
                background = Color(0xfff9faf3), surface = Color(0xffeef2e9),
                primary = Color(0xff216a4d), onPrimary = Color.White,
                onBackground = Color(0xff19201c), onSurface = Color(0xff19201c),
                onSurfaceVariant = Color(0xff4d5d54)
            )
            MaterialTheme(colorScheme = colors) { key(store.generation) { App(store) } }
        }
    }
}

private val examples = listOf("Read 12 books", "Run 250 miles", "Drink more water", "Save £3,000")
private val pictures = listOf(R.drawable.book, R.drawable.shoe, R.drawable.water, R.drawable.star)
private val full = Modifier.fillMaxWidth()
internal fun decimal(text: String) = text.replace(',', '.').toBigDecimalOrNull()
    ?.takeIf { it.signum() > 0 && it.scale() in 0..4 && it.precision() <= 12 }
@Composable internal fun heading(text: String) = Text(text, style = MaterialTheme.typography.headlineMedium)
@Composable internal fun hero(ui: ScreenState) = Image(painterResource(sceneDrawable(rememberDailyBanner(ui.today).landscape(ui.journal.landscape).key, ui.now.hour)), null,
    full.aspectRatio(1.8f).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Crop)

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun App(store: LocalStore) {
    val journal = store.data
    if (journal == null) {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                if (store.error.isEmpty()) CircularProgressIndicator()
                else Column(Modifier.safeDrawingPadding().padding(24.dp)) {
                    Text(store.error)
                    Button({ store.load() }) { Text("Retry opening your journal") }
                    BackupActions(store)
                }
            }
        }
        return
    }
    val ui = remember(store) { ScreenState(store) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { while (true) { ui.refreshClock(); delay(30000) } }
    val page = ui.page
    val tabs = listOf("Today", "Goals", "My year", "Insights", "Letter")
    val symbols = listOf(R.drawable.nav_today,R.drawable.nav_goals,R.drawable.nav_year,R.drawable.nav_insights,R.drawable.nav_letter)
    val destination = Destination(page, ui.key, ui.tab, ui.stack.size)
    val offset = with(LocalDensity.current) { 30.dp.roundToPx() } *
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    BackHandler(ui.stack.isNotEmpty()) { ui.back() }
    Scaffold(topBar = { AppHeader(ui) }, snackbarHost = { SnackbarHost(ui.notices) }, bottomBar = {
        if (page == "home") NavigationBar {
            tabs.forEachIndexed { i, title ->
                NavigationBarItem(selected = ui.tab == i, onClick = { ui.tab = i },
                    icon = { Icon(painterResource(symbols[i]), null) },
                    label = { Text(title, maxLines = 1, fontSize = 11.sp) })
            }
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            contentAlignment = Alignment.TopCenter) {
            AnimatedContent(
                targetState = destination,
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
                transitionSpec = { pageMotion(offset) },
                label = "Page navigation"
            ) { route ->
                Page(ui, route)
            }
            journal.goals.find { it.id == ui.logging }?.let { goal ->
                val current = goal.entries.find { it.id == ui.editing }
                ActivityEditor(goal, current, store, ui.today, ui.entryDay, close = { ui.logging = null }) { updated ->
                    val deleted = current?.takeIf { old -> updated.entries.none { it.id == old.id } }
                    ui.commit(goal, updated) {
                        ui.logging = null
                        if (deleted != null) scope.launch {
                            val result = ui.notices.showSnackbar("Activity removed", "Undo", duration = SnackbarDuration.Long)
                            if (result != SnackbarResult.ActionPerformed) return@launch
                            val latest = store.data ?: return@launch
                            val target = latest.find(goal.id) ?: return@launch
                            val restored = target.record(deleted, ui.today)
                            if (store.busy || restored.entries.none { it.id == deleted.id }) {
                                ui.notices.showSnackbar("Could not restore. Check activity history.")
                            } else store.save(latest.replace(restored)) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(ui: ScreenState, route: Destination) {
    val journal = ui.journal
    val store = ui.store
    Column(Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(rememberScrollState())
        .padding(horizontal = if (route.page=="home" && route.tab==0) 0.dp else 18.dp)
        .padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (route.page) {
            "start" -> {
                if (journal.showLandscape) hero(ui)
                heading("What would you love to do this year?")
                Text("Start with one wish. We’ll help you turn it into a plan you can change along the way.")
                OutlinedTextField(ui.wish, { ui.wish = it.take(90) }, full,
                    label = { Text("This year, I want to…") }, singleLine = true)
                examples.indices.chunked(2).forEach { pair ->
                    Row(full, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { i ->
                            OutlinedButton(onClick = { ui.startPlan(examples[i]) },
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(6.dp)) {
                                Image(painterResource(pictures[i]), null, Modifier.size(28.dp))
                                Text(examples[i], Modifier.padding(start = 5.dp))
                            }
                        }
                    }
                }
                Button({ ui.startPlan(ui.wish) }, full, enabled = ui.wish.isNotBlank()) { Text("Create my plan") }
                TextButton({ store.save(journal.copy(started = true)) { ui.home() } }, full) {
                    Text(if (journal.started) "Back to Today" else "Skip for now")
                }
                if (!journal.started) BackupActions(store)
            }
            "backup" -> BackupScreen(store)
            "about" -> About(ui)
            "licenses" -> Licenses()
            "clarify" -> {
                heading("How would you like to track reading?")
                Button({ ui.begin(ui.draft.copy(kind="target", unit="books", target=12.toBigDecimal())) }) { Text("Books completed") }
                OutlinedButton({ ui.begin(ui.draft.copy(kind="daily", unit="")) }) { Text("Daily reading habit") }
            }
            "plan" -> Editor(ui)
            "detail" -> Details(ui, route.key)
            "history" -> History(ui, route.key)
            "date" -> DayReview(ui, route.key)
            "profile" -> Profile(ui)
            "reflect" -> Reflection(ui, route.key)
            "celebrate" -> Celebration(ui, route.key)
            else -> when (route.tab) {
                0 -> Today(ui)
                1 -> Goals(ui)
                2 -> YearView(ui)
                3 -> Insights(ui)
                4 -> Letter(ui)
            }
        }
        if (store.error.isNotEmpty() && ui.logging == null) Text(store.error, color = MaterialTheme.colorScheme.error)
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ActivityEditor(
    goal: Goal, original: Entry?, store: LocalStore, today: LocalDate, entryDay: LocalDate, close: () -> Unit, save: (Goal) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf((original?.day ?: entryDay).toString()) }
    val numeric = goal.kind in amounts
    var amount by rememberSaveable { mutableStateOf(original?.value?.toPlainString().orEmpty()) }
    var note by rememberSaveable { mutableStateOf(original?.note.orEmpty()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var problem by rememberSaveable { mutableStateOf("") }
    val day = LocalDate.parse(selected)
    val value = if (!numeric) BigDecimal.ONE else decimal(amount)
    ModalBottomSheet(
        onDismissRequest = { if (!store.busy) close() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            heading(if (original == null) "Log progress" else "Edit activity")
            Text(goal.title)
            if (numeric) {
                OutlinedTextField(amount, { amount = it.take(18) }, full, singleLine = true,
                    label = { Text("Amount in ${goal.unit}") },
                    isError = amount.isNotBlank() && value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
            DateButton("Date", day, min = goal.created.takeIf { goal.scheduledStart }, max = today) {
                selected = it.toString()
                problem = ""
            }
            OutlinedTextField(note, { note = it.take(500) }, full,
                label = { Text("Note (optional)") }, maxLines = 4)
            if (goal.sessions > 0) Text("This activity updates both your total and weekly session count.")
            if (problem.isNotEmpty() || store.error.isNotEmpty()) {
                Text(problem.ifEmpty { store.error }, color = MaterialTheme.colorScheme.error)
            }
            Button({
                if (value != null) {
                    val candidate = original?.copy(day = day, value = value, note = note)
                        ?: Entry(day, value, note = note)
                    val updated = if (goal.kind == "once" && original == null && goal.entries.isNotEmpty()) goal else goal.record(candidate, today)
                    if (updated.entries.any { it.id == candidate.id && it.day == day &&
                            it.value.compareTo(value) == 0 && it.note == note }) save(updated)
                    else problem = if (goal.habit) "Choose another day without a check-in."
                        else "Check the date and amount, then try again."
                }
            }, full, enabled = !store.busy && value != null) {
                Text(if (original == null) "Save activity" else "Save changes")
            }
            if (original != null) TextButton({ confirmDelete = true }, full, enabled = !store.busy) {
                Text("Remove activity", color = MaterialTheme.colorScheme.error)
            }
            TextButton(close, full, enabled = !store.busy) { Text("Cancel") }
        }
    }
    if (original != null && confirmDelete) {
        AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Remove this activity?") },
            text = { Text("This removes the entry and updates your progress.") },
            confirmButton = { TextButton({
                confirmDelete = false
                save(goal.remove(original.id))
            }, enabled = !store.busy) { Text("Remove") } },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep") } })
    }
}

