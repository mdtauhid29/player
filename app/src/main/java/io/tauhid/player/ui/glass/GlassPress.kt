package io.tauhid.player.ui.glass

import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val WobbleKick = 34f
private const val PressKick = 10f

suspend fun PointerInputScope.inspectDragGestures(
  onDragStart: (down: PointerInputChange) -> Unit = {},
  onDragEnd: (change: PointerInputChange) -> Unit = {},
  onDragCancel: () -> Unit = {},
  onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
  awaitEachGesture {
    val initialDown = awaitFirstDown(false, PointerEventPass.Initial)
    val down = awaitFirstDown(false)
    onDragStart(down)
    onDrag(initialDown, Offset.Zero)
    val up = drag(initialDown.id) { onDrag(it, it.positionChange()) }
    if (up == null) onDragCancel() else onDragEnd(up)
  }
}

private suspend inline fun AwaitPointerEventScope.drag(
  pointerId: PointerId,
  onDrag: (PointerInputChange) -> Unit,
): PointerInputChange? {
  if (currentEvent.changes.fastFirstOrNull { it.id == pointerId }?.pressed != true) return null
  var pointer = pointerId
  while (true) {
    val change = awaitDragOrUp(pointer) ?: return null
    if (change.isConsumed) return null
    if (change.changedToUpIgnoreConsumed()) return change
    onDrag(change)
    pointer = change.id
  }
}

private suspend inline fun AwaitPointerEventScope.awaitDragOrUp(pointerId: PointerId): PointerInputChange? {
  var pointer = pointerId
  while (true) {
    val event = awaitPointerEvent()
    val change = event.changes.fastFirstOrNull { it.id == pointer } ?: return null
    if (change.changedToUpIgnoreConsumed()) {
      val other = event.changes.fastFirstOrNull { it.pressed } ?: return change
      pointer = other.id
    } else if (change.previousPosition != change.position) {
      return change
    }
  }
}

/**
 * Interactive finger-tracking liquid glass highlight, elastic swell, directional drag lean, and
 * damped release wobble (inspired by Artefact's Press.kt and QmDeve/AndroidLiquidGlassView).
 */
