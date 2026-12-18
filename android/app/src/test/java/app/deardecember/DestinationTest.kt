package app.deardecember

import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationTest {
    private val today = Destination("home", "", 0, 0)
    @Test fun tabChangesFadeInBothDirections() {
        val letter = today.copy(tab = 4)
        assertEquals(PageMotion.FadeThrough, today.motionTo(letter))
        assertEquals(PageMotion.FadeThrough, letter.motionTo(today))
    }
    @Test fun nestedRoutesReverseOnBack() {
        val detail = Destination("detail", "id", 0, 1)
        val history = Destination("history", "id", 0, 2)
        assertEquals(PageMotion.Forward, today.motionTo(detail))
        assertEquals(PageMotion.Forward, detail.motionTo(history))
        assertEquals(PageMotion.Back, history.motionTo(detail))
        assertEquals(PageMotion.Back, history.motionTo(today))
    }
}
