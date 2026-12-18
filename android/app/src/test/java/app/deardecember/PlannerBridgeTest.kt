package app.deardecember

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class PlannerBridgeTest {
    private val day=LocalDate.of(2027,4,15)

    @Test fun contributionsAndSupport() {
        val parent=draft("Read 24 books", day)
        val child=draft("Read 12 books", day).copy(parent=parent.id)
            .record(Entry(day,2.toBigDecimal()),day)
        val support=draft("Read daily", day).copy(parent=parent.id).toggle(day)
        val journal=Journal(goals=listOf(parent,child,support))
        assertEquals("2",journal.stats(parent,day).value)
        val link=Goal("Relax","minutes",20.toBigDecimal(),kind="linked",source=parent.id)
        assertEquals("40",journal.stats(link,day).target)
    }

    @Test fun projectPreservesMetadata() {
        val project=Goal("Portfolio","steps",2.toBigDecimal(),kind="project",steps=listOf("Design","Publish"))
        val e=Entry(day,1.toBigDecimal(),step="Design")
        val g=project.record(e,day).record(e.copy(note="Ready"),day)
        assertEquals("Design",g.entries.single().step)
        assertEquals(.5,Journal().stats(g,day).fraction,.0001)
    }

    @Test fun frequencyAndPause() {
        val goal=draft("Exercise three times a week",day).copy(paused=day.plusDays(1).toString())
        assertEquals("weekly",goal.kind)
        assertEquals("3",Journal().stats(goal,day).target)
        assertFalse(goal.active(day))
        assertTrue(goal.active(day.plusDays(1)))
    }
}