class InteractiveHighlight(
  val animationScope: CoroutineScope,
  val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset },
  private val longPressExpand: Boolean = false,
  private val onLongPressExpand: (() -> Unit)? = null,
) {
  private val pressInSpec get() = spring(MotionPhysics.damping(0.66f), MotionPhysics.stiffness(620f), 0.001f)
  private val pressOutSpec get() = spring(MotionPhysics.damping(0.50f), MotionPhysics.stiffness(380f), 0.001f)
  private val positionSpec get() = spring(MotionPhysics.damping(0.52f), MotionPhysics.stiffness(360f), Offset.VisibilityThreshold)
  private val wobbleSpec get() = spring(MotionPhysics.damping(0.42f), MotionPhysics.stiffness(420f), 0.001f)
  private val expandInSpec get() = spring(MotionPhysics.damping(0.52f), MotionPhysics.stiffness(340f), 0.001f)
  private val expandOutSpec get() = spring(MotionPhysics.damping(0.46f), MotionPhysics.stiffness(420f), 0.001f)
  private val glowInSpec get() = spring(1f, MotionPhysics.stiffness(900f), 0.001f)
  private val glowOutSpec get() = spring(1f, MotionPhysics.stiffness(380f), 0.001f)

  private val pressAnim = Animatable(0f, 0.001f)
  private val positionAnim = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
  private val expandAnim = Animatable(0f, 0.001f)
  private val wobbleAnim = Animatable(0f, 0.001f)
  private val glowAnim = Animatable(0f, 0.001f)
  private val bloomGlowAnim = Animatable(0f, 0.001f)

  private var startPosition = Offset.Zero
  private var positionJob: Job? = null
  private var longPressJob: Job? = null
  private var releaseJob: Job? = null
  private var downAt = 0L

  val pressProgress: Float get() = pressAnim.value
  val offset: Offset get() = positionAnim.value - startPosition
  val expandProgress: Float get() = expandAnim.value
  val wobble: Float get() = wobbleAnim.value

  private val shader: Shader? by lazy(LazyThreadSafetyMode.NONE) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) PressGlow.create() else null
  }

  val modifier: Modifier = Modifier.drawWithContent {
    val progress = glowAnim.value.fastCoerceIn(0f, 1f)
    val bloom = bloomGlowAnim.value.fastCoerceIn(0f, 1f)
    if (progress > 0f || bloom > 0f) {
      val s = shader
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && s != null) {
        drawRect(Color.White.copy(0.08f * progress + 0.05f * bloom), blendMode = BlendMode.Plus)
        val p = position(size, positionAnim.value)
        PressGlow.update(
          s,
          size,
          Color.White.copy(0.16f * progress + 0.10f * bloom).toArgb(),
          size.minDimension * (1.5f + 0.5f * bloom),
          Offset(p.x.fastCoerceIn(0f, size.width), p.y.fastCoerceIn(0f, size.height)),
        )
        drawRect(ShaderBrush(s), blendMode = BlendMode.Plus)
      } else {
        drawRect(Color.White.copy(0.22f * progress), blendMode = BlendMode.Plus)
      }
    }
    drawContent()
  }

  @RequiresApi(Build.VERSION_CODES.TIRAMISU)
  private object PressGlow {
    private var shared: Shader? = null

    fun create(): Shader = shared ?: RuntimeShader(
      """
      uniform float2 size;
      layout(color) uniform half4 color;
      uniform float radius;
      uniform float2 position;

      half4 main(float2 coord) {
          float dist = distance(coord, position);
          float intensity = smoothstep(radius, radius * 0.5, dist);
          return color * intensity;
      }
      """.trimIndent(),
    ).also { shared = it }

    fun update(shader: Shader, size: Size, color: Int, radius: Float, position: Offset) {
      (shader as RuntimeShader).apply {
        setFloatUniform("size", size.width, size.height)
        setColorUniform("color", color)
        setFloatUniform("radius", radius)
        setFloatUniform("position", position.x, position.y)
      }
    }
  }

  private fun release() {
    positionJob?.cancel()
    longPressJob?.cancel()
    releaseJob?.cancel()
    releaseJob = animationScope.launch {
      val held = SystemClock.uptimeMillis() - downAt
      if (held < GlassMotion.MinPressMillis) delay(GlassMotion.MinPressMillis - held)
      val kick = WobbleKick * GlassRuntimeSettings.motion.wobble.fastCoerceIn(0f, 3f) * pressAnim.value.fastCoerceIn(0f, 1.1f)
      launch { wobbleAnim.animateTo(0f, wobbleSpec, initialVelocity = kick) }
      launch { pressAnim.animateTo(0f, pressOutSpec) }
      launch { glowAnim.animateTo(0f, glowOutSpec) }
      launch { positionAnim.animateTo(startPosition, positionSpec) }
      if (expandAnim.value != 0f || expandAnim.targetValue != 0f) {
        launch { expandAnim.animateTo(0f, expandOutSpec) }
        launch { bloomGlowAnim.animateTo(0f, glowOutSpec) }
      }
    }
  }

  fun settle() {
    if (pressAnim.value == 0f && wobbleAnim.value == 0f && glowAnim.value == 0f && expandAnim.value == 0f) return
    releaseJob?.cancel()
    longPressJob?.cancel()
    val quick = spring<Float>(1f, 1400f, 0.004f)
    releaseJob = animationScope.launch {
      launch { wobbleAnim.animateTo(0f, quick) }
      launch { pressAnim.animateTo(0f, quick) }
      launch { glowAnim.animateTo(0f, quick) }
      launch { expandAnim.animateTo(0f, quick) }
      launch { bloomGlowAnim.animateTo(0f, quick) }
      launch { positionAnim.snapTo(startPosition) }
    }
  }

  val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
    val longPressMs = viewConfiguration.longPressTimeoutMillis
    val slop = viewConfiguration.touchSlop
    inspectDragGestures(
      onDragStart = { down ->
        startPosition = down.position
        downAt = SystemClock.uptimeMillis()
        positionJob?.cancel()
        longPressJob?.cancel()
        releaseJob?.cancel()
        animationScope.launch {
          launch { pressAnim.animateTo(1f, pressInSpec) }
          launch { glowAnim.animateTo(1f, glowInSpec) }
          launch { positionAnim.snapTo(startPosition) }
          launch { wobbleAnim.animateTo(0f, wobbleSpec, initialVelocity = -PressKick) }
        }
        if (longPressExpand) {
          longPressJob = animationScope.launch {
            delay(longPressMs)
            onLongPressExpand?.invoke()
            launch { bloomGlowAnim.animateTo(1f, glowInSpec) }
            expandAnim.animateTo(1f, expandInSpec)
          }
        }
      },
      onDragEnd = { release() },
      onDragCancel = { release() },
    ) { change, _ ->
      if (longPressJob?.isActive == true && expandAnim.targetValue == 0f && (change.position - startPosition).getDistance() > slop) {
        longPressJob?.cancel()
      }
      positionJob?.cancel()
      positionJob = animationScope.launch { positionAnim.snapTo(change.position) }
    }
  }
}

