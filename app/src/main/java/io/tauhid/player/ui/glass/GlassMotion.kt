package io.tauhid.player.ui.glass

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import kotlin.math.roundToInt

/**
 * Physics helpers scaling spring damping and stiffness from [GlassRuntimeSettings.motion].
 */
object MotionPhysics {
  fun damping(designed: Float): Float =
    (designed * (1f + (0.5f - GlassRuntimeSettings.motion.bounce) * 1.2f)).coerceIn(0.14f, 0.98f)

  fun stiffness(designed: Float): Float =
    designed * GlassRuntimeSettings.motion.speed.coerceIn(0.4f, 2.5f)
}

/**
 * Motion curves and durations for screens, sheets, cards, and fades (non-elastic transitions).
 */
object Fluid {
  /** UIKit-inspired drawer curve: brisk launch, soft long landing without overshoot. */
  val Ease: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
  val Soft: Easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
  val Leave: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.5f)

  private fun ms(designed: Int): Int =
    (designed / GlassRuntimeSettings.motion.speed.coerceIn(0.5f, 1.8f)).roundToInt()

  fun <T> push(): TweenSpec<T> = tween(ms(380), easing = Ease)
  fun <T> pop(): TweenSpec<T> = tween(ms(320), easing = Ease)
  fun <T> rise(): TweenSpec<T> = tween(ms(360), easing = Ease)
  fun <T> dismiss(): TweenSpec<T> = tween(ms(240), easing = Ease)
  fun <T> sheetLeave(): TweenSpec<T> = tween(ms(220), easing = Leave)
  fun <T> quick(): TweenSpec<T> = tween(ms(240), easing = Ease)
  fun <T> fade(): TweenSpec<T> = tween(ms(180), easing = Soft)

  fun <T> pressIn(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 1800f)
  fun <T> pressOut(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 420f)

  fun enterPop(): EnterTransition =
    fadeIn(quick()) + scaleIn(animationSpec = GlassMotion.pop(), initialScale = 0.85f)

  fun exitPop(): ExitTransition =
    fadeOut(fade()) + scaleOut(animationSpec = GlassMotion.fold(), targetScale = 0.85f)

  const val PressedScale = 0.975f
}

/**
 * Elastic spring specs for floating Liquid Glass controls, menus, pills, and dialogs.
 */
object GlassMotion {
  private const val Rest = 0.0005f
  const val MinPressMillis = 90L

  fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)
  fun unfold(): SpringSpec<Float> = spring(MotionPhysics.damping(0.68f), MotionPhysics.stiffness(420f), Rest)
  fun unfoldLag(): SpringSpec<Float> = spring(MotionPhysics.damping(0.60f), MotionPhysics.stiffness(340f), Rest)
  fun morph(): SpringSpec<Float> = spring(MotionPhysics.damping(0.58f), MotionPhysics.stiffness(420f), Rest)
  fun pop(): SpringSpec<Float> = spring(MotionPhysics.damping(0.45f), MotionPhysics.stiffness(500f), Rest)
  fun fold(): SpringSpec<Float> = spring(1f, MotionPhysics.stiffness(900f), Rest)
}
