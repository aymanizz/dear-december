package app.deardecember.core

/** December is the planning window for the year ahead. Month is 1 through 12. */
object Season {
    fun planningYear(year: Int, month: Int): Int = if (month == 12) year + 1 else year
}
