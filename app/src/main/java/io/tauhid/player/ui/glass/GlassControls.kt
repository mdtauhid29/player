package io.tauhid.player.ui.glass

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Shared modifier for still refractive Liquid Glass surfaces (bars, panels, menus, chips).
 */
@Composable
fun Modifier.glassSurface(
  shape: Shape = ChromeCapsule,
  wash: Color = glassWashColor(),
  blur: Dp = 8.dp,
  lensHeight: Dp = 14.dp,
  lensAmount: Dp = 22.dp,
  dim: Color = Color.Unspecified,
  styleOverride: GlassStyleConfig? = null,
  backdropOverride: Backdrop? = null,
): Modifier {
  if (GlassRuntimeSettings.reduceTransparency) {
    return clip(shape).background(glassSolidFallbackColor(), shape)
  }
  val backdrop = backdropOverride ?: LocalBackdrop.current
  val style = styleOverride ?: GlassRuntimeSettings.style
  return drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    shadow = null,
    effects = {
      glassEffects(style, blur.toPx(), lensHeight.toPx(), lensAmount.toPx())
    },
    highlight = { glassHighlight(style) },
    onDrawSurface = {
      if (wash.isSpecified) drawRect(wash.glassTint(style))
      if (dim.isSpecified) drawRect(dim)
    },
  )
}

/**
 * GPU-friendly frosted glass wash for scrolling cards and list containers, matching Artefact's flatWash.
 */
@Composable
fun Modifier.flatGlassWash(
  shape: Shape = glassCardShape(22.dp),
  isSelected: Boolean = false,
): Modifier {
  if (GlassRuntimeSettings.reduceTransparency) {
    val base = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      glassSolidFallbackColor()
    }
    return clip(shape)
      .background(base, shape)
      .border(1.dp, glassRimBrush(isSelected), shape)
  }
  val style = GlassRuntimeSettings.style
  val tint = if (isSelected) {
    MaterialTheme.colorScheme.primary.copy(alpha = if (isGlassDarkTheme()) 0.28f else 0.18f)
  } else {
    glassWashColor(isCard = true).glassTint(style)
  }
  return clip(shape)
    .background(tint, shape)
    .border(0.9.dp, glassRimBrush(isSelected), shape)
}

/**
 * Interactive floating glass control with press swell, directional lean, release wobble, and touch glow.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.glassControl(
  shape: Shape,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  tint: Color = Color.Unspecified,
  wash: Color = glassWashColor(),
  blur: Dp = 2.dp,
  lensHeight: Dp = 12.dp,
  lensAmount: Dp = 24.dp,
  label: String? = null,
  enabled: Boolean = true,
  fill: (() -> Color)? = null,
): Modifier {
  val overlays = LocalGlassOverlayHost.current
  val haptics = LocalHapticFeedback.current
  if (GlassRuntimeSettings.reduceTransparency) {
    val solid = glassSolidFallbackColor()
    val bg = if (tint.isSpecified) tint.compositeOver(solid) else solid
    return clip(shape)
      .drawBehind {
        drawRect(bg)
        fill?.invoke()?.let { if (it.alpha > 0f) drawRect(it) }
      }
      .glassPressable(onClick, onLongClick, enabled = enabled)
      .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
  }

  val backdrop = LocalBackdrop.current
  val scope = rememberCoroutineScope()
  val highlight = remember(scope) {
    InteractiveHighlight(
      animationScope = scope,
      longPressExpand = onLongClick != null,
      onLongPressExpand = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      },
    )
  }
  if (overlays != null) {
    LaunchedEffect(overlays, highlight) {
      snapshotFlow { overlays.entries.isNotEmpty() }.collect { if (it) highlight.settle() }
    }
  }
  val style = GlassRuntimeSettings.style
  val source = remember { MutableInteractionSource() }

  return this
    .drawBackdrop(
      backdrop = backdrop,
      shape = { shape },
      shadow = null,
      effects = {
        glassEffects(style, blur.toPx(), lensHeight.toPx(), lensAmount.toPx())
      },
      highlight = { glassHighlight(style) },
      layerBlock = { liquidPressTransform(highlight) },
      onDrawSurface = {
        if (tint.isSpecified) {
          drawRect(Color.White.copy(alpha = 0.24f))
          drawRect(tint, blendMode = BlendMode.Hue)
          drawRect(tint.copy(alpha = 0.72f))
        } else if (wash.isSpecified) {
          drawRect(wash.glassTint(style))
        }
        fill?.invoke()?.let { if (it.alpha > 0f) drawRect(it) }
      },
    )
    .combinedClickable(
      interactionSource = source,
      indication = null,
      enabled = enabled,
      role = Role.Button,
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
      },
      onLongClick = onLongClick?.let { long ->
        {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          long()
        }
      },
    )
    .then(highlight.modifier)
    .then(highlight.gestureModifier)
    .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
}

/**
 * Floating circular Liquid Glass icon button (matches Artefact's 40–44dp header & action circles).
 */
