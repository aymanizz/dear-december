package app.deardecember

/** An exiting composition must keep its own goal ID or date while the stack changes. */
internal data class Destination(val page: String, val key: String, val tab: Int, val depth: Int) {
    fun motionTo(next: Destination): PageMotion = when {
        page == "home" && next.page == "home" -> PageMotion.FadeThrough
        next.depth < depth -> PageMotion.Back
        else -> PageMotion.Forward
    }
}

internal enum class PageMotion { FadeThrough, Forward, Back }
