package app.deardecember

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class LettersTest {
    private val eve = LocalDate.of(2027, 11, 30)
    private val due = eve.plusDays(1)
    @Test fun lockedUntilDecember() {
        val locked = Journal(landscape = "shuffle").writeLetter("A", true, eve)
        assertFalse(locked.canOpenLetter(eve))
        assertSame(locked, locked.writeLetter("B", false, eve))
        assertSame(locked, locked.openLetter(eve))
        assertFalse(locked.acceptsLetterChange(locked.copy(sealed = false), eve))
        assertFalse(locked.acceptsLetterChange(locked.copy(letter = "edit"), due))
        assertTrue(locked.canOpenLetter(due))
        val opened = locked.openLetter(due)
        assertTrue(locked.acceptsLetterChange(opened, due))
        assertEquals("shuffle", opened.landscape)
        assertSame(opened, opened.openLetter(due))
        assertFalse(opened.acceptsLetterChange(opened.copy(archive = emptyList()), due))
        assertEquals("A", opened.archive.single().body)
    }

    @Test fun nextSeasonAndLateOpening() {
        val locked = Journal().writeLetter("December", true, due)
        assertEquals(2028, locked.openYear)
        assertFalse(locked.canOpenLetter(due.plusDays(30)))
        val late = LocalDate.of(2029, 1, 1)
        val next = locked.openLetter(late).writeLetter("Again", true, late)
        assertEquals(2029, next.openYear)
        assertEquals(OpenedLetter("December", 2028, late), next.archive.single())
    }
}