@Composable
fun GlassCircle(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  size: Dp = 42.dp,
  tint: Color = Color.Unspecified,
  wash: Color = glassWashColor(),
  contentColor: Color = if (tint.isSpecified) Color.White else MaterialTheme.colorScheme.onSurface,
  onLongClick: (() -> Unit)? = null,
  label: String? = null,
  enabled: Boolean = true,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Box(
      modifier = modifier
        .size(size)
        .glassControl(
          shape = CircleShape,
          onClick = onClick,
          onLongClick = onLongClick,
          tint = tint,
          wash = wash,
          blur = 2.dp,
          label = label,
          enabled = enabled,
        ),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

/**
 * Floating capsule Liquid Glass pill button or title container.
 */
@Composable
fun GlassPill(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = Color.Unspecified,
  wash: Color = glassWashColor(),
  contentColor: Color = if (tint.isSpecified) Color.White else MaterialTheme.colorScheme.onSurface,
  height: Dp = 42.dp,
  horizontalPadding: Dp = 16.dp,
  onLongClick: (() -> Unit)? = null,
  label: String? = null,
  enabled: Boolean = true,
  content: @Composable RowScope.() -> Unit,
) {
  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Row(
      modifier = modifier
        .glassControl(
          shape = ChromeCapsule,
          onClick = onClick,
          onLongClick = onLongClick,
          tint = tint,
          wash = wash,
          blur = 2.dp,
          label = label,
          enabled = enabled,
        )
        .height(height)
        .padding(horizontal = horizontalPadding),
      horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

/**
 * Interactive floating glass bar container that swells & leans on touch while inner [BarGlyphButton]s take clicks.
 */
@Composable
fun Modifier.glassBar(
  shape: Shape = ChromeCapsule,
  wash: Color = glassWashColor(),
  blur: Dp = 4.dp,
): Modifier {
  if (GlassRuntimeSettings.reduceTransparency) {
    return clip(shape).background(glassSolidFallbackColor(), shape)
  }
  val backdrop = LocalBackdrop.current
  val scope = rememberCoroutineScope()
  val highlight = remember(scope) { InteractiveHighlight(scope) }
  val style = GlassRuntimeSettings.style
  return this
    .drawBackdrop(
      backdrop = backdrop,
      shape = { shape },
      shadow = null,
      effects = {
        glassEffects(style, blur.toPx(), 12.dp.toPx(), 24.dp.toPx())
      },
      highlight = { glassHighlight(style) },
      layerBlock = { liquidPressTransform(highlight) },
      onDrawSurface = {
        if (wash.isSpecified) drawRect(wash.glassTint(style))
      },
    )
    .then(highlight.modifier)
    .then(highlight.gestureModifier)
}

/**
 * Inner icon button placed inside a [glassBar] without nesting a second backdrop pass.
 */
@Composable
fun BarGlyphButton(
  onClick: () -> Unit,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: Dp = 40.dp,
  enabled: Boolean = true,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  content: @Composable () -> Unit,
) {
  val source = remember { MutableInteractionSource() }
  val pressed by source.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed) 0.86f else 1f,
    animationSpec = if (pressed) Fluid.pressIn() else Fluid.pressOut(),
    label = "bar_glyph_scale",
  )
  CompositionLocalProvider(LocalContentColor provides tint) {
    Box(
      modifier = modifier
        .size(size)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(CircleShape)
        .combinedClickable(
          interactionSource = source,
          indication = null,
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        )
        .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

/**
 * Small capsule chip for filters, breadcrumbs, and quick toggles.
 */
@Composable
fun GlassChip(
  onClick: () -> Unit,
  selected: Boolean = false,
  modifier: Modifier = Modifier,
  height: Dp = 38.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp),
  label: String? = null,
  content: @Composable RowScope.() -> Unit,
) {
  val isDark = isGlassDarkTheme()
  val fillAlpha by animateFloatAsState(
    targetValue = if (selected) 1f else 0f,
    animationSpec = Fluid.quick(),
    label = "chip_selected_fill",
  )
  val selectedColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.18f)
  val contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Row(
      modifier = modifier
        .glassControl(
          shape = GlassCapsule,
          onClick = onClick,
          wash = glassWashColor(),
          blur = 2.dp,
          lensHeight = 10.dp,
          lensAmount = 18.dp,
          label = label,
          fill = { selectedColor.copy(alpha = selectedColor.alpha * fillAlpha) },
        )
        .height(height)
        .padding(contentPadding),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
      content = content,
    )
  }
}

/**
 * Two-layer Liquid Glass tab bar with a draggable, velocity-stretching magnifying droplet thumb,
 * modeled directly after Artefact's Tabs.kt.
 */
data class GlassTabItem(
  val label: String,
  val icon: ImageVector,
  val accent: Color,
)

@Composable
fun GlassTabs(
  tabs: List<GlassTabItem>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  height: Dp = 62.dp,
) {
  val count = tabs.size.coerceAtLeast(1)
  val isDark = isGlassDarkTheme()
  val fontScale = LocalDensity.current.fontScale
  val resolvedHeight = height + (20f * (fontScale - 1f).coerceIn(0f, 1f)).dp
  val labelLines = if (fontScale > 1.15f) 2 else 1

  if (GlassRuntimeSettings.reduceTransparency) {
    Row(
      modifier = modifier
        .clip(ChromeCapsule)
        .background(glassSolidFallbackColor(), ChromeCapsule)
        .border(1.dp, glassRimBrush(false), ChromeCapsule)
        .selectableGroup()
        .padding(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      tabs.forEachIndexed { index, tab ->
        val active = index == selectedIndex
        Column(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = resolvedHeight - 8.dp)
            .clip(ChromeCapsule)
            .background(
              if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent,
            )
            .glassPressable({ onSelect(index) }, role = Role.Tab),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Icon(
            tab.icon,
            contentDescription = tab.label,
            modifier = Modifier.size(21.dp),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = labelLines,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
    return
  }

  val backdrop = LocalBackdrop.current
  val tabsLayer = rememberLayerBackdrop()
  val scope = rememberCoroutineScope()
  val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
  val currentSelect by rememberUpdatedState(onSelect)
  val haptics = LocalHapticFeedback.current
  var settledTab by remember { mutableIntStateOf(selectedIndex) }
  var dragStartTab by remember { mutableIntStateOf(selectedIndex) }

  val drag = remember(scope, count, isLtr) {
    DampedDragAnimation(
      animationScope = scope,
      initialValue = selectedIndex.toFloat(),
      valueRange = 0f..(count - 1).toFloat(),
      visibilityThreshold = 0.001f,
      initialScale = 1f,
      pressedScale = 1.18f,
      onDragStarted = {
        dragStartTab = settledTab
      },
      onDragStopped = {
        val target = targetValue.roundToInt().coerceIn(0, count - 1)
        animateToValue(target.toFloat())
        if (target != settledTab) {
          settledTab = target
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          currentSelect(target)
        }
      },
      onDrag = { size, delta ->
        val tabW = (size.width - 8f).coerceAtLeast(1f)
        val step = delta.x / tabW
        val next = (if (isLtr) targetValue + step else targetValue - step).coerceIn(0f, (count - 1).toFloat())
        updateValue(next)
      },
    )
  }

  LaunchedEffect(selectedIndex) {
    if (settledTab != selectedIndex) {
      settledTab = selectedIndex
      drag.animateToValue(selectedIndex.toFloat())
    }
  }

  val activeAccent = tabs.getOrNull(selectedIndex)?.accent ?: MaterialTheme.colorScheme.primary
  val accentColor by animateColorAsState(activeAccent, Fluid.quick(), label = "tabs_accent")
  val dim = glassDimLayer(heavy = false)
  val style = GlassRuntimeSettings.style
  val selectedPillFill = if (isDark) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.94f)
  val selectedInk = Color(0xFF131926)

  val panelOffset by remember {
    derivedStateOf {
      val fraction = (drag.targetValue - dragStartTab).coerceIn(-1f, 1f)
      val edge = ((drag.value / (count - 1).coerceAtLeast(1) - 0.5f) * 2f).coerceIn(-1f, 1f)
      val push = abs(edge) * sign(edge) * 2f
      (fraction * 2f + push) * drag.pressProgress
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val barWidth = maxWidth
    val tabWidth = (barWidth - 8.dp) / count
    val innerHeight = resolvedHeight - 8.dp

    @Composable
    fun TabCells(tinted: Boolean) {
      val labelScale = lerp(1f, 1.12f, drag.pressProgress)
      Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        tabs.forEachIndexed { index, tab ->
          val active = index == selectedIndex
          val ink = when {
            tinted -> if (active) accentColor else selectedInk
            active -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = innerHeight)
              .clip(ChromeCapsule)
              .then(
                if (!tinted) {
                  Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      onSelect(index)
                    },
                  )
                } else {
                  Modifier
                },
              )
              .semantics {
                this.selected = active
                contentDescription = tab.label
              },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = tab.icon,
              contentDescription = null,
              tint = ink,
              modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                  if (tinted) {
                    scaleX = labelScale
                    scaleY = labelScale
                  }
                },
            )
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (active || tinted) FontWeight.SemiBold else FontWeight.Medium,
              color = ink,
              maxLines = labelLines,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.Center,
              modifier = Modifier
                .padding(horizontal = 6.dp)
                .graphicsLayer {
                  if (tinted) {
                    scaleX = labelScale
                    scaleY = labelScale
                  }
                },
            )
          }
        }
      }
    }

    // Layer 1: Outer translucent glass bar
    val barWash = glassWashColor()
    Box(
      modifier = Modifier
        .graphicsLayer { translationX = panelOffset }
        .drawBackdrop(
          backdrop = backdrop,
          shape = { ChromeCapsule },
          shadow = null,
          effects = { glassEffects(style, 4.dp.toPx(), 20.dp.toPx(), 24.dp.toPx()) },
          highlight = { glassHighlight(style) },
          layerBlock = {
            val s = if (size.width <= 0f) 1f else lerp(1f, 1f + 12.dp.toPx() / size.width, drag.pressProgress)
            scaleX = s
            scaleY = s
          },
          onDrawSurface = {
            drawRect(barWash.glassTint(style))
            drawRect(dim)
          },
        )
        .height(resolvedHeight)
        .fillMaxWidth()
        .padding(4.dp),
    ) {
      TabCells(tinted = false)
    }

    // Layer 2: Hidden tinted pill recorded into tabsLayer for the lens droplet to reveal
    Box(
      modifier = Modifier
        .clearAndSetSemantics {}
        .alpha(0f)
        .layerBackdrop(tabsLayer)
        .graphicsLayer { translationX = panelOffset }
        .drawBackdrop(
          backdrop = backdrop,
          shape = { ChromeCapsule },
          shadow = null,
          effects = {
            val p = drag.pressProgress
            vibrancy()
            blur(8.dp.toPx() * style.blur)
            lens(20.dp.toPx() * p * style.refractionHeight, 22.dp.toPx() * p * style.refractionAmount)
          },
          highlight = { Highlight.Default.copy(alpha = drag.pressProgress * style.highlight.coerceIn(0f, 1f)) },
          onDrawSurface = {
            drawRect(selectedPillFill)
            drawRect(accentColor.copy(alpha = if (isDark) 0.12f else 0.22f))
          },
        )
        .height(innerHeight)
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
    ) {
      TabCells(tinted = true)
    }

    // Layer 3: Magnifying refractive droplet thumb over the active/dragged tab
    val density = LocalDensity.current
    val tabWidthPx = with(density) { tabWidth.toPx() }
    val innerHeightPx = with(density) { innerHeight.toPx() }
    Box(
      modifier = Modifier
        .padding(4.dp)
        .graphicsLayer {
          translationX = if (isLtr) {
            drag.value * tabWidthPx + panelOffset
          } else {
            size.width - (drag.value + 1f) * tabWidthPx + panelOffset
          }
        }
        .then(drag.modifier)
        .drawBackdrop(
          backdrop = rememberCombinedBackdrop(backdrop, tabsLayer),
          shape = { ChromeCapsule },
          effects = {
            val p = drag.pressProgress
            lens(
              refractionHeight = 10.dp.toPx() * (0.35f + 0.65f * p) * style.refractionHeight,
              refractionAmount = 14.dp.toPx() * (0.35f + 0.65f * p) * style.refractionAmount,
              chromaticAberration = true,
            )
          },
          highlight = {
            Highlight.Default.copy(alpha = (0.35f + 0.65f * drag.pressProgress) * style.highlight.coerceIn(0f, 1f))
          },
          shadow = null,
          innerShadow = {
            val p = drag.pressProgress
            InnerShadow(radius = 8.dp * p, alpha = 0.6f * p)
          },
          layerBlock = {
            scaleX = drag.scaleX
            scaleY = drag.scaleY
            val v = drag.velocity / 10f
            scaleX /= 1f - (v * 0.75f).fastCoerceIn(-0.2f, 0.2f)
            scaleY *= 1f - (v * 0.25f).fastCoerceIn(-0.2f, 0.2f)
          },
          onDrawSurface = {
            drawRect(Color.White.copy(alpha = 0.04f * drag.pressProgress))
          },
        )
        .height(innerHeight)
        .widthIn(min = tabWidth, max = tabWidth),
    )
  }
}

