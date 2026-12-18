package app.deardecember

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class DomainTest {
    @Test fun decemberDefaultsAreReversible() {
        val december = LocalDate.of(2026,12,1)
        val november = december.minusDays(1)
        for (wish in listOf("Drink water", "Exercise three times a week", "Read 12 books", "Build a portfolio")) {
            val existing = draft(wish,november)
            val future = draft(wish,december)
            assertEquals(november, existing.created)
            assertEquals(LocalDate.of(2027,1,1),future.created)
            assertEquals(LocalDate.of(2027,12,31),future.deadline)
            assertEquals(existing.deadline,future.planFor(2026,december).deadline)
            assertEquals(listOf(existing),Journal(goals=listOf(future,existing)).focus(december,december))
        }
    }

    @Test fun focusReordersLoggedAndCompletedGoalsAndRestoresPinAfterUndo() {
        val partial = draft("Run 250 miles",day).record(Entry(day,4.toBigDecimal()),day)
        val complete = draft("Read 12 books",day).record(Entry(day.minusDays(1),12.toBigDecimal()),day)
        val habit = draft("Drink more water",day)
        val walk = draft("Walk daily",day)
        val journal = Journal(goals=listOf(complete,habit,walk,partial),pins=listOf(partial.id,walk.id))
        assertEquals(listOf(walk,habit,partial,complete),journal.focus(day,day))
        val undone = partial.remove(partial.entries.single().id)
        assertEquals(listOf(walk,undone,habit,complete),journal.replace(undone).focus(day,day))
        assertEquals(listOf(walk,partial,habit,complete),journal.focus(day.minusDays(1),day))
    }

    private val day = LocalDate.of(2027,4,15)
    @Test fun running() {
        val entry = Entry(day, 4.toBigDecimal())
        val g = suggest("Run 250 miles").record(entry, day).record(entry, day)
        val p = g.progress(day)
        assertEquals(0.016, p.fraction, 0.00001)
        assertEquals(3, g.sessions)
        assertEquals(1, p.sessions)
        assertEquals("4", p.weekTotal)
        assertEquals(0, g.progress(day.plusDays(7)).sessions)
        val changed = g.record(entry.copy(value = 6.toBigDecimal(), day = day.minusDays(4), note = "Park"), day)
        assertEquals("6", changed.progress(day).total)
        assertEquals(0, changed.progress(day).sessions)
        assertEquals("Park", changed.entries.single().note)
        assertEquals("0", changed.remove(entry.id).progress(day).total)
    }
    @Test fun water() {
        val g = suggest("Drink more water").toggle(day)
        assertTrue(g.progress(day).checked)
        assertFalse(g.toggle(day).progress(day).checked)
        assertEquals(1, g.record(Entry(day, 1.toBigDecimal()), day).entries.size)
        assertEquals(1, g.record(Entry(day.plusDays(1), 1.toBigDecimal()), day).entries.size)
    }
    @Test fun presets() {
        assertEquals(3000.toBigDecimal(), suggest("Save £3,000").target)
        assertEquals("books", suggest("Read 12 books").unit)
    }

    @Test fun plannedStart() {
        val december = LocalDate.of(2026,12,31)
        val january = december.plusDays(1)
        val future = draft("Run 250 miles",december)
        assertTrue(future.upcoming(december))
        assertFalse(future.upcoming(january))
        assertEquals(LocalDate.of(2027,12,31),future.deadline)
        val journal = Journal(goals = listOf(future))
        assertEquals("0", journal.stats(future,december).value)
        assertEquals(journal.stats(future,january).pace, journal.stats(future,december).pace)
        assertFalse(future.planFor(2026,december).upcoming(december))
    }

    @Test fun previousWeekCanBeLoggedWithoutMovingTodaysCheckIn() {
        val past = day.minusWeeks(1)
        val habit = draft("Drink more water",day).toggle(day)
        assertTrue(habit.availableOn(past, day))
        val journal = Journal(goals=listOf(habit))
        assertFalse(journal.stats(habit,past).done)
        val both = habit.toggle(past)
        assertTrue(journal.stats(both,past).done)
        assertTrue(journal.stats(both,day).done)
        assertEquals(habit.entries,both.toggle(past).entries)
        val run = draft("Run 250 miles",day).record(Entry(past,4.toBigDecimal()),day)
        assertEquals("4",journal.stats(run,past).value)
        assertEquals(0,journal.stats(run,day).sessions)
    }
    @Test fun weekNavigationAndPlannedStart() {
        val friday = LocalDate.of(2027,1,1)
        val sunday = friday.minusDays(5)
        assertFalse(inCurrentWeek(sunday,friday))
        assertTrue(inCurrentWeek(sunday.plusDays(1),friday))
        assertEquals(friday,nextWeek(sunday,friday))
        val plan = draft("Read 12 books",sunday).planFor(2027,sunday)
        assertFalse(plan.availableOn(sunday,friday))
        assertTrue(plan.availableOn(friday,friday))
        assertFalse(plan.availableOn(friday.plusDays(1),friday))
    }

    @Test fun selectedIconSurvivesRenameAndActivityChanges() {
        val original = draft("Read 12 books",day)
        assertEquals("book",original.displayIcon.key)
        val edited = original.copy(art="guitar",title="Run 250 miles").record(Entry(day,1.toBigDecimal()),day)
        assertEquals("guitar",edited.displayIcon.key)
        assertEquals("shoe",edited.copy(art=null).displayIcon.key)
    }
}
