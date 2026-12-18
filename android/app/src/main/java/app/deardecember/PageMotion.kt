package app.deardecember

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween

internal fun AnimatedContentTransitionScope<Destination>.pageMotion(
    forwardOffset: Int
): ContentTransform {
    val motion = initialState.motionTo(targetState)
    val fadeOut = fadeOut(tween(90, easing = LinearEasing))
    val fadeIn = fadeIn(tween(180, delayMillis = 90, easing = LinearEasing))
    if (motion == PageMotion.FadeThrough) {
        val enter = fadeIn + scaleIn(tween(210, delayMillis = 90), initialScale = 0.96f)
        return (enter togetherWith fadeOut).using(null)
    }
    val distance = if (motion == PageMotion.Back) -forwardOffset else forwardOffset
    val enter = fadeIn + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { distance }
    val exit = fadeOut + slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -distance }
    return (enter togetherWith exit).using(null)
}