/**
 * Frosted floating menu card matching Artefact's MenuFrost / Image 1 popover styling.
 */
@Composable
fun GlassMenuCard(
  modifier: Modifier = Modifier,
  onDismiss: () -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = isGlassDarkTheme()
  val appear = rememberOverlayAppear(enter = GlassMotion.unfold(), exit = GlassMotion.fold())
  val maxH = (LocalConfiguration.current.screenHeightDp * 0.72f).dp
  val menuStyle = if (isDark) GlassStyleConfig.MenuFrostDark else GlassStyleConfig.MenuFrost
  val menuWash = if (isDark) Color(0xFF151829).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.78f)
  val menuShape = glassPanelShape(26.dp)

  Box(Modifier.fillMaxSize()) {
    Box(
      Modifier
        .fillMaxSize()
        .combinedClickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        ),
    )
    Column(
      modifier = modifier
        .graphicsLayer {
          val p = appear.value.coerceIn(0f, 1.08f)
          alpha = p.coerceIn(0f, 1f)
          scaleX = lerp(0.86f, 1f, p)
          scaleY = lerp(0.82f, 1f, p)
          transformOrigin = TransformOrigin(0.9f, 0f)
        }
        .widthIn(min = 210.dp, max = 270.dp)
        .heightIn(max = maxH)
        .glassSurface(
          shape = menuShape,
          wash = menuWash,
          blur = 14.dp,
          lensHeight = 0.dp,
          lensAmount = 0.dp,
          styleOverride = menuStyle,
        )
        .border(0.8.dp, glassRimBrush(false), menuShape)
        .padding(vertical = 6.dp)
        .verticalScroll(rememberScrollState()),
      content = content,
    )
  }
}

