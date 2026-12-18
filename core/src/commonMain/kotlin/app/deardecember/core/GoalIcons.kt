package app.deardecember.core

/** Keys are persisted in journals and match the two native resource bundles. */
class GoalIcon(val key: String, val label: String)

object GoalIcons {
    val choices = listOf(
        GoalIcon("book", "Reading"), GoalIcon("shoe", "Running"),
        GoalIcon("water", "Water"), GoalIcon("star", "Star"),
        GoalIcon("lotus", "Mindfulness"), GoalIcon("sprout", "Growth"),
        GoalIcon("heart", "Health"), GoalIcon("weights", "Strength"),
        GoalIcon("bicycle", "Cycling"), GoalIcon("summit", "Mountains"),
        GoalIcon("moon", "Sleep"), GoalIcon("coins", "Savings"),
        GoalIcon("cottage", "Home"), GoalIcon("fruit", "Nutrition"),
        GoalIcon("coffee", "Tea Break"), GoalIcon("pencil", "Writing"),
        GoalIcon("palette", "Painting"), GoalIcon("camera", "Photography"),
        GoalIcon("guitar", "Music"), GoalIcon("plane", "Travel")
    )

    fun resolve(key: String?, title: String): GoalIcon {
        choices.firstOrNull { it.key == key }?.let { return it }
        val suggested = GoalEngine.suggest(title).art
        return choices.first { it.key == suggested }
    }
}
