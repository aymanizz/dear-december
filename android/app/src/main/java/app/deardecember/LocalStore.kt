package app.deardecember

import android.app.Application
import android.util.AtomicFile
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.*
import java.time.LocalDate

private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
private fun JSONObject.strings(k: String) = optJSONArray(k)?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()

internal fun Journal.asJson() = JSONObject().put("version", 1).put("started", started)
    .put("name", name).put("theme", theme).put("pins", JSONArray(pins))
    .put("landscape", landscape).put("showLandscape", showLandscape)
    .put("letter", letter).put("sealed", sealed).put("planningReminder", planningReminder).put("openYear", openYear)
    .put("archive", JSONArray(archive.map {
        JSONObject().put("body", it.body).put("year", it.year).put("openedOn", it.openedOn.toString())
    }))
    .put("memories", JSONArray(memories.map {
        JSONObject().put("title", it.title).put("note", it.note).put("day", it.day)
    }))
    .put("board", JSONArray(board.map {
        JSONObject().put("position", it.position).put("goal", it.goal).put("label", it.label).put("checked", it.checked)
    }))
    .put("goals", JSONArray(goals.map { g ->
        JSONObject().put("id", g.id).put("art", g.art).put("title", g.title).put("target", g.target.toPlainString())
            .put("category", g.category).put("kind", g.kind).put("deadline", g.deadline.toString())
            .put("created", g.created.toString()).put("scheduledStart", g.scheduledStart).put("reminder", g.reminder).put("reward", g.reward)
            .put("parent", g.parent).put("source", g.source).put("steps", JSONArray(g.steps))
            .put("initial", g.initial.toPlainString()).put("pace", g.pace).put("period", g.period)
            .put("paused", g.paused).put("archived", g.archived)
            .put("unit", g.unit).put("sessions", g.sessions).put("entries", JSONArray(g.entries.map {
                JSONObject().put("id", it.id).put("day", it.day.toString()).put("value", it.value.toPlainString()).put("note", it.note).put("step", it.step)
            }))
    }))

internal fun decode(data: JSONObject, legacyYear: Int = LocalDate.now().year): Journal {
    require(data.getInt("version") == 1)
    return Journal(data.getBoolean("started"), data.getJSONArray("goals").objects().map { g ->
        Goal(g.getString("title"), g.getString("unit"), g.getString("target").toBigDecimal(),
            g.getInt("sessions"), g.getJSONArray("entries").objects().map {
                Entry(LocalDate.parse(it.getString("day")), it.getString("value").toBigDecimal(), it.getString("id"), it.optString("note", ""), it.optString("step"))
            }, g.getString("id"), g.optString("kind", if (g.getString("unit").isBlank()) "daily" else "target"),
            g.optString("category", "Personal"),
            LocalDate.parse(g.optString("deadline", "${LocalDate.now().year}-12-31")),
            LocalDate.parse(g.optString("created", LocalDate.now().toString())),
            g.optString("reminder"), g.optString("reward"), g.optString("parent"), g.optString("source"),
            g.strings("steps"), g.optString("initial", "0").toBigDecimal(), g.optString("pace"),
            g.optString("period", "week"), g.optString("paused"), g.optBoolean("archived"),
            g.optBoolean("scheduledStart", g.optString("created").endsWith("-01-01")),
            g.optString("art").takeIf { it.isNotBlank() })
    }, data.optString("name"), data.optString("theme", "System"), data.strings("pins"),
        data.optString("letter"), data.optBoolean("sealed"),
        data.optJSONArray("memories")?.objects()?.map {
            Memory(it.getString("title"), it.getString("note"), it.getString("day"))
        }.orEmpty(),
        data.optJSONArray("board")?.objects()?.map {
            Square(it.getInt("position"), it.getString("goal"), it.getString("label"), it.getBoolean("checked"))
        }.orEmpty(),
        landscape = data.optString("landscape").takeIf { it.isNotBlank() },
        showLandscape = data.optBoolean("showLandscape", true),
        openYear = if (data.optBoolean("sealed")) data.optInt("openYear", legacyYear) else null,
        planningReminder = data.optBoolean("planningReminder"),
        archive = data.optJSONArray("archive")?.objects()?.map {
            OpenedLetter(it.getString("body"), it.getInt("year"), LocalDate.parse(it.getString("openedOn")))
        }.orEmpty())

}

// AtomicFile requires mutual exclusion between the reminder receiver and UI writes.
internal val journalFileLock = Any()