/**
 * Frosted Liquid Glass modal dialog rendered cleanly over [GlassOverlay] (or inline if no overlay host exists).
 */
@Composable
fun GlassDialogContainer(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  dismissible: Boolean = true,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = isGlassDarkTheme()
  val shape = glassPanelShape(28.dp)
  val wash = if (isDark) Color(0xFF15192B).copy(alpha = 0.76f) else Color(0xFFF6F8FD).copy(alpha = 0.86f)
  val style = if (isDark) GlassStyleConfig.MenuFrostDark else GlassStyleConfig.MenuFrost

  val host = LocalGlassOverlayHost.current
  if (host != null) {
    GlassOverlay(animatesOut = true) {
      val appear = rememberOverlayAppear(enter = GlassMotion.morph(), exit = Fluid.dismiss())
      Box(
        modifier = Modifier
          .fillMaxSize()
          .imePadding()
          .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
      ) {
        GlassScrim(appear) { if (dismissible) onDismiss() }
        Column(
          modifier = modifier
            .padding(horizontal = 24.dp, vertical = 24.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .graphicsLayer {
              val p = appear.value
              alpha = p.coerceIn(0f, 1f)
              val s = lerp(0.90f, 1f, p)
              scaleX = s
              scaleY = s
            }
            .glassSurface(
              shape = shape,
              wash = wash,
              blur = 16.dp,
              lensHeight = 0.dp,
              lensAmount = 0.dp,
              styleOverride = style,
            )
            .border(0.9.dp, glassRimBrush(false), shape)
            .padding(24.dp),
          content = content,
        )
      }
    }
  } else {
    androidx.compose.ui.window.Dialog(onDismissRequest = { if (dismissible) onDismiss() }) {
      Column(
        modifier = modifier
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .clip(shape)
          .background(glassSolidFallbackColor(), shape)
          .border(0.9.dp, glassRimBrush(false), shape)
          .padding(24.dp),
        content = content,
      )
    }
  }
}
