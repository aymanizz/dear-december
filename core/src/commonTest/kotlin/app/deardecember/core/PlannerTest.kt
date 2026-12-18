package app.deardecember.core

import kotlin.test.*

class PlannerTest {
    private val today = "2027-04-15"
    private fun event(amount: String, day: String = today, id: String = day) =
        ActivityRecord(id,day,amount,"")
    private fun plan(kind:String, target:String = "3", unit:String = "times", initial:String = "0") =
        PlanSpec(kind,unit,target,initial,"2027-12-31","week",0,target)
    private fun status(spec:PlanSpec, vararg entries:ActivityRecord) =
        Planner.progress(spec,entries.toList(),today,"0")

    @Test fun suggestions() {
        val examples = mapOf("Read more books" to ("target" to "12"),
            "Save £3,000" to ("target" to "3000"),"Drink more water" to ("daily" to "1"),
            "Exercise three times a week" to ("weekly" to "3"),
            "Host twice a month" to ("monthly" to "2"),
            "Stay under $500 a month" to ("limit" to "500"),
            "Build my portfolio" to ("project" to "3"),
            "Visit Lisbon" to ("once" to "1"), "Reach 75 kg" to ("measure" to "75"),
            "Relax 20 minutes per hour worked" to ("linked" to "20"))
        for ((text, expected) in examples) {
            val draft = Planner.suggest(text,today)
            assertEquals(expected,draft.kind to draft.target,text)
        }
    }

    @Test fun reportingWindows() {
        val records = arrayOf(event("1","2027-03-31"),event("1","2027-04-11"),event("1"),event("1","2027-04-16"))
        assertEquals("1",status(plan("weekly"),*records).value)
        assertEquals("2",status(plan("monthly"),*records).value)
        assertTrue(status(plan("daily"),*records).done)
        assertTrue(status(plan("once"),*records).done)
        assertTrue(status(plan("project"),*records).done)
    }

    @Test fun capAndLinkedAmounts() {
        val budget = status(plan("limit","500","GBP"),event("284.90"),event("0.10",id="extra"))
        assertEquals("285",budget.value)
        assertFalse(budget.done)
        assertFalse(status(plan("limit","100"),event("110")).done)
        val linked = plan("linked","20","minutes")
        assertEquals("40",Planner.progress(linked,emptyList(),today,"2").target)
        assertTrue(Planner.progress(linked,listOf(event("45")),today,"2.25").done)
        assertFalse(status(linked,event("1")).done)
        assertEquals("0.02",Planner.progress(plan("linked","0.1"),emptyList(),today,"0.2").target)
    }

    @Test fun measurementUsesLatestNotSum() {
        val decrease = plan("measure","70","kg","80")
        assertEquals(0.5,status(decrease,event("75"),event("72","2027-04-13")).fraction)
        assertEquals(0.0,status(decrease).fraction)
        assertTrue(status(decrease,event("69")).done)
    }

    @Test fun paceAndRecovery() {
        val run = Planner.suggest("Run 250 miles",today)
        val item = event("4")
        val p = status(run,item,item)
        assertEquals("4",p.value)
        assertEquals("6.6",p.pace)
        assertEquals(1,p.sessions)
        assertEquals("2",status(Planner.suggest("Read 12 books",today)).pace)
        val short = Planner.progress(PlanSpec("target","miles","100","0","2027-03-11","week",0,"1"),
            listOf(event("6","2027-01-07")),"2027-01-08","0")
        assertEquals("11",short.catchUp)
        assertEquals("",status(run,event("100")).catchUp)
    }

    @Test fun rankUpcomingActions() {
        val overdue = Planner.priority(false,"2027-04-14","",today)
        val pinned = Planner.priority(true,"2027-05-01","",today)
        val timed = Planner.priority(false,"","12:30",today)
        assertTrue(overdue > pinned && pinned > timed && timed > 0)
    }
}
