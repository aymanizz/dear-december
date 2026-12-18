package app.deardecember.core

import kotlin.test.*

class GoalEngineTest {
    private val engine = GoalEngine
    private val today = "2027-04-15"
    private fun event(id:String, value:String, day:String = today) = ActivityRecord(id,day,value,"a note")
    private fun progress(log:List<ActivityRecord>) = engine.summary(log,today,"250")

    @Test fun firstRun() {
        assertTrue(engine.suggest("Drink more water").habit)
        assertEquals("3000",engine.suggest("Save £3,000").target)
        assertEquals("books",engine.suggest("Read 12 books").unit)
        assertEquals(3,engine.suggest("Run 250 miles").sessions)
        assertEquals("2.5",engine.suggest("Run 2,5 km").target)
    }
    @Test fun oneActivityAcrossCorrections() {
        var log = engine.upsert(emptyList(),event("A","4"),today,false)
        assertEquals(.016,progress(log).fraction,1e-10)
        log = engine.upsert(log,event("A","6"),today,false)
        assertEquals(1,progress(log).sessions)
        assertEquals("6",progress(log).weekTotal)
        log = engine.upsert(log,event("A","6","2027-04-11"),today,false)
        assertEquals("6",progress(log).total)
        assertEquals(0,progress(log).sessions)
        assertEquals("0",progress(engine.remove(log,"A")).total)
    }
    @Test fun exactDecimals() {
        assertEquals("285",progress(listOf(event("A","284.90"),event("B","0.10"))).total)
        assertEquals("0.3",progress(listOf(event("A","0.10"),event("B","0.20"))).total)
        assertEquals("100000000000000000.01",progress(listOf(event("A","99999999999999999.99"),event("B","0.02"))).total)
    }
    @Test fun habits() {
        val first = engine.toggle(emptyList(),today,"one")
        assertTrue(progress(first).checked)
        assertEquals(1,engine.toggle(first,today,"one").size)
        assertEquals(1,engine.upsert(first,event("extra","1"),today,true).size)
        assertTrue(engine.toggle(first,today,"undo").isEmpty())
    }
    @Test fun dates() {
        val leap = event("leap","1","2024-02-29")
        assertEquals(1,engine.summary(listOf(leap),"2024-03-03","1").sessions)
        assertEquals(0,engine.summary(listOf(leap),"2024-03-04","1").sessions)
        assertEquals(1,engine.summary(listOf(event("a","1","2026-12-31")),"2027-01-01","1").sessions)
        for (day in listOf("2027-02-29","2027-04-31","2027-04-16","0000-01-01","malformed"))
            assertTrue(engine.upsert(emptyList(),event("X","4",day),today,false).isEmpty())
    }
    @Test fun rejectBadAmounts() {
        for (bad in listOf("-1","0","NaN",".","1.2.3","1e5"))
            assertTrue(engine.upsert(emptyList(),event("id",bad),today,false).isEmpty())
    }
}
