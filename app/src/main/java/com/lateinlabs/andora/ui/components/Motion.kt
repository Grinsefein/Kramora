package com.lateinlabs.andora.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standard Material Design 3 motion presets (calm, crisp, no bouncy overshoot).
 */
object M3EMotion {
    val SpatialFast = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    val SpatialDefault = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val SpatialSlow = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    val Effects = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)

    fun fadeForwards(forward: Boolean = true): ContentTransform {
        val enterOffset: (Int) -> Int = { if (forward) (it * 0.05f).toInt() else -(it * 0.05f).toInt() }
        val exitOffset: (Int) -> Int = { if (forward) -(it * 0.04f).toInt() else (it * 0.04f).toInt() }
        return (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(220, easing = FastOutSlowInEasing), initialOffsetX = enterOffset)) togetherWith
            (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(180, easing = FastOutSlowInEasing), targetOffsetX = exitOffset))
    }

    fun tabFadeThrough(): ContentTransform =
        fadeIn(tween(180, delayMillis = 40, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(120, easing = FastOutSlowInEasing))

    fun rollingNumber(): ContentTransform =
        fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(tween(100, easing = FastOutSlowInEasing))
}

/**
 * Subtle no-op modifier kept for API compatibility so native Material ripples
 * provide authentic touch feedback without gimmicky rubber-band shrinking.
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.expressivePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 1f
): Modifier = this

/**
 * Renders content immediately without artificial staggered pop-in delays.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressiveStaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    content()
}

/**
 * Clean animated counter crossfade.
 */
@Composable
fun ExpressiveAnimatedCounter(
    count: Int,
    content: @Composable (Int) -> Unit
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = { M3EMotion.rollingNumber() },
        label = "animated_counter"
    ) { value ->
        content(value)
    }
}

/**
 * Calm static Material status indicator dot.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressivePulseDot(
    color: Color,
    isPulsing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp
) {
    Canvas(modifier = modifier.size(size)) {
        drawCircle(color = color, radius = this.size.minDimension / 2f)
    }
}

val M3ESpatialDamping = Spring.DampingRatioNoBouncy
