package app.deardecember

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalTime

internal object JournalBackup {
    const val LIMIT = 16 * 1024 * 1024
    class TooLarge : Exception()
    class Incompatible : Exception()

    private fun envelope(journal: Journal) = JSONObject()
        .put("format", "dear-december").put("version", 1)
        .put("platform", "android").put("journal", journal.asJson())

    fun export(journal: Journal): ByteArray {
        validate(journal)
        return envelope(journal).toString().toByteArray().also { if (it.size > LIMIT) throw TooLarge() }
    }

    fun read(stream: InputStream): Journal {
        val output = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val count = stream.read(chunk)
            if (count < 0) break
            if (output.size() + count > LIMIT) throw TooLarge()
            output.write(chunk, 0, count)
        }
        val text = output.toByteArray().decodeToString(throwOnInvalidSequence = true)
        checkStructure(text)
        val root = JSONObject(text)
        if (root.opt("format") != "dear-december" || root.opt("version") != 1 ||
            root.opt("platform") != "android") throw Incompatible()
        val raw = root.getJSONObject("journal")
        val goals = raw.getJSONArray("goals")
        // Never expand scientific notation supplied by an external file via BigDecimal.toPlainString().
        repeat(goals.length()) { i ->
            val goal = goals.getJSONObject(i)
            checkAmount(goal.get("target"))
            checkAmount(goal.get("initial"))
            val entries = goal.getJSONArray("entries")
            repeat(entries.length()) { checkAmount(entries.getJSONObject(it).get("value")) }
        }
        val journal = decode(raw)
        // Local decoding deliberately fills missing fields for legacy versions. An import
        // must instead contain every field and preserve its type without coercion.
        require(matches(root, envelope(journal)))
        validate(journal)
        return journal
    }

    private val amount = Regex("-?[0-9]+(\\.[0-9]+)?")
    private fun checkAmount(value: Any) {
        require(value is String && value.length <= 128 && amount.matches(value))
    }

    private fun matches(a: Any, b: Any): Boolean = when {
        a is JSONObject && b is JSONObject -> a.length() == b.length() &&
            a.keys().asSequence().all { b.has(it) && matches(a.get(it), b.get(it)) }
        a is JSONArray && b is JSONArray -> a.length() == b.length() &&
            (0 until a.length()).all { matches(a.get(it), b.get(it)) }
        else -> a == b
    }

    // Bound recursive parsing and reject trailing documents before passing data to org.json.
    private fun checkStructure(text: String) {
        var depth = 0
        var quoted = false
        var escaped = false
        var closed = false
        for (c in text) {
            if (quoted) {
                if (escaped) escaped = false
                else if (c == '\\') escaped = true
                else if (c == '"') quoted = false
            } else if (!c.isWhitespace()) {
                require(!closed)
                when (c) {
                    '"' -> quoted = true
                    '{', '[' -> require(++depth <= 8)
                    '}', ']' -> closed = --depth == 0
                    '/', '#', '\'' -> error("Invalid JSON")
                }
            }
        }
        require(closed && depth == 0 && !quoted)
    }

    private fun validate(j: Journal) {
        require(j.started && j.theme in listOf("Light", "Dark", "System"))
        require(if (j.sealed) j.letter.isNotBlank() && (j.openYear ?: 0) in 1..9999 else j.openYear == null)
        require(j.archive.all { it.year in 1..9999 && it.body.isNotBlank() && it.openedOn.year in it.year..9999 })
        j.memories.forEach { LocalDate.parse(it.day) }
        val ids = j.goals.associateBy { it.id }
        require(ids.size == j.goals.size && j.pins.size <= 3 && j.pins.all { it in ids })
        require(j.board.map { it.position }.distinct().size == j.board.size)
        require(j.board.all { it.position in 0..8 && (it.goal.isEmpty() || it.goal in ids) })
        val entries = mutableSetOf<String>()
        for (g in j.goals) {
            require(g.id.isNotBlank() && g.title.isNotBlank() && g.kind in kinds)
            require(g.created.year in 1..9999 && g.deadline.year in 1..9999)
            require(g.sessions in 0..99 && g.period in listOf("week", "month"))
            checkAmount(g.target.toPlainString())
            checkAmount(g.initial.toPlainString())
            require(g.target.signum() > 0 || (g.kind == "limit" && g.target.signum() == 0))
            if (g.reminder.isNotEmpty()) LocalTime.parse(g.reminder)
            if (g.paused.isNotEmpty()) require(LocalDate.parse(g.paused).year in 1..9999)
            if (g.parent.isNotEmpty()) require(g.parent != g.id && ids[g.parent]?.kind == "target")
            if (g.kind == "linked") require(ids[g.source]?.kind == "target")
            for (e in g.entries) {
                checkAmount(e.value.toPlainString())
                require(e.day.year in 1..9999 && e.value.signum() > 0)
                require(e.id.isNotBlank() && entries.add(e.id))
                if (g.kind == "project") require(e.step in g.steps)
            }
        }
    }
}