class LocalStore(app: Application) : AndroidViewModel(app) {
    private val file = AtomicFile(app.noBackupFilesDir.resolve("journal.json"))
    var data by mutableStateOf<Journal?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf("")
    init { load() }
    fun load() = viewModelScope.launch {
        error = ""
        try {
            data = withContext(Dispatchers.IO) {
                if (!file.baseFile.exists() && !java.io.File(file.baseFile.path + ".bak").exists()) Journal() else {
                    val raw = JSONObject(String(file.readFully()))
                    // Old Android journals have no seal date. Use the last file modification
                    // year as an estimate, then persist it before any later writes can shift it.
                    val year = java.time.Instant.ofEpochMilli(file.baseFile.lastModified())
                        .atZone(java.time.ZoneId.systemDefault()).year
                    val restored = decode(raw, year)
                    if (restored.sealed && !raw.has("openYear")) write(restored)
                    restored
                }
            }
            data?.let { reconcile(it) }
        } catch (e: Exception) { error = "Could not open your journal. Your file has been preserved." }
    }

    private fun reconcile(journal: Journal) {
        runCatching { Reminders.schedule(getApplication(), journal) }
            .onFailure { error = "Your journal is safe. Check reminder settings." }
    }

    private val writes = Mutex()

    private suspend fun write(journal: Journal, verify: Boolean = false) = withContext(Dispatchers.IO) {
        val bytes = journal.asJson().toString().toByteArray()
        synchronized(journalFileLock) {
            val stream = file.startWrite()
            try {
                stream.write(bytes)
                if (verify) stream.fd.sync()
                file.finishWrite(stream)
            } catch (e: Exception) {
                file.failWrite(stream)
                throw e
            }
            // Some AtomicFile implementations log a failed rename without throwing.
            if (verify && !file.readFully().contentEquals(bytes)) throw java.io.IOException("Journal write failed")
        }
    }

    // Apply preferences immediately. Queued edits read the latest journal after
    // taking the lock, so typing cannot overwrite a recently saved activity.
    private var preferenceRevision = 0L
    fun preferences(name: String? = null, theme: String? = null,
                    landscape: String? = null, showLandscape: Boolean? = null) {
        val current = data ?: return
        data = current.copy(name = name?.take(24) ?: current.name, theme = theme ?: current.theme,
            landscape = landscape ?: current.landscape, showLandscape = showLandscape ?: current.showLandscape)
        val revision = ++preferenceRevision
        error = ""
        viewModelScope.launch {
            writes.withLock {
                if (revision != preferenceRevision) return@withLock
                try {
                    write(data ?: return@withLock)
                } catch (e: java.io.IOException) {
                    error = "Could not save preferences. Check storage and try again."
                }
            }
        }
    }

    // Invalidate navigation, editors and pending undo actions when the journal changes identity.
    var generation by mutableIntStateOf(0)
        private set

    fun replaceAll(journal: Journal?) {
        if (busy) return
        busy = true
        error = ""
        preferenceRevision++
        viewModelScope.launch {
            val app = getApplication<Application>()
            val next = journal ?: Journal()
            try {
                writes.withLock {
                    write(next, verify = true)
                    data = next
                    generation++
                }
                listOf("daily_banner", "debug_clock", "local_alerts").forEach {
                    app.getSharedPreferences(it, 0).edit { clear() }
                }
                runCatching { app.getSystemService(android.app.NotificationManager::class.java)?.cancelAll() }
                reconcile(next)
                android.widget.Toast.makeText(app, if (journal == null) "Local data deleted" else
                    "Journal restored. Check notification permissions for reminders.", android.widget.Toast.LENGTH_LONG).show()
            } catch (e: java.io.IOException) {
                error = "Could not replace your journal. Check storage and try again."
            } finally { busy = false }
        }
    }

    fun save(next: Journal, after: () -> Unit = {}) {
        if (busy || data == null) return
        val today = appNow(getApplication<android.app.Application>()).toLocalDate()
        if (data?.acceptsLetterChange(next, today) != true) {
            error = "The letter has changed. Check the opening date and try again."
            return
        }
        busy = true
        viewModelScope.launch {
            try {
                writes.withLock {
                    fun withPreferences() = data?.let { next.copy(
                        name = it.name, theme = it.theme, landscape = it.landscape, showLandscape = it.showLandscape
                    ) } ?: next
                    write(withPreferences())
                    data = withPreferences()
                }
                reconcile(next)
                after()
            } catch (e: Exception) { error = "Could not save. Check storage and try again." }
            finally { busy = false }
        }
    }
}
