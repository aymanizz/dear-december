package app.deardecember.core

import kotlin.test.*

class GoalIconsTest {
    @Test fun selectionsSurviveTitleChanges() {
        val keys = GoalIcons.choices.map { it.key }
        assertEquals(keys.size, keys.distinct().size)
        for (icon in GoalIcons.choices) {
            assertTrue(icon.label.isNotBlank())
            assertEquals(icon.key, GoalIcons.resolve(icon.key, "Run every morning").key)
        }
    }

    @Test fun missingOrUnknownKeyUsesOriginalSuggestion() {
        assertEquals("shoe", GoalIcons.resolve(null, "Run 250 miles").key)
        assertEquals("book", GoalIcons.resolve("future-icon", "Read 12 books").key)
    }
}