/**
 * Draw-phase elastic swell, directional drag stretch, and out-of-phase release wobble.
 */
fun GraphicsLayerScope.liquidPressTransform(h: InteractiveHighlight) {
  val width = size.width
  val height = size.height
  if (!(width > 0f && height > 0f)) return
  val motion = GlassRuntimeSettings.motion
  val progress = h.pressProgress
  val expand = h.expandProgress
  val pressScale = if (motion.press > 0f) {
    lerp(1f, 1f + 4.dp.toPx() * motion.press / size.minDimension, progress)
  } else {
    1f
  }
  val bloomScale = if (expand > 0f) {
    lerp(1f, 1f + (12.dp.toPx() * motion.bloom).fastCoerceAtMost(size.minDimension * 0.25f) / size.minDimension, expand)
  } else {
    1f
  }
  val scale = pressScale * bloomScale

  val delta = h.offset
  val stretchFactor = motion.stretch * 0.08f
  val stretchX: Float
  val stretchY: Float
  if (abs(delta.x) > 0.5f || abs(delta.y) > 0.5f) {
    val angle = atan2(delta.y, delta.x)
    val mag = tanh(delta.getDistance() / (24f * density)) * stretchFactor
    val dirStretch = mag * cos(2.0 * angle).toFloat()
    stretchX = 1f + dirStretch
    stretchY = 1f - dirStretch
  } else {
    stretchX = 1f
    stretchY = 1f
  }

  val wobbleAmp = (h.wobble * 0.055f).fastCoerceIn(-0.18f, 0.18f)
  val wobbleX = 1f + wobbleAmp
  val wobbleY = 1f - wobbleAmp

  scaleX = scale * stretchX * wobbleX
  scaleY = scale * stretchY * wobbleY

  if (abs(delta.x) > 0.5f || abs(delta.y) > 0.5f) {
    val maxOffset = 4.dp.toPx() * motion.stretch
    translationX = tanh(delta.x / (48f * density)) * maxOffset
    translationY = tanh(delta.y / (48f * density)) * maxOffset
  }
}

/**
 * Spring-driven damped drag animation for draggable liquid droplet tabs and sliders.
 */
