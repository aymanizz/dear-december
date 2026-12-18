package app.deardecember

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class PlanningTest {
    private val first = ZonedDateTime.parse("2027-12-01T09:00:00+00:00[Europe/London]")
    private val enabled = Journal(planningReminder = true)

    @Test fun oncePerSeason() {
        assertNull(Journal().nextPlanningAlert(first.minusDays(1), 0))
        assertEquals(first, enabled.nextPlanningAlert(first.minusDays(1), 0))
        assertEquals(first.plusYears(1), enabled.nextPlanningAlert(first, 2028))
        assertEquals(first.plusYears(1), enabled.nextPlanningAlert(first.plusDays(1), 0))
    }

    @Test fun onlyWhenNeeded() {
        val day = first.toLocalDate()
        val goal = Goal("Read").planFor(2028, day)
        val planned = enabled.copy(goals = listOf(goal))
        assertFalse(enabled.needsDecemberPlan(day.minusDays(1)))
        assertTrue(enabled.needsDecemberPlan(day.plusDays(30)))
        assertFalse(planned.needsDecemberPlan(day))
        assertEquals(first.plusYears(1), planned.nextPlanningAlert(first.minusDays(1), 0))
    }
}
