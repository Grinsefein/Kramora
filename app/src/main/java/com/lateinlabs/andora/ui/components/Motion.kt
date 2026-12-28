package com.lateinlabs.andora.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Material 3 Expressive spring physics & transition presets.
 */
object M3EMotion {
    val SpatialFast = spring<Float>(dampingRatio = 0.62f, stiffness = 520f)
    val SpatialDefault = spring<Float>(dampingRatio = 0.72f, stiffness = 340f)
    val SpatialSlow = spring<Float>(dampingRatio = 0.78f, stiffness = 210f)
    val Effects = tween<Float>(durationMillis = 220, easing = FastOutSlowInEasing)

    fun fadeForwards(forward: Boolean = true): ContentTransform {
        val enterOffset: (Int) -> Int = { if (forward) (it * 0.08f).toInt() else -(it * 0.08f).toInt() }
        val exitOffset: (Int) -> Int = { if (forward) -(it * 0.06f).toInt() else (it * 0.06f).toInt() }
        return (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(280, easing = FastOutSlowInEasing), initialOffsetX = enterOffset) +
            scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.96f)) togetherWith
            (fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing), targetOffsetX = exitOffset) +
                scaleOut(tween(220, easing = FastOutSlowInEasing), targetScale = 0.98f))
    }

    fun tabFadeThrough(): ContentTransform =
        (fadeIn(tween(220, delayMillis = 60, easing = FastOutSlowInEasing)) +
            scaleIn(tween(260, delayMillis = 40, easing = FastOutSlowInEasing), initialScale = 0.97f)) togetherWith
            (fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                scaleOut(tween(140, easing = FastOutSlowInEasing), targetScale = 0.985f))

    fun rollingNumber(): ContentTransform =
        (fadeIn(tween(180)) + slideInVertically(spring(dampingRatio = 0.72f, stiffness = 420f)) { it / 2 }) togetherWith
            (fadeOut(tween(140)) + slideOutVertically(spring(dampingRatio = 0.72f, stiffness = 420f)) { -it / 2 })
}

/**
 * Tactile expressive spring bounce when pressed.
 */
fun Modifier.expressivePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = 0.6f, stiffness = 700f)
        } else {
            M3EMotion.SpatialFast
        },
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Choreographed entrance animation per DESIGN.md §6.2:
 * staggered 40..260ms delay, 300ms easeOutCubic fade + subtle upward slide.
 */
@Composable
fun ExpressiveStaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val delayMs = (index.coerceIn(0, 7) * 38L)
        if (delayMs > 0) delay(delayMs)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(280, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(300, easing = FastOutSlowInEasing)) { (it * 0.14f).toInt().coerceAtMost(36) }
    ) {
        content()
    }
}

/**
 * Animated counter display with M3E rolling vertical spring transition.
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
 * Subtle pulsing status beacon for live Online / Active Listener indicators.
 */
@Composable
fun ExpressivePulseDot(
    color: Color,
    isPulsing: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 10.dp
) {
    val transition = rememberInfiniteTransition(label = "pulse_dot")
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Canvas(modifier = modifier.size(size * 2)) {
        val center = this.center
        val coreR = (size.toPx() / 2f) * 0.9f
        if (isPulsing) {
            drawCircle(
                color = color.copy(alpha = pulseAlpha),
                radius = coreR * pulseScale,
                center = center
            )
        }
        drawCircle(color = color, radius = coreR, center = center)
    }
}

/**
 * Suppress unused import warnings check helper for spring constant reference.
 */
val M3ESpatialDamping = Spring.DampingRatioMediumBouncy