class DampedDragAnimation(
  private val animationScope: CoroutineScope,
  initialValue: Float,
  val valueRange: ClosedFloatingPointRange<Float>,
  private val visibilityThreshold: Float = 0.001f,
  private val initialScale: Float = 1f,
  private val pressedScale: Float = 1.15f,
  private val onDragStarted: DampedDragAnimation.(Offset) -> Unit = {},
  private val onDragStopped: DampedDragAnimation.() -> Unit = {},
  private val onDrag: DampedDragAnimation.(size: Size, dragAmount: Offset) -> Unit = { _, _ -> },
) {
  private val valueSpec get() = spring(MotionPhysics.damping(0.68f), MotionPhysics.stiffness(320f), visibilityThreshold)
  private val pressSpec get() = spring(MotionPhysics.damping(0.54f), MotionPhysics.stiffness(380f), 0.001f)
  private val velocitySpec get() = spring(MotionPhysics.damping(0.60f), MotionPhysics.stiffness(320f), 0.01f)

  private val valueAnim = Animatable(initialValue, visibilityThreshold)
  private val pressAnim = Animatable(0f, 0.001f)
  private val velocityAnim = Animatable(0f, 0.01f)
  private val velocityTracker = VelocityTracker()
  private var size = Size.Zero

  var targetValue by mutableFloatStateOf(initialValue)
    private set

  val value: Float get() = valueAnim.value
  val progress: Float
    get() {
      val span = valueRange.endInclusive - valueRange.start
      return if (span <= 0f) 0f else ((value - valueRange.start) / span).fastCoerceIn(0f, 1f)
    }
  val pressProgress: Float get() = pressAnim.value
  val scaleX: Float get() = lerp(initialScale, pressedScale, pressProgress)
  val scaleY: Float get() = lerp(initialScale, pressedScale, pressProgress)
  val velocity: Float get() = velocityAnim.value

  fun updateValue(newValue: Float) {
    val clamped = newValue.coerceIn(valueRange)
    targetValue = clamped
    animationScope.launch { valueAnim.snapTo(clamped) }
  }

  fun animateToValue(newValue: Float) {
    val clamped = newValue.coerceIn(valueRange)
    targetValue = clamped
    animationScope.launch {
      launch { valueAnim.animateTo(clamped, valueSpec) }
      launch {
        pressAnim.animateTo(1f, pressSpec)
        pressAnim.animateTo(0f, pressSpec)
      }
    }
  }

  val modifier: Modifier = Modifier.pointerInput(animationScope, valueRange) {
    val boxSize = Size(this.size.width.toFloat(), this.size.height.toFloat())
    awaitEachGesture {
      val down = awaitFirstDown(requireUnconsumed = false)
      velocityTracker.resetTracking()
      velocityTracker.addPosition(down.uptimeMillis, down.position)
      animationScope.launch { pressAnim.animateTo(1f, pressSpec) }
      onDragStarted(down.position)
      var pointerId = down.id
      while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.fastFirstOrNull { it.id == pointerId } ?: break
        if (change.changedToUpIgnoreConsumed()) {
          val vel = velocityTracker.calculateVelocity().x / 1000f
          animationScope.launch {
            launch { velocityAnim.snapTo(vel) }
            launch { velocityAnim.animateTo(0f, velocitySpec) }
            launch { pressAnim.animateTo(0f, pressSpec) }
          }
          onDragStopped()
          break
        }
        val delta = change.positionChange()
        if (delta != Offset.Zero) {
          change.consume()
          velocityTracker.addPosition(change.uptimeMillis, change.position)
          onDrag(boxSize, delta)
        }
        pointerId = change.id
      }
    }
  }
}

/**
 * Tactile spring sink for flat pressable cards and list rows without Material ripple.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.glassPressable(
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  pressedScale: Float = Fluid.PressedScale,
  role: Role? = null,
  enabled: Boolean = true,
): Modifier {
  val source = remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val haptics = LocalHapticFeedback.current
  val scale by animateFloatAsState(
    targetValue = if (pressed) pressedScale else 1f,
    animationSpec = if (pressed) Fluid.pressIn() else Fluid.pressOut(),
    label = "card_press_scale",
  )

  return this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .combinedClickable(
      interactionSource = source,
      indication = null,
      enabled = enabled,
      role = role,
      onClick = onClick,
      onLongClick = onLongClick?.let { longClick ->
        {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          longClick()
        }
      },
    )
}
