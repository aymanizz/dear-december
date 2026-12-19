package app.deardecember

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class JournalBackupTest {
    private val day = LocalDate.of(2026, 3, 10)
    private val goal = Goal("Run", "miles", "425".toBigDecimal(), entries = listOf(
        Entry(day, "3.75".toBigDecimal(), note = "Park trail ⛰ / {river}")), reminder = "09:00")
    private val journal = Journal(true, listOf(goal), name = "May", pins = listOf(goal.id),
        theme = "Dark", landscape = "shuffle", memories = listOf(Memory("Trip", "North", day.toString())),
        board = listOf(Square(1, goal.id, "", false)), planningReminder = true,
        archive = listOf(OpenedLetter("Last year", 2025, day)))
        .writeLetter("Keep reading\n\"one book\" each month", true, day)

    private fun read(text: String) = JournalBackup.read(text.byteInputStream())
    private fun file() = JSONObject(JournalBackup.export(journal).decodeToString())

    @Test fun completeJournalRoundTrips() {
        val restored = read(file().toString(2))
        assertEquals(journal, restored)
        assertFalse(restored.canOpenLetter(day))
        assertEquals(journal.openLetter(day.withMonth(12)), restored.openLetter(day.withMonth(12)))
        assertEquals(Journal(true), JournalBackup.read(JournalBackup.export(Journal(true)).inputStream()))
    }

    @Test fun rejectsWrongPlatformAndFutureVersion() {
        listOf(file().put("version", 2), file().put("platform", "ios")).forEach {
            assertThrows(JournalBackup.Incompatible::class.java) { read(it.toString()) }
        }
    }

    @Test fun rejectsMissingAndCorruptFields() {
        val invalid: List<(JSONObject) -> Unit> = listOf(
            { it.remove("archive") }, { it.put("started", "true") }, { it.put("openYear", -1) },
            { it.getJSONArray("goals").getJSONObject(0).put("reminder", "bad") },
            { it.getJSONArray("goals").getJSONObject(0).put("target", "1e900000000") },
            { it.getJSONArray("goals").put(it.getJSONArray("goals").get(0)) }
        )
        invalid.forEach { mutate ->
            val root = file()
            mutate(root.getJSONObject("journal"))
            assertThrows(Exception::class.java) { read(root.toString()) }
        }
    }

    @Test fun rejectsOversizeTruncatedAndDeeplyNestedFiles() {
        assertThrows(JournalBackup.TooLarge::class.java) {
            JournalBackup.read(ByteArray(JournalBackup.LIMIT + 1).inputStream())
        }
        listOf(file().toString().dropLast(1), file().toString() + "{}", "[".repeat(10000)).forEach {
            assertThrows(Exception::class.java) { read(it) }
        }
    }
}
