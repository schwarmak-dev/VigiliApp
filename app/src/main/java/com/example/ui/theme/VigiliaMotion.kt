package com.example.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry

object VigiliaMotion {
    val StandardEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val SlideDurationMs = 310
    const val FadeInDurationMs = 230
    const val FadeOutDurationMs = 170

    val SlideIntOffsetSpec = tween<IntOffset>(
        durationMillis = SlideDurationMs,
        easing = StandardEasing
    )
    val FadeInSpec = tween<Float>(
        durationMillis = FadeInDurationMs,
        easing = StandardEasing
    )
    val FadeOutSpec = tween<Float>(
        durationMillis = FadeOutDurationMs,
        easing = StandardEasing
    )
    val ScaleSpec = tween<Float>(
        durationMillis = SlideDurationMs,
        easing = StandardEasing
    )

    val PressSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun navEnterTransition(): AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Left,
            animationSpec = SlideIntOffsetSpec,
            initialOffset = { (it * 0.24f).toInt() }
        ) + fadeIn(FadeInSpec) + scaleIn(
            initialScale = 0.965f,
            animationSpec = ScaleSpec
        )
    }

    fun navExitTransition(): AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Left,
            animationSpec = SlideIntOffsetSpec,
            targetOffset = { (it * 0.14f).toInt() }
        ) + fadeOut(FadeOutSpec) + scaleOut(
            targetScale = 0.96f,
            animationSpec = ScaleSpec
        )
    }

    fun navPopEnterTransition(): AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Right,
            animationSpec = SlideIntOffsetSpec,
            initialOffset = { (it * 0.14f).toInt() }
        ) + fadeIn(FadeInSpec) + scaleIn(
            initialScale = 0.96f,
            animationSpec = ScaleSpec
        )
    }

    fun navPopExitTransition(): AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Right,
            animationSpec = SlideIntOffsetSpec,
            targetOffset = { (it * 0.24f).toInt() }
        ) + fadeOut(FadeOutSpec) + scaleOut(
            targetScale = 0.965f,
            animationSpec = ScaleSpec
        )
    }
}

/**
 * Adds a unified, spring-backed tactile press-down scale to any interactive control
 * without consuming pointer events or interfering with Material ripples/clicks.
 */
fun Modifier.vigiliaPressScale(
    pressedScale: Float = 0.955f,
    enabled: Boolean = true,
    enableHaptic: Boolean = false
): Modifier = composed {
    if (!enabled) return@composed this

    var isPressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = VigiliaMotion.PressSpring,
        label = "vigiliaPressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled, enableHaptic) {
            awaitEachGesture {
                awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                isPressed = true
                if (enableHaptic) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
                isPressed = false
            }
        }
}
